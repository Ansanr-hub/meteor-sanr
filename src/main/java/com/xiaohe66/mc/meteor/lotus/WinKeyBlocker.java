/*
 * sanr：禁用（统一模块）
 *
 * 原来只管 Win 键；2026-11-12 起并入两个 HUD 跳动开关：
 *   「禁用血条跳动」「禁用饥饿值跳动」，实际拦截由 HudBounceMixin 完成。
 * 2026-11-13：加「禁用 Win 键」总开关（默认关）——开模块只想用那两个
 *   跳动开关时，不会连带装上 WH_KEYBOARD_LL 全局键盘钩子；
 *   模块开着切换总开关也能即时装 / 卸钩子（onWinKeyToggle）。
 * 2026-11-14：修复「Win 键卡住」——只吞 keydown、放行 keyup。
 *   旧实现在 allowCombos=true 时放行 down、吞 up，系统会认为 Win 一直按着；
 *   表现为按 W 弹 Windows Ink、按 E 弹资源管理器、按 S 弹搜索（用户实测）。
 *   该类无法在「吞掉按下」的前提下放行组合键（需要 SendInput 重放），
 *   所以移除了「允许 Win 组合键」选项。卸载钩子时补发一次 keyup 复位。
 * 2026-11-14（1.5.11）：模块启用时（不论总开关）先补一次 keyup，清掉上一局
 *   遗留的「Win 按住」状态 —— 否则刚进游戏按 W 会弹 Windows Ink；
 *   stopHook() 里再兜底补一次（线程没起来 / 异常退出也覆盖）。
 * ★ 保留本类名和整套钩子逻辑，没有另建第二个模块 —— 两个模块都装
 *   WH_KEYBOARD_LL 全局键盘钩子会互相打架，也会多一条系统级按键链路。
 */
package com.xiaohe66.mc.meteor.lotus;

import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;

import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.SymbolLookup;
import java.lang.foreign.ValueLayout;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

/**
 * 「游戏禁用Win键」—— 玩的时候按到 Win 键不再弹回桌面。
 *
 * <h2>做法（和新境盒 NexBox 的 game_win_key.rs 同一套）</h2>
 * Windows 的低级键盘钩子 {@code SetWindowsHookExW(WH_KEYBOARD_LL, ...)}：
 * 在系统把按键分发给任何窗口之前先过我们一遍，看到 {@code VK_LWIN(0x5B)} /
 * {@code VK_RWIN(0x5C)} 就 {@code return 1} 吞掉，其余按键
 * {@code CallNextHookEx} 原样放行。
 *
 * <p>低级钩子的回调靠<b>安装钩子的那个线程</b>抽消息队列来触发，
 * 所以这里常驻一个 {@code sanr-winkey} 线程：装钩子 → {@code PeekMessageW} 循环 →
 * 停用时卸载。用 {@code PeekMessage} + 5ms 而不是 {@code GetMessage} 阻塞，
 * 是为了能用标志位干净地退出（NexBox 用的是 20ms，这里给到 5ms 更跟手）。
 *
 * <h2>⚠️ 两个必须知道的点</h2>
 * <ul>
 *   <li><b>全局键盘钩子</b>：虽然只在游戏窗口前台时真正拦截（见下），
 *       但钩子本身是全局的。部分杀软 / 反作弊会盯这类行为，
 *       进竞技服前建议先关掉试试。</li>
 *   <li>钩子是<b>系统级串行</b>的：每个按键都会先过我们一次，再有 0~5ms 的抽取间隔。
 *       鼠标走 Raw Input，不经过这里，所以不影响瞄准手感。</li>
 * </ul>
 *
 * <h2>只在前台拦</h2>
 * 默认开「只在游戏窗口时拦截」：用 {@code GetForegroundWindow()} +
 * {@code GetWindowThreadProcessId()} 看前台窗口是不是本进程的，不是就放行 ——
 * 这样你切出去回微信时 Win 键照常能用。
 *
 * <p>FFM（{@code java.lang.foreign}）直接用，不需要 JNA。非 Windows 上整个模块静默失效。
 */
public class WinKeyBlocker extends Module {

    private static final int WH_KEYBOARD_LL = 13;
    private static final int VK_LWIN = 0x5B;
    private static final int VK_RWIN = 0x5C;
    private static final int WM_KEYDOWN = 0x0100;
    private static final int WM_KEYUP = 0x0101;
    private static final int WM_SYSKEYDOWN = 0x0104;
    private static final int WM_SYSKEYUP = 0x0105;

    private static WinKeyBlocker INSTANCE;

    public static WinKeyBlocker get() {
        return INSTANCE;
    }

    public final SettingGroup sgMain;

    /**
     * Win 键总开关。默认关：开「禁用」模块只是开那两个 HUD 跳动开关，
     * 不会去装系统级键盘钩子。想要 Win 键禁用时手动打开这一项即可，
     * 模块开着的时候切换也能即时装 / 卸钩子。
     */
    public final Setting<Boolean> enableWinKeyBlock = new BoolSetting.Builder()
        .name("禁用 Win 键")
        .description("开：装 Windows 低级键盘钩子，游戏时按到 Win 键不弹回桌面。\n"
            + "关（默认）：完全不装钩子，下面三项 Win 键设置也不起作用；\n"
            + "「禁用血条跳动」「禁用饥饿值跳动」仍照常生效。\n"
            + "★ 全局键盘钩子是系统级的，用不到就别开。")
        .defaultValue(false)
        .onChanged(v -> this.onWinKeyToggle(v))
        .build();

    /**
     * 只在前台拦截。
     *
     * <p>关掉的话就是「只要模块开着，任何时候 Win 键都没反应」——
     * 切出去干别的事时会很烦，所以默认开。
     */
    public final Setting<Boolean> onlyForeground = new BoolSetting.Builder()
        .name("只在游戏窗口时拦截")
        .description("开（推荐）：只有在 Minecraft 是前台窗口时才吞 Win 键，切出去回消息时照常能用。\n"
            + "关：只要模块开着，任何时候 Win 键都失效。")
        .defaultValue(true)
        // 模块开着的时候改也能立刻生效（回调里读的就是这个静态标志）
        .onChanged(v -> foregroundOnly = v)
        .build();

    /** 提示一次安装结果（聊天栏），避免每次开模块都刷 */
    public final Setting<Boolean> chatFeedback = new BoolSetting.Builder()
        .name("聊天栏提示")
        .description("钩子安装失败（比如被安全软件拦了）时在聊天栏说一声。")
        .defaultValue(true)
        .build();

    // ---- HUD 跳动（HudBounceMixin 读下面的静态标志，回调里只读 volatile） ----

    /** 血量低时原版让心形 y 随机 +0/+1，关掉后固定不抖，血条照常显示 */
    public final Setting<Boolean> noHeartBounce = new BoolSetting.Builder()
        .name("禁用血条跳动")
        .description("血量低时心形图标会随机上下抖动；开后固定不抖。血条本身照常显示。")
        .defaultValue(false)
        .onChanged(v -> WinKeyBlocker.DISABLE_HEART_BOUNCE = v)
        .build();

    /** 低血量时心形会闪烁（blink），关掉后常亮不闪 */
    public final Setting<Boolean> noHeartBlink = new BoolSetting.Builder()
        .name("禁用血条闪烁")
        .description("血量低时心形图标会一明一暗地闪；开后常亮不闪。血条本身照常显示。")
        .defaultValue(false)
        .onChanged(v -> WinKeyBlocker.DISABLE_HEART_BLINK = v)
        .build();

    /** 饱和度为 0 时原版让鸡腿 y 随机 -1/0/+1，关掉后固定不抖 */
    public final Setting<Boolean> noFoodBounce = new BoolSetting.Builder()
        .name("禁用饥饿值跳动")
        .description("饱和度为 0 时饥饿条（鸡腿）会随机上下抖动；开后固定不抖。饥饿条照常显示。")
        .defaultValue(false)
        .onChanged(v -> WinKeyBlocker.DISABLE_FOOD_BOUNCE = v)
        .build();

    // ---------------------------------------------------------------- 线程状态

    private volatile Thread hookThread;
    private volatile boolean stopRequested = false;
    /** 钩子句柄（0 = 没装上） */
    private volatile long hookHandle = 0L;

    // ---------------------------------------------------------------- 原生

    private static Arena arena;
    private static MemorySegment hookStub;
    private static MethodHandle hCallNextHookEx;
    private static MethodHandle hSetWindowsHookEx;
    private static MethodHandle hUnhookWindowsHookEx;
    private static MethodHandle hPeekMessage;
    private static MethodHandle hGetForegroundWindow;
    private static MethodHandle hGetWindowThreadProcessId;
    /** 卸载钩子后补一个 Win keyup，把可能卡住的状态复位 */
    private static MethodHandle hKeybdEvent;
    private static int selfPid = -1;
    private static volatile boolean nativeReady = false;
    private static String nativeError = null;

    /** 是否处于「正在拦」状态（回调里读，必须快） */
    private static volatile boolean blocking = false;
    private static volatile boolean foregroundOnly = true;

    /** HudBounceMixin 读取：模块关掉时必须归零，恢复原版跳动 */
    public static volatile boolean DISABLE_HEART_BOUNCE = false;
    public static volatile boolean DISABLE_FOOD_BOUNCE = false;
    /** true = 血条不闪烁（extractHearts 的 blink 参数被强制 false） */
    public static volatile boolean DISABLE_HEART_BLINK = false;

    public WinKeyBlocker() {
        super(Sanr.SANR, "禁用",
            "统一禁用：Win 键（独立总开关，默认关、不装全局键盘钩子）、血条跳动、饥饿值跳动。");

        INSTANCE = this;

        sgMain = this.settings.getDefaultGroup();
        sgMain.add((Setting) enableWinKeyBlock);
        sgMain.add((Setting) onlyForeground);
        sgMain.add((Setting) chatFeedback);
        sgMain.add((Setting) noHeartBounce);
        sgMain.add((Setting) noHeartBlink);
        sgMain.add((Setting) noFoodBounce);
    }

    /** 模块已启用时切换总开关：即时装 / 卸钩子，不必关掉整个模块 */
    private void onWinKeyToggle(boolean on) {
        if (!this.isActive()) return;   // 模块没启用就不动钩子
        if (on) {
            foregroundOnly = this.onlyForeground.get();
            blocking = true;
            startHook();
        }
        else {
            blocking = false;
            stopHook();
        }
    }

    @Override
    public void onActivate() {
        // 两个 HUD 跳动开关与 Win 键无关，模块一启用就照常生效
        DISABLE_HEART_BOUNCE = this.noHeartBounce.get();
        DISABLE_FOOD_BOUNCE = this.noFoodBounce.get();
        DISABLE_HEART_BLINK = this.noHeartBlink.get();

        // ★ 进游戏时先把上一局可能遗留的「Win 按住」状态复位。
        //   旧版本（≤1.5.9）会吞 Win 的 keyup，进程退出不会复位系统的键盘状态，
        //   表现就是刚进游戏按 W 弹出 Windows Ink、按 E 弹资源管理器。
        //   这里主动补发一次 keyup；不管总开关开没开都做（纯复位，不装钩子）。
        initNative();
        if (nativeReady) releaseWinKey();

        // ★ 只有「禁用 Win 键」总开关打开时才装系统级键盘钩子。
        //   默认关 → 开本模块只管血条 / 饥饿条跳动，不碰全局按键链路。
        if (this.enableWinKeyBlock.get()) {
            foregroundOnly = this.onlyForeground.get();
            blocking = true;
            startHook();
        }
        else {
            blocking = false;
        }
    }

    @Override
    public void onDeactivate() {
        blocking = false;
        DISABLE_HEART_BOUNCE = false;
        DISABLE_FOOD_BOUNCE = false;
        DISABLE_HEART_BLINK = false;
        stopHook();
    }

    // ---------------------------------------------------------------- 钩子线程

    private void startHook() {
        Thread t = this.hookThread;
        if (t != null && t.isAlive()) return;

        this.stopRequested = false;
        Thread nt = new Thread(this::hookLoop, "sanr-winkey");
        nt.setDaemon(true);
        nt.setPriority(Thread.NORM_PRIORITY);
        this.hookThread = nt;
        nt.start();
    }

    private void stopHook() {
        this.stopRequested = true;
        Thread t = this.hookThread;
        if (t != null) {
            try {
                t.join(1200L);           // 等它自己卸载钩子
            }
            catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }
        }
        this.hookThread = null;
        // 兜底：线程没起来 / 异常退出 / 之前卡住过，都补一次 keyup 复位
        releaseWinKey();
    }

    /**
     * 钩子线程：装钩子 → 抽消息（让系统分发回调）→ 停用时卸载。
     *
     * <p>{@code PeekMessageW} 而不是阻塞的 {@code GetMessageW}：
     * 这样每 5ms 能检查一次退出标志，关模块立刻生效；
     * 阻塞版得靠 {@code PostThreadMessage(WM_QUIT)} 唤醒，
     * 万一消息队列还没建好就投递会丢，反而卡住。
     */
    private void hookLoop() {
        try {
            initNative();
            if (!nativeReady) {
                if (this.chatFeedback.get()) {
                    warning("Win 键拦截不可用：%s", this.nativeError);
                }
                return;
            }

            long h = (long) hSetWindowsHookEx.invoke(
                WH_KEYBOARD_LL, hookStub, 0L, 0);
            if (h == 0L) {
                System.out.println("[sanr winkey] SetWindowsHookEx 返回 0（可能被安全软件拦了）");
                if (this.chatFeedback.get()) {
                    warning("Win 键拦截失败：系统拒绝了键盘钩子（安全软件？）");
                }
                return;
            }
            this.hookHandle = h;
            System.out.println("[sanr winkey] 低级键盘钩子已安装");

            MemorySegment msg = arena.allocate(64, 8);
            while (!this.stopRequested) {
                // 抽出所有待处理消息 —— 这一步才会触发系统调用我们的回调
                while ((int) hPeekMessage.invoke(msg, 0L, 0, 0, 1 /*PM_REMOVE*/) != 0) {
                    // 不用 Dispatch：低级键盘钩子只要有抽取动作就会被分发
                }
                try {
                    Thread.sleep(5L);
                }
                catch (InterruptedException ignored) {
                    break;
                }
            }

            hUnhookWindowsHookEx.invoke(h);
            this.hookHandle = 0L;
            releaseWinKey();          // 补一次 keyup，复位可能卡住的 Win 状态
            System.out.println("[sanr winkey] 键盘钩子已卸载");
        }
        catch (Throwable t) {
            System.out.println("[sanr winkey] 钩子线程异常: " + t);
        }
    }

    // ---------------------------------------------------------------- 回调

    /**
     * 低级键盘钩子回调。
     *
     * <p>⚠️ 这个方法由系统在钩子线程上直接调用 —— 里面<b>抛任何异常都会让 JVM 直接崩</b>，
     * 所以整段 try/catch 兜死，出错就当没拦，原样放行。
     */
    private static long hookProc(int nCode, long wParam, long lParam) {
        try {
            if (nCode >= 0 && blocking && lParam != 0L) {
                MemorySegment kb = MemorySegment.ofAddress(lParam).reinterpret(24);
                int vk = kb.get(ValueLayout.JAVA_INT, 0);      // KBDLLHOOKSTRUCT.vkCode
                if (vk == VK_LWIN || vk == VK_RWIN) {
                    int msg = (int) wParam;
                    boolean down = (msg == WM_KEYDOWN || msg == WM_SYSKEYDOWN);

                    // ★ 只吞「按下」，抬起一律放行。
                    //   开始菜单是 keydown 触发的，吞掉按下就够了；
                    //   以前把 keyup 也吞了 —— 只要有一次 down/up 漏掉
                    //   （UAC 弹窗、锁屏、切桌面、钩子重装：这些场景低级钩子不工作），
                    //   Windows 就认为 Win 键一直按着：之后按 W 变成 Win+W（弹 Windows Ink）、
                    //   按 E 弹资源管理器、按 S 弹搜索。2026-11-14 用户实测到该 bug。
                    //   放行 keyup 后系统状态一定会复位，不可能再卡住。
                    if (down && (!foregroundOnly || isSelfForeground())) return 1L;
                }
            }
        }
        catch (Throwable ignored) {
            // 绝不外抛：宁可放过一个 Win 键，也不能让游戏崩
        }
        return callNext(nCode, wParam, lParam);
    }

    /** 前台窗口是不是我们自己的进程（是才拦）。出错一律当「不是」，放行。 */
    private static boolean isSelfForeground() {
        try {
            long hwnd = (long) hGetForegroundWindow.invoke();
            if (hwnd == 0L) return false;
            MemorySegment pidBuf = arena.allocate(4, 4);
            hGetWindowThreadProcessId.invoke(hwnd, pidBuf);
            return pidBuf.get(ValueLayout.JAVA_INT, 0) == selfPid;
        }
        catch (Throwable t) {
            return false;
        }
    }

    private static long callNext(int nCode, long wParam, long lParam) {
        try {
            return (long) hCallNextHookEx.invoke(0L, nCode, wParam, lParam);
        }
        catch (Throwable t) {
            return 0L;
        }
    }

    /**
     * 卸载钩子后补发 Win 的抬起事件。
     *
     * <p>旧实现把 Win 的 down 和 up 都吞；只要有一次漏掉（UAC 弹窗 / 锁屏 /
     * 切桌面，这些场景低级钩子不工作），系统就会卡在「Win 按住」——
     * 之后按 W 变 Win+W（弹 Windows Ink）、按 E 弹资源管理器、按 S 弹搜索。
     * 卸载后补一次 keyup 让状态复位（此时钩子已卸，注入的事件不会再被自己拦）。
     * 用已废弃但仍在 user32 里的 keybd_event，省得自己拼 INPUT 结构。
     */
    private static void releaseWinKey() {
        MethodHandle h = hKeybdEvent;
        if (h == null) return;
        try {
            final int KEYEVENTF_KEYUP = 0x0002;
            h.invoke((byte) VK_LWIN, (byte) 0, KEYEVENTF_KEYUP, 0L);
            h.invoke((byte) VK_RWIN, (byte) 0, KEYEVENTF_KEYUP, 0L);
        }
        catch (Throwable ignored) {
        }
    }

    // ---------------------------------------------------------------- FFM 初始化

    private static synchronized void initNative() {
        if (nativeReady || nativeError != null) return;

        try {
            arena = Arena.ofShared();
            Linker linker = Linker.nativeLinker();
            SymbolLookup kernel32 = SymbolLookup.libraryLookup("kernel32", arena);
            SymbolLookup user32 = SymbolLookup.libraryLookup("user32", arena);

            hCallNextHookEx = linker.downcallHandle(
                user32.find("CallNextHookEx").orElseThrow(),
                FunctionDescriptor.of(ValueLayout.JAVA_LONG,
                    ValueLayout.JAVA_LONG, ValueLayout.JAVA_INT,
                    ValueLayout.JAVA_LONG, ValueLayout.JAVA_LONG));

            hSetWindowsHookEx = linker.downcallHandle(
                user32.find("SetWindowsHookExW").orElseThrow(),
                FunctionDescriptor.of(ValueLayout.JAVA_LONG,
                    ValueLayout.JAVA_INT, ValueLayout.ADDRESS,
                    ValueLayout.JAVA_LONG, ValueLayout.JAVA_INT));

            hUnhookWindowsHookEx = linker.downcallHandle(
                user32.find("UnhookWindowsHookEx").orElseThrow(),
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.JAVA_LONG));

            hPeekMessage = linker.downcallHandle(
                user32.find("PeekMessageW").orElseThrow(),
                FunctionDescriptor.of(ValueLayout.JAVA_INT,
                    ValueLayout.ADDRESS, ValueLayout.JAVA_LONG,
                    ValueLayout.JAVA_INT, ValueLayout.JAVA_INT, ValueLayout.JAVA_INT));

            hGetForegroundWindow = linker.downcallHandle(
                user32.find("GetForegroundWindow").orElseThrow(),
                FunctionDescriptor.of(ValueLayout.JAVA_LONG));

            hGetWindowThreadProcessId = linker.downcallHandle(
                user32.find("GetWindowThreadProcessId").orElseThrow(),
                FunctionDescriptor.of(ValueLayout.JAVA_INT,
                    ValueLayout.JAVA_LONG, ValueLayout.ADDRESS));

            hKeybdEvent = linker.downcallHandle(
                user32.find("keybd_event").orElseThrow(),
                FunctionDescriptor.ofVoid(ValueLayout.JAVA_BYTE, ValueLayout.JAVA_BYTE,
                    ValueLayout.JAVA_INT, ValueLayout.JAVA_LONG));

            MethodHandle proc = MethodHandles.lookup().findStatic(
                WinKeyBlocker.class, "hookProc",
                MethodType.methodType(long.class, int.class, long.class, long.class));

            hookStub = linker.upcallStub(proc,
                FunctionDescriptor.of(ValueLayout.JAVA_LONG,
                    ValueLayout.JAVA_INT, ValueLayout.JAVA_LONG, ValueLayout.JAVA_LONG),
                arena);

            selfPid = (int) ((long) linker.downcallHandle(
                kernel32.find("GetCurrentProcessId").orElseThrow(),
                FunctionDescriptor.of(ValueLayout.JAVA_INT)).invoke());

            nativeReady = true;
            System.out.println("[sanr winkey] 原生接口初始化成功（Windows）");
        }
        catch (Throwable t) {
            nativeReady = false;
            nativeError = String.valueOf(t);
            System.out.println("[sanr winkey] 初始化失败（非 Windows？）: " + t);
        }
    }
}
