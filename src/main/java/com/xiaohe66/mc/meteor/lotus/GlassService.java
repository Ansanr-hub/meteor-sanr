/*
 * sanr：液态玻璃（真毛玻璃）—— 移植自 ReGlass 的渲染架构
 *
 * ============================================================================
 *  为什么重写
 * ============================================================================
 *  旧版的做法是：
 *    1) copyTextureToTexture 抓一份主画面
 *    2) 跑一个 PostChain 做高斯模糊
 *    3) 用 graphics.blit 把模糊图裁成圆角的形状贴回 HUD
 *
 *  问题出在第 3 步：blit 是「贴图 + UV 矩形」，圆角只能靠"逐行贴、每行算宽度"
 *  去逼近 —— 台阶感明显（放大 K 倍也只是把台阶变小），而且主体和圆角区是两段
 *  分开画的，交界处纹理对不上（用户截图里的接缝）。
 *
 *  ReGlass 的做法完全不同，也是这里照搬的核心：
 *    · 不再"贴图"，而是**一个全屏 pass**，在 fragment shader 里：
 *        - 用 sdgBox 解析地算出圆角矩形的 SDF（距离 + 法线）→ 天然抗锯齿，没有台阶
 *        - 用 SDF 法线算折射偏移，从模糊纹理里**折射取色** → 真正的液态玻璃
 *        - 加菲涅尔边缘光 + 高光 + 投影
 *    · 方框列表每帧从 Java 侧通过 uniform buffer 传给 shader
 *    · 方框之外直接输出原画面 → 等于没动过
 *
 *  关键：**不用 PostChain**。
 *  PostChain.process() 一帧只能调一次（内部是环形缓冲 + GPU fence，重复调用会
 *  "Cannot wait on a fence for the current submit" 直接崩），而且它的 uniform
 *  是 JSON 里写死的、没有动态接口。所以这里和 ReGlass 一样：自己建
 *  RenderPipeline + RenderPass，直接 drawIndexed 画一个全屏四边形。
 *
 * ============================================================================
 *  坐标系（踩过坑，写清楚）
 * ============================================================================
 *  · Java 侧收到的是 **GUI 逻辑坐标**（受 GUI Scale 影响，比如 854×480）
 *  · shader 里用的是 **帧缓冲物理像素**（比如 1920×1079），而且 y 轴朝上
 *    → 转换： px = x * guiScale， pyFB = fbH - y2 * guiScale
 */
package com.xiaohe66.mc.meteor.lotus;

import com.mojang.blaze3d.GpuFormat;
import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.pipeline.BindGroupLayout;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.CompiledRenderPipeline;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import meteordevelopment.meteorclient.MeteorClient;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public final class GlassService {

    // ---------------------------------------------------------------- 常量

    /** 一帧最多几个玻璃方框（和 shader 里的 MAX_WIDGETS 必须一致） */
    public static final int MAX_WIDGETS = 64;

    private static final int MAX_RADIUS = 64;

    /** WidgetInfo UBO 大小：float Count + 7 组 vec4[64]（std140：Count 后面补齐到 16） */
    private static final int WIDGET_INFO_SIZE = 16 + MAX_WIDGETS * 16 * 7;

    /** 模糊参数 UBO：vec4 Params + float Weights[65]（每项 std140 占 16 字节） */
    private static final int BLUR_CONFIG_SIZE = 16 + (MAX_RADIUS + 1) * 16;

    private static final Identifier VS_BLIT =
        Identifier.fromNamespaceAndPath("sanr", "core/blit_fullscreen");
    private static final Identifier FS_BLUR =
        Identifier.fromNamespaceAndPath("sanr", "program/blur");
    private static final Identifier FS_GLASS =
        Identifier.fromNamespaceAndPath("sanr", "program/glass");

    // ---------------------------------------------------------------- 方框

    /**
     * 一个玻璃方框。字段默认值取自 ReGlass 的默认外观参数
     * （折射厚度 / 折射率 / 色散 / 菲涅尔 / 高光 / 投影）。
     */
    private static final java.util.Set<Integer> GLASS_RADIUS_LOG =
        java.util.Collections.synchronizedSet(new java.util.HashSet<>());

    public static final class Widget {
        public float x1, y1, x2, y2;      // GUI 逻辑坐标
        public float radius;              // 圆角（GUI 逻辑像素）

        public float tintR, tintG, tintB, tintA;

        public float refThickness = 13.15f;
        public float refFactor = 1.4f;
        public float refDispersion = 7.0f;
        public float refFresnelRange = 39.71f;
        public float refFresnelHardness = 20.0f;
        public float refFresnelFactor = 20.0f;

        public float glareRange = 30.0f;
        public float glareHardness = 20.0f;

        public float shadowExpand = 18.2f;
        public float shadowFactor = 0.208f;
        public float shadowOffsetX = 0.0f;
        public float shadowOffsetY = 2.0f;
        public float shadowR, shadowG, shadowB, shadowA = 1.0f;

        /** 登记这个框的模块（beginFrame 的 owner）—— 去重时**只认同一个模块**的框，
         *  避免两个碰巧挨得近的不同模块（灵动岛 + 背包 + 别的 GUI 背包）被误合并。 */
        public Object owner;
    }

    private static final List<Widget> WIDGETS = new ArrayList<>();

    /** 最近一次 beginFrame 的 owner —— addWidget 写进 Widget.owner。 */
    private static Object currentOwner = null;

    // ★ 本帧投递次数（每调一次 beginFrame +1，含同帧重复投递）—— 用来区分
    //   「第几次 flush」：实测第 1 次 flush 画的玻璃不显示，第 2 次及以后才显示。
    //   判据用「次数」而非「模块个数」：单模块一帧也投两次（preGui+postGui），
    //   第 2 次就是 postGui，照样能画；不会因为只有一个模块而永远不显示。
    private static int submissionCount = 0;

    // ★DEBUG：统计每帧实际投递了几次（确认 HUD 场景到底投 1 次还是 2 次）
    private static long dbgLastStamp = 0L;
    private static int dbgSubMax = 0;
    private static int dbgOwners = 0;

    /** 本帧要用的模糊半径（像素），由模块在收集阶段设置 */
    private static int blurRadius = 8;

    /** 连续失败 N 次就自动停用，避免刷屏 / 刷崩溃日志 */
    private static int fails = 0;
    private static boolean disabled = false;

    // ★DEBUG：临时把玻璃 pass 强制「全分辨率 + 直接画主画面 + 不裁剪（全屏）」，
    //   用来隔离「半分辨率放大 / scissor」会不会把输出吃掉。定位完删掉。
    private static final boolean DBG_FORCE_FULL = false;
    private static boolean dbgDrawGlassEntered = false;
    private static boolean dbgDrawGlassDone = false;
    private static Boolean dbgLastScreenOpenLogged = null;   // ★DEBUG：screenOpen 状态变化时打一次

    /** 上一次日志里报的方框数 —— 只在数量变化时打印（见 drawGlass 末尾） */
    private static int lastLoggedCount = -1;

    /** 上一次对外报告的可用状态 —— 只在「状态变化」时打日志 */
    private static Boolean lastReportedUsable = null;



    // ---------------------------------------------------------------- GPU 资源

    private static RenderPipeline blurPipeline;
    private static RenderPipeline glassPipeline;

    private static GpuBuffer samplerInfoUbo;
    /** 模糊专用的 SamplerInfo —— 模糊跑在半分辨率上，得按它自己的尺寸算步长 */
    private static GpuBuffer blurSamplerInfoUbo;
    /** 放大复用：OutSize = 主画面尺寸（blur.fsh 靠它算 uv）。 */
    private static GpuBuffer copyInfoUbo;
    /** 放大复用：Params=(0,0,0) + Weights[0]=1 → blur.fsh 退化成 1 次采样的纯拷贝。 */
    private static GpuBuffer copyConfigUbo;
    /**
     * ★★★ 每个模块一块独立的 WidgetInfo UBO —— **绝不能共用**。
     *
     * <p>26.2 的 draw 是帧末统一提交的。两块玻璃若共用同一块 UBO，
     * 第二个模块写入的方框会覆盖第一个模块的，GPU 真正执行时**两个 draw
     * 都读到「最后一次写入」的方框** → 两块玻璃叠到同一个位置，
     * 另一块什么都没画。表现就是「同屏只能显示一个」（已用紫红染色实锤：
     * 背包变紫、岛不变，因为两个 pass 都画到了最后写入的背包框）。
     */
    private static final GpuBuffer[] widgetUbo = new GpuBuffer[4];
    private static final long[] widgetHash = new long[4];
    private static final int[] widgetTick = new int[4];
    private static final java.util.Map<Object, Integer> widgetSlot =
        new java.util.IdentityHashMap<>();
    private static int widgetNextSlot = 0;
    /** 当前 flush 的模块占用的 UBO 槽位（uploadWidgets / drawGlass 共用）。 */
    private static int curOwnerSlot = 0;
    private static GpuBuffer blurConfigXUbo;
    private static GpuBuffer blurConfigYUbo;

    private static GpuTexture liveBackdrop;
    private static GpuTextureView liveBackdropView;
    private static GpuTexture blurTemp;
    private static GpuTextureView blurTempView;
    private static GpuTexture blurred;

    /** 半分辨率玻璃缓冲（2026-10-17 性能）：玻璃 pass 画在这里，再放大贴回主画面。 */
    /** ★ 每个模块一套半分辨率缓冲 —— 和 WidgetInfo 一样**绝不能共用**，
     *  否则两个模块同帧写同一张小图会互相擦除（「同屏只能显示一个」的另一半原因）。 */
    private static final GpuTexture[] glassLow = new GpuTexture[4];
    private static final GpuTextureView[] glassLowView = new GpuTextureView[4];
    private static GpuTextureView blurredView;

    /**
     * 「当前画面」（含本帧已经画好的其他玻璃）——
     * 玻璃 pass 的**输出底图**用它，好让先前画的那块玻璃保留下来。
     *
     * <p>和 {@link #liveBackdrop} 的区别：
     * <ul>
     *   <li>{@code liveBackdrop} = 本帧**干净**的世界画面 →
     *       只用来算模糊图（模糊必须基于干净画面，否则"糊上再糊"）</li>
     * </ul>
     */

    private static int texW = -1;
    private static int texH = -1;

    /**
     * 模糊纹理的尺寸 = 主画面的**一半**。
     *
     * <h2>为什么可以用半分辨率</h2>
     * 玻璃看到的内容本来就是模糊的 —— 半分辨率再双线性放大回去，
     * 画面上分辨不出差别，但**采样数直接降到 1/4**（这是全屏 pass 里最贵的一步）。
     *
     * <p>玻璃 pass 采样它时用的是全分辨率归一化的 uv（{@code uv = coord / inSize}），
     * 采样器自动做双线性放大，所以 shader 那边一行都不用改。
     */
    private static int blurW = -1;
    private static int blurH = -1;

    /** 建这两张模糊纹理时用的降采样倍率 —— 倍率变了要重建 */
    private static int texBlurDiv = -1;

    /**
     * 本帧要用的模糊降采样倍率（1 / 2 / 4）。
     *
     * <p>{@code 0} = 本帧还没有模块设置过 → 用默认的 {@link #DEFAULT_BLUR_DIV}。
     * 每个模块在登记前调 {@link #setBlurDivisor(int)}，同帧取**最省的那个**
     * —— 因为整帧只算一份模糊图，两块玻璃共用。
     */
    private static int frameBlurDiv = 0;

    /** 默认降采样倍率：1/2（玻璃本来就糊，半分辨率看不出差别，采样数却降到 1/4） */
    private static final int DEFAULT_BLUR_DIV = 2;

    private static int effectiveBlurDiv() {
        int d = frameBlurDiv > 0 ? frameBlurDiv : DEFAULT_BLUR_DIV;
        return d < 1 ? 1 : (d > 8 ? 8 : d);
    }

    // ---- 玻璃 pass 的裁剪框（物理像素，坐标和 GUI 一致：y 向下）----
    private static int scissorX, scissorY, scissorW, scissorH;

    /** 裁剪框只报一次（帮用户确认优化真的生效了） */
    private static boolean scissorLogged = false;

    /** 诊断用：算裁剪框时用的方框 GUI 坐标，日志里打出来方便对账 */
    private static float dbgMinX, dbgMinY, dbgMaxX, dbgMaxY;

    /**
     * 裁剪总开关 —— **已移除**（2026-10-19）。
     *
     * <p>裁剪是「玻璃只写自己那块区域」的保证。任一模块关掉裁剪，它的玻璃 pass
     * 就会写满全屏，把同帧其它模块画好的玻璃整个覆盖掉 → 「同时只能显示一块玻璃」。
     * 所以改为无条件开启，不再暴露。
     */

    /**
     * 外扩量（物理像素）。
     *
     * <p>玻璃里唯一向外扩散的是**投影**：{@code exp(-|d|/expand)}，
     * expand≈18，3 倍距离后基本看不见 → 约 55 像素。
     * 取 96 是留足余量，宁可多算一点也不能把投影切成直线。
     */
    /** 裁剪区外扩像素（框 + PAD 之外的区域**完全不写**，保持当前画面）。
     *  ★ 2026-10-17：原来 96 太宽 —— 框外那一大片被写成 liveBackdrop，
     *    而隔帧模糊之后它就是「上一帧的世界」，比 GUI 慢一帧 → 移动时闪烁。
     *    投影衰减半径已砍到约 9px，PAD 20 足够画出投影。 */
    private static final float SCISSOR_PAD = 20f;

    /** 调试日志总开关（tint/rect/探针每帧刷屏）—— 排查时临时改 true。 */
    // ★★★ 必须是 false！排查时临时开 true 会每帧打 [flush]/[rect]/[tint] 等日志，
    //   每秒几百行 System.out 同步刷盘 → 渲染线程周期性卡顿、掉帧（用户实测掉 400 帧的元凶之一）。
    private static final boolean DEBUG = false;
    /** 一次性像素回读（排查「底图是不是黑的」）—— 与 DEBUG 分开，避免逐帧刷日志 */
    private static final boolean DBG_PIX = true;

    /** 本帧所有玻璃框的包围盒（fb 坐标，y 从底）：{x0, y0, x1, y1}。
     *  由 flush 在画之前算好，供 blur pass 裁剪用（2026-10-17 性能优化）。 */
    private static int[] frameBB = null;

    /** 算出本次所有方框的包围盒（含 SCISSOR_PAD），fb 坐标 y 从底。失败返回 null。 */
    private static int[] computeBounds(int w, int h, float scale) {
        if (WIDGETS.isEmpty()) return null;
        float minX = Float.MAX_VALUE, minY = Float.MAX_VALUE;
        float maxX = -Float.MAX_VALUE, maxY = -Float.MAX_VALUE;
        for (Widget g : WIDGETS) {
            minX = Math.min(minX, g.x1);
            maxX = Math.max(maxX, g.x2);
            minY = Math.min(minY, g.y1);
            maxY = Math.max(maxY, g.y2);
        }
        int x0 = (int) Math.floor(minX * scale - SCISSOR_PAD);
        int y0 = (int) Math.floor(h - (maxY * scale + SCISSOR_PAD));
        int x1 = (int) Math.ceil(maxX * scale + SCISSOR_PAD);
        int y1 = (int) Math.ceil(h - (minY * scale - SCISSOR_PAD));
        x0 = Math.max(0, x0); y0 = Math.max(0, y0);
        x1 = Math.min(w, x1); y1 = Math.min(h, y1);
        if (x1 <= x0 || y1 <= y0) return null;
        return new int[]{x0, y0, x1, y1};
    }

    /**
     * 算出「所有方框并集 + 外扩」的裁剪框。
     *
     * <p>为什么能这么裁：玻璃 pass 的输出在方框外**本来就等于底图**（等于没画），
     * 所以只画包围盒内、范围外保持原样，**画面完全一致**，省掉的是纯浪费的全屏计算。
     *
     * <p>★ 坐标系：{@code enableScissor} 用的是和 GUI 一致的「y 向下」坐标
     * —— javap 实测 {@code GuiRenderer.enableScissor} 直接传 {@code rect.top()*guiScale}，
     * 没有 {@code height - y} 这种翻转。所以这里也**不翻转**。
     *
     * @return false = 没有方框 / 裁出来是空的，调用方就别开 scissor（照样能画，只是慢）
     */
    private static boolean computeScissor(int fbW, int fbH, float scale) {
        if (WIDGETS.isEmpty()) return false;

        float minX = Float.MAX_VALUE, minY = Float.MAX_VALUE;
        float maxX = -Float.MAX_VALUE, maxY = -Float.MAX_VALUE;

        for (Widget wg : WIDGETS) {
            if (wg.x1 < minX) minX = wg.x1;
            if (wg.y1 < minY) minY = wg.y1;
            if (wg.x2 > maxX) maxX = wg.x2;
            if (wg.y2 > maxY) maxY = wg.y2;
        }

        int sx = (int) Math.floor(minX * scale - SCISSOR_PAD);
        int ex = (int) Math.ceil(maxX * scale + SCISSOR_PAD);

        // ★★ Y 必须翻转（踩过，18:11 的日志是铁证）
        //
        //   GUI 的 y 是**从屏幕顶部往下**算的（方框 y=157 就是上往下 157），
        //   而 scissor 的 y 是**从底部往上**算的 —— 因为 MC 在 Vulkan 下用了
        //   负视口高度，framebuffer 的 y 朝上（这也正是 shader 里
        //   gl_FragCoord.y 朝上的原因，我们算方框物理坐标时就是这么假设的）。
        //
        //   不翻转时：方框实际在 y 299~451，却把 scissor 开到 532~876 ——
        //   两块区域**完全不重叠** → 玻璃被裁到空白处 → 表现就是"玻璃没了"。
        int sy = (int) Math.floor(fbH - (maxY * scale + SCISSOR_PAD));
        int ey = (int) Math.ceil(fbH - (minY * scale - SCISSOR_PAD));

        // 必须夹到渲染区域内 —— enableScissor 越界会直接抛 IllegalArgumentException
        if (sx < 0) sx = 0;
        if (sy < 0) sy = 0;
        if (ex > fbW) ex = fbW;
        if (ey > fbH) ey = fbH;

        if (ex <= sx || ey <= sy) return false;

        scissorX = sx;
        scissorY = sy;
        scissorW = ex - sx;
        scissorH = ey - sy;
        dbgMinX = minX; dbgMinY = minY; dbgMaxX = maxX; dbgMaxY = maxY;
        return true;
    }

    /** 本帧的令牌 —— 用 {@code event.graphics}（Meteor 每帧 new 一个，可靠见 beginFrame 注释） */
    private static Object curFrameKey = null;

    /** 本帧的「干净画面 + 模糊图」是否已算好 —— 同帧多个模块共用一份 */
    private static boolean blurReady = false;

    /**
     * 本帧是否已把「干净世界」拷进 liveBackdrop。
     *
     * <p>★★ 2026-10-19：必须**每帧只拷一次**。
     * 若每个模块 flush 都重拷，第二个模块拿到的底图里已经含第一个模块画好的玻璃
     * → 两块玻璃互相污染、互相覆盖 → 表现为「同时只能显示一块」。
     * 在 {@link #beginFrame} 的新帧分支清零。
     */
    private static boolean capturedThisFrame = false;

    /** 玻璃是否跑半分辨率（性能档）：true=像素量÷4 但内容会多一次降采样+放大插值，
     *  表现为玻璃偏糊、里面的细线/小字轻微抖动；false=全分辨率（清晰）。默认清晰。 */
    public static boolean halfRes = false;

    /**
     * 全局唯一的「半分辨率」开关来源（灵动岛的「半分辨率(性能)」赋值到这里）。
     *
     * <p>★ 为什么必须是全局唯一、不能让每个模块各设各的：
     * 多个玻璃模块写的是**同一张主画面**，但半/全分辨率的写法不同
     * （全分辨率=直画主画面；半分辨率=先画到 glassLow 小缓冲再放大贴回主画面）。
     * 一旦混用，两者在同一帧里用**不同的写入方式**操作同一目标 → 互相覆盖
     * （症状：灵动岛玻璃一显示背包玻璃就被抹掉 / 背包背景变成「某地方的放大」）。
     * 用户原话：「一个半分不行，要不全关要不全开」。
     */
    public static java.util.function.BooleanSupplier halfResSource = () -> false;

    /** 各模块 flush 前调用：把全局唯一开关的值同步进 halfRes。 */
    public static void syncHalfRes() {
        halfRes = halfResSource.getAsBoolean();
    }

    /**
     * ★ 全局唯一的「液态玻璃精度」（模糊降采样倍率）。
     *
     * <p>和 halfRes 同理：两个模块共用同一份模糊图，div 必须**跨帧稳定**。
     * 旧版「本帧第一个模块说了算」在两个模块渲染顺序翻转时会 1↔4 跳，
     * `ensureTextures` 每帧重建 blurTemp/blurred → 卡顿（用户报「开液态瞬间卡一下」）。
     */
    public static java.util.function.IntSupplier blurDivSource = null;

    /** 模糊隔帧计数：偶数帧重算模糊，奇数帧复用（2026-10-17 性能）。 */
    private static int blurParity = 0;

    /**
     * 方框数保护线。正常最多 2~3 个（背包 1 + 灵动岛 1）。
     *
     * <p>万一帧令牌又失效导致方框累积，到这条线就强制清空 ——
     * 宁可少画一帧，也不能重演「累积到 64 上限把后来的模块全挡掉」那个 bug。
     */
    private static final int SANE_MAX_WIDGETS = 16;

    private GlassService() {}

    // ================================================================
    //  收集阶段（模块在自己的渲染回调里调用）
    // ================================================================

    /**
     * 新的一帧开始 —— 模块在登记方框**之前**调用一次。
     *
     * <h2>frameKey 传什么</h2>
     * 传 {@code event.graphics}（{@code GuiGraphicsExtractor}）。
     *
     * <p>⚠️ **别传 {@code event} 本身**：{@code Render2DEvent} 是**单例**
     * （它有个 {@code static final INSTANCE}，{@code get(...)} 每次返回同一个对象），
     * 拿它当帧令牌会永远"同一帧"，清理永远不执行 —— 这个坑已经踩过一次：
     * 方框列表每帧累积，3 秒撑满 64 上限，后登记的模块被拒。
     *
     * <p>而 {@code event.graphics} 是 Meteor 在 {@code meteor$render2D} 里
     * **每帧 new 出来的**（javap 实测字节码里有 {@code new GuiGraphicsExtractor}），
     * 拿它当帧令牌是可靠的。
     *
     * @param frameKey 本帧的标识，同一帧内所有模块必须传同一个
     * @param owner   调用方模块（传 {@code this}）。**必须传**：
     *                同帧去重是按「帧 × 模块」做的 —— 同一个模块的第二次投递
     *                才跳过；同帧里的另一个模块要放行（两块玻璃都要画）。
     */
    public static boolean beginFrame(Object frameKey, Object owner) {
        if (frameKey == null) return false;

        // ★★ 帧判据用 Minecraft.getFrameTimeNs() —— 它由 MC 每帧统一更新一次，
        //   同帧内的多次调用**必然拿到同一个值**，跨帧必然不同。
        //
        //   之前用「System.nanoTime() + 8ms 阈值」，两头都撞：
        //     · 同帧第二次触发间隔 ~0.05ms → 判定同帧（对）
        //     · 但 120fps 跨帧间隔只有 8.3ms → 8ms 阈值也会误判（错）
        //   时间长度根本不是可靠的帧身份，必须用帧自身的标识。
        long frameStamp = 0L;
        try {
            Minecraft mc = Minecraft.getInstance();
            if (mc != null) frameStamp = mc.getFrameTimeNs();
        }
        catch (Throwable ignored) {
        }
        // 拿不到就退回单调递增的计数器，行为退化成「每次调用都算新帧」（= 旧行为，安全）
        if (frameStamp == 0L) frameStamp = ++manualFrameCounter;

        if (frameStamp == lastFrameStamp) {
            // ★ 同一帧内 Meteor 投了两次 Render2DEvent（render$preGui / render$postGui），
            //   每个模块因此都会被叫两次。
            //
            //   ★★ 去重粒度是「帧 × 模块」：**每个模块每帧画一次**。
            //   （曾经只按「帧」去重：同帧里第二个模块永远被当成重复投递跳过，
            //     两个模块一起开时后跑的那个玻璃永远不画 —— 用户报「失效」。
            //     而用单个 lastOwner 变量也不行：A,B,A,B 的调用序列里 owner 总在
            //     交替变化，会全部放行 → 每帧画两遍 → 玻璃叠玻璃地闪。）
            // ★ 本帧又一次投递：计数 +1（任何 preGui/postGui 都算，含下面去重 return 的那次）。
            //   这是「跳过第 1 次 flush、画第 2 次」的判据来源。
            submissionCount++;
            // ★★ 2026-10-18 关键修复（「只能显示一个」根因）：
            //   这里**必须先更新 currentOwner**，即使本模块本帧已经画过。
            //   旧代码在 contains(owner) 时直接 return，currentOwner 还停留在
            //   「上一个模块」身上 → 紧接着的 addWidget 把框记到别人名下
            //   （日志铁证：ItemDisplay own=2 —— 岛和背包的框都记成了 ItemDisplay）
            //   → 另一个模块 flush 找不到自己的框 / 被裁进别人的包围盒 → 只剩一块玻璃。
            currentOwner = owner;
            if (frameDrawnOwners.contains(owner)) {
                return false;   // 本模块本帧已画过：调用方跳过 addWidget/flush
            }
            // 本帧里这个模块的第一次：放行绘制，但**不重置帧级状态**——
            // blurReady 保持（复用本帧已算好的模糊图）、WIDGETS 本来已空、
            // frameBlurDiv 保持取 max 的结果。
            frameDrawnOwners.add(owner);
            // ★ 同一帧的第二次投递（postGui）：从这一刻起允许"帧末统一画"
            curFrameKey = frameKey;
            return true;
        }

        lastFrameStamp = frameStamp;
        submissionCount = 1;   // 本帧第 1 次投递
        currentOwner = owner;
        // 上一帧实际有几个模块画了玻璃 —— 用于决定本帧是否能用半分辨率
        lastFrameOwnerCount = frameDrawnOwners.size();
        frameDrawnOwners.clear();
        frameDrawnOwners.add(owner);
        capturedThisFrame = false;   // ★ 新帧：允许第一个 flush 重新采集「干净世界」
        // ★ 新帧的第一次投递（preGui）：只登记方框，不画
        frameFlushed = false;
        // ★ 把上一帧登记的框收进 PENDING —— 本帧第一个 flush 时统一画掉
        if (!WIDGETS.isEmpty()) {
            PENDING.clear();
            PENDING.addAll(WIDGETS);
        }
        curFrameKey = frameKey;
        // ★ 不再每帧重置 blurReady —— 模糊图跨帧复用（隔帧重算，见 flush）
        WIDGETS.clear();
        frameBlurDiv = 0;   // 本帧的模糊倍率重新收集（模块在登记前各自设置）
        return true;
    }

    /** 本帧是否已经画过 —— 每帧只画一次。 */
    private static boolean frameFlushed = false;

    /** 上一帧登记的方框 —— 本帧第一个 flush 时一次性画完（延迟一帧，16ms 不可见）。
     *  为什么延迟：实测"帧内第一个 flush 画的玻璃永远不显示"，
     *  而"第二个及以后"永远正常 —— 干脆"先收集、下一帧统一画一次"。 */
    private static final List<Widget> PENDING = new ArrayList<>();

    /** 本帧已经画过（走过 beginFrame 放行）的模块集合 —— 「帧 × 模块」去重的另一半。 */
    private static final Set<Object> frameDrawnOwners =
        Collections.newSetFromMap(new IdentityHashMap<>());

    /** 上一帧有几个模块在画玻璃（0/1/2…）。≥2 时禁用半分辨率，避免共享缓冲互相踩。 */
    private static int lastFrameOwnerCount = 0;

    /** 本帧的时间戳（来自 Minecraft.getFrameTimeNs()）—— 帧身份判据。 */
    private static long lastFrameStamp = 0L;

    /** getFrameTimeNs() 拿不到时的兜底计数器。 */
    private static long manualFrameCounter = 0L;

    // ---- 诊断计数（排查「玻璃不显示」用，稳定后删）----
    private static long DBG_DRAW = 0L, DBG_SKIP = 0L, DBG_LAST_MS = 0L;
    private static String DBG_LAST_TINT = "";
    private static String DBG_LAST_RECT = "";
    /** 上一次打过的「模块 → 框列表」（变化才打） */
    private static String dbgLastWidgetRects = "";
    /** 像素回读只做一次 */
    private static boolean dbgPixLogged = false;

    /** 一次性：把某个纹理的一个像素读回来打印（排查「底图是不是黑的」） */
    private static void dbgReadPixel(CommandEncoder ce, GpuTexture tex, String name, int x, int y) {
        try {
            GpuBuffer buf = RenderSystem.getDevice().createBuffer(() -> "sanr 像素回读",
                GpuBuffer.USAGE_MAP_READ | GpuBuffer.USAGE_COPY_DST, 64);
            ce.copyTextureToBuffer(tex, buf, 0L, () -> {
            }, 0, x, y, 1, 1);
            try (var map = buf.map(false, false)) {
                var bb = map.data();
                System.out.println("[sanr 像素] " + name + " @" + x + "," + y + " = ("
                    + (bb.get(0) & 0xFF) + "," + (bb.get(1) & 0xFF) + ","
                    + (bb.get(2) & 0xFF) + ")");
            }
            buf.close();
        }
        catch (Throwable t) {
            System.out.println("[sanr 像素] " + name + " 回读失败: " + t);
        }
    }
    // ★ 诊断：当前正在 drawGlass 的模块名 + 上次打印时间（定位「某块玻璃消失」）
    private static String dbgOwner = "?";
    private static long DBG_LAST_SCOPEMS = 0L;

    /** 每秒最多打一行：真画 / 假跳过 的累计值 + 当前方框位置（用于识别是哪个模块）。 */
    private static void reportDrawStats(String what) {
        if (!DEBUG) return;   // 探针日志也受总开关控制
        long now = System.currentTimeMillis();
        if (now - DBG_LAST_MS < 1000L) return;
        DBG_LAST_MS = now;
        String box = "无框";
        if (!WIDGETS.isEmpty()) {
            Widget w0 = WIDGETS.get(0);
            box = "框(" + (int) w0.x1 + "," + (int) w0.y1 + ")-("
                + (int) w0.x2 + "," + (int) w0.y2 + ")";
        }
        System.out.println("[sanr 液态玻璃][探针] " + what
            + " | 累计 真画=" + DBG_DRAW + " 假跳过=" + DBG_SKIP + " | " + box);
    }

    /**
     * 设置模糊降采样倍率（1 = 全分辨率最清晰，2 = 半分辨率，4 = 1/4 最快）。
     *
     * <p>模块在 {@link #beginFrame} 之后、{@link #addWidget} 之前调用。
     * 同一帧里多个模块都设的话，取**最省的那个** ——
     * 因为整帧只算一份模糊图，两块玻璃共用同一份。
     *
     * @param divisor 1 / 2 / 4 / 8（超出范围会被夹住）
     */
    public static void setBlurDivisor(int divisor) {
        // ★ 全局源优先（当下由灵动岛的「液态玻璃精度」提供）：
        //   保证 div 跨帧恒定，绝不因两个模块渲染顺序翻转而跳变 → 不会每帧重建模糊纹理。
        if (blurDivSource != null) {
            frameBlurDiv = Math.max(1, Math.min(8, blurDivSource.getAsInt()));
            return;
        }
        // 没有全局源时退回「本帧第一个模块说了算」（帧内不会翻转）
        if (frameBlurDiv == 0) frameBlurDiv = divisor;
    }
    /**
     * 玻璃能不能用。模块在画 REAL 之前问一次，false 就退回视觉模拟。
     *
     * <h2>★ 这里为什么只用 {@code !disabled}（踩过的坑）</h2>
     * 之前还加了「心跳」判断：靠「上一次 flush 成功的时间」，
     * 超过 3 秒没成功就判为不可用。
     *
     * <p>那套逻辑来自更早的架构（当时渲染由 {@code GlassPassMixin} 每帧驱动，
     * 心跳不会断）。后来改成<b>模块自己驱动渲染</b>之后它就变成了死锁：
     * <pre>
     *   有 3 秒没走到 REAL 分支（开着设置界面 / 灵动岛在通知态 / 背景被关掉）
     *     → 心跳过期 → isUsable() 返回 false
     *     → addWidget() 返回 null → 模块退回视觉模拟 → 不再调 flush()
     *     → 心跳永远不更新 → **永久卡在视觉模拟，再也回不来**
     * </pre>
     * 表现就是用户反馈的「real 和 fake 一样」。
     *
     * <p>现在只保留真正需要的兜底：{@code disabled}
     * —— 连续渲染失败 3 次才置位，那是真的有故障（管线建不起来 / GPU 报错）。
     */
    public static boolean isUsable() {
        boolean ok = !disabled;
        if (lastReportedUsable == null || lastReportedUsable.booleanValue() != ok) {
            lastReportedUsable = Boolean.valueOf(ok);
            System.out.println("[sanr 液态玻璃] 状态 → "
                + (ok ? "可用（真玻璃）" : "已停用（退回视觉模拟兜底）"));
        }
        return ok;
    }

    public static void setBlurRadius(int r) {
        blurRadius = r < 1 ? 1 : Math.min(r, MAX_RADIUS);
    }

    /**
     * 登记一个玻璃方框（GUI 逻辑坐标，和 Render2DEvent 里用的坐标一致）。
     *
     * @param radius  圆角半径（GUI 逻辑像素）
     * @param r,g,b,a 色调（0..1）。a = 0 时是「纯玻璃」，不染色。
     * @return 登记成功返回方框对象，调用方可以接着改折射 / 投影等参数；
     *         超过上限或参数非法时返回 {@code null}
     */
    public static Widget addWidget(float x1, float y1, float x2, float y2, float radius,
                                   float r, float g, float b, float a) {
        if (!isUsable()) return null;

        // ★ 保护：正常最多 2~3 个方框。超过这条线说明帧令牌又失效了
        //   （方框在跨帧累积），强制清空重来 —— 绝不能重演「累积到 64 上限、
        //   把后登记的模块全挡掉」那个 bug。
        if (WIDGETS.size() >= SANE_MAX_WIDGETS) {
            WIDGETS.clear();
            blurReady = false;
            reportOnce("方框数超过 " + SANE_MAX_WIDGETS + " 个，已强制清空"
                + "（说明帧令牌失效了，方框在跨帧累积）");
        }

        if (WIDGETS.size() >= MAX_WIDGETS) return null;
        if (x2 - x1 < 1f || y2 - y1 < 1f) return null;

        Widget w = new Widget();
        w.x1 = x1;
        w.y1 = y1;
        w.x2 = x2;
        w.y2 = y2;
        w.radius = Math.max(0f, radius);
        if (GLASS_RADIUS_LOG.add((int) radius)) {
            System.out.println("[sanr 玻璃] 收到圆角半径 = " + (int) radius + "（0 就是直角）");
        }
        w.tintR = r;
        w.tintG = g;
        w.tintB = b;
        w.tintA = a;
        w.owner = currentOwner;   // 供去重时区分"不同模块的框"
        WIDGETS.add(w);
        return w;
    }

    public static boolean hasWidgets() {
        return !disabled && !WIDGETS.isEmpty();
    }

    /** 是否已经因为连续失败被停用。 */
    public static boolean isDisabled() {
        return disabled;
    }

    // ================================================================
    //  渲染阶段（由模块在自己的 Render2DEvent 里直接调用）
    // ================================================================

    /**
     * 把本帧登记的所有方框一次性画成液态玻璃，然后清空列表。
     *
     * <h2>★ 为什么必须由模块在这里直接调用（而不是 mixin）</h2>
     * Meteor 的 {@code Render2DEvent} 是通过 mixin 挂在
     * {@code net.minecraft.client.gui.render.GuiRenderer} 上发的：
     * <pre>
     *   GuiRendererMixin.render$preGui   （screen == null，HUD 场景）
     *   GuiRendererMixin.render$postGui  （screen != null）
     * </pre>
     * 也就是说它发生在 {@code GuiRenderer.render()} <b>内部</b>，
     * 而 GUI 真正的绘制在它<b>之后</b>。
     *
     * <p>之前把 pass 挂在 {@code GameRenderer.render} 的「GuiRenderer.render 之前」，
     * 结果 <b>pass 跑在 Render2DEvent 之前</b> —— 方框还没登记，
     * {@code renderNow} 直接 return（连日志都不打），玻璃永远画不出来，
     * 表现就是「背景完全消失」。
     *
     * <p>现在改在 {@code Render2DEvent} 里直接调，此时：
     * <ul>
     *   <li>GUI <b>还没开始画</b> —— 玻璃正好在物品图标下面 ✓</li>
     *   <li>主画面里是渲染好的世界 —— 可以安全地拷贝+模糊 ✓</li>
     *   <li>方框已经登记好了 ✓</li>
     * </ul>
     *
     * @return true = 这次真的画了；false = 没画（调用方应退回视觉模拟）
     */
    /**
     * @param owner 调用方（模块自己）—— **显式传入**，用于精确挑出「本模块的框」。
     *   不能依赖静态 currentOwner：两个模块的 beginFrame/flush 交错时它可能被
     *   另一个模块改掉，导致一次 flush 画出别人的框 → 互相覆盖（用户报
     *   「灵动岛玻璃一显示背包玻璃就消失」）。
     */
    /**
     * 本帧是否打开了任意 GUI 屏幕（背包 / 彗星 GUI / 设置 / 标题屏…）。
     * ★ 用 MeteorClient.mc.gui.screen() 直接读实时状态 —— 跟「事件时序」无关，
     *   比 screenOpen 标志可靠：旧版依赖 GameRenderer.render 重置 + Screen.extractRenderState
     *   置位的先后，彗星 GUI 渲染时 flush 那一刻 screenOpen 可能还是 false → 半分辨率
     *   玻璃照样画出来 → 在 GUI 上逐帧错位闪烁。直接读 screen() 就没这问题。
     */
    private static boolean isGuiOpen() {
        try {
            return MeteorClient.mc.gui.screen() != null;
        } catch (Throwable t) {
            return false;
        }
    }

    /**
     * 给模块（owner）分配一个专属的 WidgetInfo UBO 槽位。
     * 正常最多 2 个模块（背包 + 灵动岛），槽位数 4 足够。
     */
    private static int slotOf(Object owner) {
        if (owner == null) return 0;
        Integer s = widgetSlot.get(owner);
        if (s == null) {
            s = widgetNextSlot % widgetUbo.length;
            widgetNextSlot++;
            widgetSlot.put(owner, s);
        }
        return s;
    }

    public static boolean flush(RenderTarget main, Object frameKey, Object owner) {
        // ★★★ 2026-10-19 永久修复（配合下面「只画本模块 + 每帧一次模糊」）——··
        //   这里连续去掉三道拦截，它们合起来让玻璃「彻底不显示」：
        //
        //   1) frameFlushed「一帧只画一次」：后跑的模块被假成功挡掉，玻璃只画第一块。
        //   2) submissionCount < 2「第 2 次才画」门槛：**只开一个模块时 submissionCount
        //      永远是 1 → 永远跳过 → 单模块完全没玻璃**（这就是「只开一个就没」的根因）。
        //   3) ScreenState.screenOpen：latch 只在 setScreenAndShow 显式设屏幕时写，
        //      启动开过标题/世界选择屏后隐式切回 HUD 不会复位 → **永久卡 true**，
        //      每帧 flush 都在这 return true，drawGlass 从没被调用过。
        //
        //   多模块依次 flush 不会互相盖住 HUD：GUI 内容在本帧**稍后**才 flush 到主画面，
        //   玻璃 pass 跑在它之前（19:24 整屏品红截图证实：HUD 清晰叠在品红之上）。
        if (disabled) {
            reportOnce("玻璃已停用（连续渲染失败 3 次）");
            WIDGETS.clear();
            return false;
        }

        // ★ 开 GUI（背包 / 彗星 GUI / 设置…）**不再跳过玻璃** —— 用户要「GUI 里也要看到液态」。
        //   早先为了消闪烁在这里 return false，结果一开彗星 GUI 玻璃就整块消失（用户反馈
        //   「背包在打开彗星 GUI 会不显示液态 / 灵动岛不显示液态」）——别再加这道拦截。
        //   闪烁的真正来源是「半分辨率放大 pass」，已改由 drawGlass 里
        //   `half = halfRes && !isGuiOpen()` 处理：开 GUI 时强制全分辨率，玻璃照画、放大 pass 不跑。

        if (WIDGETS.isEmpty()) return false;
        if (main == null) {
            reportOnce("取不到主渲染目标（mainRenderTarget 返回 null）");
            WIDGETS.clear();
            return false;
        }

        boolean ok = false;
        // ★ 只画**本模块**这一帧登记的框（owner == currentOwner）。
        //   每个模块各自 flush，一次只画自己那块，scissor 限定在自己框内 →
        //   多模块互不覆盖，不用「一帧只画一次」那种会把后一个模块牺牲掉的逻辑。
        //   saved 备份含其它模块已登记的框，画完原样还回去。
        List<Widget> saved = new ArrayList<>(WIDGETS);
        List<Widget> own = new ArrayList<>();
        for (Widget w : saved) {
            if (w.owner == owner) own.add(w);
        }
        dbgOwner = owner == null ? "null" : owner.getClass().getSimpleName();
        curOwnerSlot = slotOf(owner);      // 本模块专属的 WidgetInfo UBO 槽位
        if (own.isEmpty()) return false;   // 本模块这帧没框 → 走调用方回退
        WIDGETS.clear();
        WIDGETS.addAll(own);
        // ★ 2026-10-20 诊断：每个模块登记的框（变化时才打，不刷屏）—— 定位「黑块是谁画的」
        if (DEBUG) {
            StringBuilder sb = new StringBuilder();
            for (Widget w2 : own) {
                sb.append(" [").append((int) w2.x1).append(',').append((int) w2.y1)
                  .append('-').append((int) w2.x2).append(',').append((int) w2.y2)
                  .append(" r=").append((int) w2.radius).append(']');
            }
            String key = dbgOwner + sb;
            if (!key.equals(dbgLastWidgetRects)) {
                dbgLastWidgetRects = key;
                System.out.println("[sanr 玻璃框] " + key);
            }
        }
        try {
            // ★ 模糊隔帧重算：世界模糊变化很慢，没必要每帧跑两次高斯。
            //   偶数帧算（copy + blurX + blurY），奇数帧复用上一份模糊图。
            //   glass pass 仍然每帧画（main 每帧重绘世界，不画就闪）。
            Minecraft mc0 = Minecraft.getInstance();
            frameBB = computeBounds(main.width, main.height,
                guiScaleOf(mc0, main.width));
            // ★ 诊断：这次 flush 是哪个模块、挑了几个框、裁到哪 —— 定位「只能显示一个」
            if (DEBUG) {
                System.out.println("[sanr 玻璃flush] "
                    + (owner == null ? "null" : owner.getClass().getSimpleName())
                    + "@" + Integer.toHexString(System.identityHashCode(owner))
                    + " own=" + own.size() + " saved=" + saved.size()
                    + " frameBB=" + (frameBB == null ? "null"
                        : (frameBB[0] + "," + frameBB[1] + "," + frameBB[2] + "," + frameBB[3]))
                    + " half=" + halfRes);
            }
            // ★ 2026-10-17：拷贝和模糊都**每帧**做。
            //   隔帧模糊会让模糊图在新旧之间交替 —— 用户反馈"框没了还是会闪"，
            //   根因就在这里（一帧清晰一帧滞后）。模糊现在只跑包围盒区域，
            //   每帧的代价已经很小，不值得用观感换。
            // ★ 每帧（每个模块的 flush）都 capture+blur，且 scissor 到**本模块自己的框**。
            //   blur 的包围盒是按当次 WIDGETS(=own) 算的，所以必须逐模块算 ——
            //   若只在本帧第一个 flush 算一次，第二个模块的框在那个包围盒之外，
            //   它的玻璃就会采样到「从没算过的模糊区域」。
            //   各模块框互不重叠 → 第二次 capture 时主画面里虽有上一块玻璃，
            //   但不落在本模块的框内 → 不会「糊上再糊」。
            captureAndBlur(main, true);
            blurReady = true;
            // ★ 2026-10-17 性能：省掉 captureScene（每帧一次 8MB 全屏拷贝）。
            //   理由：glass pass 硬裁剪只写框内，框内的 currentColor 会被玻璃色
            //   完全覆盖（aa≈1）；只有框边 1px 抗锯齿会混到底图，而 liveBackdrop
            //   （干净世界）比"当前画面"更适合做这个底图。直接复用 liveBackdrop。
            // ★ 硬裁剪到「本次所有玻璃框的包围盒 + 96px」：原先传 true = 全屏 pass，
            //   每帧对 1920x1080 每个像素跑 SDF/折射/多纹理采样（掉 30+ 帧）；
            //   现在只画包围盒区域（岛 + 背包 ≈ 500x250），省 ~90% 像素着色。
            //   框外不写 = 不会擦掉别的模块画的玻璃。
            drawGlass(main, liveBackdropView, false);
            ok = true;
            DBG_DRAW++;
            // ★ 自检：首次成功画打一条完整链路（尺寸/缩放/框数/裁剪区/blur 倍率）
            //   —— 以后出问题先看这一行，不用再盲试。
            if (!selfCheckLogged) {
                selfCheckLogged = true;
                Minecraft sm = Minecraft.getInstance();
                float sc = guiScaleOf(sm, main.width);
                System.out.println("[sanr 液态玻璃] 自检 OK：fb=" + main.width + "x" + main.height
                    + " 缩放=" + sc
                    + " 框=" + WIDGETS.size()
                    + (frameBB == null ? " 裁剪=全屏"
                        : (" 裁剪=" + (frameBB[2] - frameBB[0]) + "x" + (frameBB[3] - frameBB[1])
                           + "@(" + frameBB[0] + "," + frameBB[1] + ")"))
                    + " blurDiv=" + effectiveBlurDiv()
                    + " 隔帧blur=开");
            }
            reportDrawStats("延迟一帧统一画(" + WIDGETS.size() + "框)");
        }
        catch (Throwable t) {
            fails++;
            System.out.println("[sanr 液态玻璃] 渲染失败（第 " + fails + " 次）: " + t);
            t.printStackTrace(System.out);
            if (fails >= 3) {
                disabled = true;
                System.out.println("[sanr 液态玻璃] 连续失败 3 次，已自动停用"
                    + "（把模块设置里的「液态玻璃」改成『视觉模拟』即可继续用）。");
                warnChat("液态玻璃渲染失败，已自动停用");
            }
        }
        finally {
            WIDGETS.clear();      // 画完清空（含 swap 进来的 PENDING 框）
            WIDGETS.addAll(saved); // 换回本帧正在登记的框
            frameFlushed = true;  // 本帧只画一次
        }
        return ok;
    }

    // ================================================================

    /**
     * 第一步（每帧一次）：拍下**干净**画面 + 算出模糊图。
     *
     * <p>模糊必须基于干净画面，这样多块玻璃用的是同一份「世界的模糊」，
     * 互相之间不会污染。
     */
    /**
     * 拷贝 + （可选）模糊。
     *
     * @param doBlur false = 只做拷贝（隔帧调用时），模糊图沿用上一次的结果。
     *   ★ 2026-10-17：拷贝**必须每帧做** —— 玻璃 pass 的框外区域把 liveBackdrop
     *   当输出底图，隔帧的旧画面会和 GUI 不同步（用户反馈"框的位置闪烁"）。
     *   8MB/帧的带宽对现代 GPU 无所谓，模糊 pass 才是大头，隔帧它即可。
     */
    private static void captureAndBlur(RenderTarget main, boolean doBlur) {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null) return;

        int w = main.width;
        int h = main.height;
        if (w <= 0 || h <= 0) return;

        GpuTexture source = main.getColorTexture();
        CommandEncoder ce = RenderSystem.getDevice().createCommandEncoder();

        ensurePipelines();
        ensureTextures(source, w, h);
        ensureUniforms();

        // ---- 1. 先把本帧画面整份拷出来当「实时背景」----
        //   必须拷贝：下面的模糊 pass 和玻璃 pass 都要采样它，
        //   而玻璃 pass 的输出目标就是主画面本身（不能自己采样自己）。
        //
        // ★★ 2026-10-19 关键修复：整帧**只采集一次**。
        //   原来每次 flush 都拷 → 第二个模块 flush 时，主画面里已经有第一个模块的玻璃了，
        //   于是 liveBackdrop 变成「世界 + 别人已画好的玻璃」，两块玻璃互相污染/覆盖
        //   （用户报「只能显示一个」）。
        //   现在：第一帧第一个 flush 拷「干净世界」，后续模块直接复用这份干净底图。
        if (!capturedThisFrame) {
            ce.copyTextureToTexture(source, liveBackdrop, 0, 0, 0, 0, 0, w, h);
            capturedThisFrame = true;

            // ★★ 2026-10-20 一次性回读：确认 liveBackdrop 到底是不是黑的。
            //   玻璃「平灰、不像玻璃」= 模糊底图是黑的；这里直接把源纹理和拷贝结果
            //   各读一个像素出来对比，能一次判定「拷贝失败」还是「源本身就是黑的」。
            if (DBG_PIX && !dbgPixLogged) {
                dbgPixLogged = true;
                int px = Math.min(w - 1, Math.max(0, w / 2));
                int py = Math.min(h - 1, Math.max(0, h / 2));
                dbgReadPixel(ce, source, "源(主画面)", px, py);
                dbgReadPixel(ce, liveBackdrop, "底图(liveBackdrop)", px, py);
            }
        }

        // ---- 2. SamplerInfo ----
        //   两份：玻璃 pass 用主画面尺寸；模糊 pass 跑在半分辨率上，
        //   得按**它自己的尺寸**算步长（shader 里 delta = Params.xy / OutSize）。
        try (var map = samplerInfoUbo.map(false, true)) {
            Std140Builder.intoBuffer(map.data())
                .putVec2((float) w, (float) h)
                .putVec2((float) w, (float) h);
        }
        try (var map = blurSamplerInfoUbo.map(false, true)) {
            Std140Builder.intoBuffer(map.data())
                .putVec2((float) blurW, (float) blurH)
                .putVec2((float) blurW, (float) blurH);
        }

        // ★ 隔帧：本帧不算模糊，直接沿用上一次的 blurred
        if (!doBlur) return;

        // ---- 3. 可分离高斯模糊：X 一遍、Y 一遍（跑在降采样后的尺寸上）----
        //   ★ 半径也要按同一个倍率缩小：用户设的「模糊半径」是**屏幕像素**，
        //     半分辨率下 1 像素 = 屏幕 2 像素，不缩的话视觉上会糊一倍。
        //     缩了还顺带把每遍的采样数也砍一半 —— 双份收益。
        int div = effectiveBlurDiv();
        //   半径用**四舍五入**而不是整除：整除会系统性偏弱
        //   （半径 7、倍率 4 → 整除得 1，视觉只相当于屏幕半径 4；四舍五入得 2 才对）
        int radius = Math.max(1, Math.min(MAX_RADIUS,
            Math.round(blurRadius / (float) div)));
        uploadBlurConfig(blurConfigXUbo, 1f, 0f, radius);
        uploadBlurConfig(blurConfigYUbo, 0f, 1f, radius);

        var sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);

        // ★ 全部用「全屏三角形 + draw(3,1,0,0)」，
        //   和 MC 26.2 原版 PostPass 的做法一致（javap 实测：
        //   原版只有 setPipeline / bindDefaultUniforms / setUniform /
        //   bindTexture / draw(3,1,0,0)，**没有** setVertexBuffer /
        //   setIndexBuffer / drawIndexed）。
        try (RenderPass pass = ce.createRenderPass(
                () -> "sanr 液态玻璃 模糊X", blurTempView, Optional.empty())) {
            // ★ 只算包围盒区域（原先整张半屏全跑）——div 换算到 blur 坐标
            if (frameBB != null) {
                pass.enableScissor(frameBB[0] / div, frameBB[1] / div,
                    Math.max(1, (frameBB[2] - frameBB[0]) / div),
                    Math.max(1, (frameBB[3] - frameBB[1]) / div));
            }
            pass.setPipeline(blurPipeline);
            RenderSystem.bindDefaultUniforms(pass);
            pass.setUniform("SamplerInfo", blurSamplerInfoUbo);
            pass.setUniform("Config", blurConfigXUbo);
            pass.bindTexture("DiffuseSampler", liveBackdropView, sampler);
            pass.draw(3, 1, 0, 0);
        }

        try (RenderPass pass = ce.createRenderPass(
                () -> "sanr 液态玻璃 模糊Y", blurredView, Optional.empty())) {
            if (frameBB != null) {
                pass.enableScissor(frameBB[0] / div, frameBB[1] / div,
                    Math.max(1, (frameBB[2] - frameBB[0]) / div),
                    Math.max(1, (frameBB[3] - frameBB[1]) / div));
            }
            pass.setPipeline(blurPipeline);
            RenderSystem.bindDefaultUniforms(pass);
            pass.setUniform("SamplerInfo", blurSamplerInfoUbo);
            pass.setUniform("Config", blurConfigYUbo);
            pass.bindTexture("DiffuseSampler", blurTempView, sampler);
            pass.draw(3, 1, 0, 0);
        }
    }

    /**
     * 第二步：把当前登记的方框画成玻璃。
     *
     * <p>每次 flush 只画**本次登记的**方框（flush 后列表就清空了）；
     * 之前模块画好的玻璃靠「框外不写」保住 —— 见下面 scissor 段的注释。
     *
     * @param main       输出目标（主画面）
     * @param baseView   输出底图：本帧第一次={@code liveBackdrop}（干净画面），
     *                   之后={@code sceneNow}（含已有玻璃的画面）
     * @param firstBlock 是否为本帧第一块玻璃：
     *                   true = 全屏输出（框外写回底图，等于没画，但会覆盖别的内容）；
     *                   false = 强制裁到「自己方框 + 外扩」，框外不写 ——
     *                   绝不能全屏输出，否则会把别的模块刚画好的玻璃盖掉
     */
    private static void drawGlass(RenderTarget main, GpuTextureView baseView, boolean firstBlock) {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null) return;

        int w = main.width;
        int h = main.height;
        if (w <= 0 || h <= 0) return;

        CommandEncoder ce = RenderSystem.getDevice().createCommandEncoder();
        float scale = guiScaleOf(mc, w);

        // ★ 2026-10-17 性能：玻璃 pass 改跑在**半分辨率**缓冲上（像素量 ÷4），
        //   画完再用一个双线性 copy pass 放大贴回主画面。
        //   shader 里 UV = gl_FragCoord / OutSize，坐标整体 /2 后语义不变 ——
        //   disp / blurred 纹理仍是全屏分辨率，采样 UV 依旧是屏幕比例。
        // ★ 半分辨率由**全局唯一开关** halfRes 决定（灵动岛的「半分辨率(性能)」是唯一的设置项，
        //   背包跟随它）。绝不能让两个模块各选各的 —— 半/全混用时，两者写主画面的路径不同
        //   （直画 vs 经小缓冲放大）→ 互相覆盖（背包玻璃被抹掉 / 背景变「某地方的放大」）。
        // ★ 任何 GUI 屏幕打开时强制全分辨率：半分辨率要"画到小缓冲再放大贴回主画面"，
        //   在屏幕内容（彗星 GUI 等）上会逐帧错位/闪。开屏时玻璃本来就会被
        //   ScreenState.screenOpen 跳过，这里再保险一次 —— 放大 pass 绝不在 GUI 帧跑。
        // ★★ 2026-10-18：半分辨率缓冲已改为**每模块一份**（glassLow[curOwnerSlot]），
        //   所以多模块同帧也能安全地用半分辨率了 —— 之前的「多模块强制全分辨率」
        //   是拿性能换正确性（像素量 ×4，用户报掉 400 帧），现在撤掉。
        // ★★ 2026-10-20：**半分辨率/放大回贴整条路径停用**。
        //   现象：灵动岛胶囊外出现一块直角黑矩形（正好 = frameBB 大小）。
        //   原因：玻璃 pass 画进 glassLow 后，放大 pass 会把 frameBB 整块**拷贝**回主画面；
        //   只要 glassLow 里该区域有任何没被写过的像素（新纹理=黑 / 裁剪区对齐差），
        //   就会把黑像素盖回主画面 → 胶囊外一圈黑。
        //   现在 shader 对「方框外」直接 discard（不写），所以没有必要也不允许再做整块回贴。
        //   玻璃方框本来只占屏幕 ~1%，全分辨率直画的开销可以忽略。
        boolean half = false;
        int hw = w;
        int hh = h;
        float halfScale = scale;
        boolean scissored = false;   // 本模块玻璃 pass 是否真的开了 scissor（诊断用）

        // WidgetInfo（本次登记的方框，坐标已按半分辨率折算）
        uploadWidgets(hh, halfScale);
        // SamplerInfo 改成半分辨率（blur 用的是独立的 blurSamplerInfoUbo，不受影响）
        try (var map = samplerInfoUbo.map(false, true)) {
            Std140Builder.intoBuffer(map.data())
                .putVec2((float) hw, (float) hh)
                .putVec2((float) hw, (float) hh);
        }

        var sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);

        try (RenderPass pass = ce.createRenderPass(
                () -> (half ? "sanr 液态玻璃(半分辨率)" : "sanr 液态玻璃"),
                half ? glassLowView[curOwnerSlot] : main.getColorTextureView(),
                Optional.empty())) {
            pass.setPipeline(glassPipeline);
            RenderSystem.bindDefaultUniforms(pass);
            pass.setUniform("SamplerInfo", samplerInfoUbo);
            // ★ 用**本模块自己的** UBO —— 共用会被下一个模块覆盖（见字段注释）
            pass.setUniform("WidgetInfo", widgetUbo[curOwnerSlot]);
            // Sampler0 = 输出底图（干净画面 / 含已有玻璃的画面）
            pass.bindTexture("Sampler0", baseView, sampler);
            // Sampler1 = 干净世界的模糊图（全帧共用一份）
            pass.bindTexture("Sampler1", blurredView, sampler);

            // ★ 第一块（全屏输出）：不裁剪 —— 实验证实"给第一块加 scissor"会把它裁没
            //   （岛的白块消失）。第二块及以后：裁到「自己的框 + 外扩」，避免覆盖别人。
            //
            // ★★ 2026-10-19：**无条件裁剪**（原来受 scissorEnabled 控制）。
            //   一旦某个模块把自己的裁剪关掉，它的玻璃 pass 就会写满 1920x1080 全屏，
            //   把同帧其它模块已经画好的玻璃整个覆盖掉（用户报「只能显示一个」）。
            //   多模块共存时，全屏写入是危险的 —— 裁剪是「只写自己那块」的保证。
            scissored = false;   // 方法级变量（诊断日志要用，见方法末尾）
            if (computeScissor(hw, hh, halfScale)) {
                try {
                    pass.enableScissor(scissorX, scissorY, scissorW, scissorH);
                    scissored = true;
                    if (!scissorLogged) {
                        scissorLogged = true;
                        System.out.println("[sanr 液态玻璃] 裁剪：框=" + scissorW + "x" + scissorH
                            + " @(" + scissorX + "," + scissorY + ")"
                            + " | 方框(GUI)=" + (int) dbgMinX + "," + (int) dbgMinY
                            + "→" + (int) dbgMaxX + "," + (int) dbgMaxY
                            + " | 缩放=" + scale + " 全屏=" + w + "x" + h
                            + " | 占全屏 " + Math.round(100f * scissorW * scissorH / (w * (float) h)) + "%");
                    }
                }
                catch (Throwable t) {
                    // scissor 参数不合法就算了，全屏画一样是对的
                    reportOnce("裁剪参数被拒（" + t.getMessage() + "），改回全屏绘制");
                }
            }

            pass.draw(3, 1, 0, 0);
        }

        // ★ 放大贴回：采样半分辨率玻璃缓冲 → 写主画面（scissor 用全分辨率包围盒）
        //   复用 blur 管线：Config 的半径=0、方向=0 → blur.fsh 只做 1 次采样（纯拷贝），
        //   不用新增 shader（MC 26.2 的 shader 加载器对新增 .fsh 有坑：文件在 jar 里
        //   也会报 "Couldn't find source"，所以一律复用已有的 blur/glass）。
        if (half) try (var map = copyInfoUbo.map(false, true)) {
            Std140Builder.intoBuffer(map.data())
                .putVec2((float) w, (float) h)
                .putVec2((float) w, (float) h);
        }
        // ★★ 2026-10-18 硬保护：frameBB 为空时**绝不整屏放大**。
        //   整屏放大 = 把整张 glassLow 盖回主画面 → 会把同帧另一个模块
        //   已经画好的玻璃整块擦掉（用户报「岛有了背包没了 / 完全没了」）。
        //   frameBB 正常时才有意义（它本来也就是本次方框的包围盒）。
        if (half && frameBB != null) try (RenderPass pass = ce.createRenderPass(
                () -> "sanr 液态玻璃 放大", main.getColorTextureView(), Optional.empty())) {
            pass.setPipeline(blurPipeline);
            RenderSystem.bindDefaultUniforms(pass);
            pass.setUniform("SamplerInfo", copyInfoUbo);
            pass.setUniform("Config", copyConfigUbo);
            pass.bindTexture("DiffuseSampler", glassLowView[curOwnerSlot], sampler);
            if (frameBB != null) {
                try {
                    pass.enableScissor(frameBB[0], frameBB[1],
                        frameBB[2] - frameBB[0], frameBB[3] - frameBB[1]);
                }
                catch (Throwable ignored) {
                }
            }
            pass.draw(3, 1, 0, 0);
        }

        // ★ 诊断：1.5 秒一行，打印本次 drawGlass 的模块 / 半分辨率 / 是否裁剪 / 放大区。
        //   用来定位「某块玻璃完全不显示」到底是没画、没裁剪还是放大把别人擦了。
        if (DEBUG) {
            long nowMs = System.currentTimeMillis();
            if (nowMs - DBG_LAST_SCOPEMS > 1500L) {
                DBG_LAST_SCOPEMS = nowMs;
                System.out.println("[sanr 玻璃draw] owner=" + dbgOwner
                    + " half=" + half + " scissored=" + scissored
                    + " frameBB=" + (frameBB == null ? "null"
                        : (frameBB[0] + "," + frameBB[1] + "," + frameBB[2] + "," + frameBB[3]))
                    + " scissor=" + (scissored
                        ? (scissorX + "," + scissorY + "," + scissorW + "x" + scissorH)
                        : "NONE")
                    + " target=" + (half ? "glassLow" : "main")
                    + " upscale=" + (half && frameBB != null));
            }
        }

        // ★ 只在「方框数变化」时打日志 —— 既能确认玻璃在正常工作，
        //   又能一眼看出有几个模块在用（背包显示 = 1 个，加灵动岛 = 2 个），
        //   而且不会每帧刷屏。
        if (WIDGETS.size() != lastLoggedCount) {
            lastLoggedCount = WIDGETS.size();
            System.out.println("[sanr 液态玻璃] 绘制中：方框=" + WIDGETS.size()
                + " 主目标=" + w + "x" + h + " GUI缩放=" + scale
                + " 模糊半径=" + blurRadius);
        }
    }

    // ---------------------------------------------------------------- 管线

    /**
     * 「GUI 逻辑像素 → 帧缓冲物理像素」的缩放系数。
     *
     * <p>直接算比例（{@code 帧缓冲宽 / GUI 逻辑宽}）比读 {@code getGuiScale()}
     * 更稳 —— 后者在「GUI 缩放被自动调小」「渲染分辨率与窗口不一致」的情况下
     * 会和真实比例对不上，方框就会整体偏移。
     */
    private static float guiScaleOf(Minecraft mc, int fbW) {
        try {
            int logicalW = mc.getWindow().getGuiScaledWidth();
            if (logicalW > 0) {
                return (float) fbW / (float) logicalW;
            }
        }
        catch (Throwable ignored) {
        }
        float s = mc.getWindow().getGuiScale();
        return s > 0f ? s : 1f;
    }

    private static void ensurePipelines() {
        if (blurPipeline == null) {
            blurPipeline = RenderPipeline.builder()
                .withLocation(Identifier.fromNamespaceAndPath("sanr", "pipeline/glass_blur"))
                .withVertexShader(VS_BLIT)
                .withFragmentShader(FS_BLUR)
                .withBindGroupLayout(BindGroupLayout.builder()
                    .withUniform("SamplerInfo", UniformType.UNIFORM_BUFFER)
                    .withUniform("Config", UniformType.UNIFORM_BUFFER)
                    .withSampler("DiffuseSampler")
                    .build())
                // ★ 不设 withVertexBinding —— 全屏三角形用 gl_VertexID 生成，
                //   没有顶点缓冲。和 MC 26.2 原版 PostPass 的管线形状一致。
                .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
                .withColorTargetState(ColorTargetState.DEFAULT)
                .build();

            CompiledRenderPipeline cp = RenderSystem.getDevice().precompilePipeline(blurPipeline);
            if (cp != null && !cp.isValid()) {
                throw new IllegalStateException("模糊管线编译失败（sanr:pipeline/glass_blur）"
                    + " —— 请检查 assets/sanr/shaders/program/blur.fsh");
            }
        }

        if (glassPipeline == null) {
            glassPipeline = RenderPipeline.builder()
                .withLocation(Identifier.fromNamespaceAndPath("sanr", "pipeline/glass"))
                .withVertexShader(VS_BLIT)
                .withFragmentShader(FS_GLASS)
                .withBindGroupLayout(BindGroupLayout.builder()
                    .withUniform("SamplerInfo", UniformType.UNIFORM_BUFFER)
                    .withUniform("WidgetInfo", UniformType.UNIFORM_BUFFER)
                    .withSampler("Sampler0")
                    .withSampler("Sampler1")
                    .build())
                .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
                .withColorTargetState(ColorTargetState.DEFAULT)
                .build();

            CompiledRenderPipeline cp = RenderSystem.getDevice().precompilePipeline(glassPipeline);
            if (cp != null && !cp.isValid()) {
                throw new IllegalStateException("玻璃管线编译失败（sanr:pipeline/glass）"
                    + " —— 请检查 assets/sanr/shaders/program/glass.fsh");
            }
        }
    }

    private static void ensureTextures(GpuTexture source, int w, int h) {
        int div = effectiveBlurDiv();

        boolean baseOk = liveBackdrop != null && texW == w && texH == h
                && liveBackdrop.getFormat() == source.getFormat();
        // ★★ 2026-10-17 修复「灵动岛黑块 / 只会显示一个」：
        //   liveBackdrop（干净世界的全屏拷贝）**不能跟 div 绑在一起重建**。
        //   旧代码只要 div 变了就 releaseTextures() 把所有纹理（含 liveBackdrop）
        //   一起丢掉重建 —— 重建后的 liveBackdrop 是黑的，而 capturedThisFrame=true
        //   又不允许重新拷贝 → 第二个模块的模糊图全黑 → 玻璃纯黑。
        //   现在：liveBackdrop 只看尺寸/格式；div 变化只重建模糊纹理、保留 liveBackdrop。
        boolean blurOk = baseOk && texBlurDiv == div
                && blurTemp != null && blurred != null && glassLow[curOwnerSlot] != null;
        if (blurOk) return;

        if (!baseOk) {
            releaseTextures();
            liveBackdrop = RenderSystem.getDevice().createTexture("sanr 液态玻璃 场景快照",
                GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_TEXTURE_BINDING,
                source.getFormat(), w, h, 1, 1);
            liveBackdropView = RenderSystem.getDevice().createTextureView(liveBackdrop);
            texW = w;
            texH = h;
            // ★★★ 2026-10-19 灵动岛黑块根因：纹理**重建后必须允许重新拷贝**。
            //   新纹理是空的（黑的），若 capturedThisFrame 仍为 true，
            //   captureAndBlur 就跳过 copyTextureToTexture → Sampler0 永远是黑底
            //   → 玻璃 pass 的 scissor 区里「胶囊外」全黑（用户截图：直角黑矩形
            //     包住圆角胶囊）。这里置 false = 下次 captureAndBlur 重拷干净世界。
            capturedThisFrame = false;
        }
        else {
            // 只是 div 变了 —— 只丢模糊纹理，**保留 liveBackdrop（已拷好的干净世界）**
            releaseBlurTextures();
        }

        int blurUsage = GpuTexture.USAGE_TEXTURE_BINDING | GpuTexture.USAGE_RENDER_ATTACHMENT;

        // ★ 模糊在半分辨率（或模块指定的更低倍率）上跑 —— 见 blurW/blurH 的注释
        int bw = Math.max(1, w / div);
        int bh = Math.max(1, h / div);

        blurTemp = RenderSystem.getDevice().createTexture("sanr 液态玻璃 模糊临时",
            blurUsage, GpuFormat.RGBA8_UNORM, bw, bh, 1, 1);
        blurTempView = RenderSystem.getDevice().createTextureView(blurTemp);

        blurred = RenderSystem.getDevice().createTexture("sanr 液态玻璃 模糊结果",
            blurUsage, GpuFormat.RGBA8_UNORM, bw, bh, 1, 1);
        blurredView = RenderSystem.getDevice().createTextureView(blurred);

        // ★ 半分辨率玻璃缓冲：玻璃 pass 画在这里（像素量 ÷4），再放大贴回主画面。
        //   每个模块一份（glassLow[curOwnerSlot]），互不覆盖。
        if (glassLow[curOwnerSlot] == null) {
            glassLow[curOwnerSlot] = RenderSystem.getDevice().createTexture(
                "sanr 液态玻璃 半分辨率#" + curOwnerSlot,
                GpuTexture.USAGE_TEXTURE_BINDING | GpuTexture.USAGE_RENDER_ATTACHMENT,
                source.getFormat(), Math.max(1, w / 2), Math.max(1, h / 2), 1, 1);
            glassLowView[curOwnerSlot] =
                RenderSystem.getDevice().createTextureView(glassLow[curOwnerSlot]);
        }

        texW = w;
        texH = h;
        blurW = bw;
        blurH = bh;
        texBlurDiv = div;
    }

    private static void ensureUniforms() {
        // 130 = USAGE_UNIFORM(128) | USAGE_MAP_WRITE(2) —— 要能 map 才能每帧改内容
        if (samplerInfoUbo == null) {
            samplerInfoUbo = RenderSystem.getDevice().createBuffer(
                () -> "sanr 液态玻璃 SamplerInfo", 130, 16);
        }
        if (blurSamplerInfoUbo == null) {
            blurSamplerInfoUbo = RenderSystem.getDevice().createBuffer(
                () -> "sanr 液态玻璃 BlurSamplerInfo", 130, 16);
        }
        for (int i = 0; i < widgetUbo.length; i++) {
            if (widgetUbo[i] == null) {
                final int idx = i;
                widgetUbo[i] = RenderSystem.getDevice().createBuffer(
                    () -> "sanr 液态玻璃 WidgetInfo#" + idx, 130, WIDGET_INFO_SIZE);
            }
        }
        if (blurConfigXUbo == null) {
            blurConfigXUbo = RenderSystem.getDevice().createBuffer(
                () -> "sanr 液态玻璃 BlurX", 130, BLUR_CONFIG_SIZE);
        }
        if (blurConfigYUbo == null) {
            blurConfigYUbo = RenderSystem.getDevice().createBuffer(
                () -> "sanr 液态玻璃 BlurY", 130, BLUR_CONFIG_SIZE);
        }
        if (copyInfoUbo == null) {
            copyInfoUbo = RenderSystem.getDevice().createBuffer(
                () -> "sanr 液态玻璃 放大 SamplerInfo", 130, 16);
        }
        if (copyConfigUbo == null) {
            copyConfigUbo = RenderSystem.getDevice().createBuffer(
                () -> "sanr 液态玻璃 放大 Config", 130, BLUR_CONFIG_SIZE);
            // 零方向 + 零半径 + 权重全 1 的中心项 → blur.fsh 退化成纯拷贝
            uploadBlurConfig(copyConfigUbo, 0f, 0f, 0);
        }
    }

    // ---------------------------------------------------------------- 数据上传

    /**
     * 把方框列表写进 uniform buffer。
     *
     * <p>⚠️ 这里的写入顺序必须和 {@code glass.fsh} 里 WidgetInfo 的字段顺序
     * **逐条对应**，std140 的数组还要自己补齐到 16 字节边界，错一个字段整屏就全乱。
     */
    /** 上一次上传的框参数指纹（FNV-1a）—— 相同就跳过上传。 */
    private static long widgetsHash = 0L;

    /** 自检日志只打一次。 */
    private static boolean selfCheckLogged = false;
    /** 兜底：每 60 次调用强制上传一次（防漏字段导致参数不生效）。 */
    private static int uploadTick = 0;

    private static long mixF(long h, float v) {
        return (h ^ Float.floatToIntBits(v)) * 0x100000001b3L;
    }

    private static void uploadWidgets(int fbH, float scale) {
        int n = Math.min(WIDGETS.size(), MAX_WIDGETS);

        // ★ 2026-10-17 性能：框参数没变化就跳过 UBO 上传（每帧 8KB map/put）。
        //   用 FNV-1a 指纹：所有 Widget 字段 + 屏幕高/缩放 + 数量。
        //   每 60 次强制一次，兜底防"漏字段"。
        long h = 0xcbf29ce484222325L;
        h = mixF(h, fbH);
        h = mixF(h, scale);
        h = mixF(h, n);
        for (Widget w : WIDGETS) {
            h = mixF(h, w.x1); h = mixF(h, w.y1);
            h = mixF(h, w.x2); h = mixF(h, w.y2);
            h = mixF(h, w.radius);
            h = mixF(h, w.tintR); h = mixF(h, w.tintG);
            h = mixF(h, w.tintB); h = mixF(h, w.tintA);
            h = mixF(h, w.refThickness); h = mixF(h, w.refFactor);
            h = mixF(h, w.refDispersion); h = mixF(h, w.refFresnelRange);
            h = mixF(h, w.refFresnelHardness); h = mixF(h, w.refFresnelFactor);
            h = mixF(h, w.glareRange); h = mixF(h, w.glareHardness);
            h = mixF(h, w.shadowExpand); h = mixF(h, w.shadowFactor);
            h = mixF(h, w.shadowOffsetX); h = mixF(h, w.shadowOffsetY);
            h = mixF(h, w.shadowR); h = mixF(h, w.shadowG);
            h = mixF(h, w.shadowB); h = mixF(h, w.shadowA);
        }
        // ★ 指纹/上传计数都按模块分开（每个模块一块 UBO，互不影响）
        if (h == widgetHash[curOwnerSlot] && (widgetTick[curOwnerSlot]++ % 60) != 0) return;
        widgetHash[curOwnerSlot] = h;

        try (var map = widgetUbo[curOwnerSlot].map(false, true)) {
            Std140Builder b = Std140Builder.intoBuffer(map.data());

            b.putFloat((float) n);
            b.align(16);

            // ---- Rects：左上角 + 尺寸，帧缓冲像素，y 轴朝上 ----
            for (int i = 0; i < MAX_WIDGETS; i++) {
                if (i < n) {
                    Widget w = WIDGETS.get(i);
                    float px = w.x1 * scale;
                    // GUI 的 y 向下 → 帧缓冲的 y 向上：矩形「底边」在 fbH - y2*scale
                    float py = fbH - w.y2 * scale;
                    b.putVec4(px, py, (w.x2 - w.x1) * scale, (w.y2 - w.y1) * scale);
                    // 诊断：上传的物理矩形（y 从底）——变化时打一次
                    String rk = String.format("%.0f,%.0f,%.0f,%.0f", px, py,
                        (w.x2 - w.x1) * scale, (w.y2 - w.y1) * scale);
                    if (DEBUG && !rk.equals(DBG_LAST_RECT)) {
                        DBG_LAST_RECT = rk;
                        System.out.println("[sanr 液态玻璃][rect] 物理(x,y从底,w,h)=(" + rk
                            + ") GUI=(" + (int) w.x1 + "," + (int) w.y1 + ")-("
                            + (int) w.x2 + "," + (int) w.y2 + ") fbH=" + fbH);
                    }
                }
                else {
                    b.putVec4(0f, 0f, 0f, 0f);
                }
            }

            // ---- Rads ----
            for (int i = 0; i < MAX_WIDGETS; i++) {
                float r = i < n ? WIDGETS.get(i).radius * scale : 0f;
                b.putVec4(r, r, r, r);
            }

            // ---- Tints ----
            for (int i = 0; i < MAX_WIDGETS; i++) {
                if (i < n) {
                    Widget w = WIDGETS.get(i);
                    b.putVec4(w.tintR, w.tintG, w.tintB, w.tintA);
                    // 诊断：tint 变化时打一次（确认「模块传进来的值」到底是什么）
                    String tk = String.format("%.3f,%.3f,%.3f,%.3f",
                        w.tintR, w.tintG, w.tintB, w.tintA);
                    if (DEBUG && !tk.equals(DBG_LAST_TINT)) {
                        DBG_LAST_TINT = tk;
                        System.out.println("[sanr 液态玻璃][tint] " + tk
                            + " 框(" + (int) w.x1 + "," + (int) w.y1 + ")");
                    }
                }
                else {
                    b.putVec4(0f, 0f, 0f, 0f);
                }
            }

            // ---- Optics0：(折射厚度, 折射率, 色散, 菲涅尔范围) ----
            for (int i = 0; i < MAX_WIDGETS; i++) {
                if (i < n) {
                    Widget w = WIDGETS.get(i);
                    b.putVec4(w.refThickness, w.refFactor, w.refDispersion, w.refFresnelRange);
                }
                else {
                    b.putVec4(0f, 0f, 0f, 0f);
                }
            }

            // ---- Optics1：(菲涅尔硬度, 菲涅尔强度, 高光范围, 高光硬度) ----
            for (int i = 0; i < MAX_WIDGETS; i++) {
                if (i < n) {
                    Widget w = WIDGETS.get(i);
                    b.putVec4(w.refFresnelHardness, w.refFresnelFactor,
                        w.glareRange, w.glareHardness);
                }
                else {
                    b.putVec4(0f, 0f, 0f, 0f);
                }
            }

            // ---- Shadow0：(扩散, 强度, 偏移x, 偏移y) ----
            for (int i = 0; i < MAX_WIDGETS; i++) {
                if (i < n) {
                    Widget w = WIDGETS.get(i);
                    b.putVec4(w.shadowExpand, w.shadowFactor,
                        w.shadowOffsetX * scale, w.shadowOffsetY * scale);
                }
                else {
                    b.putVec4(0f, 0f, 0f, 0f);
                }
            }

            // ---- ShadowColor ----
            for (int i = 0; i < MAX_WIDGETS; i++) {
                if (i < n) {
                    Widget w = WIDGETS.get(i);
                    b.putVec4(w.shadowR, w.shadowG, w.shadowB, w.shadowA);
                }
                else {
                    b.putVec4(0f, 0f, 0f, 0f);
                }
            }
        }
    }

    /** 写高斯权重：sigma = radius / 3，归一化。 */
    private static void uploadBlurConfig(GpuBuffer ubo, float dx, float dy, int radius) {
        radius = Math.max(0, Math.min(radius, MAX_RADIUS));
        float[] weights = gaussian(radius);

        try (var map = ubo.map(false, true)) {
            Std140Builder b = Std140Builder.intoBuffer(map.data());
            b.putVec4(dx, dy, (float) radius, 0f);
            for (int i = 0; i <= MAX_RADIUS; i++) {
                b.putFloat(i <= radius ? weights[i] : 0f);
                b.align(16);   // std140：float[] 每项占 16 字节
            }
        }
    }

    private static float[] gaussian(int radius) {
        radius = Math.max(0, Math.min(radius, MAX_RADIUS));
        if (radius == 0) return new float[] { 1f };

        float sigma = radius / 3.0f;
        float[] kernel = new float[radius + 1];
        float sum = 0f;
        for (int i = 0; i <= radius; i++) {
            float w = (float) Math.exp(-0.5 * ((float) i * (float) i) / (sigma * sigma));
            kernel[i] = w;
            sum += (i == 0) ? w : (2f * w);
        }
        for (int i = 0; i <= radius; i++) {
            kernel[i] /= sum;
        }
        return kernel;
    }

    // ---------------------------------------------------------------- 收尾

    private static void releaseTextures() {
        if (liveBackdropView != null) { liveBackdropView.close(); liveBackdropView = null; }
        if (liveBackdrop != null) { liveBackdrop.close(); liveBackdrop = null; }
        if (blurTempView != null) { blurTempView.close(); blurTempView = null; }
        if (blurTemp != null) { blurTemp.close(); blurTemp = null; }
        if (blurredView != null) { blurredView.close(); blurredView = null; }
        if (blurred != null) { blurred.close(); blurred = null; }
        for (int i = 0; i < glassLow.length; i++) {
            if (glassLowView[i] != null) { glassLowView[i].close(); glassLowView[i] = null; }
            if (glassLow[i] != null) { glassLow[i].close(); glassLow[i] = null; }
        }
        texW = -1;
        texH = -1;
        blurW = -1;
        blurH = -1;
        texBlurDiv = -1;
        blurReady = false;
    }

    /**
     * 只释放「模糊」纹理，**保留 liveBackdrop（已拷好的干净世界）和各模块的 glassLow**。
     * div（液态玻璃精度）变化时用它 —— 这些缓冲区跟 div 无关，不该被连带清空。
     */
    private static void releaseBlurTextures() {
        if (blurTempView != null) { blurTempView.close(); blurTempView = null; }
        if (blurTemp != null) { blurTemp.close(); blurTemp = null; }
        if (blurredView != null) { blurredView.close(); blurredView = null; }
        if (blurred != null) { blurred.close(); blurred = null; }
        blurW = -1;
        blurH = -1;
        texBlurDiv = -1;
        blurReady = false;
    }

    /** 分辨率变了 / 资源要重建时调用。 */
    public static void release() {
        try {
            releaseTextures();
        }
        catch (Throwable ignored) {
        }
    }

    /** 已经报告过的「走兜底」原因 —— 每条只报一次，不刷屏 */
    private static final java.util.Set<String> REPORTED = new java.util.HashSet<>();

    /** 报告一次「这次没画成玻璃」的原因，用于定位「不生效」。 */
    private static void reportOnce(String why) {
        if (REPORTED.add(why)) {
            System.out.println("[sanr 液态玻璃] 跳过绘制：" + why);
        }
    }

    private static void warnChat(String msg) {        try {
            Minecraft mc = Minecraft.getInstance();
            if (mc != null && mc.player != null) {
                // 26.2 的 LocalPlayer 上叫 sendSystemMessage（不是 displayClientMessage）
                mc.player.sendSystemMessage(Component.literal("[sanr] " + msg));
            }
        }
        catch (Throwable ignored) {
        }
    }
}
