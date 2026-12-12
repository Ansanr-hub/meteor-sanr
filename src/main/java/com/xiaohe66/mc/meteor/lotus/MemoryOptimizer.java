/*
 * sanr：内存优化
 */
package com.xiaohe66.mc.meteor.lotus;

import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.EnumSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.StringSetting;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;

import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.SymbolLookup;
import java.lang.foreign.ValueLayout;
import java.lang.invoke.MethodHandle;

/**
 * 「内存优化」模块 —— 定期清理进程的工作集，降低任务管理器里显示的内存占用。
 *
 * <h2>原理</h2>
 * 调用 Windows 的 {@code EmptyWorkingSet(GetCurrentProcess())}
 * （即 PCL 启动器「内存优化」用的是同一个 API）：
 * 把本进程的物理内存页<b>换出到页面文件</b>，工作集（任务管理器里那个数）立刻大幅下降。
 *
 * <p>实测：本机一个持有 320MB 数组的测试进程，
 * 工作集从 <b>448 MB 降到 5.35 MB</b>，且内存并没有丢
 * （再次访问时由操作系统自动换回）。
 *
 * <h2>⚠️ 代价：换出的内存要重新读回来</h2>
 * 优化后首次访问那些页会触发磁盘 IO，<b>表现为一次短暂卡顿</b>。
 * 这一点<b>无法消除</b> —— 微软自己的文档和 StackOverflow 上的结论一致：
 * 工作集被剪掉之后，再访问必然产生硬缺页，只能把成本挪到「你本来就不在意的那几秒」。
 *
 * <p>所以现在做了两件事：
 * <ol>
 *   <li><b>不占游戏线程</b>：GC、睡眠、系统调用全在后台线程（{@code sanr-memopt}）跑，
 *       主线程一帧都不会停；</li>
 *   <li><b>只在界面/加载时优化</b>（默认开）：判定 {@code mc.gui.screen() != null}
 *       或 {@code mc.level == null} —— 也就是你开着背包、暂停菜单、设置、标题界面、加载中的时候。
 *       游戏中到点就<b>等</b>，等你打开界面再清。清理量完全一样，但卡顿发生在菜单里，感觉不到。</li>
 * </ol>
 *
 * <p>想「真释放、连菜单里的卡都没有」，得让 JVM 自己缩堆（G1 的
 * {@code -XX:G1PeriodicGCInterval=300000 -XX:MinHeapFreeRatio=10 -XX:MaxHeapFreeRatio=40}），
 * 那是把空闲堆页还回系统，不需要再读回来。代价是改启动参数。
 *
 * <h2>实现方式：JDK 25 的 FFM API</h2>
 * 用 {@code java.lang.foreign}（JDK 22 起的正式 API）直接调 Windows DLL，
 * <b>不需要 JNA 之类的额外依赖</b>。
 *
 * <p>首次调用会打印几行 "restricted method" 警告 —— 无害，
 * 想彻底消除要在启动参数里加 {@code --enable-native-access=ALL-UNNAMED}。
 *
 * <p>非 Windows 系统上初始化会失败，模块只显示一条警告，不影响游戏。
 */
public class MemoryOptimizer extends Module {

    private static MemoryOptimizer INSTANCE;

    public static MemoryOptimizer get() {
        return INSTANCE;
    }

    public final SettingGroup sgMain;

    /**
     * 总开关：关掉后**完全不做任何自动清理**，只剩手动按钮。
     *
     * <p>为什么需要它：默认每 5 分钟清一次系统缓存/其他进程工作集时，
     * Windows 会随后把那些页重新读回来，任务管理器里的数字就会上下跳几十~上百 MB
     * —— 看着像泄漏，其实是清理的副作用。不想看到这个波动就关掉。
     */
    public final Setting<Boolean> autoEnabled = new BoolSetting.Builder()
        .name("启用自动清理")
        .description("总开关。关掉后本模块只剩手动按钮，不会再自动清任何东西。\n"
            + "★ 关掉能消除「内存数字自己上下跳几十MB」的现象（那是清理后系统重新读页）。")
        .defaultValue(true)
        .build();

    /**
     * 安全阀总开关。关掉后「页面文件余量不足 / 工作集比余量大」这两条限制就**不再拦你**
     * —— 只剩手动点击 2 秒的防手抖间隔（自动清理仍按 60 秒兜底）。
     *
     * <p>★ 风险：工作集比页面文件余量还大时清自己，等于要求系统把 4 GB 换出到
     * 一个装不下的 pagefile 里。清完 JVM 想扩堆时 malloc 可能直接失败 → 崩溃。
     * 你的机器 41XX MB 工作集 / 41XX MB 余量正好卡在线上，想强行清就关掉这个开关。
     */
    public final Setting<Boolean> safetyEnabled = new BoolSetting.Builder()
        .name("启用安全阀")
        .description("开（推荐）：页面文件余量不足时拒绝清理，防止清完没内存可用而崩溃。\n"
            + "关：一个余量检查都不做，点了就清 —— ★有崩溃风险（只保留 2 秒防手抖间隔）。")
        .defaultValue(true)
        .build();

    /** 页面文件余量安全线（MB） */
    public final Setting<Integer> minPageFileMB = new IntSetting.Builder()
        .name("页面文件安全线(MB)")
        .description("可用页面文件低于这个值就拒绝清理。默认 2560。\n"
            + "调小 = 更敢清，但系统更接近吃紧。")
        .defaultValue(2560)
        .range(0, 16384)
        .sliderRange(256, 8192)
        .visible(this.safetyEnabled::get)
        .build();

    /** 清自己时额外要求的余量（MB） */
    public final Setting<Integer> selfTrimHeadroomMB = new IntSetting.Builder()
        .name("自清额外余量(MB)")
        .description("清游戏自己的工作集时，要求「页面文件余量 > 工作集 + 这个值」。\n"
            + "默认 1024。你的情况（工作集 4415 / 余量 4159）正好被这条挡住：\n"
            + "把这里调小（比如 0），或者调大页面文件，就能放行。")
        .defaultValue(1024)
        .range(0, 8192)
        .sliderRange(0, 4096)
        .visible(this.safetyEnabled::get)
        .build();

    /**
     * 一次最多清多少个「其他进程」的工作集。
     *
     * <p>原来写死 32（新境盒是 223）。你的机器上大内存进程（浏览器/IDE）
     * 可能排在枚举序列的后面，32 个名额全花在小进程上 → 只能清出几十 MB。
     * 调大 → 清得多，但同时换出到 pagefile 的页也多，系统更接近吃紧。
     */
    public final Setting<Integer> trimMaxProcesses = new IntSetting.Builder()
        .name("最多清几个进程")
        .description("一次清理最多处理多少个其他进程。默认 32（保守）。\n"
            + "★ 调大能清出更多内存（新境盒用的是 223），但一次清太多会把大量页\n"
            + "   赶进 pagefile，系统余量会明显下降。按需调，别一上来就拉满。")
        .defaultValue(32)
        .range(1, 512)
        .sliderRange(8, 256)
        // ★ 不能写 this.trimOthers::get —— trimOthers 在第 221 行才声明，
        //   字段按声明顺序初始化，这里它还是 null，方法引用会触发
        //   Objects.requireNonNull → 构造期 NPE，整个游戏起不来（已踩）。
        .visible(() -> this.trimOthers != null && this.trimOthers.get())
        .build();

    /** 自动优化间隔（秒），0 = 只手动 */
    public final Setting<Integer> intervalSec = new IntSetting.Builder()
        .name("自动优化间隔")
        .description("每隔多少秒检查一次要不要清理。0 = 关闭自动，只用手动按钮。\n"
            + "开启「只在界面时优化」后，到点没在界面里就自动等你打开界面。")
        .defaultValue(300)
        .range(0, 3600)
        .sliderRange(0, 900)
        .build();

    /**
     * 只在界面/加载时优化（默认开）。
     *
     * <p>这是「不卡」的关键：工作集被剪掉以后，游戏下次访问那些页必然要从磁盘读回来。
     * 把清理时机挪到「你开着背包 / 暂停菜单 / 正在加载」的时候，这份成本就被藏起来了，
     * 游戏中一帧都不会停 —— 而清理掉的量完全一样。
     */
    public final Setting<Boolean> safeOnly = new BoolSetting.Builder()
        .name("只在界面时优化")
        .description("★ 只对「深度清理（会卡）」生效；「无感清理」随时清、不用等。\n"
            + "开（推荐）：深度清理只在打开背包 / 暂停菜单 / 设置 / 标题界面 / 加载中时执行。\n"
            + "游戏中到点会一直等你打开界面 —— 所以你玩的时候不会卡，清理量一点不少。\n"
            + "关：到点就清（清完下一帧会卡一下，那是把内存从磁盘读回来的固定成本）。")
        .defaultValue(true)
        .build();

    /** 优化前先触发一次 GC */
    public final Setting<Boolean> gcBefore = new BoolSetting.Builder()
        .name("优化前先 GC")
        .description("先让 JVM 回收垃圾，再清工作集 —— 换出的量更实在。\n"
            + "GC 会让 JVM 暂停一小下（已经在后台线程，不占游戏线程）。\n"
            + "嫌菜单里也有顿挫就关掉，G1 平时自己也会收。")
        .defaultValue(true)
        .build();

    /** 只读：当前工作集 */
    public final Setting<String> statusText = new StringSetting.Builder()
        .name("当前占用")
        .description("只读显示：本进程当前的工作集（任务管理器里看到的那个数）。")
        .defaultValue("未初始化")
        .build();

    /** 聊天栏提示（默认开） */
    public final Setting<Boolean> chatFeedback = new BoolSetting.Builder()
        .name("聊天栏提示")
        .description("每次优化后在聊天栏报告省下了多少内存。")
        .defaultValue(true)
        .build();

    /** 手动触发按钮 */
    public final Setting<Boolean> optimizeNowBtn = new ButtonSetting(
        "立即优化", "马上执行一次工作集清理。",
        "立即优化", () -> optimizeNow(true));

    /**
     * 清系统缓存（不卡）。
     *
     * <p>抄的是新境盒（NexBox）的「内存清理」：它不清任何进程的工作集，
     * 只做两件事 —— 清空系统 <b>standby 列表</b>（干净的文件缓存页），
     * 再压低系统文件缓存上限。这些页不属于任何进程，丢掉之后没有任何进程需要「读回来」，
     * 所以<b>不会产生缺页、不会卡</b>，任务管理器里的「可用内存」会立刻上涨。
     *
     * <p>代价：这些是被缓存过的文件数据，下次读要重新走磁盘（和游戏帧率无关）。
     * <p>需要管理员权限 —— 普通权限调用会返回「权限不足」，不会做任何事。
     */
    public final Setting<Boolean> cleanCacheBtn = new ButtonSetting(
        "清理系统缓存（不卡）",
        "清空系统的 standby 缓存 + 文件缓存。\n"
            + "不碰任何进程的工作集，所以不会卡；只有「可用内存」会涨。\n"
            + "需要以管理员身份启动游戏，否则会提示权限不足（不会有副作用）。",
        "清理系统缓存", () -> cleanSystemCache(true));

    /**
     * 新境盒那套「清工作集」：把所有进程的物理工作集清空，但<b>跳过游戏自己</b>。
     *
     * <p>跳过自己 = 游戏内存一个页都不用重读 → 不卡；被清的是浏览器、编辑器这些
     * 后台程序占着的物理页，所以「可用内存」能涨几百 MB 到几 GB。
     */
    public final Setting<Boolean> trimOthers = new BoolSetting.Builder()
        .name("同时清其他进程工作集")
        .description("照新境盒的做法：枚举所有进程清空物理工作集，★跳过游戏自己，所以游戏不卡。\n"
            + "清理量比只清系统缓存大很多（几百 MB ~ 数 GB）。\n"
            + "代价：其他后台程序（浏览器/编辑器）下次访问内存要重新读盘，可能略慢 —— 不想要就关掉。\n"
            + "需要管理员权限，否则只能清到同会话的进程。")
        .defaultValue(true)
        .build();

    /** 定期清理的方式。 */
    public enum CleanMode {
        /** 无感：清系统缓存 + 其他进程工作集，跳过游戏自己 → 一帧不卡 */
        GENTLE("无感清理（不卡）"),
        /** 深度：清游戏自己的工作集 → 释放最多，但会卡一下 */
        DEEP("深度清理（会卡）");

        private final String label;

        CleanMode(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return this.label;
        }
    }

    public final Setting<CleanMode> cleanMode = new EnumSetting.Builder<CleanMode>()
        .name("定期清理方式")
        .description("【无感清理】清系统缓存 + 其他进程工作集，★跳过游戏自己 → 一帧都不卡，随时能清。\n"
            + "【深度清理（会卡）】清游戏自己的工作集，释放量最大；但清完游戏要重新从磁盘读回内存，"
            + "会卡一下 —— 配「只在界面时优化」可以把这一下藏进背包/加载界面。")
        .defaultValue(CleanMode.GENTLE)
        .build();

    public final Setting<Boolean> btnRestartAsAdmin = new ButtonSetting(
        "以管理员重启游戏",
        "弹出 UAC 确认后用管理员权限重新启动游戏。\n"
            + "★ 当前游戏会【自动保存世界】后退出，不会丢进度。\n"
            + "重启后「清理系统缓存」就能用了。",
        "以管理员重启", MemoryOptimizer::restartAsAdmin);

    public final Setting<Boolean> btnPermAdmin = new ButtonSetting(
        "永久以管理员运行",
        "给当前 javaw.exe 写入「以管理员身份运行」标记（HKCU 注册表，不需要管理员权限）。\n"
            + "★ 之后每次启动游戏都会请求管理员权限：UAC 会弹窗，点「是」即可。\n"
            + "不想再要了，点下面的「取消永久管理员」。",
        "设为永久", () -> runReg(true));

    public final Setting<Boolean> btnCancelPermAdmin = new ButtonSetting(
        "取消永久管理员",
        "删除「以管理员身份运行」标记，恢复普通启动。",
        "取消", () -> runReg(false));

    public final Setting<Boolean> btnRestartGame = new ButtonSetting(
        "重启游戏",
        "正常保存世界并退出游戏，然后自动重新启动（不改权限）。\n"
            + "启动参数和当前一致。",
        "重启游戏", MemoryOptimizer::restartGame);

    // ---------------------------------------------------------------- 原生调用

    /** javaw.exe 路径：优先用 JVM 自己的 java.home（可靠），ProcessHandle 兜底 */
    private static String javawPath() {
        try {
            String home = System.getProperty("java.home");
            if (home != null) {
                java.io.File f = new java.io.File(home, "bin/javaw.exe");
                if (f.exists()) return f.getAbsolutePath();
                f = new java.io.File(home, "bin/java.exe");
                if (f.exists()) return f.getAbsolutePath();
            }
            return ProcessHandle.current().info().command().orElse(null);
        }
        catch (Throwable t) {
            return null;
        }
    }

    /**
     * 取「当前进程的完整命令行」并按 Windows 规则拆成参数数组。
     *
     * <p>★★★ 绝对不能用 {@code System.getProperty("sun.java.command")} 再
     * {@code split("\\s+")}：你的路径里有空格（{@code ...\26.2-Fabric 0.19.5}、
     * {@code --gameDir F:\桌面\桌面\...}），会被拆碎 →
     * 新进程参数错乱、起来就退（2026-11-07 实测「重启后退了不启动」）。
     *
     * <p>改用 Win32 {@code GetCommandLineW + CommandLineToArgvW}，
     * 它按 Windows 自己的引号规则解析，空格路径原样保留。
     *
     * @return argv（[0] 是可执行文件），失败返回 null
     */
    private static String[] launchArgv() {
        try {
            Arena arena = Arena.ofAuto();
            Linker linker = Linker.nativeLinker();
            SymbolLookup k32 = SymbolLookup.libraryLookup("kernel32", arena);
            SymbolLookup sh32 = SymbolLookup.libraryLookup("shell32", arena);

            var getCmdLine = linker.downcallHandle(
                k32.find("GetCommandLineW").orElseThrow(),
                FunctionDescriptor.of(ValueLayout.ADDRESS));
            var toArgv = linker.downcallHandle(
                sh32.find("CommandLineToArgvW").orElseThrow(),
                FunctionDescriptor.of(ValueLayout.ADDRESS,
                    ValueLayout.ADDRESS, ValueLayout.ADDRESS));

            MemorySegment raw = (MemorySegment) getCmdLine.invoke();
            if (raw.address() == 0) return null;

            MemorySegment argc = arena.allocate(ValueLayout.JAVA_INT);
            MemorySegment arr = (MemorySegment) toArgv.invoke(raw, argc);
            if (arr.address() == 0) return null;

            int n = argc.get(ValueLayout.JAVA_INT, 0);
            if (n <= 0) return null;
            // 返回的是 LPWSTR*（指针数组），段大小是 0 —— 必须自己 reinterpret 才读得到
            arr = arr.reinterpret((long) n * 8L);

            String[] out = new String[n];
            for (int i = 0; i < n; i++) {
                MemorySegment p = arr.get(ValueLayout.ADDRESS, (long) i * 8L);
                out[i] = p.reinterpret(65536)
                    .getString(0, java.nio.charset.StandardCharsets.UTF_16LE);
            }
            return out;
        }
        catch (Throwable t) {
            System.out.println("[sanr 内存] 读取命令行失败: " + t);
            return null;
        }
    }

    /** 给 ShellExecuteW 拼参数：含空格/引号的才加引号（Windows 规则）。 */
    private static String quoteWinArg(String a) {
        if (a == null || a.isEmpty()) return "\"\"";
        if (a.indexOf(' ') < 0 && a.indexOf('\t') < 0 && a.indexOf('"') < 0) return a;
        return '"' + a.replace("\"", "\\\"") + '"';
    }

    /** 给当前 javaw.exe 写/删「以管理员身份运行」标记（HKCU AppCompatFlags\Layers） */
    private static void runReg(boolean add) {
        try {
            String javaw = javawPath();
            if (javaw == null) {
                System.out.println("[sanr 内存] 拿不到 javaw 路径");
                if (INSTANCE != null) INSTANCE.info("§7[内存] §c拿不到 javaw 路径（详见日志）");
                return;
            }
            String key = "HKCU\\Software\\Microsoft\\Windows NT\\CurrentVersion"
                + "\\AppCompatFlags\\Layers";
            // ★ PCL 可能用 java.exe 启动（不是 javaw.exe）——两个都写/删
            String javaExe = javaw.replace("javaw.exe", "java.exe");
            java.util.List<String> exes = new java.util.ArrayList<>();
            exes.add(javaw);
            if (!javaExe.equals(javaw)) exes.add(javaExe);

            int code = 0;
            for (String exe : exes) {
                ProcessBuilder pb = add
                    ? new ProcessBuilder("reg", "add", key, "/v", exe,
                        "/t", "REG_SZ", "/d", "RUNASADMIN", "/f")
                    : new ProcessBuilder("reg", "delete", key, "/v", exe, "/f");
                pb.redirectErrorStream(true);
                var p = pb.start();
                int c = p.waitFor();
                if (c != 0 && add) code = c;
                System.out.println("[sanr 内存] 注册表 " + (add ? "写入" : "删除")
                    + " " + exe + " 退出码=" + c);
            }
            System.out.println("[sanr 内存] 注册表 " + (add ? "写入" : "删除")
                + " 退出码=" + code + " javaw=" + javaw);
            if (INSTANCE != null) {
                if (code == 0) {
                    INSTANCE.info(add
                        ? "§7[内存] §a已设为永久以管理员运行 —— 下次启动游戏 UAC 点「是」"
                        : "§7[内存] §a已取消永久管理员标记");
                }
                else {
                    INSTANCE.info("§7[内存] §c注册表操作失败（退出码 %d，详见日志）", code);
                }
            }
        }
        catch (Throwable t) {
            System.out.println("[sanr 内存] 注册表操作失败: " + t);
            if (INSTANCE != null) INSTANCE.info("§7[内存] §c注册表操作异常: %s", t);
        }
    }

    /** 重启流程单独写文件：PCL 下 System.out 不进 latest.log，出问题根本查不到 */
    private static void logRestart(String msg) {
        System.out.println("[sanr 内存] " + msg);
        try {
            java.io.File dir = null;
            try { dir = meteordevelopment.meteorclient.MeteorClient.mc.gameDirectory; }
            catch (Throwable ignored) { }
            if (dir == null) dir = new java.io.File(".");
            try (java.io.FileWriter w = new java.io.FileWriter(
                    new java.io.File(dir, "sanr-restart.log"), true)) {
                w.write(java.time.LocalDateTime.now() + " " + msg + "\n");
            }
        }
        catch (Throwable ignored) {
        }
    }

    /**
     * 重启游戏：写一个「等旧进程退出后再启动」的看门狗 bat，正常保存退出当前游戏。
     * 不改变权限（要管理员请用另一个按钮）。
     *
     * <p>★★ 2026-11-11 修：原来用 {@code ProcessBuilder} 直接拉起新游戏，
     * 而且<b>先起新进程、再 stop 旧游戏</b>。两个问题叠在一起就是用户说的「重启没用」：
     * <ul>
     *   <li>新 JVM 是旧 JVM 的<b>子进程</b>，旧游戏一退出（或启动器清理进程树 / Job）
     *       就被一起带走 → 最后没有游戏在跑；</li>
     *   <li>旧游戏还活着时新游戏已经启动，两个进程抢同一个 gameDir / natives / 日志。</li>
     * </ul>
     * 现在：bat 由 {@code ShellExecuteW("open")} 经资源管理器启动（父进程是 explorer，
     * <b>不在旧进程树里</b>），bat 轮询旧 PID 真正消失后才 {@code start} 新游戏，
     * 然后自删。当前进程只负责正常 {@code mc.stop()} 保存世界。
     */
    private static void restartGame() {
        try {
            String[] argv = launchArgv();
            if (argv == null || argv.length == 0) {
                logRestart("拿不到启动命令行");
                if (INSTANCE != null) {
                    INSTANCE.info("§7[内存] §c拿不到启动命令行（详见 sanr-restart.log）");
                }
                return;
            }

            // argv 已按 Windows 规则拆好（含空格的 26.2-Fabric 0.19.5 路径原样保留），
            // 这里按同一套引号规则拼回一整条命令行给 bat 的 start 用。
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < argv.length; i++) {
                if (i > 0) sb.append(' ');
                sb.append(quoteWinArg(argv[i]));
            }
            String fullCmd = sb.toString();
            long oldPid = ProcessHandle.current().pid();

            java.io.File bat = java.io.File.createTempFile("sanr-restart-", ".bat");
            // ★ bat 内容里有中文路径（F:\桌面\桌面\...），cmd 按系统 ANSI 代码页读，
            //   中文 Windows = GBK。写 UTF-8 会乱码 → 必须用 GBK 写文件字节。
            //   % 要转义成 %%，否则 bat 会当成变量展开。
            String script = "@echo off\r\n"
                + "setlocal disabledelayedexpansion\r\n"
                + "set \"OLDPID=" + oldPid + "\"\r\n"
                + ":wait\r\n"
                + "tasklist /FI \"PID eq %OLDPID%\" /NH 2>nul | find \"%OLDPID%\" >nul\r\n"
                + "if not errorlevel 1 (\r\n"
                + "  ping -n 2 127.0.0.1 >nul\r\n"
                + "  goto wait\r\n"
                + ")\r\n"
                + "start \"\" " + fullCmd.replace("%", "%%") + "\r\n"
                + "del \"%~f0\"\r\n";
            java.nio.charset.Charset cs;
            try { cs = java.nio.charset.Charset.forName("GBK"); }
            catch (Throwable t) { cs = java.nio.charset.StandardCharsets.UTF_8; }
            try (java.io.OutputStream os = new java.io.FileOutputStream(bat)) {
                os.write(script.getBytes(cs));
            }

            boolean launched = WinOpen.run(bat.getAbsolutePath(), "", null);
            logRestart("看门狗 bat=" + bat.getAbsolutePath() + " 旧PID=" + oldPid
                + " ShellExecute=" + launched + " 命令=" + fullCmd);
            if (!launched) {
                if (INSTANCE != null) {
                    INSTANCE.info("§7[内存] §c启动重启脚本失败（详见 sanr-restart.log）");
                }
                return;
            }

            if (INSTANCE != null) {
                INSTANCE.info("§7[内存] §a正在保存并退出，退出后自动重新启动…");
                // ★ 只能 stop()：close() 会立即销毁渲染设备，主循环还在跑 → Vulkan 崩溃
                INSTANCE.onMain(() -> {
                    try {
                        meteordevelopment.meteorclient.MeteorClient.mc.stop();
                    }
                    catch (Throwable t) {
                        logRestart("stop() 失败，退回 exit: " + t);
                        System.exit(0);
                    }
                });
            }
        }
        catch (Throwable t) {
            logRestart("重启失败: " + t);
            if (INSTANCE != null) INSTANCE.info("§7[内存] §c重启失败: %s", t);
        }
    }

    /** 以管理员权限重启游戏（UAC 提权）；成功后关闭当前进程 */
    private static void restartAsAdmin() {
        try {
            String[] argv = launchArgv();
            if (argv == null || argv.length == 0) {
                System.out.println("[sanr 内存] 拿不到启动命令行");
                if (INSTANCE != null) {
                    INSTANCE.info("§7[内存] §c拿不到启动命令行（详见日志）");
                }
                return;
            }
            // argv 已按 Windows 规则拆好；ShellExecuteW 要的是一整条参数字符串，
            // 所以按引号规则拼回去（含空格的路径必须带引号）
            String cmd = argv[0];
            StringBuilder sb = new StringBuilder();
            for (int i = 1; i < argv.length; i++) {
                if (sb.length() > 0) sb.append(' ');
                sb.append(quoteWinArg(argv[i]));
            }
            String args = sb.toString();
            String dir = new java.io.File(cmd).getParent();
            if (WinOpen.runAs(cmd, args, dir)) {
                System.out.println("[sanr 内存] 管理员进程已启动，保存并关闭当前游戏");
                if (INSTANCE != null) {
                    INSTANCE.info("§7[内存] §a管理员进程已启动，游戏即将保存退出");
                    // ★★★ 只能用 stop()，绝不能用 close()！
                    //   stop()  = 把 Minecraft.running 置 false，主循环下一轮自己退出，
                    //             走完整的 disconnect → 保存世界 → 清理资源流程。
                    //   close() = 立刻销毁渲染设备/图集/音频，但主循环还在跑下一帧 →
                    //             Vulkan 去 acquire 已释放的交换链 →
                    //             EXCEPTION_ACCESS_VIOLATION in nvoglv64.dll（2026-11-07 实测崩溃）。
                    INSTANCE.onMain(() -> {
                        try {
                            meteordevelopment.meteorclient.MeteorClient.mc.stop();
                        }
                        catch (Throwable t) {
                            System.out.println("[sanr 内存] stop() 失败，退回 exit: " + t);
                            System.exit(0);
                        }
                    });
                }
                else {
                    System.exit(0);
                }
            }
            else {
                System.out.println("[sanr 内存] 提权取消或失败（UAC 被拒绝？）");
                if (INSTANCE != null) {
                    INSTANCE.info("§7[内存] §c提权取消或失败（UAC 被拒绝？）");
                }
            }
        }
        catch (Throwable t) {
            System.out.println("[sanr 内存] 提权重启失败: " + t);
        }
    }

    /**
     * 优化专用后台线程。
     *
     * <p>为什么必须异步：{@code System.gc()} 会让 JVM 停一下、
     * {@code GetProcessMemoryInfo} 是系统调用、再加上原来那个
     * {@code Thread.sleep(60)} —— 这些原来全跑在客户端 tick 线程上，
     * 等于每清一次就直接卡 60ms 以上。挪到后台线程后主线程一帧都不停。
     *
     * <p>单线程 + 守护线程 + 最低优先级：不跟游戏抢 CPU，也不会卡住退出。
     */
    private static final java.util.concurrent.ExecutorService WORKER =
        java.util.concurrent.Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "sanr-memopt");
            t.setDaemon(true);
            t.setPriority(Thread.MIN_PRIORITY);
            return t;
        });

    /** 防重入：上一次还没跑完就不再排队（手动连点也不会堆任务） */
    private final java.util.concurrent.atomic.AtomicBoolean busy =
        new java.util.concurrent.atomic.AtomicBoolean(false);

    /** NtSetSystemInformation 的 SystemInformationClass：SystemMemoryListInformation */
    private static final int SYSTEM_MEMORY_LIST_INFORMATION = 80;
    /** 对应命令：MemoryPurgeStandbyList（清空 standby 列表） */
    private static final int MEMORY_PURGE_STANDBY_LIST = 4;

    // ---------------------------------------------------------------- 安全阀
    //
    // ★ 2026-11-15 崩溃复盘：连续点了几次「内存优化」后系统页面文件被打满
    //   （hs_err: TotalPageFile 29051M, AvailPageFile 13M），JVM 连 1MB 都
    //   malloc 不到 → native OOM 直接杀进程，连 crash-report 都没有。
    //
    //   根因是 EmptyWorkingSet 只把物理页赶进 pagefile，**不释放 commit**。
    //   一次清掉自己 5.8GB 工作集 + 223 个其他进程，等于把几 GB 页同时
    //   写进已经快满的 pagefile，系统立刻没有余量给 JVM 扩堆。
    //
    //   所以清理前必须看「可用页面文件」而不是「可用物理内存」——后者被
    //   standby list 清空后反而会变大，是个骗人的指标。
    // ----------------------------------------------------------------

    /** 可用页面文件低于这个值就一律拒绝清理（MB）。留 2.5GB 给 JVM 扩堆/线程栈/驱动。 */
    private static final double MIN_AVAIL_PAGEFILE_MB = 2560.0;
    /** 可用物理内存低于这个值也拒绝（MB）。 */
    private static final double MIN_AVAIL_PHYS_MB = 1024.0;
    /** 两次清理之间的最小间隔，挡住连点（毫秒）。 */
    private static final long MIN_CLEAN_GAP_MS = 60_000L;
    /** 手动按钮的最小间隔：只防手抖双击，不受安全阀影响 */
    private static final long MANUAL_GAP_MS = 2_000L;
    /** 一次最多清多少个「其他进程」的工作集（原来 223 个，太猛）。 */
    private static final int MAX_TRIM_PROCESSES = 32;
    /** 清自己的前提：工作集 + 安全余量 不能超过可用页面文件。 */
    private static final double SELF_TRIM_HEADROOM_MB = 1024.0;

    /** 上次「真正执行了」清理的时刻（被安全阀拦下不更新，否则会一直重试刷屏） */
    private volatile long lastCleanMs = 0;
    /** 安全阀提示节流：10 秒最多一条 */
    private volatile long lastSafeWarnMs = 0;

    private Arena arena;
    /** 复用同一块 80 字节缓冲读 PROCESS_MEMORY_COUNTERS（跨线程，读时加锁） */
    private volatile MemorySegment memBuf;
    private MethodHandle hEmptyWorkingSet;
    private MethodHandle hGetProcessMemoryInfo;
    /** EnumProcesses（psapi）—— 枚举所有进程，清「别人」的工作集用 */
    private MethodHandle hEnumProcesses;
    /** OpenProcess（kernel32）—— 打开目标进程 */
    private MethodHandle hOpenProcess;
    /** CloseHandle（kernel32） */
    private MethodHandle hCloseHandle;
    /** NtSetSystemInformation —— 清 standby 列表用（NexBox 同款） */
    private MethodHandle hNtSetSystemInformation;
    /** SetSystemFileCacheSize —— 压低系统文件缓存用 */
    private MethodHandle hSetFileCacheSize;
    /** GlobalMemoryStatusEx —— 读「可用物理内存」 */
    private MethodHandle hGlobalMemoryStatus;
    private MemorySegment memStatusBuf;
    /**
     * advapi32：显式启用特权用。
     *
     * <p>★★★ 这是「清理系统缓存一直没用」的真正原因：
     * 管理员进程只是<b>持有</b> {@code SeProfileSingleProcessPrivilege} /
     * {@code SeIncreaseQuotaPrivilege}，<b>默认是禁用状态</b>，
     * 必须 {@code AdjustTokenPrivileges} 显式启用 —— 否则
     * {@code NtSetSystemInformation} 返回 {@code 0xC0000061}
     * （{@code STATUS_PRIVILEGE_NOT_HELD}），一行都清不掉。
     */
    private MethodHandle hOpenProcessToken;
    private MethodHandle hLookupPrivilegeValue;
    private MethodHandle hAdjustTokenPrivileges;
    /** 两个特权是否已启用（启用一次就一直有效） */
    private boolean privProfile = false;
    private boolean privQuota = false;
    /** 0xC0000061 = STATUS_PRIVILEGE_NOT_HELD */
    private static final int STATUS_PRIVILEGE_NOT_HELD = 0xC0000061;
    private final java.util.concurrent.atomic.AtomicBoolean busyCache =
        new java.util.concurrent.atomic.AtomicBoolean(false);
    private long hProcess;
    private boolean nativeReady = false;
    private String nativeError = null;

    /** 上次优化的时间戳（自动调度的基准；后台线程回写，所以 volatile） */
    private volatile long lastOptMs = 0L;
    /** 上次刷新显示的时间戳 */
    private long lastStatusMs = 0L;
    /** 上次优化前的工作集（用于对比显示） */
    private double lastBeforeMB = -1;

    public MemoryOptimizer() {
        super(Sanr.SANR, "内存优化",
            "定期清理进程工作集，降低任务管理器里显示的内存占用。同 PCL 的「内存优化」原理。");

        INSTANCE = this;

        sgMain = this.settings.getDefaultGroup();
        sgMain.add((Setting) autoEnabled);
        sgMain.add((Setting) safetyEnabled);
        sgMain.add((Setting) trimMaxProcesses);
        sgMain.add((Setting) minPageFileMB);
        sgMain.add((Setting) selfTrimHeadroomMB);
        sgMain.add((Setting) intervalSec);
        sgMain.add((Setting) cleanMode);
        sgMain.add((Setting) safeOnly);
        sgMain.add((Setting) gcBefore);
        sgMain.add((Setting) statusText);
        sgMain.add((Setting) chatFeedback);
        sgMain.add((Setting) optimizeNowBtn);
        sgMain.add((Setting) cleanCacheBtn);
        sgMain.add((Setting) trimOthers);
        sgMain.add((Setting) btnRestartAsAdmin);
        sgMain.add((Setting) btnPermAdmin);
        sgMain.add((Setting) btnCancelPermAdmin);
        sgMain.add((Setting) btnRestartGame);
    }

    @Override
    public void onActivate() {
        // 激活时重置计时，避免刚开就清理
        this.lastOptMs = System.currentTimeMillis();

        if (!this.nativeReady) {
            initNative();
        }
        refreshStatus(true);
    }

    private void initNative() {
        try {
            this.arena = Arena.ofAuto();
            Linker linker = Linker.nativeLinker();

            SymbolLookup kernel32 = SymbolLookup.libraryLookup("kernel32", this.arena);
            SymbolLookup psapi = SymbolLookup.libraryLookup("psapi", this.arena);

            MethodHandle getCurrentProcess = linker.downcallHandle(
                kernel32.find("GetCurrentProcess").orElseThrow(),
                FunctionDescriptor.of(ValueLayout.JAVA_LONG));
            this.hProcess = (long) getCurrentProcess.invoke();

            this.hEmptyWorkingSet = linker.downcallHandle(
                psapi.find("EmptyWorkingSet").orElseThrow(),
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.JAVA_LONG));

            this.hGetProcessMemoryInfo = linker.downcallHandle(
                psapi.find("GetProcessMemoryInfo").orElseThrow(),
                FunctionDescriptor.of(ValueLayout.JAVA_INT,
                    ValueLayout.JAVA_LONG, ValueLayout.ADDRESS, ValueLayout.JAVA_INT));

            // 清「其他进程」工作集用：EnumProcesses 拿 PID 列表 → OpenProcess → EmptyWorkingSet
            this.hEnumProcesses = linker.downcallHandle(
                psapi.find("EnumProcesses").orElseThrow(),
                FunctionDescriptor.of(ValueLayout.JAVA_INT,
                    ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
            this.hOpenProcess = linker.downcallHandle(
                kernel32.find("OpenProcess").orElseThrow(),
                FunctionDescriptor.of(ValueLayout.JAVA_LONG,
                    ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT));
            this.hCloseHandle = linker.downcallHandle(
                kernel32.find("CloseHandle").orElseThrow(),
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.JAVA_LONG));

            // PROCESS_MEMORY_COUNTERS 里含 SIZE_T（8 字节），缓冲必须 8 字节对齐
            this.memBuf = this.arena.allocate(80, 8);

            // ---- 「清系统缓存」三件套（照抄新境盒的那套 API），失败不影响工作集清理 ----
            try {
                SymbolLookup ntdll = SymbolLookup.libraryLookup("ntdll", this.arena);
                this.hNtSetSystemInformation = linker.downcallHandle(
                    ntdll.find("NtSetSystemInformation").orElseThrow(),
                    FunctionDescriptor.of(ValueLayout.JAVA_INT,
                        ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.JAVA_INT));
                this.hSetFileCacheSize = linker.downcallHandle(
                    kernel32.find("SetSystemFileCacheSize").orElseThrow(),
                    FunctionDescriptor.of(ValueLayout.JAVA_INT,
                        ValueLayout.JAVA_LONG, ValueLayout.JAVA_LONG, ValueLayout.JAVA_INT));
                this.hGlobalMemoryStatus = linker.downcallHandle(
                    kernel32.find("GlobalMemoryStatusEx").orElseThrow(),
                    FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
                this.memStatusBuf = this.arena.allocate(64, 8);

                // 显式启用特权的三件套（OpenProcessToken / LookupPrivilegeValueW /
                // AdjustTokenPrivileges）——没有它们，上面两个 API 在管理员下也会被拒。
                SymbolLookup advapi32 = SymbolLookup.libraryLookup("advapi32", this.arena);
                this.hOpenProcessToken = linker.downcallHandle(
                    advapi32.find("OpenProcessToken").orElseThrow(),
                    FunctionDescriptor.of(ValueLayout.JAVA_INT,
                        ValueLayout.JAVA_LONG, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
                this.hLookupPrivilegeValue = linker.downcallHandle(
                    advapi32.find("LookupPrivilegeValueW").orElseThrow(),
                    FunctionDescriptor.of(ValueLayout.JAVA_INT,
                        ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
                this.hAdjustTokenPrivileges = linker.downcallHandle(
                    advapi32.find("AdjustTokenPrivileges").orElseThrow(),
                    FunctionDescriptor.of(ValueLayout.JAVA_INT,
                        ValueLayout.JAVA_LONG, ValueLayout.JAVA_INT, ValueLayout.ADDRESS,
                        ValueLayout.JAVA_INT, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
            }
            catch (Throwable t) {
                // 记下来，点按钮时能把真实原因显示在聊天栏（不用翻日志）
                this.nativeError = String.valueOf(t);
                System.out.println("[sanr 内存] 系统缓存清理不可用: " + t);
            }

            this.nativeReady = true;
            this.nativeError = null;
            System.out.println("[sanr 内存] 原生接口初始化成功（Windows）");
        }
        catch (Throwable t) {
            this.nativeReady = false;
            this.nativeError = String.valueOf(t);
            System.out.println("[sanr 内存] 原生接口初始化失败（非 Windows？）: " + t);
            warning("内存优化不可用（仅支持 Windows）：%s", String.valueOf(t));
        }
    }

    /**
     * 执行一次清理（异步）。手动按钮和自动调度都走这里，主线程立刻返回。
     *
     * @param manual true = 用户点的按钮（只受 2 秒防手抖间隔约束）；
     *               false = 自动清理（仍按 60 秒兜底）
     */
    public void optimizeNow(boolean manual) {
        if (!this.nativeReady) {
            if (this.nativeError == null) initNative();
            if (!this.nativeReady) {
                warning("内存优化不可用：%s", this.nativeError);
                return;
            }
        }

        // ★ 后台上跑：主线程一帧都不停
        if (!this.busy.compareAndSet(false, true)) return;
        WORKER.submit(() -> {
            try {
                this.doOptimize(manual);
            }
            catch (Throwable t) {
                System.out.println("[sanr 内存] 优化异常: " + t);
            }
            finally {
                this.busy.set(false);
            }
        });
    }

    /** 真正的清理流程 —— 只在 {@code sanr-memopt} 后台线程执行，别再挪回主线程。 */
    private void doOptimize(boolean manual) throws Throwable {
        double before = readWorkingSetMB();

        // 先查连点（手动 2 秒 / 自动 60 秒），再查余量 —— 顺序反了会给用户
        // 一个误导性的「页面文件不足」，其实是点太快。
        String blocked = gapCheck(manual);
        if (blocked != null) {
            warnThrottle(blocked);
            return;
        }
        blocked = valveCheck(true, before);
        if (blocked != null) {
            warnValve(blocked);
            return;
        }

        if (this.gcBefore.get()) {
            System.gc();
            try {
                Thread.sleep(60L);       // 给 GC 收尾（后台线程，不卡游戏）
            }
            catch (InterruptedException ignored) {
            }
        }

        int ok = (int) this.hEmptyWorkingSet.invoke(this.hProcess);
        this.lastOptMs = System.currentTimeMillis();
        this.lastCleanMs = this.lastOptMs;      // 连点保护以「真正清了」为准
        this.lastBeforeMB = before;

        double after = readWorkingSetMB();
        if (ok == 0) {
            System.out.println("[sanr 内存] EmptyWorkingSet 返回失败");
        }
        else {
            System.out.println("[sanr 内存] 优化完成：" + fmt(before) + " → " + fmt(after));

            // ★ 聊天栏报数：让用户看得见「省了多少」
            if (this.chatFeedback.get() && before > 0 && after >= 0) {
                double freed = before - after;
                String msg = freed > 1.0
                    ? String.format("§7[内存] §f已优化：§e%s §7→ §a%s §8（释放 %s）",
                        fmt(before), fmt(after), fmt(freed))
                    : String.format("§7[内存] §f已优化：当前 %s §8（没什么可释放的）", fmt(after));
                this.onMain(() -> info("%s", msg));
            }
        }
        this.onMain(() -> refreshStatus(true));
    }

    // ---------------------------------------------------------------- 清系统缓存
    //
    // 这一整套是照新境盒（NexBox，GitHub MuLiuSaMa/NexBox，GPL-3.0）的
    // optimization.rs 抄的思路：
    //   1) NtSetSystemInformation(SystemMemoryListInformation, MemoryPurgeStandbyList)
    //      → 清空系统的 standby 列表（干净的文件缓存页）
    //   2) SetSystemFileCacheSize(-1,-1,0) 压低文件缓存上限，400ms 后恢复
    // 这两样动的都是「系统缓存」，不属于任何进程 →
    // 没有任何进程会因为它们的消失而产生缺页，所以**不卡**。
    // 它那边真正会卡的是另一个独立选项 trim_working_set_inner()（遍历所有进程
    // EmptyWorkingSet），而且那项还特意跳过了正在运行的游戏进程。

    /**
     * 清「其他进程」的工作集（EmptyWorkingSet）—— 新境盒 trim_working_set_inner 的同款。
     *
     * <p>★★ 关键：<b>必须跳过本进程</b>。清自己的话，游戏每块内存下次访问都要从
     * pagefile 重读，直接卡好几分钟；只清别人时游戏一个页都不用重读，所以「无感」。
     *
     * <p>需要管理员 + SeDebugPrivilege（否则打不开别的会话的进程，只是清得少，不会出错）。
     *
     * @return 成功清理的进程数；-1 表示接口不可用
     */
    /** 最近一次「清其他进程」失败的原因（聊天栏直接显示，不依赖日志） */
    private static volatile String lastTrimError = "";

    private int trimOtherWorkingSets() {
        if (this.hEnumProcesses == null || this.hOpenProcess == null
            || this.hCloseHandle == null || this.hEmptyWorkingSet == null) {
            lastTrimError = "原生句柄缺失";
            return -1;
        }
        try {
            // 打开其他用户的进程需要调试特权（启用一次就一直有效）
            enablePrivilege("SeDebugPrivilege");

            // ★★ 2026-11-18：改用 Java 自带的 ProcessHandle 枚举 PID。
            //   原来走 psapi EnumProcesses（ADDRESS/JAVA_INT/ADDRESS 三参），
            //   实测返回 0（失败）且不抛异常 → 静默 return -1 →
            //   聊天栏只显示「清其他进程失败」，没有任何线索。
            //   ProcessHandle.allProcesses() 是 JDK 标准 API，不依赖 psapi 描述符，
            //   拿到 PID 后再用原生 OpenProcess/EmptyWorkingSet（这两步是必需的）。
            final long self = ProcessHandle.current().pid();
            final java.util.List<Long> pidList = new java.util.ArrayList<>();
            try {
                ProcessHandle.allProcesses().forEach(ph -> {
                    long pid = ph.pid();
                    if (pid > 0 && pid != self && pid <= 0xFFFFFFFFL) pidList.add(pid);
                });
            }
            catch (Throwable t) {
                lastTrimError = "枚举进程抛异常: " + t.getClass().getSimpleName();
                System.out.println("[sanr 内存] 枚举进程失败: " + t);
                return -1;
            }
            if (pidList.isEmpty()) {
                lastTrimError = "枚举到 0 个进程";
                return -1;
            }

            // ★★ 2026-11-18：先按「工作集大小」降序排，再清 ——
            //   原来按枚举顺序清，32 个名额常被小进程吃光，浏览器那种大户
            //   排在后面根本没轮到，所以只能清出几十 MB。
            //   排序后同样清 32 个，优先干掉最占内存的，效果差好几倍。
            java.util.List<long[]> cands = new java.util.ArrayList<>();   // [pid, wsBytes]
            for (long pidL : pidList) {
                int pid = (int) pidL;
                long h = (long) this.hOpenProcess.invoke(
                    0x0400 | 0x1000,    // PROCESS_QUERY_INFORMATION | QUERY_LIMITED_INFORMATION
                    0, pid);
                if (h == 0) continue;                            // 打不开（系统进程）—— 正常跳过
                try {
                    // PROCESS_MEMORY_COUNTERS: cb(4) + 4 pad + PageFaultCount(4) + 4 pad
                    //   + PeakWS(8) + WorkingSetSize(8) + ...
                    MemorySegment mc = this.arena.allocate(80, 8);
                    mc.set(ValueLayout.JAVA_INT, 0, 80);          // cb
                    int okm = (int) this.hGetProcessMemoryInfo.invoke(h, mc, 80);
                    if (okm != 0) {
                        long ws = mc.get(ValueLayout.JAVA_LONG, 16);   // WorkingSetSize
                        if (ws > 0) cands.add(new long[]{ pid, ws });
                    }
                }
                catch (Throwable ignored) {
                }
                finally {
                    try {
                        this.hCloseHandle.invoke(h);
                    }
                    catch (Throwable ignored) {
                    }
                }
            }

            // 大的排前面
            cands.sort((a, b) -> Long.compare(b[1], a[1]));

            final int maxTrim = Math.max(1, this.trimMaxProcesses.get());
            final boolean valve = this.safetyEnabled.get();
            int done = 0;
            for (long[] c : cands) {
                if (done >= maxTrim) break;
                // 每清 8 个复查一次余量，清理途中余量掉下去就立刻收手
                // （安全阀关掉 = 不查，否则「关了没用」）
                if (valve && (done & 7) == 7) {
                    double[] st = readMemStatusMB();
                    final double minPage2 = Math.max(0, this.minPageFileMB.get());
                    if (st != null && st[1] >= 0 && st[1] < minPage2) break;
                }
                // ★ 必须 (int) 强转：hOpenProcess 的描述符是 (int,int,int)long，
                //   而 c[0] 是 long[] 的元素 —— 直接传 long 会抛
                //   WrongMethodTypeException: cannot convert (int,int,int)long
                //   to (int,int,long)long，表现为「清其他进程失败」。
                long h = (long) this.hOpenProcess.invoke(
                    0x0100 | 0x1000,    // PROCESS_SET_QUOTA | QUERY_LIMITED_INFORMATION
                    0, (int) c[0]);
                if (h == 0) continue;
                try {
                    if ((int) this.hEmptyWorkingSet.invoke(h) != 0) done++;
                }
                catch (Throwable ignored) {
                }
                finally {
                    try {
                        this.hCloseHandle.invoke(h);
                    }
                    catch (Throwable ignored) {
                    }
                }
            }
            System.out.println("[sanr 内存] 清理其他进程工作集：" + done + "/"
                + pidList.size() + " 个进程（可候选 " + cands.size() + "，上限 " + maxTrim + "）");
            return done;
        }
        catch (Throwable t) {
            lastTrimError = "清理抛异常: " + t.getClass().getSimpleName()
                + (t.getMessage() == null ? "" : (": " + t.getMessage()));
            System.out.println("[sanr 内存] 清工作集失败: " + t);
            return -1;
        }
    }

    /** 执行「清系统缓存」。后台线程跑，主线程零阻塞。 */
    public void cleanSystemCache(boolean manual) {
        // 模块没激活时 onActivate 不会跑，initNative 也就没执行过 ——
        // 这里惰性初始化一次，保证「清理系统缓存」按钮单独点也能用。
        if (!this.nativeReady) initNative();
        if (this.hNtSetSystemInformation == null || this.hOpenProcessToken == null) {
            warning("系统缓存清理不可用（仅 Windows）：%s",
                this.nativeError == null ? "原生接口初始化失败（详情见日志）" : this.nativeError);
            return;
        }
        if (!this.busyCache.compareAndSet(false, true)) return;

        WORKER.submit(() -> {
            try {
                // ★ 连点先查（手动 2 秒 / 自动 60 秒），安全阀只管余量。
                //   以前两者混在一起，关了安全阀照样被「连点保护」拦住。
                String blocked = gapCheck(manual);
                if (blocked != null) {
                    warnThrottle(blocked);
                    return;
                }
                blocked = valveCheck(false, 0);
                if (blocked != null) {
                    warnValve(blocked);
                    return;
                }

                double before = readAvailableMB();
                int rc = purgeStandbyList();
                reclaimFileCache();

                // 新境盒同款：清「其他进程」工作集（★跳过游戏自己，所以游戏不卡）
                // ★ 2026-11-18：原来 trimmed 为 -1 时 extra 直接是空串，
                //   用户根本分不清「开关没开」/「清失败」/「真的清了 0 个」。
                //   现在三种情况都给明确文字。
                final int trimmed;
                final String extra;
                if (!this.trimOthers.get()) {
                    trimmed = -1;
                    extra = "，§e未清其他进程§8（「同时清其他进程工作集」没开）";
                }
                else {
                    trimmed = trimOtherWorkingSets();
                    if (trimmed > 0) {
                        lastTrimError = "";
                        extra = String.format("，另清 %d 个进程的工作集", trimmed);
                    }
                    else if (trimmed == 0) {
                        extra = "，§e其他进程工作集都是空的§8（没什么可清）";
                    }
                    else {
                        // ★ 把「为什么 -1」直接写在消息里，不用翻日志
                        StringBuilder why = new StringBuilder();
                        if (!this.nativeReady) why.append("native未就绪 ");
                        if (this.hEnumProcesses == null) why.append("无EnumProcesses ");
                        if (this.hOpenProcess == null) why.append("无OpenProcess ");
                        if (this.hCloseHandle == null) why.append("无CloseHandle ");
                        if (this.hEmptyWorkingSet == null) why.append("无EmptyWorkingSet ");
                        if (this.hGetProcessMemoryInfo == null) why.append("无GetProcessMemoryInfo ");
                        String reason = why.length() > 0
                            ? why.toString().trim()
                            : (lastTrimError == null || lastTrimError.isEmpty()
                                ? "未知（未进入清理流程）" : lastTrimError);
                        extra = "，§c清其他进程失败§8（" + reason + "）";
                    }
                }
                System.out.println("[sanr 内存] trimOthers=" + this.trimOthers.get()
                    + " trimmed=" + trimmed + " max=" + this.trimMaxProcesses.get());
                this.lastCleanMs = System.currentTimeMillis();   // 连点保护

                double after = readAvailableMB();

                String msg;
                if (rc == STATUS_PRIVILEGE_NOT_HELD) {
                    msg = "§c[内存] 清理系统缓存失败：当前不是管理员"
                        + " §8（用「以管理员重启游戏」，或右键 PCL → 以管理员身份运行）";
                }
                else if (rc != 0) {
                    msg = String.format("§c[内存] 清理系统缓存失败：NTSTATUS 0x%08X", rc);
                }
                else if (before > 0 && after >= 0) {
                    msg = String.format(
                        "§7[内存] §f清理完成：可用 §e%s §7→ §a%s §8（+%s%s，游戏不卡）",
                        fmt(before), fmt(after), fmt(after - before), extra);
                }
                else {
                    msg = "§7[内存] §f清理完成" + extra + " §8（游戏工作集未动，所以不卡）";
                }
                final String m = msg;
                this.onMain(() -> info("%s", m));
                this.onMain(() -> refreshStatus(true));
            }
            catch (Throwable t) {
                System.out.println("[sanr 内存] 清系统缓存异常: " + t);
            }
            finally {
                this.busyCache.set(false);
            }
        });
    }

    /**
     * 显式启用一个特权。
     *
     * <p>★★★ 管理员进程只是<b>持有</b>特权，默认是<b>禁用</b>状态 ——
     * 不调 {@code AdjustTokenPrivileges} 启用，系统调用一律返回
     * {@code STATUS_PRIVILEGE_NOT_HELD}（实测 0xC0000061）。
     */
    private boolean enablePrivilege(String name) {
        try {
            if (this.hOpenProcessToken == null) return false;

            MemorySegment token = this.arena.allocate(8, 8);
            int ok = (int) this.hOpenProcessToken.invoke(
                this.hProcess,
                0x0020 | 0x0008,              // TOKEN_ADJUST_PRIVILEGES | TOKEN_QUERY
                token);
            if (ok == 0) return false;
            long tokenHandle = token.get(ValueLayout.JAVA_LONG, 0);

            MemorySegment luid = this.arena.allocate(8, 8);
            MemorySegment nm = this.arena.allocateFrom(name,
                java.nio.charset.StandardCharsets.UTF_16LE);
            if ((int) this.hLookupPrivilegeValue.invoke(
                    MemorySegment.NULL, nm, luid) == 0) {
                return false;
            }

            // TOKEN_PRIVILEGES { DWORD count; LUID luid; DWORD attributes; } = 16 字节
            MemorySegment tp = this.arena.allocate(16, 8);
            tp.fill((byte) 0);
            tp.set(ValueLayout.JAVA_INT, 0, 1);                                  // PrivilegeCount
            tp.set(ValueLayout.JAVA_INT, 4, luid.get(ValueLayout.JAVA_INT, 0));  // LUID.LowPart
            tp.set(ValueLayout.JAVA_INT, 8, luid.get(ValueLayout.JAVA_INT, 4));  // LUID.HighPart
            tp.set(ValueLayout.JAVA_INT, 12, 2);                                 // SE_PRIVILEGE_ENABLED
            return (int) this.hAdjustTokenPrivileges.invoke(
                tokenHandle, 0, tp, 0, MemorySegment.NULL, MemorySegment.NULL) != 0;
        }
        catch (Throwable t) {
            System.out.println("[sanr 内存] 启用特权 " + name + " 失败: " + t);
            return false;
        }
    }

    /**
     * 清空 standby 列表。返回 NTSTATUS（0 = 成功）。
     *
     * <p>★ 结构体是 {@code SYSTEM_MEMORY_LIST_COMMAND { ULONG Command; }} ——
     * 命令值在<b>偏移 0</b>。之前写到偏移 8，内核读到的是 0（捕获访问位），
     * 返回成功但什么都不清 —— 「点了没反应」的第二个原因。
     */
    private int purgeStandbyList() throws Throwable {
        if (!this.privProfile) {
            this.privProfile = enablePrivilege("SeProfileSingleProcessPrivilege");
            System.out.println("[sanr 内存] SeProfileSingleProcessPrivilege 启用="
                + this.privProfile);
        }
        if (!this.privProfile) return STATUS_PRIVILEGE_NOT_HELD;

        MemorySegment cmd = this.arena.allocate(8, 8);
        cmd.fill((byte) 0);
        cmd.set(ValueLayout.JAVA_INT, 0, MEMORY_PURGE_STANDBY_LIST);
        return (int) this.hNtSetSystemInformation.invoke(
            SYSTEM_MEMORY_LIST_INFORMATION, cmd, 8);
    }

    /**
     * 压低系统文件缓存上限再放开（和 NexBox 一样留 400ms 收尾）。
     *
     * <p>★ 这个 API 需要 {@code SeIncreaseQuotaPrivilege}（同样默认禁用，
     * 不启用就是错误 5「拒绝访问」）。
     */
    private void reclaimFileCache() {
        try {
            if (!this.privQuota) {
                this.privQuota = enablePrivilege("SeIncreaseQuotaPrivilege");
                System.out.println("[sanr 内存] SeIncreaseQuotaPrivilege 启用="
                    + this.privQuota);
            }
            if (!this.privQuota) return;

            int a = (int) this.hSetFileCacheSize.invoke(-1L, -1L, 0);
            try {
                Thread.sleep(400L);          // 后台线程，不卡游戏
            }
            catch (InterruptedException ignored) {
            }
            int b = (int) this.hSetFileCacheSize.invoke(-1L, -1L, 1);
            System.out.println("[sanr 内存] SetSystemFileCacheSize " + a + "/" + b);
        }
        catch (Throwable t) {
            System.out.println("[sanr 内存] SetSystemFileCacheSize 异常: " + t);
        }
    }

    /** 读「可用物理内存」（MB）。MEMORYSTATUSEX.ullAvailPhys 在 64 位下偏移 16。 */
    private synchronized double readAvailableMB() {
        try {
            MemorySegment b = this.memStatusBuf;
            if (b == null) return -1;
            b.fill((byte) 0);
            b.set(ValueLayout.JAVA_INT, 0, 64);          // dwLength = sizeof(MEMORYSTATUSEX)
            if ((int) this.hGlobalMemoryStatus.invoke(b) == 0) return -1;
            return b.get(ValueLayout.JAVA_LONG, 16) / 1048576.0;
        }
        catch (Throwable t) {
            return -1;
        }
    }

    /**
     * 一次读出「可用物理内存 / 可用页面文件」（MB）。
     * MEMORYSTATUSEX 在 64 位下：ullAvailPhys 偏移 16、ullAvailPageFile 偏移 32。
     * 返回 null = 接口不可用（此时不拦，交给原本的可用性判断）。
     */
    private synchronized double[] readMemStatusMB() {
        try {
            MemorySegment b = this.memStatusBuf;
            if (b == null) return null;
            b.fill((byte) 0);
            b.set(ValueLayout.JAVA_INT, 0, 64);          // dwLength = sizeof(MEMORYSTATUSEX)
            if ((int) this.hGlobalMemoryStatus.invoke(b) == 0) return null;
            return new double[]{
                b.get(ValueLayout.JAVA_LONG, 16) / 1048576.0,   // ullAvailPhys
                b.get(ValueLayout.JAVA_LONG, 32) / 1048576.0    // ullAvailPageFile
            };
        }
        catch (Throwable t) {
            return null;
        }
    }

    /**
     * 安全阀：只负责「余量够不够」，返回拒绝原因，null = 放行。
     *
     * <p>★ 关掉 = 这里一个检查都不做（想清就清）。
     * 以前把「连点保护」也写在这个方法里，于是关掉安全阀照样被拦，
     * 提示还统一写「安全阀拦截」—— 看起来就是开关根本没用。
     * 连点保护现在单独放在 {@link #gapCheck(boolean)}。
     *
     * @param selfTrim 是否要清游戏自己的工作集（这个动作换出量最大，额外查工作集大小）
     * @param wsMB     本进程当前工作集（MB），selfTrim=true 时有效
     */
    private String valveCheck(boolean selfTrim, double wsMB) {
        if (!this.safetyEnabled.get()) return null;

        double[] ms = readMemStatusMB();
        if (ms != null) {
            double availPhys = ms[0], availPage = ms[1];
            final double minPage = Math.max(0, this.minPageFileMB.get());
            if (availPage >= 0 && availPage < minPage) {
                return String.format(java.util.Locale.ROOT,
                    "系统可用页面文件只剩 %.0f MB（安全线 %.0f MB）", availPage, minPage);
            }
            if (availPhys >= 0 && availPhys < MIN_AVAIL_PHYS_MB) {
                return String.format(java.util.Locale.ROOT,
                    "系统可用物理内存只剩 %.0f MB", availPhys);
            }
            // 清自己 = 把整个工作集换出到 pagefile。余量不够就别碰，
            // 否则清完 JVM 想扩堆时 malloc 直接失败（就是上次那个崩溃）。
            final double headroom = Math.max(0, this.selfTrimHeadroomMB.get());
            if (selfTrim && wsMB > 0 && availPage >= 0
                && wsMB + headroom > availPage) {
                return String.format(java.util.Locale.ROOT,
                    "本进程工作集 %.0f MB，页面文件余量只有 %.0f MB（清了会把系统挤爆；"
                        + "把「自清额外余量」调小或关掉安全阀可放行）",
                    wsMB, availPage);
            }
        }
        return null;
    }

    /**
     * 连点保护：手动点击 2 秒内不重复，自动清理仍按 60 秒兜底。
     *
     * <p>和上面的安全阀是两件事 —— 关掉安全阀也不会关掉它（防的是手抖，不是内存）。
     */
    private String gapCheck(boolean manual) {
        final long min = manual ? MANUAL_GAP_MS : MIN_CLEAN_GAP_MS;
        long now = System.currentTimeMillis();
        long gap = now - this.lastCleanMs;
        if (this.lastCleanMs > 0 && gap >= 0 && gap < min) {
            return String.format(java.util.Locale.ROOT,
                "距上次清理才 %.1f 秒（最短间隔 %.1f 秒）", gap / 1000.0, min / 1000.0);
        }
        return null;
    }

    /** 安全阀拦下时提示一次（10 秒节流，避免自动清理每 tick 都刷）。 */
    private void warnValve(String reason) {
        if (!warnOnce()) return;
        System.out.println("[sanr 内存] 安全阀拦截：" + reason + " —— 已跳过本次清理");
        this.onMain(() -> info("§c[内存] §f安全阀拦截：§e%s §8（不需要这些检查就把「启用安全阀」关掉）", reason));
    }

    /** 连点拦下时提示一次（和上面共用 10 秒节流） */
    private void warnThrottle(String reason) {
        if (!warnOnce()) return;
        System.out.println("[sanr 内存] 连点保护：" + reason);
        this.onMain(() -> info("§7[内存] §f操作太快：§e%s", reason));
    }

    private boolean warnOnce() {
        long now = System.currentTimeMillis();
        if (now - this.lastSafeWarnMs < 10_000L) return false;
        this.lastSafeWarnMs = now;
        return true;
    }

    /** 回主线程执行（聊天栏、设置项都不适合从后台线程碰） */
    private void onMain(Runnable r) {        try {
            this.mc.execute(r);
        }
        catch (Throwable t) {
            r.run();
        }
    }

    /** 读工作集（MB）。PROCESS_MEMORY_COUNTERS.WorkingSetSize 在 64 位下偏移 16。 */
    private synchronized double readWorkingSetMB() {
        try {
            MemorySegment buf = this.memBuf;
            if (buf == null) return -1;
            buf.fill((byte) 0);
            buf.set(ValueLayout.JAVA_INT, 0, 80);            // cb = sizeof(结构体)
            int ok = (int) this.hGetProcessMemoryInfo.invoke(this.hProcess, buf, 80);
            if (ok == 0) return -1;
            long ws = buf.get(ValueLayout.JAVA_LONG, 16);
            return ws / 1048576.0;
        }
        catch (Throwable t) {
            return -1;
        }
    }

    private void refreshStatus(boolean force) {
        long now = System.currentTimeMillis();
        if (!force && now - this.lastStatusMs < 2000L) return;
        this.lastStatusMs = now;

        if (!this.nativeReady) {
            this.statusText.set("不可用（仅 Windows）");
            return;
        }
        double mb = readWorkingSetMB();
        if (mb < 0) {
            this.statusText.set("读取失败");
            return;
        }
        String s = fmt(mb);
        if (this.lastBeforeMB > 0 && this.lastOptMs > 0
            && now - this.lastOptMs < 15000L) {
            s = s + "（上次优化前 " + fmt(this.lastBeforeMB) + "）";
        }
        else {
            // 已经到点、但「只在界面时优化」在等你的情况 —— 说清楚，免得以为模块没工作
            //（只有深度清理才需要等；无感清理到点就清完了）
            int sec = this.intervalSec.get();
            if (this.cleanMode.get() == CleanMode.DEEP
                && this.safeOnly.get() && sec > 0 && now - this.lastOptMs >= sec * 1000L) {
                s = s + "（到点，等你打开界面再清）";
            }
        }
        this.statusText.set(s);
    }

    private static String fmt(double mb) {
        if (mb < 0) return "?";
        return String.format(java.util.Locale.ROOT, "%.0f MB", mb);
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        refreshStatus(false);

        if (!this.autoEnabled.get()) return;      // ★ 总开关关掉 = 完全不自动清
        int sec = this.intervalSec.get();
        if (sec <= 0) return;
        long now = System.currentTimeMillis();
        if (now - this.lastOptMs < sec * 1000L) return;

        // ★ 到点了，按「定期清理方式」分派：
        //   GENTLE = 清系统缓存 + 其他进程工作集（跳过游戏）→ 随时都能清，不用等你打开界面
        //   DEEP   = 清游戏自己的工作集 → 会卡，配 safeOnly 把这一下藏进界面
        boolean deep = this.cleanMode.get() == CleanMode.DEEP;
        if (deep && this.safeOnly.get() && !isSafeMoment()) return;

        // 先记时间：无感清理内部不更新 lastOptMs，不记的话会每 tick 重复触发
        this.lastOptMs = now;

        if (deep) {
            optimizeNow(false);
        }
        else {
            cleanSystemCache(false);
        }
    }

    /**
     * 现在是不是「清理不会影响你玩」的时刻。
     *
     * <ul>
     *   <li>不在世界里（标题界面 / 正在加载）：{@code mc.level == null}</li>
     *   <li>开着任意界面（背包、暂停菜单、设置、聊天窗）：{@code mc.gui.screen() != null}</li>
     * </ul>
     *
     * <p>判断出错一律当「不安全」—— 宁可晚点清，也不要在游戏里卡一下。
     */
    private boolean isSafeMoment() {
        try {
            if (this.mc.level == null) return true;
            return this.mc.gui.screen() != null;
        }
        catch (Throwable t) {
            return false;
        }
    }
}