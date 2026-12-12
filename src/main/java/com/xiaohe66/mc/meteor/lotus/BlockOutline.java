/*
 * sanr：方块轮廓
 */
package com.xiaohe66.mc.meteor.lotus;

import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.settings.BlockPosSetting;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.DoubleSetting;
import meteordevelopment.meteorclient.settings.ColorSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.meteorclient.utils.render.color.RainbowColor;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * 「方块轮廓」模块 —— 自定义准星指向方块的轮廓颜色与粗细。
 *
 * <h2>做法：接管原版轮廓，自己画</h2>
 * 26.2 的原版轮廓由 {@code LevelRenderer.submitBlockOutline} 提交，
 * 颜色是<b>硬编码常量</b>（普通 {@code 0xFF57FFE1} / 高对比度 {@code 0xFF000000}），
 * 大小也不可调。所以本模块：
 * <ol>
 *   <li>{@code mixin/BlockOutlineMixin} 在模块激活时<b>取消</b>原版轮廓；</li>
 *   <li>这里用 {@link Render3DEvent} 自己画一个 —— 颜色与粗细完全可控。</li>
 * </ol>
 * 这样不会出现「原版 1px + 自定义」两条轮廓重叠的问题。
 *
 * <h2>★ 关于「粗细」的实现方式</h2>
 * <b>Vulkan 后端不支持真正的线宽</b> —— 实测
 * {@code com.mojang.blaze3d.vulkan.VulkanRenderPipeline} 把
 * {@code VkPipelineRasterizationStateCreateInfo.lineWidth} <b>硬编码为 1.0</b>，
 * 所以即使 MC 自己往 {@code submitHitOutline} 传了 7.0f（高对比度模式），
 * 在 Vulkan 上也画不出粗线。
 *
 * <p>因此这里用<b>多层略微外扩的线框叠加</b>来模拟粗细：
 * 每多一层就向外扩一点，视觉上就是一条更粗的轮廓。
 * 层数越大越粗（可到 12 层），代价是绘制调用数线性增加。
 */
public class BlockOutline extends Module {

    /** 供 mixin 读取的静态引用。 */
    private static BlockOutline INSTANCE;

    public static BlockOutline get() {
        return INSTANCE;
    }

    public final SettingGroup sgMain;
    public final SettingGroup sgArea;

    /** 轮廓颜色 */
    public final Setting<SettingColor> lineColor = new ColorSetting.Builder()
        .name("轮廓颜色")
        .description("准星指向方块的轮廓颜色（含透明度）。")
        .defaultValue(new SettingColor(120, 230, 255, 255))
        .build();

    /** 粗细（叠加层数） */
    public final Setting<Integer> thickness = new IntSetting.Builder()
        .name("粗细")
        .description("轮廓在屏幕上的线宽（像素）。\n"
            + "按距离换算成世界尺寸 —— 远处不会细得看不见，贴脸也不会糊成一片。\n"
            + "Vulkan 不支持真线宽，实现上仍是多层外扩叠加（每像素一层）。")
        .defaultValue(3)
        .range(1, 12)
        .sliderRange(1, 8)
        .build();

    /**
     * 一键对比开关：打开 = 完全回到优化前的样子（固定格宽 + 带深度测试）。
     *
     * <p>它的优先级高于下面两个开关 —— 想「一眼看出改了什么」就拨这个，
     * 不用挨个关。拨回去立刻恢复新版。
     */
    public final Setting<Boolean> legacy = new BoolSetting.Builder()
        .name("旧版算法（对比用）")
        .description("开：回到优化前的线宽算法 —— 固定 0.0028 格/层（贴近很粗、远处很细）。\n"
            + "关：用新版的像素线宽（远近一样粗）。\n"
            + "★ 它只影响线宽，不影响「穿透显示」。")
        .defaultValue(false)
        .build();

    /**
     * 性能优化总开关（对比用）。
     *
     * <p>开 = 优化后：同一格方块复用上一次的形状结果（0.25 秒兜底），并跳过身后的方块。
     * <br>关 = 优化前：每帧都重新 {@code getShape} 算一遍。
     *
     * <p>观感完全一样，差别在 CPU —— 盯着楼梯/栅栏/告示牌这类复杂方块、
     * 或者帧数本来就吃紧时更明显。
     */
    public final Setting<Boolean> optimize = new BoolSetting.Builder()
        .name("性能优化")
        .description("开：方块形状复用缓存 + 跳过身后的方块（推荐）。\n"
            + "关：回到优化前 —— 每帧重新算一次方块形状，方便你对比开销。")
        .defaultValue(true)
        .build();

    /** 调试日志：每 3 秒往 latest.log 打一行实际绘制情况 */
    public final Setting<Boolean> debug = new BoolSetting.Builder()
        .name("调试日志")
        .description("每 3 秒在日志里打一行「层数/每层边数」，排查用。平时别开 —— "
            + "日志写在机械盘上，白占 IO。")
        .defaultValue(false)
        .build();

    /**
     * 穿透显示：轮廓要不要透过方块/地形画出来。
     *
     * <p>关掉 = 原版行为：露在外面的部分照常实色显示（准星指着的面必然露在外面，
     * 不会一条线都没有），被挡住的部分完全看不见。
     */
    public final Setting<Boolean> through = new BoolSetting.Builder()
        .name("穿透显示")
        .description("开：轮廓整圈实色画出来，隔着土也看得见。\n"
            + "关：只显示露在外面的部分，被挡住的看不见（原版行为）。")
        .defaultValue(true)
        .build();

    /** 门修复：上下半合并成整个门的轮廓 */
    public final Setting<Boolean> doorFix = new BoolSetting.Builder()
        .name("门修复")
        .description("门是上下两格两个方块。开着时指向门的任意一半，\n"
            + "轮廓框住整个门（2 格高）；关了只框住指着的那一半。")
        .defaultValue(true)
        .build();

    /** 床修复：头/脚合并成整张床的轮廓 */
    public final Setting<Boolean> bedFix = new BoolSetting.Builder()
        .name("床修复")
        .description("床是头/脚两格两个方块。开着时指向床的任意一半，\n"
            + "轮廓框住整张床（2 格长）；关了只框住指着的那一半。")
        .defaultValue(true)
        .build();

    /** 草修复：高草上下两格合并成整株的轮廓 */
    public final Setting<Boolean> grassFix = new BoolSetting.Builder()
        .name("草修复")
        .description("高草（TALL_GRASS / 大型蕨等两格植物）是上下两格两个方块。\n"
            + "开着时指向任意一半，轮廓框住整株（上下两格都包进去）；\n"
            + "关了只框住准星指着的那一半（下半截不框）。")
        .defaultValue(true)
        .build();

    /**
     * 线宽算法开关（方便对比新旧效果，改完立刻生效，不用重启）。
     *
     * <p>开 = 新版：线宽按<b>屏幕像素</b>换算，走到哪都差不多粗；
     * <br>关 = 旧版：固定 0.0028 格/层，层数 = 粗细 —— 贴近糊一片、远了看不见。
     */
    public final Setting<Boolean> pixelWidth = new BoolSetting.Builder()
        .name("像素线宽")
        .description("开：线宽按屏幕像素算，远近一样粗（推荐）。\n"
            + "关：回到旧算法（固定 0.0028 格/层，粗细=层数），贴近很粗、远处很细。\n"
            + "切换立刻生效，可以直接对比。")
        .defaultValue(true)
        .build();

    /** ★ 彩虹模式：轮廓颜色随时间循环变化 */
    public final Setting<Boolean> rainbow = new BoolSetting.Builder()
        .name("彩虹模式")
        .description("轮廓颜色绕色轮循环变化。开启后忽略上面的固定颜色。")
        .defaultValue(false)
        .build();

    /** 彩虹速度：每秒绕色轮转过的比例 */
    public final Setting<Double> rainbowSpeed = new DoubleSetting.Builder()
        .name("彩虹速度")
        .description("每秒绕色轮转过的比例。0.3 ≈ 3.3 秒一圈，数值越大变色越快。")
        .defaultValue(0.3)
        .range(0.05, 3.0)
        .sliderRange(0.05, 1.0)
        .visible(rainbow::get)
        .build();

    // ---------------------------------------------------------- 渐变描边

    /**
     * ★ 沿边框的颜色渐变。
     * 用 {@code Renderer3D.line(..., Color c1, Color c2)} 的双色重载：两端给不同颜色，
     * GPU 自己在两点间插值 —— 不用把线拆成几十段，调用次数和单色时完全一样。
     * 和「彩虹模式」的区别：彩虹是整框同色、随时间变；渐变是同一时刻框上就有颜色过渡。
     */
    public final Setting<Boolean> gradient = new BoolSetting.Builder()
        .name("渐变描边")
        .description("轮廓不再单色：每条边两端给不同颜色，由 GPU 平滑插值。\n"
            + "★ 和「彩虹模式」不同：彩虹是整框同色随时间变，这个是同一时刻框上就有渐变。\n"
            + "开启后忽略固定颜色 / 彩虹模式；「区域变色」仍优先。")
        .defaultValue(false)
        .build();

    public final Setting<Boolean> gradRainbow = new BoolSetting.Builder()
        .name("彩虹渐变")
        .description("关：按高度在下面两个颜色之间渐变（上=色A、下=色B）。\n"
            + "开：按空间位置绕色轮取色，整个框呈彩虹过渡。")
        .defaultValue(false)
        .visible(gradient::get)
        .build();

    public final Setting<SettingColor> gradTop = new ColorSetting.Builder()
        .name("渐变色 A（上）")
        .description("双色渐变时方块顶部的颜色（默认青蓝）。")
        .defaultValue(new SettingColor(56, 189, 248, 255))
        .visible(() -> this.gradient.get() && !this.gradRainbow.get())
        .build();

    public final Setting<SettingColor> gradBottom = new ColorSetting.Builder()
        .name("渐变色 B（下）")
        .description("双色渐变时方块底部的颜色（默认黄绿）。")
        .defaultValue(new SettingColor(163, 230, 53, 255))
        .visible(() -> this.gradient.get() && !this.gradRainbow.get())
        .build();

    public final Setting<Boolean> gradFlow = new BoolSetting.Builder()
        .name("流动")
        .description("让渐变沿边框缓慢滚动。")
        .defaultValue(false)
        .visible(gradient::get)
        .build();

    public final Setting<Double> gradSpeed = new DoubleSetting.Builder()
        .name("流动速度")
        .description("每秒滚动的比例。0.3 ≈ 3.3 秒一圈。")
        .defaultValue(0.3)
        .range(0.02, 2.0)
        .sliderRange(0.02, 1.0)
        .visible(() -> this.gradient.get() && this.gradFlow.get())
        .build();

    public final Setting<Boolean> gradGlow = new BoolSetting.Builder()
        .name("柔边发光")
        .description("外层线条逐渐变透明，边缘有光晕感（不增加额外绘制层数）。")
        .defaultValue(false)
        .visible(gradient::get)
        .build();

    // ---------------------------------------------------------- 区域变色

    /** ★ 区域变色：指定坐标范围内用另一种颜色 */
    public final Setting<Boolean> areaMode = new BoolSetting.Builder()
        .name("区域变色")
        .description("指定一个坐标范围，范围内的方块轮廓改用下面的颜色。")
        .defaultValue(false)
        .build();

    /** 区域内的颜色 */
    public final Setting<SettingColor> areaColor = new ColorSetting.Builder()
        .name("区域内颜色")
        .description("落在指定范围内的方块，轮廓用这个颜色。")
        .defaultValue(new SettingColor(255, 80, 80, 255))
        .visible(areaMode::get)
        .build();

    /** 区域的两个角 */
    public final Setting<BlockPos> areaFrom = new BlockPosSetting.Builder()
        .name("区域起点")
        .description("范围的一个角（任意一个角都可以）。")
        .defaultValue(new BlockPos(0, 0, 0))
        .visible(areaMode::get)
        .build();

    public final Setting<BlockPos> areaTo = new BlockPosSetting.Builder()
        .name("区域终点")
        .description("范围的另一个角。不必大于起点 —— 会自动取两端的 min/max。")
        .defaultValue(new BlockPos(0, 0, 0))
        .visible(areaMode::get)
        .build();

    /** 快捷按钮：把区域角设成当前位置 */
    public final Setting<Boolean> areaFromHere = new ButtonSetting(
        "起点设为当前位置", "把「区域起点」设成你当前站的位置。",
        "设为当前位置", () -> {
            if (mc.player != null) areaFrom.set(mc.player.blockPosition());
        });

    public final Setting<Boolean> areaToHere = new ButtonSetting(
        "终点设为当前位置", "把「区域终点」设成你当前站的位置。",
        "设为当前位置", () -> {
            if (mc.player != null) areaTo.set(mc.player.blockPosition());
        });

    /** 彩虹色实例 —— 复用同一个对象，避免每帧 new 造成 GC 压力。 */
    private final RainbowColor rainbowColor = new RainbowColor();

    /** 上一帧的时间戳（算帧间 delta，让变色速度与帧率无关）。 */
    private long lastRainbowMs = 0L;

    // ---- 渐变描边：全部复用，渲染线程每帧零 new ----
    private final Color[] gradCorner = new Color[8];
    private final Color gradEdgeA = new Color();
    private final Color gradEdgeB = new Color();
    private final Color gradTmpA = new Color();
    private final Color gradTmpB = new Color();
    private double gradPhase = 0.0;
    private long lastGradMs = 0L;

    /**
     * 每帧刷新的渐变快照。
     *
     * <p>{@link #gradColor} 在异形方块上每帧会被调用几十次（每条边两次），
     * 原来每次都读 {@code gradFlow / gradRainbow / gradBottom / gradTop} 四个
     * Setting —— 30 条边就是 120+ 次 getter。这里每帧只读一次，
     * 刷新到字段里，gradColor 只读普通字段。
     */
    private boolean gFlow = false;
    private boolean gRainbow = false;
    private boolean gGlow = false;
    private Color gBottom = null;
    private Color gTop = null;

    private static int glerp(int a, int b, double t) {
        return Math.max(0, Math.min(255, a + (int) Math.round((b - a) * t)));
    }

    private static double clamp01(double v) {
        return v < 0.0 ? 0.0 : (v > 1.0 ? 1.0 : v);
    }

    /** 把归一化位置 t 对应的渐变色写进 out（不 new 对象；设置值走每帧快照） */
    private void gradColor(double t, Color out) {
        double tt = t + (this.gFlow ? this.gradPhase : 0.0);
        if (this.gRainbow) {
            double h = tt - Math.floor(tt);
            double x = h * 6.0;
            int i = (int) x;
            double f = x - i;
            double r, g, b;
            switch (i % 6) {
                case 0:  r = 1;   g = f;   b = 0;   break;
                case 1:  r = 1-f; g = 1;   b = 0;   break;
                case 2:  r = 0;   g = 1;   b = f;   break;
                case 3:  r = 0;   g = 1-f; b = 1;   break;
                case 4:  r = f;   g = 0;   b = 1;   break;
                default: r = 1;   g = 0;   b = 1-f; break;
            }
            out.set((int) (r * 255), (int) (g * 255), (int) (b * 255), 255);
        }
        else {
            // 流动时用三角波，颜色带上下滚动且首尾不跳色
            double w = tt;
            if (this.gFlow) {
                double p = tt - Math.floor(tt);
                w = 1.0 - Math.abs(p * 2.0 - 1.0);
            }
            if (w < 0) w = 0;
            else if (w > 1) w = 1;
            Color a = this.gBottom, b = this.gTop;
            out.set(glerp(a.r, b.r, w), glerp(a.g, b.g, w), glerp(a.b, b.b, w), a.a);
        }
    }

    /** 诊断日志节流用 */
    private long lastDebugMs = 0L;

    // ---- 每帧复用缓存（省掉每帧一次 VoxelShape 查询）----
    private BlockPos cachedPos;
    private BlockState cachedState;
    private java.util.List<AABB> cachedParts;
    /** 异形方块（多个组成块）的【真实外露边】；null = 单块走 12 边表 */
    private java.util.List<double[]> cachedEdges;
    /** 异形边的外扩参考中心（shape 本地坐标） */
    private double cachedCx, cachedCy, cachedCz;
    /** 6 个方向的邻居是否有遮挡方块：+X -X +Y -Y +Z -Z（贴墙的轴不外扩） */
    private final boolean[] solidDir = new boolean[6];
    /** 诊断：水中日志只打一次 */
    private static boolean WATER_LOGGED = false;
    private static final net.minecraft.core.Direction[] DIRS = {
        net.minecraft.core.Direction.EAST, net.minecraft.core.Direction.WEST,
        net.minecraft.core.Direction.UP, net.minecraft.core.Direction.DOWN,
        net.minecraft.core.Direction.SOUTH, net.minecraft.core.Direction.NORTH,
    };

    private long cachedMs = 0L;

    // ---- 静态表（每帧复用，不再每帧 new）----
    // 8 个顶点：索引的 bit0=X、bit1=Y、bit2=Z，0=min、1=max
    //
    // ★★★ 粗线必须画成【一组平行线】，而且每条几何边【只能画一次】。
    //   历史踩坑两轮：
    //   ① 旧版「按顶点对角外扩」→ 层与层的边互不平行 → 「3 条分离的线」；
    //   ② 修成「按 6 个面沿面法线平移」→ 层间平行了，但**每条几何边被
    //      相邻两个面各画一次**、两次平移方向还不同（一个沿 +X、一个沿 -Y）
    //      → 每层实际 24 条线、视觉线数翻倍 → 「怎么线更多了」。
    //   现在：12 条边各画一次，偏移 = 该边两个相邻面法线的【角平分线】。
    //   层与层完全平行，粗细=N 就是 N 条贴合的平行线（一条粗线）。
    //
    private static final double K = 0.70710678;   // 1/√2（角平分归一化）

    // 12 条边：起终点索引拆成两个一维数组（原来的 int[][] 每层每条边都要
    // 多一层数组间接寻址 + 边界检查；12×layers 次/帧，拆开后是纯数组读）
    private static final int[] EDGE_A = {0, 2, 4, 6, 0, 1, 4, 5, 0, 1, 2, 3};
    private static final int[] EDGE_B = {1, 3, 5, 7, 2, 3, 6, 7, 4, 5, 6, 7};

    /** 每条边的外扩单位向量（两个相邻面法线的角平分），同样拆成三个一维数组 */
    private static final double[] OFF_X = { 0, 0, 0, 0, -K, +K, -K, +K, -K, +K, -K, +K};
    private static final double[] OFF_Y = {-K, +K, -K, +K, 0, 0, 0, 0, -K, -K, +K, +K};
    private static final double[] OFF_Z = {-K, -K, +K, +K, -K, -K, +K, +K, 0, 0, 0, 0};

    private static final int EDGE_COUNT = 12;

    /** 复用的角点坐标（渲染线程单线程，安全；省掉每帧 6 个 double[]） */
    private final double[] cx = new double[8];
    private final double[] cy = new double[8];
    private final double[] cz = new double[8];


    @Override
    public void onActivate() {
        // 打印一次当前状态，用户在日志里就能确认「穿透显示」到底开没开
        System.out.println("[sanr 轮廓] 已激活：穿透显示=" + this.through.get()
            + " 像素线宽=" + this.pixelWidth.get()
            + " 旧版算法=" + this.legacy.get()
            + " 粗细=" + this.thickness.get());
    }

    public BlockOutline() {
        super(Sanr.SANR, "方块轮廓", "自定义准星指向方块的轮廓颜色与粗细。");

        INSTANCE = this;

        for (int i = 0; i < 8; i++) this.gradCorner[i] = new Color();

        sgMain = this.settings.getDefaultGroup();
        sgMain.add((Setting) legacy);
        sgMain.add((Setting) pixelWidth);
        sgMain.add((Setting) through);
        sgMain.add((Setting) doorFix);
        sgMain.add((Setting) bedFix);
        sgMain.add((Setting) grassFix);
        sgMain.add((Setting) lineColor);
        sgMain.add((Setting) thickness);
        sgMain.add((Setting) optimize);
        sgMain.add((Setting) debug);
        sgMain.add((Setting) rainbow);
        sgMain.add((Setting) rainbowSpeed);

        SettingGroup sgGrad = this.settings.createGroup("渐变描边");
        sgGrad.add((Setting) gradient);
        sgGrad.add((Setting) gradRainbow);
        sgGrad.add((Setting) gradTop);
        sgGrad.add((Setting) gradBottom);
        sgGrad.add((Setting) gradFlow);
        sgGrad.add((Setting) gradSpeed);
        sgGrad.add((Setting) gradGlow);

        sgArea = this.settings.createGroup("区域变色");
        sgArea.add((Setting) areaMode);
        sgArea.add((Setting) areaColor);
        sgArea.add((Setting) areaFrom);
        sgArea.add((Setting) areaTo);
        sgArea.add((Setting) areaFromHere);
        sgArea.add((Setting) areaToHere);
    }

    /**
     * 距离那格方块处，<b>1 个屏幕像素</b>对应多少格。
     *
     * <p>距离 D 处的可视高度 = 2·D·tan(fov/2)，再除以屏幕像素高，
     * 就是「一个像素 = 多少格」。用它把「想要几像素的线宽」换成世界尺寸。
     *
     * <p>取不到值（玩家/窗口还没就绪）就退回 0.0028（以前写死的老值），保证不会不画。
     */
    private double worldPerPixel(BlockPos pos, AABB box) {
        try {
            if (mc.player == null) return 0.0028;
            var eye = mc.player.getEyePosition();
            double tx = pos.getX() + (box.minX + box.maxX) * 0.5;
            double ty = pos.getY() + (box.minY + box.maxY) * 0.5;
            double tz = pos.getZ() + (box.minZ + box.maxZ) * 0.5;
            double dist = Math.max(0.35,
                eye.distanceTo(new net.minecraft.world.phys.Vec3(tx, ty, tz)));

            int fov = mc.options.fov().get();
            double h = Math.max(240.0, mc.getWindow().getHeight());
            double perPx = 2.0 * dist * Math.tan(Math.toRadians(fov * 0.5)) / h;

            return Math.max(0.0008, Math.min(0.06, perPx));   // 极端 FOV 下别糊成一片
        }
        catch (Throwable t) {
            return 0.0028;
        }
    }

    @EventHandler
    private void onRender(Render3DEvent event) {
        // ★ 一帧只取一次时间：渐变流动 / 彩虹 / 形状缓存 / 调试节流共用
        final long nowMs = System.currentTimeMillis();

        // ★ 一帧只读一次设置：gradColor 每帧会被调用几十次，内层循环也要用
        final boolean gradientOn = this.gradient.get();
        this.gFlow = gradientOn && this.gradFlow.get();
        this.gRainbow = gradientOn && this.gradRainbow.get();
        this.gGlow = gradientOn && this.gradGlow.get();
        this.gBottom = this.gradBottom.get();
        this.gTop = this.gradTop.get();

        // 渐变流动：一帧只推进一次，速度与帧率无关
        if (this.gFlow) {
            if (this.lastGradMs == 0L) this.lastGradMs = nowMs;
            double dt = (nowMs - this.lastGradMs) / 1000.0;
            this.lastGradMs = nowMs;
            if (dt < 0.0) dt = 0.0;
            if (dt > 0.5) dt = 0.5;
            this.gradPhase = (this.gradPhase + this.gradSpeed.get() * dt) % 1.0;
        }
        else {
            this.lastGradMs = 0L;
        }
        if (mc.hitResult == null) return;
        if (mc.hitResult.getType() == HitResult.Type.MISS) return;
        if (!(mc.hitResult instanceof BlockHitResult bhr)) return;
        if (mc.level == null) return;

        BlockPos pos = bhr.getBlockPos();
        BlockState state = mc.level.getBlockState(pos);

        // ★ 形状查询（getShape）在楼梯/栅栏/告示牌这类方块上不便宜，而且**同一格**
        //   每帧拿到的都是同一个 AABB。同一位置 + 同一方块状态就直接复用上次的结果。
        //   这也是「优化帧数」里最实在的一刀：每帧省掉一次 VoxelShape 计算。
        //   ★ 兜底：栅栏/楼梯/玻璃板这类方块的 AABB 会随**邻居**变化，而状态引用不变，
        //     所以再加 250ms 的时间上限 —— 邻居被拆掉后最多过 0.25 秒就自动刷新。
        long nowMs0 = nowMs;
        final boolean optimizeOn = this.optimize.get();
        java.util.List<AABB> parts;
        java.util.List<double[]> edges = null;
        double ecx = 0.5, ecy = 0.5, ecz = 0.5;
        if (optimizeOn
            && this.cachedParts != null && this.cachedState == state && pos.equals(this.cachedPos)
            && (nowMs0 - this.cachedMs) < 250L) {
            parts = this.cachedParts;                // 命中缓存：这一帧一次 getShape 都不用做
            edges = this.cachedEdges;
            ecx = this.cachedCx; ecy = this.cachedCy; ecz = this.cachedCz;
        }
        else {
            VoxelShape shape = state.getShape(mc.level, pos);
            if (shape.isEmpty()) {                   // 空气/无碰撞箱的方块不画
                this.cachedPos = null;
                this.cachedParts = null;
                this.cachedEdges = null;
                return;
            }
            parts = shape.toAabbs();
            if (parts.size() > 1) {
                // ★ 异形（楼梯/栅栏/台阶…）：取形状的【真实外露边】——
                //   两个组成块的接触边（内部共享边）不会出现，跟原版轮廓一致；
                //   之前按组成块各画 12 边框，块与块的接缝处会多出内部线。
                java.util.List<double[]> es = new java.util.ArrayList<>(24);
                shape.forAllEdges((x1, y1, z1, x2, y2, z2) ->
                    es.add(new double[] { x1, y1, z1, x2, y2, z2 }));
                edges = es;
                AABB b = shape.bounds();
                ecx = (b.minX + b.maxX) * 0.5;
                ecy = (b.minY + b.maxY) * 0.5;
                ecz = (b.minZ + b.maxZ) * 0.5;
            }
            if (optimizeOn) {                        // 关掉优化时不写缓存 = 每帧重算
                this.cachedPos = pos.immutable();
                this.cachedState = state;
                this.cachedParts = parts;
                this.cachedEdges = edges;
                this.cachedCx = ecx; this.cachedCy = ecy; this.cachedCz = ecz;
                this.cachedMs = nowMs0;
            }
            // 邻居遮挡：贴墙的那个轴不外扩（每次重算形状时顺手更新）
            for (int d = 0; d < 6; d++) {
                try {
                    this.solidDir[d] = mc.level.getBlockState(pos.relative(DIRS[d])).canOcclude();
                }
                catch (Throwable ignored) {
                    this.solidDir[d] = false;
                }
            }
        }
        // 主 box：门/床合并与剔除判断用（取第一个组成块）
        AABB box = parts.get(0);

        // ★ 门修复：门是上下两格两个方块（HALF=LOWER/UPPER），准星指着哪半
        //   就只有哪半有框。这里把框合并成整个门（2 格高）——
        //   下半：框上沿 +1 格；上半：换成下半的位置、框下沿 -1 格。
        if (this.doorFix.get()
            && state.getBlock() instanceof net.minecraft.world.level.block.DoorBlock) {
            var half = state.getValue(net.minecraft.world.level.block.DoorBlock.HALF);
            if (half == net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER) {
                // 上半：换到下半的位置 —— 之后和下半一样「框上沿 +1 格」就是整个门
                pos = pos.below();
            }
            box = new AABB(box.minX, box.minY, box.minZ, box.maxX, box.maxY + 1.0, box.maxZ);
            parts = java.util.List.of(box);
            edges = null;
        }

        // ★ 床修复：床是头/脚两格。用 getConnectedDirection（直接给「另一半」的方向，
        //   不依赖 FACING/头脚语义 —— 之前按 FACING 推算方向反了，框只盖住一格），
        //   取两格的包围盒合并成一个框。
        if (this.bedFix.get()
            && state.getBlock() instanceof net.minecraft.world.level.block.BedBlock) {
            var other = pos.relative(
                net.minecraft.world.level.block.BedBlock.getConnectedDirection(state));
            int mnX = Math.min(pos.getX(), other.getX());
            int mxX = Math.max(pos.getX(), other.getX());
            int mnZ = Math.min(pos.getZ(), other.getZ());
            int mxZ = Math.max(pos.getZ(), other.getZ());
            // y 保持床板自己的高度（shape 的 minY/maxY），不强行拉到 0-1
            box = new AABB(
                mnX - pos.getX(), box.minY, mnZ - pos.getZ(),
                mxX - pos.getX() + 1.0, box.maxY, mxZ - pos.getZ() + 1.0);
            parts = java.util.List.of(box);
            edges = null;
        }

        // ★ 草修复：高草是【上下两格】两个方块（DoublePlantBlock + HALF）——
        //   跟门/床同一套逻辑：指向哪一半都换成「下半的位置 + 框高 2 格」，
        //   这样整株（上下两格）都在轮廓里。
        //   之前只框住准星指着的那半截：站在草旁边平视时准星落在上半格，
        //   轮廓就浮在半空中、下半截草完全在框外（用户反馈「草的轮廓不含下面」）。
        if (this.grassFix.get()
            && state.getBlock() instanceof net.minecraft.world.level.block.DoublePlantBlock) {
            var half = state.getValue(net.minecraft.world.level.block.DoublePlantBlock.HALF);
            if (half == net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER) {
                pos = pos.below();
            }
            box = new AABB(box.minX, box.minY, box.minZ, box.maxX, box.maxY + 1.0, box.maxZ);
            parts = java.util.List.of(box);
            edges = null;
        }

        // 剔除：只有「贴着方块边角、方块中心跑到视线后面」这类情况才会命中，
        // 正常瞄准时准星指向的方块必然在前方 —— 所以跟随「性能优化」总开关，不单独给设置项。
        if (optimizeOn && !isInFront(pos, box)) return;

        // ★ pos 可能被上面的门/草修复改过（below()）；内层循环会反复用坐标，
        //   统一取到局部变量，省掉每层每条边多次 getX()/getY()/getZ()。
        final int px = pos.getX(), py = pos.getY(), pz = pos.getZ();

        // ---- 选颜色：区域 > 彩虹 > 固定颜色 ----

        // 区域判断：是否落在指定坐标范围内
        boolean inArea = false;
        if (this.areaMode.get()) {
            BlockPos a = this.areaFrom.get();
            BlockPos b = this.areaTo.get();
            int minX = Math.min(a.getX(), b.getX());
            int minY = Math.min(a.getY(), b.getY());
            int minZ = Math.min(a.getZ(), b.getZ());
            int maxX = Math.max(a.getX(), b.getX());
            int maxY = Math.max(a.getY(), b.getY());
            int maxZ = Math.max(a.getZ(), b.getZ());
            inArea = px >= minX && px <= maxX
                  && py >= minY && py <= maxY
                  && pz >= minZ && pz <= maxZ;
        }

        // ★ 渐变描边：区域变色仍优先；渐变时颜色由下面按角点分别计算
        final boolean useGrad = gradientOn && !inArea;
        final boolean glowOn = useGrad && this.gGlow;
        Color color = null;
        if (inArea) {
            color = this.areaColor.get();
        }
        else if (useGrad) {
            // 不设单色：绘制时每条边用「起点色 + 终点色」
        }
        else if (this.rainbow.get()) {
            if (this.lastRainbowMs == 0L) this.lastRainbowMs = nowMs;
            double dt = (nowMs - this.lastRainbowMs) / 1000.0;
            this.lastRainbowMs = nowMs;
            if (dt < 0.0) dt = 0.0;
            if (dt > 0.5) dt = 0.5;          // 卡顿时别跳色

            this.rainbowColor.a = 255;
            this.rainbowColor.setSpeed(this.rainbowSpeed.get());
            // ★ 一帧只推进一次 —— 下面画多层用的是同一个颜色，
            //   否则每层都 getNext 会让变色速度随粗细翻倍。
            this.rainbowColor.getNext(dt);
            color = this.rainbowColor;
        }
        else {
            color = this.lineColor.get();
        }

        // ★ 线宽按「屏幕像素」换算成世界尺寸。
        //   原来固定 0.0028 格/层：站着不动还行，一走近就粗成一片、走远细到看不见。
        //   现在 1 个像素在距离 D 处的世界尺寸 ≈ 2·D·tan(fov/2) / 屏幕高度，
        //   乘上想要的口像素数就是要外扩的总厚度，再均分成 layers 层。
        // ★ 一键对比：旧版开关优先，打开时下面两个开关一律不生效
        final boolean legacyOn = this.legacy.get();
        final boolean pixelOn = !legacyOn && this.pixelWidth.get();
        final boolean throughOn = this.through.get();

        final int wantPx = Math.max(1, this.thickness.get());
        final int layers;
        final double step;
        if (pixelOn) {
            // 新：总厚度 = 像素 × 该距离下 1 像素的格数；每像素一层
            double total = Math.max(0.0015, wantPx * worldPerPixel(pos, box));
            layers = Math.max(2, Math.min(10, wantPx));
            // ★★ 层间隔必须【≤ 1 像素】，否则每一层会画成一条**分离**的平行线
            //   （用户反馈「3 条线太明显」：粗细=3 时原来间隔 1.5px，
            //    看起来是三条线而不是一条 3px 的粗线）。
            //   现在每像素一层：step = total / layers，最外层落在 total - 1 像素处，
            //   层与层刚好接上 → 视觉上是一条连续的粗线。
            //   再乘 0.9 让相邻两层**略微重叠** —— 正好 1 像素间隔在整数取整后
            //   可能还差半像素，出现 1px 的缝；重叠一点就是一条干净的实线。
            step = total / layers * 0.9;
        }
        else {
            // 旧：层数 = 粗细，每层固定外扩 0.0028 格（想对比新旧就关掉上面的开关）
            layers = wantPx;
            step = 0.0028;
        }

        // 诊断探针：只有开了「调试日志」才每 3 秒打一次
        boolean wantDebug = this.debug.get() && (nowMs - this.lastDebugMs) > 3000L;
        if (wantDebug) this.lastDebugMs = nowMs;

        // ★ 水中：半透明水层会吃掉深度测试下的轮廓线，水里一律走无深度渲染。
        //   判定用「眼睛所在方块有流体」——比 isInWater() 更准
        //   （浮在水面、脚在水里眼在水上等状态也对）。
        boolean inWater = false;
        if (mc.player != null && mc.level != null) {
            var eyeBlock = net.minecraft.core.BlockPos.containing(mc.player.getEyePosition());
            inWater = !mc.level.getFluidState(eyeBlock).isEmpty();
        }
        final boolean noDepth = throughOn || inWater;
        // 诊断：每次启动后第一次在水里画轮廓时打一行（排查「水中不显示」用）
        if (inWater && !WATER_LOGGED) {
            WATER_LOGGED = true;
            System.out.println("[sanr 轮廓] 水中生效：noDepth=" + noDepth
                + " 穿透=" + throughOn + " edges=" + (edges != null));
        }

        if (edges != null) {
            // ★ 异形：沿【真实外露边】画 —— 每条边沿「中点指向远离中心」的
            //   角平分方向外扩，层与层平行。内部共享边不会出现，跟原版一致。
            for (double[] e : edges) {
                double x1 = e[0], y1 = e[1], z1 = e[2], x2 = e[3], y2 = e[4], z2 = e[5];
                // 渐变：两端按本地坐标取色（双色看高度、彩虹看空间位置）
                if (useGrad) {
                    boolean rb = this.gRainbow;
                    double t1 = rb ? clamp01((x1 + y1 + z1) / 3.0) : clamp01(y1);
                    double t2 = rb ? clamp01((x2 + y2 + z2) / 3.0) : clamp01(y2);
                    gradColor(t1, this.gradEdgeA);
                    gradColor(t2, this.gradEdgeB);
                }
                final int baseAlphaA = this.gradEdgeA.a;
                final int baseAlphaB = this.gradEdgeB.a;
                double mx = (x1 + x2) * 0.5, my = (y1 + y2) * 0.5, mz = (z1 + z2) * 0.5;
                // 边沿哪个轴
                int axis = (x1 != x2) ? 0 : ((y1 != y2) ? 1 : 2);
                // 两个垂直轴的外扩方向符号（中点在中心哪侧就往哪侧扩）
                double ox0 = 0, oy0 = 0, oz0 = 0;
                if (axis == 0) {
                    oy0 = (my >= ecy) ? K : -K;
                    oz0 = (mz >= ecz) ? K : -K;
                }
                else if (axis == 1) {
                    ox0 = (mx >= ecx) ? K : -K;
                    oz0 = (mz >= ecz) ? K : -K;
                }
                else {
                    ox0 = (mx >= ecx) ? K : -K;
                    oy0 = (my >= ecy) ? K : -K;
                }
                for (int i = 0; i < layers; i++) {
                    double d = i * step;
                    // ★ 每层只算一次 6 个方向的外扩量（原来 12 条边 × 3 次 trim 调用）
                    double dK = d * K;
                    double pX = this.solidDir[0] ? 0 : dK, nX = this.solidDir[1] ? 0 : -dK;
                    double pY = this.solidDir[2] ? 0 : dK, nY = this.solidDir[3] ? 0 : -dK;
                    double pZ = this.solidDir[4] ? 0 : dK, nZ = this.solidDir[5] ? 0 : -dK;

                    // 深度模式下：贴墙的轴不外扩（线贴面画，后画时赢同深度的墙面）
                    double ox, oy, oz;
                    if (noDepth) {
                        ox = ox0 * d;
                        oy = oy0 * d;
                        oz = oz0 * d;
                    }
                    else {
                        ox = ox0 > 0 ? pX : (ox0 < 0 ? nX : 0);
                        oy = oy0 > 0 ? pY : (oy0 < 0 ? nY : 0);
                        oz = oz0 > 0 ? pZ : (oz0 < 0 ? nZ : 0);
                    }
                    double ax = px + x1 + ox, ay = py + y1 + oy, az = pz + z1 + oz;
                    double bx = px + x2 + ox, by = py + y2 + oy, bz = pz + z2 + oz;
                    if (useGrad) {
                        if (glowOn) {
                            double fade = 1.0 - 0.7 * (i / (double) Math.max(1, layers - 1));
                            this.gradEdgeA.a = (int) (baseAlphaA * fade);
                            this.gradEdgeB.a = (int) (baseAlphaB * fade);
                        }
                        if (noDepth) {
                            event.renderer.line(ax, ay, az, bx, by, bz,
                                this.gradEdgeA, this.gradEdgeB);
                        }
                        else {
                            event.depthRenderer.line(ax, ay, az, bx, by, bz,
                                this.gradEdgeA, this.gradEdgeB);
                        }
                    }
                    else if (noDepth) {
                        event.renderer.line(ax, ay, az, bx, by, bz, color);
                    }
                    else {
                        event.depthRenderer.line(ax, ay, az, bx, by, bz, color);
                    }
                }
            }
        }
        else {
            // 单方块（完整方块 / 门床合并框）：12 边表 × layers，角平分外扩
            for (AABB part : parts) {
                // 8 个角点写进复用数组（不再每帧 new 6 个 double[] + 1 个 int[][]）
                fillCorners(pos, part);

                // 渐变：给 8 个角点各算一个颜色，12 条边直接取两端色交给 GPU 插值
                if (useGrad) {
                    double minX = px + part.minX;
                    double minY = py + part.minY;
                    double minZ = pz + part.minZ;
                    double hX = Math.max(1e-4, part.maxX - part.minX);
                    double hY = Math.max(1e-4, part.maxY - part.minY);
                    double hZ = Math.max(1e-4, part.maxZ - part.minZ);
                    boolean rb = this.gRainbow;
                    for (int c = 0; c < 8; c++) {
                        double yn = clamp01((cy[c] - minY) / hY);
                        double t = rb
                            ? clamp01(((cx[c] - minX) / hX + yn
                                     + (cz[c] - minZ) / hZ) / 3.0)
                            : yn;
                        gradColor(t, this.gradCorner[c]);
                    }
                }

                for (int i = 0; i < layers; i++) {
                    double d = i * step;
                    double fade = glowOn
                        ? 1.0 - 0.7 * (i / (double) Math.max(1, layers - 1)) : 1.0;

                    // ★ 每层只算一次 6 个方向的外扩量（原来 12 条边 × 3 次 trim 调用）
                    double dK = d * K;
                    double pX = this.solidDir[0] ? 0 : dK, nX = this.solidDir[1] ? 0 : -dK;
                    double pY = this.solidDir[2] ? 0 : dK, nY = this.solidDir[3] ? 0 : -dK;
                    double pZ = this.solidDir[4] ? 0 : dK, nZ = this.solidDir[5] ? 0 : -dK;

                    for (int e = 0; e < EDGE_COUNT; e++) {
                        int a = EDGE_A[e], b = EDGE_B[e];
                        double ox, oy, oz;
                        if (noDepth) {
                            ox = OFF_X[e] * d;
                            oy = OFF_Y[e] * d;
                            oz = OFF_Z[e] * d;
                        }
                        else {
                            // 深度模式下：贴墙的轴不外扩（线贴面画，后画时赢同深度的墙面）
                            double fx = OFF_X[e], fy = OFF_Y[e], fz = OFF_Z[e];
                            ox = fx > 0 ? pX : (fx < 0 ? nX : 0);
                            oy = fy > 0 ? pY : (fy < 0 ? nY : 0);
                            oz = fz > 0 ? pZ : (fz < 0 ? nZ : 0);
                        }

                        double ax = cx[a] + ox, ay = cy[a] + oy, az = cz[a] + oz;
                        double bx = cx[b] + ox, by = cy[b] + oy, bz = cz[b] + oz;

                        if (useGrad) {
                            Color c1 = this.gradCorner[a], c2 = this.gradCorner[b];
                            if (glowOn) {
                                this.gradTmpA.set(c1.r, c1.g, c1.b, (int) (c1.a * fade));
                                this.gradTmpB.set(c2.r, c2.g, c2.b, (int) (c2.a * fade));
                                c1 = this.gradTmpA;
                                c2 = this.gradTmpB;
                            }
                            if (noDepth) {
                                event.renderer.line(ax, ay, az, bx, by, bz, c1, c2);
                            }
                            else {
                                event.depthRenderer.line(ax, ay, az, bx, by, bz, c1, c2);
                            }
                        }
                        else if (noDepth) {
                            event.renderer.line(ax, ay, az, bx, by, bz, color);
                        }
                        else {
                            event.depthRenderer.line(ax, ay, az, bx, by, bz, color);
                        }
                    }
                }
            }
        }

        if (wantDebug) {
            System.out.println("[sanr 轮廓] 层数=" + layers + " 每层线数=" + EDGE_COUNT
                + " 穿透=" + throughOn + " 像素线宽=" + pixelOn);
        }
    }

    /**
     * 把方块框的 8 个角点填进复用数组。
     *
     * <p>顶点编号规则：bit0 = X、bit1 = Y、bit2 = Z，0 = min、1 = max。
     * 这样 EDGE_A / EDGE_B 里的索引对就能一眼看出是哪条边。
     */
    private void fillCorners(BlockPos pos, AABB box) {
        double x1 = pos.getX() + box.minX, x2 = pos.getX() + box.maxX;
        double y1 = pos.getY() + box.minY, y2 = pos.getY() + box.maxY;
        double z1 = pos.getZ() + box.minZ, z2 = pos.getZ() + box.maxZ;

        cx[0] = x1; cx[1] = x2; cx[2] = x1; cx[3] = x2;
        cx[4] = x1; cx[5] = x2; cx[6] = x1; cx[7] = x2;

        cy[0] = y1; cy[1] = y1; cy[2] = y2; cy[3] = y2;
        cy[4] = y1; cy[5] = y1; cy[6] = y2; cy[7] = y2;

        cz[0] = z1; cz[1] = z1; cz[2] = z1; cz[3] = z1;
        cz[4] = z2; cz[5] = z2; cz[6] = z2; cz[7] = z2;
    }

    /**
     * 方块是否在相机前方（背面剔除用）。
     *
     * <p>用「视线方向 · 指向方块」判断：点积为负说明在身后。
     * 阈值留了 -0.25 的余量，避免在视野边缘来回闪。
     * 出错一律返回 true（宁可不省，也不能把该画的漏掉）。
     */
    private boolean isInFront(BlockPos pos, AABB box) {
        try {
            if (mc.player == null) return true;
            var eye = mc.player.getEyePosition();
            double dx = pos.getX() + (box.minX + box.maxX) * 0.5 - eye.x;
            double dy = pos.getY() + (box.minY + box.maxY) * 0.5 - eye.y;
            double dz = pos.getZ() + (box.minZ + box.maxZ) * 0.5 - eye.z;

            var look = mc.player.getViewVector(1.0f);
            double dot = dx * look.x + dy * look.y + dz * look.z;
            double len = Math.sqrt(dx * dx + dy * dy + dz * dz);

            return dot > -0.25 * len;
        }
        catch (Throwable t) {
            return true;
        }
    }
}
