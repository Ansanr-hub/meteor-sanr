/*
 * sanr：帧率 / 硬件占用显示
 *
 * ★ v1.5.13：修正帧率统计口径（用户反馈「感觉不准」）
 *   - 「当前帧」从固定 alpha=0.1 的【按帧加权】EMA 改成【按 dt 的时间加权】平滑
 *     （时间常数 200ms）：旧版帧率越高、每秒样本越多、权重越大 → 数值系统性偏高，
 *     和 F3 的「每秒帧数」对不上。
 *   - 超过 1 秒的超长帧不再丢弃（按 1s 计）：以前加载区块 / GC 的卡顿完全不进样本，
 *     平均帧 / 最低帧 / 1% Low 全都偏高。
 *   - 新增「当前帧口径」：0 = 平滑（默认）；1 = 最近 1 秒实际帧数（和 F3 同口径）。
 *   - javap 实测：{@code Minecraft.getFrameTimeNs()} 是【本帧渲染耗时】
 *     （renderFrame 里 Util.getNanos() - 帧开始），不是帧间隔 —— 用它做帧去重可以，
 *     不能拿它算 FPS。
 *
 * 九块独立 HUD（当前帧 / 1% Low / 平均 / 最高 / 最低 / GPU% / CPU% / 内存 / 显存），
 * 每块单独可调：显示开关、标签文字、字体大小、X、Y、字体颜色。
 * 走 HudDrag（Shift + 左键拖动，HUD 编辑器里也能拖）。
 *
 * 帧率由本模块按帧计时自己统计，不读 Minecraft.getFps()
 * —— 「伪帧率」模块会改写那个方法的返回值。
 *
 * ★ v1.3.26：最高 / 最低 / 平均三块低于「低帧标红阈值」(默认 30) 时，
 *   只把**数字**换成「低帧标红颜色」，标签和单位保持各自原色。
 *   文本拆成三段缓存，未触发时仍走原来的单次整串绘制，零额外开销。
 *
 * ★ v1.3.22：内存改「进程物理工作集」、新增「显存」
 *   - 内存：JDK 25 FFM 直调 psapi.dll 的 GetProcessMemoryInfo →
 *     PROCESS_MEMORY_COUNTERS_EX2.PrivateWorkingSetSize（**专用工作集**，
 *     即任务管理器「进程」页默认的「内存」列；实测 ~71us，无子进程、无分配）。
 *     字段没填时回退总工作集；原生整体失败时后台线程用 tasklist 兜底
 *     （tasklist 给的是总工作集，会比专用工作集略高）。
 *   - 显存：nvidia-smi 一次查询同时拿
 *     utilization.gpu,memory.used,memory.total，显示「已用 / 总量 MB」。
 *   - 「内存显示 MB」设置删除（口径变了，百分比不再有意义）。
 *
 * ★ v1.3.21：修复帧率翻倍 —— Meteor 一帧内投两次 Render2DEvent，
 *   统计必须用 mc.getFrameTimeNs() 去重，见 GlassService.beginFrame 的实测记录。
 *
 * 其余数据源：
 *   - GPU / 显存：nvidia-smi 在 daemon 后台线程跑（单次 107ms~2.6s，绝不占渲染帧）；
 *     连续 3 次失败判定不可用，显示 "--"。仅 NVIDIA、整机占用。
 *   - CPU：com.sun.management 反射调用，每秒一次；默认游戏进程口径（归一到全部核心）。
 *   - 内存(工作集)：FFM 每秒一次；降级时后台线程按 GPU 采样间隔用 tasklist 查。
 *
 * 1% Low（v1.3.18）：帧耗时直方图 + 每桶精确耗时合计，O(1)/帧、无排序。
 * 屏幕数字按「数字刷新(毫秒)」限频；绘制每次事件投递都跑（preGui/postGui 各管一段）。
 * 模块关闭时 Meteor 不订阅事件，后台线程在 onDeactivate 停止。
 *
 * 时钟：相对时钟 t = nanoTime - baseNanos（恒从 0 开始、非负）。
 */
package com.xiaohe66.mc.meteor.lotus;

import meteordevelopment.meteorclient.events.render.Render2DEvent;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.ColorSetting;
import meteordevelopment.meteorclient.settings.DoubleSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.StringSetting;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.SymbolLookup;
import java.lang.foreign.ValueLayout;
import java.lang.invoke.MethodHandle;
import java.lang.management.ManagementFactory;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class FpsDisplay extends Module {

    // ---- 指标索引 ----
    private static final int I_CURRENT = 0;
    private static final int I_LOW = 1;
    private static final int I_AVG = 2;
    private static final int I_MAX = 3;
    private static final int I_MIN = 4;
    private static final int I_GPU = 5;
    private static final int I_CPU = 6;
    private static final int I_MEM = 7;
    private static final int I_VRAM = 8;
    private static final int N = 9;

    /** ★ 前 8 项一个字都不能改：设置名由它派生，改了会丢用户已保存的配置 */
    private static final String[] NAMES =
        {"当前帧", "Low 帧", "平均帧", "最高帧", "最低帧", "GPU", "CPU", "内存", "显存"};
    private static final String[] DEFAULT_LABELS =
        {"当前帧: ", "1% Low: ", "平均帧: ", "最高帧: ", "最低帧: ", "GPU: ", "CPU: ", "内存: ", "显存: "};
    private static final String[] UNITS =
        {" FPS", " FPS", " FPS", " FPS", " FPS", " %", " %", " MB", " MB"};

    // ---- 统计常量 ----
    private static final int SEC_SAMPLES = 300;
    private static final int FRAME_BUF = 4096;
    private static final long BUCKET_NS = 250_000L;
    private static final int BUCKETS = 512;
    private static final long NS_PER_SEC = 1_000_000_000L;
    private static final long LOW_CALC_INTERVAL_NS = 250_000_000L;
    private static final int MIN_LOW_FRAMES = 32;
    /**
     * 「当前帧」平滑的时间常数。
     *
     * <p>★ 原来用固定 alpha=0.1 的 EMA —— 那是<b>按帧加权</b>：帧率越高，
     * 每秒样本越多、权重越大，数值会系统性偏高（240fps 的 100 帧 vs 60fps 的 25 帧，
     * EMA 明显偏向前者），和 F3 的「每秒帧数」口径对不上。
     * 现在按 dt 算 alpha，平滑的<b>时间</b>常数固定 200ms，与帧率无关。
     */
    private static final long SMOOTH_TAU_NS = 200_000_000L;
    private static final int TEXT_HEIGHT = 9;
    private static final int DEFAULT_X = 10;
    private static final int DEFAULT_Y = 10;
    private static final int DEFAULT_Y_STEP = 16;
    private static final long SYS_SAMPLE_INTERVAL_NS = 1_000_000_000L;  // CPU / 工作集每秒采样
    private static final long MIN_FRAME_NS = 2_000_000L;   // 帧时间拿不到时的兜底阈值

    // ---- GPU 采样 ----
    private static final String[] SMI_CANDIDATES = {
        "C:\\Windows\\System32\\nvidia-smi.exe", "nvidia-smi"
    };
    private static final int GPU_MAX_FAILS = 3;
    private static final String SMI_QUERY =
        "--query-gpu=utilization.gpu,memory.used,memory.total";
    private static final String PSAPI_PATH = "C:\\Windows\\System32\\psapi.dll";
    /** PROCESS_MEMORY_COUNTERS 里 WorkingSetSize 的偏移（x64：DWORD+DWORD+SIZE_T+...） */
    private static final long WS_OFFSET = 16L;
    /**
     * ★ 任务管理器「进程」页默认的「内存」列是**专用工作集**(PrivateWorkingSetSize)，
     *   不是总工作集。实测游戏进程 totalWS=2181MB / privateWS=2160MB。
     *   用 PROCESS_MEMORY_COUNTERS_EX2 时 cb 必须给到 96，privateWS 才会被填充
     *   （cb=72/88 实测都是 0），字段在偏移 80。
     */
    private static final long WS_PRIVATE_OFFSET = 80L;
    private static final int WS_STRUCT_SIZE = 96;
    private static final Pattern CSV_FIELD = Pattern.compile("\"([^\"]*)\"");

    /**
     * 每个指标 = 一组设置 + 一份运行时状态（表驱动）。
     * 设置名（= NBT key）由 NAMES 派生，改 NAMES 即改 key，会丢用户配置，勿动。
     */
    private static final class Metric {
        final int index;
        final String baseUnit;
        final Setting<Boolean> show;
        final Setting<String> label;
        final Setting<Integer> x;
        final Setting<Integer> y;
        final Setting<Double> size;
        final Setting<SettingColor> color;

        /** WeakHashMap 用的 owner，必须强引用持有，否则被 GC 掉就拖不动了 */
        final Object dragKey = new Object();

        int statValue;
        int displayValue;
        String cachedText;
        String cachedLabel;
        String cachedUnit;
        int cachedWidth;
        int cachedValue = Integer.MIN_VALUE;
        /** 显存块用：显存总量变了要重建文本 */
        int cachedExtra = -1;
        /** 三段拆分：标签(cachedLabel) / 数字 / 单位，低帧标红时只给数字换色 */
        String cachedNum;
        String cachedSuffix;
        int cachedPrefixWidth;
        int cachedNumWidth;
        int rectX = -1, rectY = -1, rectW = -1, rectH = -1;

        // ---- 绘制用缓存（★ v1.5.16：见 toSeq 注释）----
        /** 整串的 FormattedCharSequence，文本不变就复用 */
        FormattedCharSequence cachedSeq;
        /** 文本每次重建 +1；用于判断三段序列是否过期 */
        int textGen;
        int segGen = -1;
        FormattedCharSequence segLabelSeq;
        FormattedCharSequence segNumSeq;
        FormattedCharSequence segSuffixSeq;

        Metric(int index, String baseUnit, Setting<Boolean> show, Setting<String> label,
               Setting<Integer> x, Setting<Integer> y, Setting<Double> size,
               Setting<SettingColor> color) {
            this.index = index;
            this.baseUnit = baseUnit;
            this.show = show;
            this.label = label;
            this.x = x;
            this.y = y;
            this.size = size;
            this.color = color;
        }
    }

    private final Metric[] metrics = new Metric[N];

    // ---- 通用设置（公开字段名保持不变；设置名即 NBT key，勿改）----
    public final SettingGroup sgGeneral = this.settings.getDefaultGroup();

    public final Setting<Integer> fpsWindowSec = new IntSetting.Builder()
        .name("统计时长(秒)")
        .description("平均 / 最高 / 最低 基于最近这段时间的每秒采样。")
        .defaultValue(60).min(5).max(SEC_SAMPLES).sliderRange(5, 180)
        .build();

    public final Setting<Integer> fpsRefreshMs = new IntSetting.Builder()
        .name("数字刷新(毫秒)")
        .description("屏幕上的数字多久更新一次。0 = 每帧刷新；调大可省开销，数字也更稳。统计始终每帧进行。")
        .defaultValue(100).min(0).max(1000).sliderRange(0, 500)
        .build();

    public final Setting<Integer> fpsCurrentMode = new IntSetting.Builder()
        .name("当前帧口径")
        .description("0 = 平滑（按时间加权，200ms 时间常数，数字连续）；\n"
            + "1 = 最近 1 秒帧数（和原版 F3 同口径，每秒跳一次）。\n"
            + "★ 旧版是按帧加权的平滑 —— 帧率越高权重越大、数值会偏高，已修正。")
        .defaultValue(0).min(0).max(1)
        .build();

    public final Setting<Boolean> fpsOnlyInWorld = new BoolSetting.Builder()
        .name("仅在世界中显示")
        .description("关掉后在标题界面 / 菜单里也显示。")
        .defaultValue(true)
        .build();

    public final Setting<Boolean> hideInScreens = new BoolSetting.Builder()
        .name("界面中隐藏")
        .description("打开背包、聊天、设置等任何界面时不显示帧数。")
        .defaultValue(true)
        .build();

    public final Setting<Integer> gpuSampleSec = new IntSetting.Builder()
        .name("GPU 采样(秒)")
        .description("GPU / 显存由 nvidia-smi 在后台线程查询，单次 0.1~2.6 秒。任务管理器按引擎分开显示、每秒刷新，数值不会逐秒相同。内存工作集走原生 API 每秒刷新，不受此项影响。仅 NVIDIA 显卡可用。")
        .defaultValue(2).min(1).max(30).sliderRange(1, 10)
        .build();

    public final Setting<Boolean> cpuWholeMachine = new BoolSetting.Builder()
        .name("CPU 用整机占用")
        .description("开(默认)：整机 CPU 占用，和任务管理器「性能」页一致。关：游戏进程占全部核心的百分比（8 核上单核满载约 12%），适合看游戏本身吃了多少 CPU。")
        .defaultValue(true)
        .build();

    public final Setting<String> fpsUnitText = new StringSetting.Builder()
        .name("FPS 单位文字")
        .description("五个帧率指标数字后面的单位，只填文字即可（自动补一个前导空格）。默认 FPS → \"60 FPS\"；填「帧」→ \"60 帧\"。纯显示改动，不影响统计和性能。GPU / CPU / 内存 / 显存不受影响。")
        .defaultValue("FPS")
        .build();

    public final Setting<Integer> lowFpsThreshold = new IntSetting.Builder()
        .name("低帧标红阈值")
        .description("最高帧 / 最低帧 / 平均帧低于这个数值时，把数字部分标红（标签和单位保持原色）。0 = 关闭。")
        .defaultValue(30).min(0).max(300).sliderRange(0, 120)
        .build();

    public final Setting<SettingColor> lowFpsColor = new ColorSetting.Builder()
        .name("低帧标红颜色")
        .description("低于「低帧标红阈值」时数字显示的颜色。")
        .defaultValue(new SettingColor(255, 85, 85, 255))
        .build();

    // ---- 统计状态 ----
    private final int[] secSamples = new int[SEC_SAMPLES];
    private int secCount = 0, secHead = 0;

    private final int[] hist = new int[BUCKETS];
    private final long[] bucketSum = new long[BUCKETS];
    private final long[] frameDt = new long[FRAME_BUF];
    private int frameHead = 0, frameCount = 0;

    private boolean clockStarted = false;
    private long baseNanos = 0;
    private boolean hasPrevFrame = false;
    private boolean firstRefresh = true;
    private long lastFrameAt = 0, secondStart = 0, lowCalcAt = 0, refreshAt = 0;
    private int framesThisSecond = 0;
    private double smoothFps = 0;
    /** 最近一秒实际帧数（口径 1 = 和原版 F3 同口径） */
    private int lastSecondFps = 0;

    // ---- 硬件采样状态 ----
    private boolean firstSysSample = true;
    private long sysSampleAt = 0;
    private long lastStatFrameStamp = Long.MIN_VALUE;
    private long lastStatAt = -MIN_FRAME_NS;
    private Object cpuBean;
    private Method cpuProcMethod, cpuSysMethod;

    /** 后台线程写、渲染线程读；-1 = 暂无数据 / 不可用 */
    private volatile int gpuPercent = -1;
    private volatile int vramUsedMb = -1;
    private volatile int vramTotalMb = -1;
    private volatile int workingSetMb = -1;      // tasklist 兜底值
    private volatile boolean hwRunning = false;
    private volatile Thread hwThread;
    private volatile Process hwProcess;

    /** FFM 直读 psapi.dll 的工作集；静态初始化一次，模块关开不重复加载 DLL */
    private static Arena wsArena;
    private static MethodHandle wsGetInfo;
    private static MemorySegment wsCounters;
    private static MemorySegment wsProcess;
    private static volatile boolean wsNativeReady = false;

    private Object cachedFont = null;

    /** 「FPS 单位文字」的缓存：原文 + 拼好前导空格的成品（每帧拼一次会白造字符串） */
    private String unitRawCache = null;
    private String unitTextCache = "";

    public FpsDisplay() {
        super(Sanr.SANR, "帧率显示",
            "当前 / 1% Low / 平均 / 最高 / 最低帧率，每项独立可调文字、字号、XY、颜色，支持 Shift+拖动。");

        for (int i = 0; i < N; i++) {
            SettingGroup g = this.settings.createGroup(NAMES[i]);

            Setting<Boolean> sh = new BoolSetting.Builder()
                .name(NAMES[i] + "-显示").defaultValue(true).build();
            Setting<String> lb = new StringSetting.Builder()
                .name(NAMES[i] + "-文字").defaultValue(DEFAULT_LABELS[i]).build();
            Setting<Integer> x = new IntSetting.Builder()
                .name(NAMES[i] + "-X 位置").defaultValue(DEFAULT_X)
                .min(0).max(4000).sliderRange(0, 2000).build();
            Setting<Integer> y = new IntSetting.Builder()
                .name(NAMES[i] + "-Y 位置").defaultValue(DEFAULT_Y + i * DEFAULT_Y_STEP)
                .min(0).max(4000).sliderRange(0, 2000).build();
            Setting<Double> sz = new DoubleSetting.Builder()
                .name(NAMES[i] + "-字体大小").description("1.0 = 原版大小。")
                .defaultValue(1.0).min(0.5).max(4.0).sliderRange(0.5, 3.0).build();
            Setting<SettingColor> c = new ColorSetting.Builder()
                .name(NAMES[i] + "-字体颜色")
                .defaultValue(new SettingColor(255, 255, 255, 255)).build();

            g.add((Setting) sh);
            g.add((Setting) lb);
            g.add((Setting) x);
            g.add((Setting) y);
            g.add((Setting) sz);
            g.add((Setting) c);

            metrics[i] = new Metric(i, UNITS[i], sh, lb, x, y, sz, c);
        }

        this.sgGeneral.add((Setting) this.fpsWindowSec);
        this.sgGeneral.add((Setting) this.fpsRefreshMs);
        this.sgGeneral.add((Setting) this.fpsCurrentMode);
        this.sgGeneral.add((Setting) this.fpsOnlyInWorld);
        this.sgGeneral.add((Setting) this.hideInScreens);
        this.sgGeneral.add((Setting) this.gpuSampleSec);
        this.sgGeneral.add((Setting) this.cpuWholeMachine);
        this.sgGeneral.add((Setting) this.fpsUnitText);
        this.sgGeneral.add((Setting) this.lowFpsThreshold);
        this.sgGeneral.add((Setting) this.lowFpsColor);

        initCpuProbe();
        initWorkingSetProbe();
    }

    @Override
    public void onActivate() {
        resetStats();
        startHw();
    }

    @Override
    public void onDeactivate() {
        stopHw();
    }

    private void resetStats() {
        secCount = 0;
        secHead = 0;
        frameHead = 0;
        frameCount = 0;

        clockStarted = false;
        baseNanos = 0;
        hasPrevFrame = false;
        firstRefresh = true;
        lastFrameAt = 0;
        secondStart = 0;
        lowCalcAt = 0;
        refreshAt = 0;
        framesThisSecond = 0;
        smoothFps = 0;
        lastSecondFps = 0;

        Arrays.fill(secSamples, 0);
        Arrays.fill(hist, 0);
        Arrays.fill(bucketSum, 0);
        for (Metric m : metrics) {
            m.statValue = 0;
            m.displayValue = 0;
            m.cachedText = null;
            m.cachedLabel = null;
            m.cachedUnit = null;
            m.cachedNum = null;
            m.cachedSuffix = null;
            m.cachedPrefixWidth = 0;
            m.cachedNumWidth = 0;
            m.cachedValue = Integer.MIN_VALUE;
            m.cachedExtra = -1;
        }
        firstSysSample = true;
        sysSampleAt = 0;
        lastStatFrameStamp = Long.MIN_VALUE;
        lastStatAt = -MIN_FRAME_NS;
        // 没数据前显示 "--"，不要拿 0 冒充读数
        metrics[I_GPU].statValue = -1;
        metrics[I_VRAM].statValue = -1;
        metrics[I_CPU].statValue = -1;
        metrics[I_MEM].statValue = -1;
    }

    // ==================== CPU ====================

    private void initCpuProbe() {
        try {
            cpuBean = ManagementFactory.getOperatingSystemMXBean();
            Class<?> c = Class.forName("com.sun.management.OperatingSystemMXBean");
            cpuProcMethod = c.getMethod("getProcessCpuLoad");
            cpuSysMethod = c.getMethod("getCpuLoad");
        } catch (Throwable ignored) {
            cpuBean = null;
            cpuProcMethod = null;
            cpuSysMethod = null;
        }
    }

    /** @return 0.0~1.0，-1 = 不可用 */
    private double readCpu(boolean wholeMachine) {
        Method m = wholeMachine ? cpuSysMethod : cpuProcMethod;
        if (m == null || cpuBean == null) return -1;
        try {
            Object v = m.invoke(cpuBean);
            return v instanceof Number ? ((Number) v).doubleValue() : -1;
        } catch (Throwable ignored) {
            return -1;
        }
    }

    // ==================== 物理工作集（FFM → psapi.dll） ====================

    /**
     * JDK 25 的 FFM 正式 API，直接调 GetProcessMemoryInfo 拿 WorkingSetSize。
     * 实测 ~71us/次，比 tasklist 子进程(170~2300ms) 快三个数量级、无分配。
     * 任何一步失败都只置 wsNativeReady=false，绝不让模块启动崩。
     */
    private static void initWorkingSetProbe() {
        try {
            Arena arena = Arena.ofAuto();
            Linker linker = Linker.nativeLinker();
            SymbolLookup k32 = SymbolLookup.libraryLookup("kernel32.dll", arena);
            SymbolLookup psapi = SymbolLookup.libraryLookup(Path.of(PSAPI_PATH), arena);

            MethodHandle getCurrentProcess = linker.downcallHandle(
                k32.find("GetCurrentProcess").orElseThrow(),
                FunctionDescriptor.of(ValueLayout.ADDRESS));
            MethodHandle getInfo = linker.downcallHandle(
                psapi.find("GetProcessMemoryInfo").orElseThrow(),
                FunctionDescriptor.of(ValueLayout.JAVA_INT,
                    ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_INT));

            MemorySegment counters = arena.allocate(96);
            wsArena = arena;              // 静态强引用：arena 不能被 GC，否则 segment 失效
            wsGetInfo = getInfo;
            wsCounters = counters;
            wsProcess = (MemorySegment) getCurrentProcess.invoke();
            wsNativeReady = true;
        } catch (Throwable ignored) {
            wsNativeReady = false;
        }
    }

    /** @return 进程物理工作集 MB，-1 = 不可用 */
    private static int readWorkingSetMbNative() {
        if (!wsNativeReady) return -1;
        try {
            wsCounters.set(ValueLayout.JAVA_INT, 0, WS_STRUCT_SIZE);
            int ok = (int) wsGetInfo.invoke(wsProcess, wsCounters, WS_STRUCT_SIZE);
            if (ok == 0) return -1;
            long total = wsCounters.get(ValueLayout.JAVA_LONG, WS_OFFSET);
            long priv = wsCounters.get(ValueLayout.JAVA_LONG, WS_PRIVATE_OFFSET);
            // 优先「专用工作集」= 任务管理器默认列；字段没填或被异常值污染就回退总工作集
            long bytes = (priv > 0 && priv <= total) ? priv : total;
            return bytes > 0 ? (int) (bytes / (1024L * 1024L)) : -1;
        } catch (Throwable ignored) {
            return -1;
        }
    }

    /**
     * 降级路径：FFM 不可用时在后台线程跑 tasklist，取 CSV 第 5 列「内存使用」(KB)。
     * 输出形如 "java.exe","15376","Console","1","3,241,508 K" —— 数字带千分位逗号，
     * 所以只挑数字字符拼起来，别用 split(",")。
     */
    private static int queryWorkingSetMbFallback() {
        long pid = ProcessHandle.current().pid();
        Process p = null;
        try {
            ProcessBuilder pb = new ProcessBuilder(
                "tasklist", "/FI", "PID eq " + pid, "/FO", "CSV", "/NH");
            pb.redirectErrorStream(true);
            p = pb.start();
            if (!p.waitFor(5, TimeUnit.SECONDS)) {
                p.destroyForcibly();
                return -1;
            }
            String line;
            try (BufferedReader r = new BufferedReader(
                new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8))) {
                line = r.readLine();
            }
            if (line == null) return -1;

            Matcher matcher = CSV_FIELD.matcher(line);
            String mem = null;
            int col = 0;
            while (matcher.find()) {
                if (col == 4) { mem = matcher.group(1); break; }
                col++;
            }
            if (mem == null) return -1;

            long kb = 0;
            for (int i = 0; i < mem.length(); i++) {
                char ch = mem.charAt(i);
                if (ch >= '0' && ch <= '9') kb = kb * 10 + (ch - '0');
            }
            return kb > 0 ? (int) (kb / 1024L) : -1;
        } catch (Exception ignored) {
            return -1;
        } finally {
            if (p != null) p.destroyForcibly();
        }
    }

    // ==================== GPU / 显存（后台线程） ====================

    private void startHw() {
        stopHw();
        gpuPercent = -1;
        vramUsedMb = -1;
        vramTotalMb = -1;
        hwRunning = true;
        Thread t = new Thread(this::hwLoop, "sanr-fps-hw");
        t.setDaemon(true);
        hwThread = t;
        t.start();
    }

    private void stopHw() {
        hwRunning = false;
        Thread t = hwThread;
        hwThread = null;

        // interrupt 打断不了 ProcessBuilder 的流读取，得直接杀掉子进程
        Process p = hwProcess;
        if (p != null) p.destroyForcibly();
        if (t != null) t.interrupt();
    }

    private void hwLoop() {
        int gpuFails = 0;
        boolean gpuAvailable = true;
        while (hwRunning) {
            if (gpuAvailable) {
                boolean ok = queryGpu();
                if (!hwRunning) break;
                if (ok) {
                    gpuFails = 0;
                } else if (++gpuFails >= GPU_MAX_FAILS) {
                    gpuAvailable = false;   // 只停 GPU 查询，工作集兜底还要继续跑
                    gpuPercent = -1;
                    vramUsedMb = -1;
                    vramTotalMb = -1;
                }
            }
            if (!wsNativeReady) {
                int ws = queryWorkingSetMbFallback();
                if (ws >= 0) workingSetMb = ws;
            }

            // 长 sleep 切 100ms 小片：关模块后最多 100ms 线程就结束
            long remainMs = Math.max(1, Math.min(30, this.gpuSampleSec.get())) * 1000L;
            while (hwRunning && remainMs > 0) {
                long slice = Math.min(100L, remainMs);
                try {
                    Thread.sleep(slice);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                }
                remainMs -= slice;
            }
        }
    }

    /**
     * 一次 nvidia-smi 同时取 GPU 利用率 + 显存已用/总量（形如 "61, 3193, 6144"）。
     * ★ 先 waitFor 再读流：nvidia-smi 输出只有几十字节，不会填满管道；
     *   反过来（先 readLine）会在驱动慢时阻塞，连 destroyForcibly 都未必能解开。
     */
    private boolean queryGpu() {
        for (String exe : SMI_CANDIDATES) {
            if (!hwRunning || Thread.currentThread() != hwThread) return false;
            Process p = null;
            try {
                ProcessBuilder pb = new ProcessBuilder(exe, SMI_QUERY,
                    "--format=csv,noheader,nounits");
                pb.redirectErrorStream(true);
                p = pb.start();
                hwProcess = p;

                if (!p.waitFor(4, TimeUnit.SECONDS)) {
                    p.destroyForcibly();
                    continue;
                }
                String line;
                try (BufferedReader r = new BufferedReader(
                    new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8))) {
                    line = r.readLine();
                }
                if (!hwRunning) return false;
                if (line == null) continue;

                String[] parts = line.split(",");
                if (parts.length < 3) continue;
                int util = Integer.parseInt(parts[0].trim());
                int used = Integer.parseInt(parts[1].trim());
                int total = Integer.parseInt(parts[2].trim());
                if (util < 0 || util > 100 || used < 0 || total <= 0) continue;

                gpuPercent = util;
                vramUsedMb = used;
                vramTotalMb = total;
                return true;
            } catch (Exception ignored) {
                // 没装驱动 / 不是 N 卡 / 查询失败：试下一个候选
            } finally {
                if (hwProcess == p) hwProcess = null;
                if (p != null) p.destroyForcibly();
            }
        }
        return false;
    }

    // ==================== 系统采样（渲染线程，每秒一次） ====================

    private void sampleSystem() {
        double load = readCpu(this.cpuWholeMachine.get());
        if (load >= 0) {
            int v = (int) Math.round(load * 100.0);
            metrics[I_CPU].statValue = Math.max(0, Math.min(100, v));
        }

        int ws = readWorkingSetMbNative();     // 原生主路径
        if (ws < 0) ws = workingSetMb;         // 后台 tasklist 兜底
        metrics[I_MEM].statValue = ws;         // -1 → "--"
    }

    // ==================== FPS 统计 ====================

    private void pushSecondSample(int fps) {
        secSamples[secHead] = fps;
        secHead = (secHead + 1) % secSamples.length;
        if (secCount < secSamples.length) secCount++;
    }

    private static int bucketOf(long dtNs) {
        int b = (int) (dtNs / BUCKET_NS);
        if (b >= BUCKETS) return BUCKETS - 1;
        return b < 0 ? 0 : b;
    }

    private void pushFrame(long dtNs) {
        int b = bucketOf(dtNs);
        if (frameCount == FRAME_BUF) {
            long old = frameDt[frameHead];
            int ob = bucketOf(old);
            hist[ob]--;
            bucketSum[ob] -= old;
        }
        frameDt[frameHead] = dtNs;
        hist[b]++;
        bucketSum[b] += dtNs;
        frameHead = (frameHead + 1) % FRAME_BUF;
        if (frameCount < FRAME_BUF) frameCount++;
    }

    private void recalcSummary() {
        int n = Math.min(secCount, Math.max(1, this.fpsWindowSec.get()));
        if (n <= 0) {
            metrics[I_AVG].statValue = metrics[I_MAX].statValue = metrics[I_MIN].statValue = 0;
            return;
        }
        int sum = 0, mx = 0, mn = Integer.MAX_VALUE;
        for (int i = 0; i < n; i++) {
            // + 2*len 保证被除数为非负：Java 的 % 对负数会返回负下标
            int idx = (secHead - 1 - i + secSamples.length * 2) % secSamples.length;
            int v = secSamples[idx];
            sum += v;
            if (v > mx) mx = v;
            if (v < mn) mn = v;
        }
        metrics[I_AVG].statValue = Math.round((float) sum / n);
        metrics[I_MAX].statValue = mx;
        metrics[I_MIN].statValue = mn == Integer.MAX_VALUE ? 0 : mn;
    }

    private void recalcLow() {
        int n = frameCount;
        if (n < MIN_LOW_FRAMES) {
            metrics[I_LOW].statValue = 0;
            return;
        }
        int need = Math.max(1, (int) Math.ceil(n * 0.01));
        double weighted = 0;
        int taken = 0;
        for (int b = BUCKETS - 1; b >= 0 && taken < need; b--) {
            int c = hist[b];
            if (c <= 0) continue;
            int take = Math.min(c, need - taken);
            weighted += take * ((double) bucketSum[b] / c);
            taken += take;
        }
        if (taken <= 0) {
            metrics[I_LOW].statValue = 0;
            return;
        }
        double avgNs = weighted / taken;
        metrics[I_LOW].statValue = avgNs > 0 ? (int) Math.round(NS_PER_SEC / avgNs) : 0;
    }

    // ==================== 绘制 ====================

    /** 五个帧率指标的单位可改（"FPS" → "帧"），其余指标用各自的固定单位 */
    private String unitOf(Metric m) {
        if (m.index > I_MIN) return m.baseUnit;
        String s = this.fpsUnitText.get();
        // ★ 设置值没换实例就不重拼（原来是每帧每块都 " " + s，一秒白造 300 个字符串）
        if (s != this.unitRawCache) {
            this.unitRawCache = s;
            if (s == null || s.isEmpty()) {
                this.unitTextCache = "";
            }
            else {
                // 只填文字就行，自动补一个前导空格；已经带了空格的原样用
                this.unitTextCache = s.charAt(0) == ' ' ? s : " " + s;
            }
        }
        return this.unitTextCache;
    }

    /**
     * 字符串 → {@link FormattedCharSequence}。
     *
     * <p><b>★ v1.5.16 性能要点</b>：{@code GuiGraphicsExtractor.text(Font, String, ...)}
     * 每次调用都会走
     * {@code FormattedText.of(str)}（new 一个匿名实现）
     * → {@code Language.getVisualOrder(...)}（bidi 重排、再 new 一条序列）
     * → 才进真正的 prepared-text 流程。
     * 九块 HUD 每帧各画一次，就等于每帧 9 次 bidi + 18 个临时对象。
     * 文本只有数值变化时才换，把序列缓存起来，热路径就只剩一次 {@code text(...)}。
     */
    private static FormattedCharSequence toSeq(String s) {
        return Language.getInstance().getVisualOrder(FormattedText.of(s));
    }

    /** 值 / 标签 / 单位 / 显存总量都没变就复用上次字符串和宽度 */
    private void updateText(Metric m) {
        String lb = m.label.get();
        if (lb == null) lb = "";
        int v = m.displayValue;
        String unit = unitOf(m);
        int extra = (m.index == I_VRAM) ? vramTotalMb : -1;
        // ★ 全部按引用比对：Setting.get() 返回同一个实例，用户不改就恒等；
        //   即使重填了内容相同的新字符串，也只是多重建一次，不影响正确性。
        if (m.cachedText != null && m.cachedValue == v && lb == m.cachedLabel
            && unit == m.cachedUnit && m.cachedExtra == extra) return;

        // 拆成「标签 / 数字 / 单位」三段：低帧标红时只给中间那段换色
        String num, suffix;
        if (v < 0) {
            // 负数 = 暂无读数 / 硬件不可用
            num = "--";
            suffix = "";
        } else if (m.index == I_VRAM) {
            num = Integer.toString(v);
            suffix = " / " + extra + unit;
        } else {
            num = Integer.toString(v);
            suffix = unit;
        }
        String t = lb + num + suffix;
        m.cachedText = t;
        m.cachedLabel = lb;
        m.cachedUnit = unit;
        m.cachedNum = num;
        m.cachedSuffix = suffix;
        m.cachedValue = v;
        m.cachedExtra = extra;
        m.cachedPrefixWidth = mc.font.width(lb);
        m.cachedNumWidth = mc.font.width(num);
        m.cachedWidth = mc.font.width(t);   // 命中框仍用整串宽度
        m.cachedSeq = toSeq(t);
        m.textGen++;                        // 三段序列标记过期（标红时才按需重建）
    }

    /** 只对最高 / 最低 / 平均三块生效；阈值 <=0 表示关闭 */
    private boolean lowFpsRed(Metric m) {
        if (m.index != I_AVG && m.index != I_MAX && m.index != I_MIN) return false;
        int limit = this.lowFpsThreshold.get();
        if (limit <= 0) return false;
        int v = m.displayValue;
        return v >= 0 && v < limit;   // "--" 不标红
    }

    /** 标红时才用三段序列；文本没重建过就直接复用（textGen / segGen 比对） */
    private static void ensureSeg(Metric m) {
        if (m.segGen == m.textGen) return;
        m.segGen = m.textGen;
        m.segLabelSeq = toSeq(m.cachedLabel);
        m.segNumSeq = toSeq(m.cachedNum);
        m.segSuffixSeq = m.cachedSuffix.isEmpty() ? null : toSeq(m.cachedSuffix);
    }

    private void drawOne(Render2DEvent event, Metric m) {
        updateText(m);
        int tw = m.cachedWidth;
        double s = m.size.get();
        int x = m.x.get();
        int y = m.y.get();

        int w = Math.max(1, (int) Math.round(tw * s));
        int h = Math.max(1, (int) Math.round(TEXT_HEIGHT * s));
        boolean changed = x != m.rectX || y != m.rectY || w != m.rectW || h != m.rectH;
        if (changed || HudDrag.isDragging(m.dragKey) || HudDrag.editMode) {
            HudDrag.tick(m.dragKey, x, y, w, h, m.x, m.y);
            x = m.x.get();
            y = m.y.get();
            m.rectX = x;
            m.rectY = y;
            m.rectW = w;
            m.rectH = h;
        }

        int argb = m.color.get().getPacked();
        boolean red = lowFpsRed(m);
        int numArgb = red ? this.lowFpsColor.get().getPacked() : argb;

        if (s == 1.0) {
            if (red) {
                ensureSeg(m);
                event.graphics.text(mc.font, m.segLabelSeq, x, y, argb);
                event.graphics.text(mc.font, m.segNumSeq, x + m.cachedPrefixWidth, y, numArgb);
                if (m.segSuffixSeq != null) {
                    event.graphics.text(mc.font, m.segSuffixSeq,
                        x + m.cachedPrefixWidth + m.cachedNumWidth, y, argb);
                }
            } else {
                event.graphics.text(mc.font, m.cachedSeq, x, y, argb);
            }
            return;
        }
        var pose = event.graphics.pose();
        pose.pushMatrix();
        pose.translate((float) x, (float) y);
        pose.scale((float) s, (float) s);
        if (red) {
            ensureSeg(m);
            event.graphics.text(mc.font, m.segLabelSeq, 0, 0, argb);
            event.graphics.text(mc.font, m.segNumSeq, m.cachedPrefixWidth, 0, numArgb);
            if (m.segSuffixSeq != null) {
                event.graphics.text(mc.font, m.segSuffixSeq,
                    m.cachedPrefixWidth + m.cachedNumWidth, 0, argb);
            }
        } else {
            event.graphics.text(mc.font, m.cachedSeq, 0, 0, argb);
        }
        pose.popMatrix();
    }

    // ==================== 主循环 ====================

    private void updateStats(long t) {
        final boolean perSecondMode = this.fpsCurrentMode.get() == 1;
        if (hasPrevFrame) {
            long dt = t - lastFrameAt;
            // ★ 超过 1 秒的超长帧不再丢弃：按 1 秒计。
            //   以前 `dt < 1s` 才统计，加载区块 / GC 那种卡顿完全不进样本
            //   → 平均帧和最低帧系统性偏高，这是「感觉不准」的一个来源。
            if (dt > NS_PER_SEC) dt = NS_PER_SEC;
            if (dt > 0) {
                pushFrame(dt);
                double inst = NS_PER_SEC / (double) dt;
                // ★ 时间加权平滑：alpha 由 dt 决定，时间常数恒为 200ms。
                //   旧版固定 alpha=0.1 是按帧加权，帧率越高权重越大 → 数值偏高。
                double alpha = 1.0 - Math.exp(-dt / (double) SMOOTH_TAU_NS);
                if (alpha < 0.02) alpha = 0.02;
                smoothFps = smoothFps <= 0.0 ? inst : smoothFps + (inst - smoothFps) * alpha;
                if (!perSecondMode) {
                    metrics[I_CURRENT].statValue = (int) Math.round(smoothFps);
                }
            }
        } else {
            hasPrevFrame = true;
        }
        lastFrameAt = t;

        framesThisSecond++;
        if (t - secondStart >= NS_PER_SEC) {
            double secs = (t - secondStart) / (double) NS_PER_SEC;
            int secFps = (int) Math.round(framesThisSecond / secs);
            lastSecondFps = secFps;
            pushSecondSample(secFps);
            framesThisSecond = 0;
            secondStart = t;
            recalcSummary();
        }
        // 口径 1：和原版 F3 一样，显示「最近一秒实际帧数」（每秒跳一次）
        if (perSecondMode) {
            metrics[I_CURRENT].statValue = lastSecondFps;
        }
        if (t - lowCalcAt >= LOW_CALC_INTERVAL_NS) {
            lowCalcAt = t;
            recalcLow();
        }

        // 后台线程写的值：每帧几次 volatile 读，不做任何进程操作
        metrics[I_GPU].statValue = gpuPercent;
        metrics[I_VRAM].statValue = vramUsedMb;
        // CPU / 工作集每秒一次
        if (firstSysSample || t - sysSampleAt >= SYS_SAMPLE_INTERVAL_NS) {
            firstSysSample = false;
            sysSampleAt = t;
            sampleSystem();
        }

        long interval = (long) Math.max(0, this.fpsRefreshMs.get()) * 1_000_000L;
        if (firstRefresh || t - refreshAt >= interval) {
            firstRefresh = false;
            refreshAt = t;
            for (Metric m : metrics) m.displayValue = m.statValue;
        }
    }

    private void render(Render2DEvent event) {
        if (fpsOnlyInWorld.get() && mc.player == null) return;
        // 打开任何界面（背包/聊天/设置）时隐藏，避免压在 GUI 上面
        if (hideInScreens.get() && mc.gui != null && mc.gui.screen() != null) return;
        for (Metric m : metrics) {
            if (!m.show.get()) continue;
            drawOne(event, m);
        }
    }

    @EventHandler
    private void onRender2D(Render2DEvent event) {
        if (mc.font == null) return;

        if (cachedFont != mc.font) {
            cachedFont = mc.font;
            for (Metric m : metrics) m.cachedText = null;
        }

        long now = System.nanoTime();
        if (!clockStarted) {
            clockStarted = true;
            baseNanos = now;
        }
        long t = now - baseNanos;

        // ★ 一帧内 Meteor 投两次 Render2DEvent：统计只能跑一次，否则帧率翻倍
        long stamp = 0L;
        try {
            stamp = mc.getFrameTimeNs();
        } catch (Throwable ignored) {
            // 异常/旧版本：走时间兜底
        }
        boolean newFrame;
        if (stamp != 0L) {
            newFrame = stamp != lastStatFrameStamp;
            if (newFrame) lastStatFrameStamp = stamp;
        } else {
            newFrame = t - lastStatAt >= MIN_FRAME_NS;
        }
        if (newFrame) {
            lastStatAt = t;
            updateStats(t);
        }

        // 绘制每次投递都跑：preGui / postGui 各负责一段
        render(event);

        // 顺带每帧驱动一次「假人模型」的状态修补：
        // 本模块的 Render2DEvent 已确认可用，而 FakePlayerModel 自己订阅的同一事件
        // 实测收不到投递；这里兜一手，模块没开时 drive() 内部直接返回。
        FakePlayerModel.drive();
    }
}
