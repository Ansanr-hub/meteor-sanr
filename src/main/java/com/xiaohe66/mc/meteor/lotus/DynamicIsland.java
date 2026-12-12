/*
 * sanr：灵动岛（Dynamic Island）
 */
package com.xiaohe66.mc.meteor.lotus;

import com.xiaohe66.mc.meteor.lotus.mixin.GameModeAccessor;
import meteordevelopment.meteorclient.events.meteor.ActiveModulesChangedEvent;
import meteordevelopment.meteorclient.gui.GuiTheme;
import meteordevelopment.meteorclient.gui.widgets.WWidget;
import meteordevelopment.meteorclient.gui.widgets.containers.WVerticalList;
import meteordevelopment.meteorclient.events.render.Render2DEvent;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.ColorSetting;
import meteordevelopment.meteorclient.settings.DoubleSetting;
import meteordevelopment.meteorclient.settings.EnumSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.utils.render.RenderUtils;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import baritone.api.BaritoneAPI;
import baritone.api.process.IMineProcess;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 灵动岛：屏幕顶部居中一条会「呼吸」的信息胶囊。
 *
 * <p>收起时是一颗小胶囊，信息多了自动展开成竖排卡片；
 * 使用 / 挖掘时切进度态。宽度**始终随内容变化** —— 这就是「灵动」的来源。
 */
public class DynamicIsland extends Module {

    /** 没内容时的最小态长什么样 */
    public enum Shape {
        胶囊,
        圆形,
        圆环
    }

    /** 最小态中间放什么 */
    public enum Dot {
        无,
        手持物品,
        小圆点
    }

    /** 岛当前显示什么 */
    public enum Mode {
        有内容时,
        总是,
        关闭
    }

    private final SettingGroup sgMain = this.settings.getDefaultGroup();
    private final SettingGroup sgItems = this.settings.createGroup("显示项");
    private final SettingGroup sgColors = this.settings.createGroup("配色");

    // ---------------------------------------------------------------- 主设置
    public final Setting<Mode> mode = new EnumSetting.Builder<Mode>()
        .name("显示")
        .description("什么时候显示这个岛。")
        .defaultValue(Mode.有内容时)
        .build();

    public final Setting<Double> scale = new DoubleSetting.Builder()
        .name("大小")
        .description("整个岛的缩放倍数。1.0 = 原始大小。\n"
            + "用矩阵缩放，字和圆角一起放大，不会糊。")
        .defaultValue(1.0)
        .min(0.4).max(3.0)
        .sliderRange(0.6, 2.0)
        .build();

    public final Setting<Integer> xOffset = new IntSetting.Builder()
        .name("水平偏移")
        .description("在「居中」的基础上左右平移。0 = 正好居中，负数往左。")
        .defaultValue(0)
        .min(-2000).max(2000)
        .sliderRange(-400, 400)
        .build();

    public final Setting<Integer> yOffset = new IntSetting.Builder()
        .name("顶部偏移")
        .description("距屏幕上边缘的像素数。")
        .defaultValue(19)
        .min(0).max(400)
        .sliderRange(0, 120)
        .build();

    public final Setting<Integer> radius = new IntSetting.Builder()
        .name("圆角")
        .description("收起态圆角。设成高度的一半（13）就是完整胶囊。")
        .defaultValue(13)
        .min(0).max(30)
        .sliderRange(0, 26)
        .build();

    public final Setting<Integer> expandRadius = new IntSetting.Builder()
        .name("展开圆角")
        .description("展开态圆角。拉到 40 = 无论岛多高都顶成完整胶囊（最圆）。")
        .defaultValue(40)
        .min(0).max(30)
        .sliderRange(0, 26)
        .build();

    public final Setting<Shape> shape = new EnumSetting.Builder<Shape>()
        .name("最小态形状")
        .description("没有内容可显示时，岛缩成什么样。\n"
            + "胶囊 = 一条小胶囊（会走液态玻璃）；圆形 = 实心小圆；圆环 = 中间镂空的环。\n"
            + "★ 圆环是纯色绘制的（中间要镂空），不参与液态玻璃。")
        .defaultValue(Shape.胶囊)
        .build();

    public final Setting<Integer> ringThickness = new IntSetting.Builder()
        .name("环的粗细")
        .description("只有「圆环」形状用得到。")
        .defaultValue(3)
        .min(1).max(12)
        .sliderRange(1, 8)
        .visible(() -> this.shape.get() == Shape.圆环)
        .build();

    public final Setting<Dot> minimalDot = new EnumSetting.Builder<Dot>()
        .name("最小态内容")
        .description("圆里放什么。")
        .defaultValue(Dot.手持物品)
        .build();

    public final Setting<Integer> height = new IntSetting.Builder()
        .name("收起高度")
        .defaultValue(26)
        .min(16).max(60)
        .sliderRange(16, 40)
        .build();

    public final Setting<Double> animSpeed = new DoubleSetting.Builder()
        .name("动画速度")
        .description("展开 / 收起的过渡快慢。0.12 左右比较接近 iOS 的手感。")
        .defaultValue(0.12)
        .min(0.02).max(0.6)
        .sliderRange(0.04, 0.4)
        .build();

    public final Setting<Boolean> doBlur = new BoolSetting.Builder()
        .name("启用模糊")
        .description("调用 MC 的整屏模糊 —— 岛画在模糊层上面，"
            + "所以**整个背景（世界）会变模糊**，岛和文字保持清晰。\n"
            + "这就是参考模组「Enable Blur」的做法。\n"
            + "★ 模糊强度跟随 MC 设置：视频设置 → 无障碍 → 菜单背景模糊（0~10）。\n"
            + "⚠ 性能：模糊是**全屏后处理，每帧跑一遍**，本身就有固定开销；"
            + "装了光影的话更重。默认关 —— 想要毛玻璃感再开，卡了就关。")
        .defaultValue(false)
        .build();

    /** 背景不透明度 —— 一个直接可调的滑块，覆盖「背景色」里的透明度 */
    public final Setting<Integer> bgOpacity = new IntSetting.Builder()
        .name("背景不透明度")
        .description("0 = 全透明（只剩图标和文字），100 = 完全实心。\n"
            + "这是便捷开关 —— 它**覆盖**「配色 → 背景色」里的透明度，"
            + "调这个就行，不用去颜色选择器里改。")
        .defaultValue(94)
        .min(0).max(100)
        .sliderRange(0, 100)
        .build();

    public final Setting<Boolean> glass = new BoolSetting.Builder()
        .name("玻璃质感")
        .description("顶边高光 + 底边阴影 + 一圈细描边。\n"
            + "★ 默认关：参考模组是**纯色均匀**的，这些效果会造成上下左右的色差。"
            + "想要玻璃感再开。")
        .defaultValue(false)
        .build();

    public final Setting<Integer> gradStrength = new IntSetting.Builder()
        .name("渐变强度")
        .description("背景从上到下的明暗差。0 = 纯色（参考模组就是纯色，颜色均匀）。")
        .defaultValue(0)
        .min(0).max(100)
        .sliderRange(0, 100)
        .visible(this.glass::get)
        .build();

    public final Setting<Integer> glassHighlight = new IntSetting.Builder()
        .name("高光强度")
        .description("顶边那条亮的明显程度。")
        .defaultValue(45)
        .min(0).max(120)
        .sliderRange(0, 90)
        .visible(this.glass::get)
        .build();

    // ================= ★ 真·液态玻璃（和「背包显示」同一套渲染）=================
    //
    //  原理和「真·毛玻璃」完全不同：
    //    · 真·毛玻璃 = 调 MC 的整屏后处理把「到此为止的画面」糊掉（全屏、无区域）
    //    · 液态玻璃 = 自己抓一份画面 → 高斯模糊 → 在 fragment shader 里
    //      用 sdgBox 的 SDF 解析地算圆角、按 SDF 法线做折射取色 + 色散，
    //      再叠菲涅尔边缘光 / 高光 / 柔和投影。
    //  所以它的圆角是**解析**的（没有 fill 的楼梯台阶），而且只作用于岛本身。

    public final Setting<Boolean> liquidGlass = new BoolSetting.Builder()
        .name("液态玻璃")
        .description("真·液态玻璃：抓身后的世界 → 高斯模糊 → SDF 圆角 + 折射 + 色散 + 菲涅尔。\n"
            + "★ 开启后会**接管底板**：渐变底自动让位，「真·毛玻璃」的全屏模糊也会跳过。\n"
            + "（想要参考模组那种「整个背景糊掉」的效果，请用上面的「真·毛玻璃」）")
        .defaultValue(false)
        .build();

    public final Setting<Integer> lgBlur = new IntSetting.Builder()
        .name("液态玻璃模糊")
        .description("模糊半径（像素）。8~16 比较像玻璃，调大更磨砂。")
        .defaultValue(10)
        .min(1).max(48)
        .sliderRange(2, 24)
        .visible(this.liquidGlass::get)
        .build();

    public final Setting<Integer> lgTint = new IntSetting.Builder()
        .name("液态玻璃色调")
        .description("用「背景色」给玻璃罩色的程度（0~100）。0 = 纯玻璃不染色。\n"
            + "★ 设 0 时玻璃只有模糊+边缘光 —— 背后是天空/纯色墙面时几乎看不出效果，\n"
            + "  建议 20~40（玻璃会带上背景色的淡淡一层，更有质感）。")
        .defaultValue(20)
        .min(0).max(100)
        .sliderRange(0, 100)
        .visible(this.liquidGlass::get)
        .build();

    public final Setting<Integer> lgShadow = new IntSetting.Builder()
        .name("液态玻璃投影")
        .description("岛四周的柔和投影（0~100）。0 = 不画。")
        .defaultValue(21)
        .min(0).max(100)
        .sliderRange(0, 100)
        .visible(this.liquidGlass::get)
        .build();

    /** 模糊精度（降采样倍率）。 */
    public enum BlurQuality {
        /** 全分辨率 —— 最清晰，也最慢 */
        高,
        /** 半分辨率 —— 默认，肉眼几乎看不出差别 */
        中,
        /** 1/4 分辨率 —— 最快 */
        低
    }

    /**
     * 模糊精度 —— 控制模糊 pass 跑在几分之一分辨率上。
     *
     * <p>玻璃本来就是糊的，降分辨率再放大回来几乎看不出来，
     * 但全屏采样数成平方下降（1/2 → 1/4，1/4 → 1/16）。
     */
    public final Setting<BlurQuality> lgQuality =
        new meteordevelopment.meteorclient.settings.EnumSetting.Builder<BlurQuality>()
        .name("液态玻璃精度")
        .description("模糊的分辨率，越低越快：\n"
            + "高 = 全分辨率（最清晰、最慢）\n"
            + "中 = 半分辨率（默认，基本看不出差别）\n"
            + "低 = 1/4 分辨率（最快）\n"
            + "★ 两个模块都开时取更省的那个 —— 整帧只算一份模糊，两块玻璃共用")
        .defaultValue(BlurQuality.中)
        .visible(this.liquidGlass::get)
        .build();

    /** 色散强度 —— 玻璃边缘把光拆成 RGB 的程度。设 0 = 关闭（顺便省 2 次纹理采样）。 */
    public final Setting<Integer> lgDispersion = new IntSetting.Builder()
        .name("液态玻璃色散")
        .description("玻璃边缘把光拆成红绿蓝的程度（0~100）。\n"
            + "★ 设成 0 = 关闭色散 —— 除了观感更干净，还能省掉 2 次纹理采样（更快）")
        .defaultValue(35)
        .min(0).max(100)
        .sliderRange(0, 100)
        .visible(this.liquidGlass::get)
        .build();

    /**
     * 裁剪优化 —— **已移除**（2026-10-19）。
     *
     * <p>裁剪是「玻璃只写自己那块区域」的保证。不裁剪时玻璃 pass 会写满全屏，
     * 把同帧其它模块（背包）画好的玻璃整个覆盖掉 → 表现为「同时只能显示一块玻璃」。
     * 改为**无条件开启**，不再暴露给用户。
     */

    /** 半分辨率玻璃（性能档）：像素量÷4，但玻璃偏糊、细线/小字会轻微抖动。默认关（清晰）。 */
    public final Setting<Boolean> lgHalfRes = new BoolSetting.Builder()
        .name("半分辨率(性能)")
        .description("玻璃用半分辨率渲染：省一半以上 GPU，但玻璃内容偏糊、\n"
            + "小数字可能轻微抖动。追求清晰就保持关闭。")
        .defaultValue(false)
        .build();

    public final Setting<Boolean> glow = new BoolSetting.Builder()
        .name("外发光")
        .description("岛外圈的一层辉光 —— 这套设计最有辨识度的地方。")
        .defaultValue(false)
        .build();

    public final Setting<Integer> glowSize = new IntSetting.Builder()
        .name("发光半径")
        .defaultValue(5)
        .min(1).max(20)
        .sliderRange(1, 14)
        .visible(this.glow::get)
        .build();

    // ---------------------------------------------------------------- 显示项
    public final Setting<Boolean> showTab = new BoolSetting.Builder()
        .name("Tab 列表人数")
        .defaultValue(true)
        .build();

    public final Setting<Boolean> showUse = new BoolSetting.Builder()
        .name("使用物品进度")
        .description("吃东西 / 喝药 / 拉弓时的进度环。")
        .defaultValue(true)
        .build();

    public final Setting<Boolean> showBreak = new BoolSetting.Builder()
        .name("挖掘进度")
        .description("挖方块时的进度环 + 方块名。")
        .defaultValue(true)
        .build();

    public final Setting<Boolean> showHand = new BoolSetting.Builder()
        .name("手持物品")
        .description("显示主手物品的图标和名字。")
        .defaultValue(true)
        .build();

    public final Setting<Boolean> notifyModules = new BoolSetting.Builder()
        .name("模块开关通知")
        .description("开启 / 关闭 Meteor 模块时，岛上弹一条提示。")
        .defaultValue(true)
        .build();

    public final Setting<Double> noteDuration = new DoubleSetting.Builder()
        .name("通知停留")
        .description("一条通知在岛上停留多少秒。")
        .defaultValue(2.5)
        .min(0.5).max(15.0)
        .sliderRange(1.0, 6.0)
        .visible(this.notifyModules::get)
        .build();

    public final Setting<Boolean> showTarget = new BoolSetting.Builder()
        .name("目标信息")
        .description("准星指向的玩家/生物：名字 + 血量条。"
            + "移开视线后还会停留几秒（目标停留）。")
        .defaultValue(true)
        .build();

    public final Setting<Double> targetHold = new DoubleSetting.Builder()
        .name("目标停留")
        .description("移开视线后，目标信息还停留多少秒。")
        .defaultValue(5.0)
        .min(1.0).max(20.0)
        .sliderRange(1.0, 10.0)
        .visible(this.showTarget::get)
        .build();

    public final Setting<Boolean> showPing = new BoolSetting.Builder()
        .name("延迟")
        .description("显示与服务器的延迟（毫秒）。")
        .defaultValue(false)
        .build();

    public final Setting<Boolean> showServer = new BoolSetting.Builder()
        .name("服务器")
        .description("显示当前服务器的地址。单人模式显示「本地」。")
        .defaultValue(false)
        .build();

    public final Setting<Boolean> showCoords = new BoolSetting.Builder()
        .name("坐标")
        .defaultValue(false)
        .build();

    public final Setting<Integer> showDist = new IntSetting.Builder()
        .name("坐标精度")
        .defaultValue(0)
        .min(0).max(3)
        .sliderRange(0, 3)
        .visible(this.showCoords::get)
        .build();

    // ---------------------------------------------------------------- 配色
    public final Setting<SettingColor> cBg = new ColorSetting.Builder()
        .name("背景色")
        .description("透明度拉低能看到后面；拉满就是实心。\n"
            + "视频里草地是透出来的，默认给得比较低（约 68%）。")
        // ★ 240 ≈ 透出 5% —— 和参考模组（242/252）同档：
        //   有一点玻璃的通透感，又几乎不影响均匀。渲染 bug 修完后透明是安全的。
        .defaultValue(new SettingColor(16, 16, 20, 240))
        .build();

    public final Setting<SettingColor> cText = new ColorSetting.Builder()
        .name("文字色")
        .defaultValue(new SettingColor(255, 255, 255, 255))
        .build();

    public final Setting<SettingColor> cAccent1 = new ColorSetting.Builder()
        .name("强调色 1")
        .description("数值、主要高亮。")
        .defaultValue(new SettingColor(0x8A, 0xB4, 0xF8, 255))
        .build();

    public final Setting<SettingColor> cAccent2 = new ColorSetting.Builder()
        .name("强调色 2")
        .description("进度环、次级高亮。")
        .defaultValue(new SettingColor(0xC4, 0xA7, 0xF5, 255))
        .build();

    public final Setting<SettingColor> cMuted = new ColorSetting.Builder()
        .name("弱化色")
        .description("单位、次要文字。")
        .defaultValue(new SettingColor(0x9A, 0xA0, 0xA6, 255))
        .build();

    public final Setting<SettingColor> cGlow = new ColorSetting.Builder()
        .name("发光的颜色")
        .defaultValue(new SettingColor(168, 85, 247, 40))
        .visible(this.glow::get)
        .build();

    // ---------------------------------------------------------------- 内部
    /** 一行内容 */
    private static final class Row {
        int icon;             // 0=无 1=列表 2=使用 3=挖掘 4=坐标 5=开 6=关
        //  ★ 字符串字段**必须给默认空串，不能留 null**。
        //    绘制时是 `if (!r.label.isEmpty())` —— label 为 null 直接 NPE，
        //    而且是在渲染循环里抛，**整局游戏崩溃**。
        //    我加「手持物品行」时只设了 value，忘了 label，当场炸穿。
        String label = "";
        String value = "";
        String unit = "";
        float progress = -1;  // <0 表示不放进度条
        int color;
        int big;              // 非 0 时，value 用这个颜色当"大号数字"画
        int valueColor = 0;   // 非 0 时 value 用这个颜色（默认跟强调色走）
        ItemStack item;       // 非 null 时，图标位置改画**真实物品图标**
        boolean toggle;       // true 时，图标位置改画**滑块开关**（关在左、开在右）
        float togglePos;      // 滑块动画位置 0..1（0=钮在左，1=钮在右）
    }

    private final List<Row> rows = new ArrayList<>();

    // ---- 模块开关通知 ----
    /** 一条通知 */
    private static final class Note {
        final String text;
        final boolean on;
        final long expireAt;
        /** 滑块动画位置：0=关（钮在左），1=开（钮在右）。每帧向目标插值。 */
        float knobAnim = 0f;

        Note(String text, boolean on, long expireAt) {
            this.text = text;
            this.on = on;
            this.expireAt = expireAt;
        }
    }

    /** 滑块轨道贴图（白色圆角胶囊，512x48）+ 圆钮贴图（白圆 128x128）。 */
    private static final Identifier TOGGLE_TRACK_TEX =
        Identifier.fromNamespaceAndPath("sanr", "textures/gui/round_cap.png");
    private static final Identifier TOGGLE_KNOB_TEX =
        Identifier.fromNamespaceAndPath("sanr", "textures/gui/astra_bar_knob.png");

    private final java.util.Deque<Note> notes = new java.util.ArrayDeque<>();

    /**
     * 延迟绘制的物品：[x, y, ItemStack]。
     *
     * <p>★ MC 26.2 的 GUI 渲染是**分层批处理**的：fill 这类矩形和
     * 物品（item）可能不在同一批里，顺序不保证。实测物品被
     * 我画的底座**盖住了**（方块里是空的）。
     * 所以：画行的时候只记录位置，**最后统一画物品** —— 保证在最上层。
     */
    private final java.util.List<Object[]> itemDraws = new ArrayList<>();

    /** 当前显示的行是不是"模块开关通知" —— 通知态的背景要更透（模糊已把背景磨平） */
    private boolean showingNotifications = false;

    // ---- 目标追踪（TargetHUD）----
    private LivingEntity target;
    private long targetExpire = 0;
    // Baritone 自动挖掘：上次矿点数 / 时间 / 平滑速度 / 任务内最大矿点数（进度分母）
    private int btLastLeft = -1;
    private long btLastNanos = 0L;
    private float btRate = 0f;
    private int btMaxSeen = 0;

    /** 上一次的"已开启模块名"集合，用来做差集找出是哪个模块被切了 */
    private final java.util.Set<String> lastActive = new java.util.HashSet<>();
    private boolean noteInit = false;

    // ---- 行内元素的尺寸常量 ----
    //  ★ 量宽度和实际绘制**必须用同一组常量**。
    //    之前两处各写各的（量宽用 15/22，绘制用 13/27），
    //    结果岛要么偏窄把文字挤出去、要么偏宽留一片空 —— 对了半天对不上。
    private static final int ICON_SZ = 14;     // 图标边长
    private static final int ICON_GAP = 6;
    private static final int RING_R = 9;       // 环半径（外径 = (R + LW/2) * 2 = 21~22）
    private static final int RING_LW = 3;      // 环线宽
    private static final int RING_GAP = 7;
    /**
     * 超采样倍数。**1 = 关闭超采样**。
     *
     * <p>★ 关掉的原因：3 倍超采样时，圆角行的 fill 高度是 1/3 逻辑像素 ——
     * 这种**亚像素矩形在光栅化时会成片丢失**，实测表现为：
     * 岛的两端（圆角区）没被填充，露出背景 → 用户看到「左右和中间颜色不一样」。
     * 已在 `roundRectGradient` 里把行高改成整像素，但圆角行仍出问题。
     *
     * <p>回到 1 倍：所有 fill 都是整像素，形状必然完整。
     * 圆角的平滑靠 `roundRectGradient` 里的**柔边**（1px 半透明）来做。
     */
    private static final int SS_FACTOR = 1;

    /**
     * 液态玻璃的最近一次状态 —— <b>只在状态变化时打日志</b>，用来定位「不生效」。
     * <pre>
     *   0=未初始化  1=开关没开  2=服务停用  3=矩形非法
     *   4=方框登记失败  10=生效  11=渲染失败  12=异常
     * </pre>
     */
    private static int LG_STATE = 0;

    // ---- jar 更新监视 ----
    //
    //  ★ 反复踩的坑：Fabric 在**启动时**给 mod 的 jar 建类索引，运行期间不更新。
    //    游戏运行时替换 jar，新 jar 里**新增的类**在当前进程里找不到
    //    → 报 `Failed to load class file for 'xxx'`（音乐播放器已经中过 4 次）。
    //    这里每 5 秒比对一次" jar 文件修改时间 "与"启动时记下的值"，
    //    发现被替换就给聊天栏打醒目提示，明确告诉用户要完全退出游戏。
    private static long jarMtimeAtLoad = -1;
    private long lastJarCheckMs = 0;
    private boolean jarWarned = false;

    @EventHandler
    private void onJarWatch(meteordevelopment.meteorclient.events.world.TickEvent.Post event) {
        long now = System.currentTimeMillis();
        if (now - this.lastJarCheckMs < 5000L) return;
        this.lastJarCheckMs = now;
        try {
            java.security.CodeSource cs = DynamicIsland.class.getProtectionDomain().getCodeSource();
            if (cs == null) return;
            java.io.File f = new java.io.File(cs.getLocation().toURI());
            long m = f.lastModified();
            if (jarMtimeAtLoad < 0) {
                jarMtimeAtLoad = m;
                return;
            }
            if (m != jarMtimeAtLoad && !this.jarWarned) {
                this.jarWarned = true;
                warning("§c§l⚠ sanr 的 jar 已被替换！");
                warning("§7请§f§l完全退出游戏§7§l再启动 —— 现在这局是旧版的类，"
                    + "新增的功能会报 Failed to load class file");
            }
        }
        catch (Throwable ignored) {
        }
    }

    private static final int ELEM_GAP = 5;     // 文字之间
    //  进度行是**两行**：上面一行名字，下面一行整宽进度条 + 右侧百分比
    private static final int BAR_H = 3;        // 进度条厚度
    private static final int BAR_GAP = 3;      // 文字与条的间距
    private static final int PCT_SZ = 9;       // 百分比字号

    // 动画当前值（逐帧逼近目标值）
    private float aW, aH, aR;
    private boolean aInit = false;
    /** 配置自检只打一次 */
    private boolean cfgLogged = false;
    /** 「发光颜色是纯黑」的告警只打一次 */
    private boolean blackGlowWarned = false;
    /** 上一次打印过的布局串（变化才打） */
    private String lastLayout = "";

    public DynamicIsland() {
        super(Sanr.SANR, "灵动岛", "屏幕顶部居中的信息胶囊，随内容伸缩。");

        // ★★ 所有设置都必须 add 进 SettingGroup，否则界面上展开是空的！
        //    定义 `public final Setting<...> xxx = new XxxSetting.Builder()...`
        //    并不会自动注册 —— 它只是建了个对象。漏了这一步，
        //    设置页里三个分组全是空的（我就漏过，被用户当场发现）。
        // —— General ——
        this.sgMain.add((Setting) this.mode);
        this.sgMain.add((Setting) this.notifyModules);
        this.sgMain.add((Setting) this.noteDuration);
        this.sgMain.add((Setting) this.shape);
        this.sgMain.add((Setting) this.ringThickness);
        this.sgMain.add((Setting) this.minimalDot);
        this.sgMain.add((Setting) this.scale);
        this.sgMain.add((Setting) this.xOffset);
        this.sgMain.add((Setting) this.yOffset);
        this.sgMain.add((Setting) this.radius);
        this.sgMain.add((Setting) this.expandRadius);
        this.sgMain.add((Setting) this.height);
        this.sgMain.add((Setting) this.animSpeed);
        this.sgMain.add((Setting) this.doBlur);
        this.sgMain.add((Setting) this.bgOpacity);
        this.sgMain.add((Setting) this.glass);
        this.sgMain.add((Setting) this.gradStrength);
        this.sgMain.add((Setting) this.glassHighlight);
        this.sgMain.add((Setting) this.liquidGlass);
        this.sgMain.add((Setting) this.lgBlur);
        this.sgMain.add((Setting) this.lgTint);
        this.sgMain.add((Setting) this.lgShadow);
        this.sgMain.add((Setting) this.lgQuality);
        this.sgMain.add((Setting) this.lgDispersion);
        // ★ 2026-10-19：本模块的「半分辨率(性能)」是**全局唯一**的半/全分辨率开关
        //   ——背包显示跟随它，不再单独设。混用会导致两者互相覆盖主画面。
        GlassService.halfResSource = this.lgHalfRes::get;
        // ★ 2026-10-18：「液态玻璃精度」也提升为全局唯一设置（背包跟随）。
        //   否则两个模块精度不同（背包高=div1、岛低=div4），渲染顺序一翻转
        //   div 就跳变 → 每帧重建模糊纹理 → 卡顿。
        GlassService.blurDivSource = () -> qualityToDivisor(this.lgQuality.get());
        this.sgMain.add((Setting) this.lgHalfRes);
        this.sgMain.add((Setting) this.glow);
        this.sgMain.add((Setting) this.glowSize);
        // —— 显示项 ——
        this.sgItems.add((Setting) this.showTab);
        this.sgItems.add((Setting) this.showUse);
        this.sgItems.add((Setting) this.showBreak);
        this.sgItems.add((Setting) this.showHand);
        this.sgItems.add((Setting) this.showPing);
        this.sgItems.add((Setting) this.showServer);
        this.sgItems.add((Setting) this.showCoords);
        this.sgItems.add((Setting) this.showDist);
        // —— 配色 ——
        this.sgColors.add((Setting) this.cBg);
        this.sgColors.add((Setting) this.cText);
        this.sgColors.add((Setting) this.cAccent1);
        this.sgColors.add((Setting) this.cAccent2);
        this.sgColors.add((Setting) this.cMuted);
        this.sgColors.add((Setting) this.cGlow);
    }

    /**
     * 模块界面顶部加一个「恢复默认」按钮。
     *
     * <p>为什么需要：设置一旦被改过就会**存进配置文件**，
     * 之后我改默认值对你没用 —— 老值一直盖着。
     * 与其让你一个个手动改回去，不如给个一键重置。
     */
    @Override
    public WWidget getWidget(GuiTheme theme) {
        WVerticalList list = theme.verticalList();
        // 注意：theme.button(String, ?) 的第二个参数是**图标**，不是回调。
        // 要绑回调得先建按钮，再设它的 action 字段。
        meteordevelopment.meteorclient.gui.widgets.pressable.WButton btn =
            theme.button("恢复默认（大小 / 位置 / 配色 / 渐变）");
        btn.action = this::resetAll;
        list.add(btn);
        return list;
    }

    /** 把所有设置恢复成默认值 */
    private void resetAll() {
        Setting<?>[] all = {
            this.mode, this.notifyModules, this.noteDuration,
            this.shape, this.ringThickness, this.minimalDot,
            this.scale, this.xOffset, this.yOffset,
            this.radius, this.expandRadius, this.height, this.animSpeed,
            this.glass, this.gradStrength, this.glassHighlight,
            this.glow, this.glowSize,
            this.showTab, this.showUse, this.showBreak, this.showHand,
            this.showCoords, this.showDist,
            this.cBg, this.cText, this.cAccent1, this.cAccent2,
            this.cMuted, this.cGlow,
        };
        for (Setting<?> st : all) {
            try {
                st.reset();
            }
            catch (Throwable ignored) {
            }
        }
        this.aInit = false;        // 让动画从当前尺寸重新长出来
        this.notes.clear();
    }

    @Override
    public void onActivate() {
        this.aInit = false;
    }

    /**
     * Meteor 的 {@code ActiveModulesChangedEvent} **不带是哪个模块**，
     * 只告诉你「活跃集合变了」。所以自己存一份上一次的集合，
     * 做差集就能知道谁被开、谁被关。
     */
    @EventHandler
    private void onActiveModulesChanged(ActiveModulesChangedEvent event) {
        if (mc.player == null) return;
        try {
            java.util.Set<String> now = new java.util.HashSet<>();
            for (Module m : Modules.get().getActive()) now.add(m.name);

            // 第一次只记录基线，不弹通知（否则开局会刷一屏）
            if (!this.noteInit) {
                this.lastActive.clear();
                this.lastActive.addAll(now);
                this.noteInit = true;
                return;
            }

            if (this.notifyModules.get()) {
                long dur = (long) (this.noteDuration.get() * 1_000_000_000L);
                long exp = System.nanoTime() + dur;
                // 新开的
                for (Module m : Modules.get().getActive()) {
                    if (!this.lastActive.contains(m.name)) {
                        this.notes.addLast(new Note(displayName(m), true, exp));
                    }
                }
                // 关掉的
                for (Module m : Modules.get().getAll()) {
                    if (this.lastActive.contains(m.name) && !now.contains(m.name)) {
                        this.notes.addLast(new Note(displayName(m), false, exp));
                    }
                }
                // 最多留 8 条，别堆着
                while (this.notes.size() > 8) this.notes.pollFirst();
            }

            this.lastActive.clear();
            this.lastActive.addAll(now);
        }
        catch (Throwable ignored) {
        }
    }

    /** 模块的显示名 —— 优先用本地化后的 title，退回内部 name */
    private static String displayName(Module m) {
        try {
            String t = m.title;
            if (t != null && !t.isEmpty()) return t;
        }
        catch (Throwable ignored) {
        }
        return m.name;
    }

    // ================================================================ 采集
    private void collect() {
        this.rows.clear();
        if (mc.player == null) return;

        // —— Baritone 自动挖掘状态（挖矿 process 活动时显示）：
        //    剩余已知矿点数 + 自己统计的挖掘速度 + 进度（按本任务见过的最大矿点数）。
        //    knownOreLocations 是 Baritone 内部私有字段，API 没暴露 → 反射读。
        if (this.showBreak.get()) {
            try {
                IMineProcess mine = BaritoneAPI.getProvider().getPrimaryBaritone().getMineProcess();
                if (mine.isActive() && mc.level != null) {
                    int left = readMineLeft(mine);
                    if (left >= 0) {
                        long now = System.nanoTime();
                        if (btLastLeft >= 0 && now > btLastNanos) {
                            double dt = (now - btLastNanos) / 1e9;
                            int delta = btLastLeft - left;
                            if (delta > 0 && dt > 0.05) {
                                float inst = (float) (delta / dt);
                                btRate = btRate <= 0 ? inst : btRate * 0.7f + inst * 0.3f;
                            }
                        }
                        btLastLeft = left;
                        btLastNanos = now;
                        if (left > btMaxSeen) btMaxSeen = left;

                        Row r = new Row();
                        r.label = "自动挖掘";
                        r.value = "剩 " + left + " 块";
                        if (btRate > 0.01f) r.unit = String.format("%.2f/s", btRate);
                        r.progress = btMaxSeen > 0
                            ? Math.max(0f, Math.min(1f, 1f - left / (float) btMaxSeen))
                            : -1f;
                        r.color = argb(this.cAccent1.get());
                        this.rows.add(r);
                    }
                }
            }
            catch (Throwable ignored) {
            }
        }

        // —— 挖掘：优先级最高，放最前
        if (this.showBreak.get()) {
            try {
                GameModeAccessor gm = (GameModeAccessor) mc.gameMode;
                float p = gm.sanr$destroyProgress();
                BlockPos bp = gm.sanr$destroyBlockPos();
                // ★ 三个条件缺一不可：
                //   ① 进度 > 0            ② 有目标坐标
                //   ③ 正在破坏（isDestroying）+ 那个位置不是空气
                //   少了 ③ 就会出现「挖掘 空气」—— 方块早挖掉了，
                //   但 destroyBlockPos 还留着旧坐标。
                boolean valid = p > 0f && bp != null && gm.sanr$isDestroying();
                if (valid && mc.level != null && mc.level.getBlockState(bp).isAir()) {
                    valid = false;
                }
                if (valid) {
                    Row r = new Row();
                    r.icon = 3;
                    r.label = "挖掘";
                    r.value = mc.level == null ? ""
                        : mc.level.getBlockState(bp).getBlock().getName().getString();
                    r.progress = Math.min(1f, p);
                    // ★ 「挖掘」标题按目标方块能不能挖变色：
                    //   硬度 < 0（基岩 / 传送门框架 / 命令方块等）且非创造模式 → 红；
                    //   能挖 → 绿。mc.level 在上面已判过非空。
                    boolean breakable = mc.player.getAbilities().instabuild
                        || mc.level.getBlockState(bp).getDestroySpeed(mc.level, bp) >= 0f;
                    r.color = breakable ? 0xFF4CD964 : 0xFFFF5A5A;
                    this.rows.add(r);
                }
            }
            catch (Throwable ignored) {
            }
        }

        // —— 使用 / 进食
        if (this.showUse.get() && mc.player.isUsingItem()) {
            int used = mc.player.getTicksUsingItem();
            int left = mc.player.getUseItemRemainingTicks();
            int total = Math.max(1, used + left);
            ItemStack st = mc.player.getUseItem();
            Row r = new Row();
            r.icon = 2;
            r.label = "使用";
            r.value = st.isEmpty() ? "" : st.getHoverName().getString();
            r.progress = Math.min(1f, used / (float) total);
            r.color = argb(this.cAccent1.get());
            this.rows.add(r);
        }

        // —— 模块开关通知（优先级：进度 > 通知 > 其他信息）
        //   照视频：**多条堆叠**（最多 4 条），每行一条，
        //   左边一个圆点，模块名白，状态词带色（开=绿，关=红）。
        //   有进度时不抢。
        this.showingNotifications = false;
        if (this.rows.isEmpty() && !this.notes.isEmpty()) {
            this.showingNotifications = true;
            long nowN = System.nanoTime();
            while (!this.notes.isEmpty() && this.notes.peekFirst().expireAt < nowN) {
                this.notes.pollFirst();
            }
            int green = argb(new SettingColor(0x5F, 0xD6, 0x8A, 255));
            int red = argb(new SettingColor(0xFF, 0x6B, 0x6B, 255));
            int count = 0;
            for (Note n : this.notes) {
                if (count >= 4) break;
                Row r = new Row();
                // ★ 用户要求：左边圆点改成滑块开关（关在左、开在右，带动画）
                r.toggle = true;
                r.togglePos = n.knobAnim;
                r.label = n.text;                 // 模块名（白）
                r.value = n.on ? "已开启" : "已关闭";
                r.valueColor = n.on ? green : red;
                r.color = n.on ? green : red;     // 开时轨道用状态色
                this.rows.add(r);
                count++;
            }
            if (!this.rows.isEmpty()) return;     // 有通知就独占
        }

        // —— Tab 列表人数
        if (this.showTab.get() && mc.getConnection() != null) {
            int n = mc.getConnection().getOnlinePlayers().size();
            Row r = new Row();
            r.icon = 1;
            r.label = "Tab";
            r.value = String.valueOf(n);
            r.unit = "人";
            r.color = argb(this.cAccent2.get());
            this.rows.add(r);
        }

        // —— 目标信息（TargetHUD）
        //  视频里的核心就是这个：准星指着谁，就显示谁的名字和血量条。
        //  移开视线后停留几秒再消失 —— TargetHUD 的标准行为。
        if (this.showTarget.get()) {
            LivingEntity t = null;
            try {
                // 26.2 里字段名是 hitResult（不是旧版的 crosshairTarget）
                if (mc.hitResult instanceof EntityHitResult ehr
                    && ehr.getEntity() instanceof LivingEntity le
                    && le.isAlive()) {
                    t = le;
                }
            }
            catch (Throwable ignored) {
            }
            long nowT = System.nanoTime();
            if (t != null) {
                this.target = t;
                this.targetExpire = nowT + (long) (this.targetHold.get() * 1_000_000_000L);
            }
            else if (this.target != null && nowT > this.targetExpire) {
                this.target = null;
            }
            if (this.target != null && this.target.isAlive()) {
                // ★ 照视频的 TargetHUD：大号血量数字 + 下面一条血量条。
                //   不写「目标」标签、不放百分比 —— 视频里没有这两个。
                //   ★ 用户要求：目标行不画图标（不要人形/手持物图标），
                //     r.item / r.icon 都不设即可。
                Row r = new Row();
                // ★ 目标的名字：getDisplayName 比 getName 更可靠 ——
                //   自定义名、队伍颜色、名字标签都能带上。
                //   万一还是空，退回类型名（如「苦力怕」），再不行退回类名做诊断。
                String nm = this.target.getDisplayName().getString();
                if (nm == null || nm.isEmpty()) {
                    nm = this.target.getType().getDescription().getString();
                }
                if (nm == null || nm.isEmpty()) {
                    nm = this.target.getClass().getSimpleName();
                }
                r.label = nm;
                float hp = this.target.getHealth();
                float max = Math.max(1f, this.target.getMaxHealth());
                r.value = String.valueOf(Math.round(hp));
                // ★ 用户要求：血量数字染成红色
                r.valueColor = 0xFFFF5A5A;
                r.progress = Math.min(1f, hp / max);
                r.color = argb(this.cText.get());
                this.rows.add(r);
            }
        }

        // —— 手持物品（当成普通一行，参与排版）
        addHandRow();

        // —— 服务器 + 延迟（合成一行，照视频的排版）
        //  视频里是：[图标] 服务器名 | 地址   43 ms
        //  名字是白色，地址跟在后面，延迟在最右（弱化色）。
        if ((this.showServer.get() || this.showPing.get()) && mc.player != null) {
            Row r = new Row();
            r.icon = 1;
            StringBuilder lb = new StringBuilder();
            StringBuilder vl = new StringBuilder();
            StringBuilder un = new StringBuilder();
            try {
                var sd = mc.getCurrentServer();
                if (this.showServer.get()) {
                    lb.append(sd != null && sd.name != null && !sd.name.isEmpty()
                        ? sd.name : "本地");
                    if (sd != null && sd.ip != null && !sd.ip.isEmpty()) {
                        lb.append(" | ");
                        vl.append(sd.ip);
                    }
                }
                if (this.showPing.get() && mc.getConnection() != null) {
                    var info = mc.getConnection().getPlayerInfo(mc.player.getUUID());
                    if (info != null) {
                        if (un.length() > 0) un.append("  ");
                        un.append(info.getLatency()).append(" ms");
                    }
                }
            }
            catch (Throwable ignored) {
            }
            r.label = lb.toString();
            r.value = vl.toString();
            r.unit = un.toString();
            r.color = argb(this.cText.get());
            this.rows.add(r);
        }

        // —— 坐标
        if (this.showCoords.get()) {
            int d = this.showDist.get();
            Row r = new Row();
            r.icon = 4;
            r.label = "";
            r.value = String.format(Locale.ROOT, "%." + d + "f %.0f %." + d + "f",
                mc.player.getX(), mc.player.getY(), mc.player.getZ());
            r.color = argb(this.cMuted.get());
            this.rows.add(r);
        }
    }

    /** 取当前该显示的那条通知（顺手清掉过期的） */
    private Note peekNote() {
        long now = System.nanoTime();
        while (!this.notes.isEmpty() && this.notes.peekFirst().expireAt < now) {
            this.notes.pollFirst();
        }
        return this.notes.peekFirst();
    }

    /**
     * 手持物品也做成**一行**，走正常的量宽 / 排版流程。
     *
     * <p>之前它是「单独画」的：展开态里右对齐画在岛右边，
     * 但图标右边的文字继续往右跑 —— **直接冲出岛外**。
     * 而且量宽度时按「跟在行末」算，两边对不上。
     * 做成行之后，宽度自动算进去，位置也不可能溢出。
     */
    private boolean addHandRow() {
        if (!this.showHand.get() || mc.player == null) return false;
        ItemStack st = mc.player.getMainHandItem();
        if (st.isEmpty()) return false;
        Row r = new Row();
        r.icon = 0;                       // 不用线条图标
        r.item = st;                      // 用真实物品图标
        r.value = st.getHoverName().getString();
        // ★ 用户要求：显示持有数量。只有 >1 才加（和原版物品栏角标一个逻辑，
        //   单个时不显示更干净）。
        int cnt = st.getCount();
        if (cnt > 1) {
            // ★ 用户要求：显示背包里这类物品**还剩多少**（总数，含手持的），
            //   并在第二行画进度条（相对 36 格全满 = 2304 个）。
            int total = 0;
            if (mc.player != null && mc.player.getInventory() != null) {
                for (ItemStack s : mc.player.getInventory().getNonEquipmentItems()) {
                    if (!s.isEmpty() && ItemStack.isSameItemSameComponents(s, st)) {
                        total += s.getCount();
                    }
                }
            }
            if (total <= 0) total = cnt;   // 兜底：统计失败就退回手持数
            r.value = st.getHoverName().getString() + " x" + total;
            r.progress = Math.min(1f, total / 2304f);
        }
        // ★ 用户要求：武器/工具显示耐久（有耐久的才显示），颜色随耐久渐变：
        //   满耐久 → 绿，快坏了 → 红，中间线性插值。
        else if (st.isDamageableItem() && st.getMaxDamage() > 0) {
            int max = st.getMaxDamage();
            int left = max - st.getDamageValue();
            r.value += " " + left + "/" + max;
            float f = Math.max(0f, Math.min(1f, left / (float) max));
            r.valueColor = lerpColor(0xFFFF5A5A, 0xFF4CD964, f);
        }
        // ★ 用户要求：附魔只显示「精准采集 / 时运 / 火焰附加 / 荆棘」
        //   （工具：精准/时运；剑：火焰附加；盔甲：荆棘。互斥，不会同现）。
        //   放 unit 位（灰色小字），不和耐久的渐变抢颜色。
        if (mc.level != null) {
            try {
                Registry<Enchantment> reg =
                    mc.level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
                int silk = EnchantmentHelper.getItemEnchantmentLevel(
                    reg.getOrThrow(Enchantments.SILK_TOUCH), st);
                int fort = EnchantmentHelper.getItemEnchantmentLevel(
                    reg.getOrThrow(Enchantments.FORTUNE), st);
                int fire = EnchantmentHelper.getItemEnchantmentLevel(
                    reg.getOrThrow(Enchantments.FIRE_ASPECT), st);
                int thorn = EnchantmentHelper.getItemEnchantmentLevel(
                    reg.getOrThrow(Enchantments.THORNS), st);
                if (silk > 0) r.unit = "精准采集";
                else if (fort > 0) r.unit = "时运" + roman(fort);
                else if (fire > 0) r.unit = "火焰附加";
                else if (thorn > 0) r.unit = "荆棘";
            }
            catch (Throwable ignored) {
            }
        }
        r.color = argb(this.cText.get());
        this.rows.add(r);
        return true;
    }

    // ================================================================ 渲染
    @EventHandler
    private void onRender2D(Render2DEvent event) {
        if (this.mode.get() == Mode.关闭) return;

        // —— 滑块动画：每条通知的圆钮位置向目标（开=1/关=0）插值。
        //   0.12 = 约 25 帧滑到位（约 400ms），慢一点才看得出在滑动。
        for (Note n : this.notes) {
            float target = n.on ? 1f : 0f;
            n.knobAnim += (target - n.knobAnim) * 0.12f;   // 约 400ms，滑过去看得清
            if (Math.abs(target - n.knobAnim) < 0.01f) n.knobAnim = target;
        }
        // 注意：Options.hideGui（F1 隐藏 GUI）在 26.2 已被彻底移除，
        // 这里不能再判它 —— 项目里 fix_misc2.py 有记录，统一按「不判」处理。
        if (mc.player == null) return;

        this.itemDraws.clear();
        this.collect();
        // ★ 2026-10-18：没内容时**一律隐藏**（用户反馈"没东西也显示一块空白胶囊"）。
        //   之前液态玻璃开启时会保留一个最小态，初衷是让用户看得出玻璃在工作，
        //   但实际观感是"凭空多一块空面板" —— 现在只有 mode=总是 才保留。
        if (this.rows.isEmpty()) {
            if (this.mode.get() != Mode.总是) {
                this.aInit = false;
                return;
            }
        }

        // ---- 量尺寸 ----
        int padX = 13;
        int gap = 8;
        int rowH = 13;
        int lineH = 17;
        int iconSz = 15;

        // ★ 进度行比普通行**高一倍**（上面名字、下面整宽进度条）
        int PROG_H = rowH + BAR_GAP + BAR_H + 1 + PCT_SZ;   // ≈ 13+3+3+1+9 = 29
        boolean expanded = this.rows.size() > 1;
        int contentH = 0;
        for (int i = 0; i < this.rows.size(); i++) {
            contentH += (this.rows.get(i).progress >= 0) ? PROG_H : rowH;
            if (i > 0) contentH += 4;                        // 行间距
        }
        int h = expanded ? contentH + 18 : this.height.get();
        if (this.rows.size() == 1 && this.rows.get(0).progress >= 0) {
            h = PROG_H + 14;                                 // 单条进度行也要够高
        }

        // 完全没内容 → 最小态（圆 / 环 / 小胶囊）
        boolean minimal = this.rows.isEmpty();
        if (minimal) {
            h = this.height.get();
            expanded = false;
        }

        // 逐行量宽，取最宽的那行决定岛宽
        int w = 0;
        for (Row r : this.rows) {
            // 第一行：图标 + 标签 + 值 + 单位
            int l1 = 0;
            if (r.icon != 0 || r.item != null) l1 += ICON_SZ + ICON_GAP;
            if (!r.label.isEmpty()) l1 += mc.font.width(r.label) + ELEM_GAP;
            l1 += mc.font.width(r.value) + ELEM_GAP;
            if (r.unit != null && !r.unit.isEmpty()) l1 += mc.font.width(r.unit) + ELEM_GAP;
            // 第二行（只有进度行有）：条 + 百分比
            int l2 = 0;
            if (r.progress >= 0) {
                l2 = 60 + ELEM_GAP
                   + mc.font.width((int) (r.progress * 100) + "%") + ELEM_GAP;
            }
            w = Math.max(w, Math.max(l1, l2));
        }
        if (minimal) {
            // 圆形 / 圆环：正方形 → 画出来就是圆；胶囊：留一条最小宽度
            w = (this.shape.get() == Shape.胶囊) ? 44 : h;
        }
        else {
            w = Math.max(w, 40) + padX * 2;
        }

        // ---- 动画 ----
        float speed = (float) (double) this.animSpeed.get();
        float tr = expanded ? this.expandRadius.get() : this.radius.get();
        if (!this.aInit) {
            this.aW = w; this.aH = h; this.aR = tr; this.aInit = true;
        }
        else {
            this.aW += (w - this.aW) * speed;
            this.aH += (h - this.aH) * speed;
            this.aR += (tr - this.aR) * speed;
        }
        int dw = Math.round(this.aW);
        int dh = Math.round(this.aH);
        int dr = Math.round(this.aR);

        // ---- 整体缩放 + 定位 ----
        //  用矩阵缩放整个岛（连字一起放大，不会糊）。
        //  缩放后坐标系也被放大，所以「屏幕宽度」要换算回缩放空间：
        //      screenW / sc
        //  X 偏移同理；居中逻辑不变，只是单位变了。
        double scD = this.scale.get();
        float sc = (float) scD;
        if (sc < 0.05f) sc = 0.05f;
        boolean needScale = Math.abs(sc - 1f) > 0.001f;
        var pose = event.graphics.pose();
        if (needScale) {
            pose.pushMatrix();
            pose.scale(sc, sc);
        }
        int x = Math.round((event.screenWidth / sc - dw) / 2f)
              + Math.round(this.xOffset.get() / sc);
        int y = Math.round(this.yOffset.get() / sc);

        // ★ HUD 编辑框必须登记「岛实际画在哪」：下面 x/y 重算后是 offset/sc，
        //   pose 已 scale(sc)，所以屏幕坐标就是 xOffset/yOffset。
        //   原来登记的是「屏幕居中 + offset」另一套公式，和岛差了半个屏幕宽，框当然对不上；
        //   尺寸也改成真实 dw/dh 乘缩放（原来硬编码 200x48，动画展开时框更不准）。
        HudDrag.tick(this, this.xOffset.get(), this.yOffset.get(),
            Math.round(dw * sc), Math.round(dh * sc),
            () -> this.xOffset.get(),
            () -> this.yOffset.get(),
            v -> this.xOffset.set(v),
            v -> this.yOffset.set(v));
        x = Math.round(this.xOffset.get() / sc);
        y = Math.round(this.yOffset.get() / sc);

        // ★ 2026-10-20 诊断：岛的实际布局（变化才打）—— 和「黑块」尺寸对不上就说明黑块不是它画的
        {
            String lk = x + "," + y + "," + dw + "," + dh + "," + dr;
            if (!lk.equals(this.lastLayout)) {
                this.lastLayout = lk;
                System.out.println("[sanr 灵动岛][layout] x=" + x + " y=" + y
                    + " w=" + dw + " h=" + dh + " r=" + dr + " sc=" + sc);
            }
        }

        int bg = argb(this.cBg.get());
        // ★ 「背景不透明度」滑块覆盖「背景色」里的 alpha —— 方便直接调透明
        {
            int op = this.bgOpacity.get();
            if (op < 0) op = 0;
            if (op > 100) op = 100;
            bg = ((op * 255 / 100) << 24) | (bg & 0x00FFFFFF);
        }
        int txt = argb(this.cText.get());
        int acc1 = argb(this.cAccent1.get());
        int acc2 = argb(this.cAccent2.get());
        int muted = argb(this.cMuted.get());

        // ★ 2026-10-20 一次性配置自检 —— 排查「胶囊外一圈黑」到底是发光还是别的层。
        if (!cfgLogged) {
            cfgLogged = true;
            System.out.println("[sanr 灵动岛][cfg] 外发光=" + this.glow.get()
                + " 半径=" + this.glowSize.get()
                + " 发光色=" + String.format("#%08X", argb(this.cGlow.get()))
                + " 背景色=" + String.format("#%08X", bg)
                + " 不透明度=" + this.bgOpacity.get()
                + " 液态玻璃=" + this.liquidGlass.get()
                + " 玻璃质感=" + this.glass.get()
                + " 大小=" + this.scale.get()
                + " 圆角=" + this.radius.get());
        }

        // ---- 真·毛玻璃 ----
        //  原理：blurBeforeThisStratum() 让渲染器在「这一层之前」应用 MC 的
        //  模糊后处理（PostChain.process(mainRenderTarget)）——
        //  效果 = **到此为止已画的内容全部模糊**（世界 + 更早的 HUD），
        //  之后画的岛和文字不模糊。背景糊、岛清晰 = 毛玻璃。
        //  限制①：每帧只能调一次，重复调用抛 IllegalStateException
        //         —— 必须 try/catch，别人先调了就这帧没模糊，不能崩。
        //  限制②：没有区域参数，所以是全屏模糊（参考模组也是这么干的）。
        //  限制③：强度跟随 MC 的「菜单背景模糊」设置，代码里调不了。
        //
        //  ★ 液态玻璃模式下跳过 —— 它自带区域模糊（只糊岛的范围），
        //    两个一起开就是「先整屏糊一次、再在岛上糊一次」，白白多一个全屏 pass，
        //    而且岛里的内容会被糊两遍。
        if (this.doBlur.get() && !this.liquidGlass.get()) {
            try {
                event.graphics.blurBeforeThisStratum();
            }
            catch (Throwable ignored) {
                // 别的代码这帧已经调过了 → 这帧没模糊，仅此而已
            }
        }

        // ★ 通知态：**没有底板** —— 文字和圆点直接浮在模糊背景上（照视频）。
        //   不画发光、不画胶囊底、不画玻璃质感，只画行内容。
        if (this.showingNotifications) {
            // ★ 通知态也画玻璃底板：否则通知一出现岛就"只剩浮空文字、没了玻璃背景"，
            //   跟正常态不一致（用户报"灵动岛不显示"）。先画玻璃，文字再叠在上面。
            this.liquidGlassIsland(event, x, y, dw, dh, dr, bg, sc);
            int rowH2 = 13;
            int contentH2 = this.rows.size() * rowH2 + Math.max(0, this.rows.size() - 1) * 4;
            int ry = y + Math.max(3, (dh - contentH2) / 2);
            int txt2 = argb(this.cText.get());
            int acc12 = argb(this.cAccent1.get());
            int muted2 = argb(this.cMuted.get());
            for (Row r : this.rows) {
                ry = drawRow(event, r, x + 2, ry, dw - 4,
                    iconSz, txt2, acc12, acc12, muted2);
                ry += 4;
            }
            // 物品最后画（如有）
            for (Object[] d : this.itemDraws) {
                try {
                    RenderUtils.drawItem(event.graphics, (ItemStack) d[0],
                        (Integer) d[1], (Integer) d[2], 1f, false, null, false);
                }
                catch (Throwable ignored) {
                }
            }
            this.itemDraws.clear();
            if (needScale) pose.popMatrix();
            return;
        }

        // ---- 发光（正常坐标，**不进超采样**）----
        //  ★ 性能：发光是软光斑，不需要精度。之前把它放进 3 倍超采样，
        //    30 层 × ss 空间的圆角（每层几百个 fill）= 每帧 6000+ 矩形，
        //    直接把帧率拖垮（用户反馈「好卡」）。
        //    移回正常坐标、层数减半 —— 填充数降 20 倍，光晕依旧平滑
        //    （它的 alpha 是渐变的，台阶本就不明显）。
        if (this.glow.get()) {
            int gs = this.glowSize.get();
            int gc = argb(this.cGlow.get());
            int baseA = (gc >>> 24) & 0xFF;
            int rgb = gc & 0x00FFFFFF;
            // ★★ 2026-10-20：**纯黑发光 = 黑圈**，直接跳过。
            //   「发光」语义是把岛往外点亮；颜色纯黑时它只会画出一圈 ~20px 的黑色光晕
            //   （用户截图：胶囊外一圈黑边，每次都被误判成"玻璃背景坏了"）。
            //   想要投影请用「液态玻璃投影」设置，而不是把发光调成黑色。
            if (rgb == 0) {
                if (!this.blackGlowWarned) {
                    this.blackGlowWarned = true;
                    System.out.println("[sanr 灵动岛] 外发光颜色是纯黑，已跳过（否则就是一圈黑边）。"
                        + "要投影请用「液态玻璃投影」设置。");
                }
            }
            else if (baseA > 0) {
                int steps = Math.max(4, gs);            // 6 层足够（alpha 是渐变的）
                int per = Math.max(1, (int) (baseA * 1.6 / steps));
                for (int i = steps; i >= 1; i--) {
                    int rr = (int) Math.round((double) gs * i / steps);
                    if (rr < 1) rr = 1;
                    double t = (double) i / steps;
                    int a = (int) Math.round(per * Math.pow(1.0 - t + 1.0 / steps, 1.4));
                    if (a <= 0) continue;
                    roundRect(event, x - rr, y - rr, dw + rr * 2, dh + rr * 2,
                        dr + rr, (a << 24) | rgb);
                }
            }
        }

        // ---- 3 倍超采样：岛本体 + 玻璃（这部分才需要精度）----
        //  fill 只能整数坐标，圆角每行内缩取整 → 楼梯台阶。
        //  把坐标系缩小 3 倍、坐标放大 3 倍：台阶变成 1/3 大小。
        //  文字和物品在**正常坐标系**画（popMatrix 之后），保持清晰。
        final int SS = 3;
        pose.pushMatrix();
        pose.scale(1f / SS, 1f / SS);
        final int bx = x * SS, by = y * SS, bw = dw * SS, bh = dh * SS, br = dr * SS;

        // ---- 最小态：圆形 / 圆环 ----
        //  圆环用 ring() 画 —— 它是同心圆环，中间天然是镂空的，
        //  不像「画个圆再挖空」那样需要擦除（fill 做不到擦除）。
        if (minimal && this.shape.get() != Shape.胶囊) {
            int rad = bh / 2;
            if (this.shape.get() == Shape.圆形) {
                // ★ 液态玻璃：正圆就是「圆角 = 高度一半」的圆角矩形，
                //   SDF 画出来天然是圆 —— 一行搞定，不用另做一套。
                //   注意圆角要用 min(宽,高)/2，不能用用户的「圆角」设置。
                boolean lgMin = this.liquidGlassIsland(event, x, y, dw, dh,
                    Math.min(dw, dh) / 2f, bg, sc);
                int gs2 = (!lgMin && this.glass.get()) ? this.gradStrength.get() : 0;
                if (lgMin) {
                    // ★ 液态玻璃时什么都不画 —— shader 已有菲涅尔边缘光，
                    //   再叠 fill 的描边会"糊/双层"（和岛本体那边一个道理）
                }
                else if (gs2 > 0) {
                    float amp2 = gs2 / 100f;
                    roundRectGradient(event, bx, by, bw, bh, rad,
                        lighten(bg, 0.03f + amp2 * 0.27f),
                        darken(bg, 0.03f + amp2 * 0.42f));
                }
                else {
                    // 同上：纯色也走 gradient，避开亚像素行被丢的问题
                    roundRectGradient(event, bx, by, bw, bh, rad, bg, bg);
                }
                if (!lgMin && this.glass.get()) {
                    roundRectOutline(event, bx, by, bw, bh, rad, (26 << 24) | 0x00FFFFFF);
                }
            }
            else {
                // 圆环：中间是镂空的，SDF 只能画实心 —— 保持原样
                int th = Math.min(this.ringThickness.get() * SS, rad);
                ring(event, bx + bw / 2, by + bh / 2, rad - th / 2, 1f, th, bg);
            }
            drawMinimalDot(event, bx + bw / 2, by + bh / 2, rad, acc1, acc2);
            pose.popMatrix();
            if (needScale) pose.popMatrix();
            return;
        }

        // ---- 岛本体 ----
        //  用渐变而不是纯色填充 —— 玻璃透光不均匀，上亮下暗。
        //  这一步比描边/高光更能决定「像不像玻璃」。
        // ★ 通知态背景自动变透：模糊已经把背景磨平了，
        //   底色再那么实就把模糊盖住了 —— 视频里通知的底能看到模糊后的草地。
        if (this.showingNotifications) {
            int a = (bg >>> 24) & 0xFF;
            int na = Math.max(60, (int) (a * 0.6f));
            bg = (na << 24) | (bg & 0x00FFFFFF);
        }

        // ---- ★ 液态玻璃：一个全屏 pass 顶掉「逐行画圆角填充」----
        //  画成功的话下面整段填充都跳过，只留一圈极淡的外描边。
        //  （通知态在上面就 return 了，所以这里只处理正常态）
        boolean lgDrawn = this.liquidGlassIsland(event, x, y, dw, dh, dr, bg, sc);

        int gs = (!lgDrawn && this.glass.get()) ? this.gradStrength.get() : 0;
        if (lgDrawn) {
            // 底板已经由玻璃 pass 画好 —— 这里什么都不画
        }
        else if (gs > 0) {
            // ★ 幅度必须**有上限**。
            //   之前写成 lighten(bg, gs/100*0.55)，强度拉满时
            //   深色玻璃会被拉成 rgb(147,147,149) 的**浅灰** ——
            //   一块黑玻璃变成白塑料，完全不是那个意思。
            //   渐变只是「透光不匀」，不是「重新配色」：
            //   上限取 0.30，最多到 rgb(88,88,90)，始终是深色。
            float amp = gs / 100f;
            int topCol = lighten(bg, 0.03f + amp * 0.27f);
            int botCol = darken(bg, 0.03f + amp * 0.42f);
            roundRectGradient(event, bx, by, bw, bh, br, topCol, botCol);
        }
        else {
            // ★ 纯色也走 roundRectGradient（上下同色 = 纯色）。
            //   不能再走 roundRect —— 它的圆角段还是 **1 个超采样单位高**，
            //   亚像素矩形会被光栅化丢掉，岛上就会出现一块没填充的"洞"
            //   （用户截图实测：左上角 y=51..105 是纯黑 = 没画）。
            roundRectGradient(event, bx, by, bw, bh, br, bg, bg);
        }

        // ---- 玻璃质感 ----
        //  玻璃之所以"像玻璃"，靠的是这几个特征：
        //    ① 顶边一道受光高光   ② 底边一道暗边   ③ 极细的外描边
        if (lgDrawn) {
            // ★ 液态玻璃时这里**什么都不画** —— 和「背包显示」保持一致。
            //
            //   shader 里玻璃本身已经算好了菲涅尔边缘光 + 高光 + 柔和投影，
            //   再叠 fill 的外描边 = 两条边缘线贴在一起，看起来"糊/双层"。
            //   （之前在这里画了一圈 roundRectOutline，就是这个毛病。）
        }
        else if (this.glass.get()) {
            int hi = this.glassHighlight.get();
            // ① 顶边高光：一条内缩的圆角细线
            int hl = (Math.min(255, hi) << 24) | 0x00FFFFFF;
            roundRectTopEdge(event, bx + SS, by + SS, bw - SS * 2, br, SS, hl);
            // ② 底边暗边
            int sh = (Math.min(255, hi / 2) << 24) | 0x00000000;
            roundRectBottomEdge(event, bx + SS, by + bh - SS, bw - SS * 2, br, SS, sh);
            // ③ 外描边（很淡的一圈，把岛从背景里"切"出来）
            roundRectOutline(event, bx, by, bw, bh, br,
                (26 * SS << 24) | 0x00FFFFFF);
        }
        // ★ 背景层画完，退出超采样坐标系（文字/物品在正常坐标系画）
        pose.popMatrix();

        // ---- 内容 ----
        //  进度行是两行（名字 / 整宽条+百分比），普通行是一行。
        //  所以 y 要按"每行实际高度"累加，不能按固定行距。
        if (this.rows.isEmpty()) {
            // 没内容（只有「总是」模式会走到这）
        }
        else if (!expanded) {
            int rowHNow = this.rows.get(0).progress >= 0 ? PROG_H : rowH;
            int top = y + (dh - rowHNow) / 2;
            drawRow(event, this.rows.get(0), x + padX, top, dw - padX * 2,
                iconSz, txt, acc1, acc2, muted);
        }
        else {
            // ★ 内容必须按**岛的实际高度**垂直居中，不能用写死的偏移。
            //   原来写 `y + 9`：岛一动画（dh 还在变）或者高度算多了一点，
            //   文字就贴在顶部、下面空一大截 —— 看着就是「文字位置不对」。
            //   用 (dh - contentH) / 2 就永远居中，动画过程中也是。
            int ry = y + Math.max(3, (dh - contentH) / 2);
            for (Row r : this.rows) {
                ry = drawRow(event, r, x + padX, ry, dw - padX * 2,
                    iconSz, txt, acc1, acc2, muted);
                ry += 4;
            }
        }
        // ---- 物品最后画：保证盖在底座上面（见 itemDraws 注释）----
        for (Object[] d : this.itemDraws) {
            try {
                // ★ 必须用 8 参数版并把最后一个布尔传 **false**！
                //   6 参数版内部给这个布尔传 true → pose 额外除以 GUI Scale
                //   → 物品画在坐标的【一半位置】，根本不在我给的槽位里。
                //   （8 参数版的这个布尔 = "坐标是否已按 GUI 尺寸缩放"）
                RenderUtils.drawItem(event.graphics, (ItemStack) d[0],
                    (Integer) d[1], (Integer) d[2], 1f, false, null, false);
            }
            catch (Throwable ignored) {
            }
        }
        this.itemDraws.clear();
        if (needScale) pose.popMatrix();
    }

    /**
     * 画一行，返回**下一行的 y**。
     *
     * <p>两种形态（照视频）：
     * <pre>
     *   普通行：   [图标] 标签  数值 单位
     *   进度行：   [图标] 名字
     *              ▓▓▓▓▓▓▓░░░░░░░░  73%
     * </pre>
     * 进度条**横贯整宽**，百分比右对齐在条的右边 —— 不是小圆环。
     */
    private int drawRow(Render2DEvent e, Row r, int x, int yTop, int w,
                        int iconSz, int txt, int acc1, int acc2, int muted) {
        int line1Cy = yTop + 6;
        int cx = x;
        // 双保险：万一以后又漏设了，也只是显示空，不崩游戏
        if (r.label == null) r.label = "";
        if (r.value == null) r.value = "";

        if (r.toggle) {
            // ★ 滑块开关（贴图圆角 + 位移动画）：
            //   轨道 = 白色圆角胶囊贴图染色（关=暗灰 → 开=状态色插值）；
            //   圆钮 = 白色圆贴图，位置按 togglePos 在 [tx+1, tx+tw-knob-1] 之间插值，
            //   两端各留 1px 轨道色 —— 贴图自带圆角，不再有"端点缺一截"。
            int tw = 18, th = 9, knob = 7;
            int tx = cx, ty = line1Cy - th / 2;
            float pos = Math.max(0f, Math.min(1f, r.togglePos));
            int trackCol = lerpColor((0x50 << 24) | 0xFFFFFF, r.color, pos);
            e.graphics.blit(RenderPipelines.GUI_TEXTURED, TOGGLE_TRACK_TEX,
                tx, ty, 0f, 0f, tw, th, 64, 32, 64, 32, trackCol);
            int kx = tx + 1 + Math.round((tw - 2 - knob) * pos);
            e.graphics.blit(RenderPipelines.GUI_TEXTURED, TOGGLE_KNOB_TEX,
                kx, ty + 1, 0f, 0f, knob, knob, 128, 128, 128, 128, 0xFFFFFFFF);
            cx += tw + ICON_GAP;
        }
        else if (r.item != null) {
            // 物品直接画（用户要求去掉深灰底座）；
            // 仍**延迟到最后画** —— 保证盖在岛本体上面（见 itemDraws 注释）
            this.itemDraws.add(new Object[]{ r.item, cx, line1Cy - ICON_SZ / 2 });
            cx += ICON_SZ + ICON_GAP;
        }
        else if (r.icon != 0) {
            drawIcon(e, r.icon, cx, line1Cy - ICON_SZ / 2, ICON_SZ, r.color);
            cx += ICON_SZ + ICON_GAP;
        }
        if (!r.label.isEmpty()) {
            e.graphics.text(mc.font, r.label, cx, line1Cy - 4, txt);
            cx += mc.font.width(r.label) + ELEM_GAP;
        }
        if (!r.value.isEmpty()) {
            // 名字太长就截断收尾 —— 别让它顶出岛外
            int avail = x + w - cx - ELEM_GAP;
            String val = fit(r.value, avail);
            int vc = r.valueColor != 0 ? r.valueColor : acc1;
            e.graphics.text(mc.font, val, cx, line1Cy - 4, vc);
            cx += mc.font.width(val) + ELEM_GAP;
        }
        if (r.unit != null && !r.unit.isEmpty()) {
            e.graphics.text(mc.font, r.unit, cx, line1Cy - 4, muted);
        }

        if (r.progress < 0) return yTop + 13;

        // ---- 第二行：整宽进度条 + 百分比 ----
        //  照参考图：**条是白色的**（不是紫色），百分比也是白。
        //  底槽用很淡的白，填充用接近纯白的亮色 —— 深色底上一条亮线最清楚。
        String ps = Math.round(Math.min(1f, r.progress) * 100f) + "%";
        int pw = mc.font.width(ps);
        int barW = w - pw - ELEM_GAP;
        if (barW < 24) barW = 24;
        int barY = yTop + 13 + BAR_GAP;
        int white = 0xF0FFFFFF;                     // 接近纯白
        // 底槽（淡白）
        roundRect(e, x, barY, barW, BAR_H, Math.max(1, BAR_H / 2),
            (0x2E << 24) | 0x00FFFFFF);
        // 进度（白）
        int fw = Math.round(barW * Math.min(1f, r.progress));
        if (fw > 0) {
            roundRect(e, x, barY, fw, BAR_H, Math.max(1, BAR_H / 2), white);
        }
        // 百分比（白）
        e.graphics.text(mc.font, ps, x + barW + ELEM_GAP, barY - 3, white);
        return yTop + 13 + BAR_GAP + BAR_H + 1 + PCT_SZ;
    }

    private void drawHand(Render2DEvent e, int x, int cy, int sz, int txt) {
        ItemStack st = mc.player.getMainHandItem();
        if (st.isEmpty()) return;
        try {
            RenderUtils.drawItem(e.graphics, st, x, cy - sz / 2, 1f, false, null, false);
        }
        catch (Throwable ignored) {
        }
        String nm = st.getHoverName().getString();
        if (nm.length() > 12) nm = nm.substring(0, 12) + "…";
        e.graphics.text(mc.font, nm, x + sz + 6, cy - 4, txt);
    }

    // ---------------------------------------------------------------- 图标
    /** 13×13 的极简线条图标，颜色跟随传入值 */
    private void drawIcon(Render2DEvent e, int kind, int x, int y, int s, int col) {
        int t = Math.max(1, s / 9);
        switch (kind) {
            case 1:      // 列表
                for (int i = 0; i < 3; i++) {
                    int yy = y + 2 + i * (s - 4) / 2;
                    e.graphics.fill(x, yy, x + s, yy + t, col);
                }
                break;
            case 2:      // 餐具
                e.graphics.fill(x + 2, y, x + 2 + t, y + s / 2, col);
                e.graphics.fill(x + s - 2 - t, y, x + s - 2, y + s / 2, col);
                e.graphics.fill(x + 2, y + s / 3, x + s - 2, y + s / 3 + t, col);
                e.graphics.fill(x + s / 2, y + s / 2, x + s / 2 + t, y + s, col);
                break;
            case 3:      // 镐：用户要求不画，留空
                break;
            case 5:      // 开：对勾
                for (int i = 0; i <= s / 2; i++) {
                    e.graphics.fill(x + i, y + s / 2 + i / 2, x + i + t, y + s / 2 + i / 2 + t, col);
                }
                for (int i = 0; i <= s / 2; i++) {
                    e.graphics.fill(x + s / 2 + i, y + s - i, x + s / 2 + i + t, y + s - i + t, col);
                }
                break;
            case 7:      // 目标：一个"人"形（圆头 + 身体两笔）
                int hd = Math.max(1, s / 3);
                e.graphics.fill(x + s / 2 - hd / 2, y, x + s / 2 - hd / 2 + hd, y + hd, col);
                e.graphics.fill(x + 1, y + hd + 1, x + s - 1, y + hd + 1 + t, col);
                e.graphics.fill(x + 1, y + hd + 1, x + 1 + t, y + s, col);
                e.graphics.fill(x + s - 1 - t, y + hd + 1, x + s - 1, y + s, col);
                break;
            case 8:      // 空心圆点（通知用，照视频）
                ring(e, x + s / 2, y + s / 2, Math.max(2, s / 3), 1f, 1, col);
                break;
            case 6:      // 关：叉
                for (int i = 0; i < s; i++) {
                    e.graphics.fill(x + i, y + i, x + i + t, y + i + t, col);
                    e.graphics.fill(x + s - i - t, y + i, x + s - i, y + i + t, col);
                }
                break;
            default:     // 位置点
                e.graphics.fill(x + s / 2 - t, y + s / 2 - t, x + s / 2 + t, y + s / 2 + t, col);
                break;
        }
    }

    // ---------------------------------------------------------------- 图形
    /** 圆角矩形：逐行算圆弧，是真圆 */
    private void roundRect(Render2DEvent e, int x, int y, int w, int h, int r, int color) {
        if (((color >>> 24) & 0xFF) == 0) return;
        if (r <= 0 || w <= 0 || h <= 0) {
            e.graphics.fill(x, y, x + w, y + h, color);
            return;
        }
        int rr = Math.min(r, Math.min(w, h) / 2);
        // ★★ 零重叠分解 —— 之前的画法中央区域被画了 2~3 次！
        //   半透明颜色叠加两次 = alpha 翻倍 = 中间和边缘颜色不一样。
        //   发光的每层都这样叠，透过半透明的岛看就是「左右和中间色差」，
        //   而且重叠区域随圆角变化 → 拉圆角滑块色差跟着动。
        //  正确分解：中央块（全高）+ 圆角区每行只画**中央块之外**的两段。
        e.graphics.fill(x + rr, y, x + w - rr, y + h, color);
        for (int i = 0; i < rr; i++) {
            double dy = rr - i - 0.5;
            int inset = (int) Math.round(
                rr - Math.sqrt(Math.max(0.0, (double) rr * rr - dy * dy)));
            if (inset < 0) inset = 0;
            int segW = rr - inset;
            if (segW <= 0) continue;
            e.graphics.fill(x + inset, y + i, x + rr, y + i + 1, color);
            e.graphics.fill(x + w - rr, y + i, x + w - inset, y + i + 1, color);
            e.graphics.fill(x + inset, y + h - i - 1, x + rr, y + h - i, color);
            e.graphics.fill(x + w - rr, y + h - i - 1, x + w - inset, y + h - i, color);
        }
    }

    /** 最小态中心放的东西 */
    private void drawMinimalDot(Render2DEvent e, int cx, int cy, int rad, int acc1, int acc2) {
        switch (this.minimalDot.get()) {
            case 手持物品: {
                ItemStack st = mc.player == null ? ItemStack.EMPTY : mc.player.getMainHandItem();
                if (st.isEmpty()) return;
                float sc = Math.max(0.6f, (rad * 1.35f) / 16f);
                try {
                    RenderUtils.drawItem(e.graphics, st,
                        (int) (cx - 8 * sc), (int) (cy - 8 * sc), sc, false, null, false);
                }
                catch (Throwable ignored) {
                }
                return;
            }
            case 小圆点: {
                int r = Math.max(2, rad / 3);
                // 画成实心小圆：用环来填（角度全满 + 线宽 = 半径）
                ring(e, cx, cy, r / 2 + 1, 1f, r, acc2);
                return;
            }
            default:
                return;
        }
    }

    /**
     * 带竖向渐变的圆角矩形。
     *
     * <p>{@code graphics.fillGradient(x1,y1,x2,y2,c1,c2)} 是**直角**的，
     * 圆角只能自己一行行画 —— 反正圆角本来就得逐行算圆弧，顺手把颜色也插值了。
     */
    private void roundRectGradient(Render2DEvent e, int x, int y, int w, int h, int r,
                                   int top, int bottom) {
        // ★ 2026-10-20：改成**贴图 9 宫格**（SanrBlit）—— fill 逐行内缩的圆角是楼梯状，
        //   贴图 alpha 天然抗锯齿。渐变用上下色的中间值近似（单贴图表达不了竖向渐变）。
        if (w <= 0 || h <= 0) return;
        try {
            SanrBlit.roundRect(e, x, y, w, h, r, lerpArgb(top, bottom, 0.5f));
        }
        catch (Throwable ignored) {
        }
    }

    /** 把颜色往白里提亮 f（0~1） */
    private static int lighten(int argb, float f) {
        int a = (argb >>> 24) & 0xFF;
        int r = (argb >> 16) & 0xFF, g = (argb >> 8) & 0xFF, b = argb & 0xFF;
        r += (int) ((255 - r) * f);
        g += (int) ((255 - g) * f);
        b += (int) ((255 - b) * f);
        return (a << 24) | (clamp(r) << 16) | (clamp(g) << 8) | clamp(b);
    }

    /** 把颜色往黑里压暗 f（0~1） */
    private static int darken(int argb, float f) {
        int a = (argb >>> 24) & 0xFF;
        int r = (argb >> 16) & 0xFF, g = (argb >> 8) & 0xFF, b = argb & 0xFF;
        r -= (int) (r * f);
        g -= (int) (g * f);
        b -= (int) (b * f);
        return (a << 24) | (clamp(r) << 16) | (clamp(g) << 8) | clamp(b);
    }

    private static int clamp(int v) {
        return v < 0 ? 0 : (v > 255 ? 255 : v);
    }

    private static int lerpArgb(int a, int b, float t) {
        int aa = (int) (((a >>> 24) & 0xFF) + (((b >>> 24) & 0xFF) - ((a >>> 24) & 0xFF)) * t);
        int ar = (int) (((a >> 16) & 0xFF) + (((b >> 16) & 0xFF) - ((a >> 16) & 0xFF)) * t);
        int ag = (int) (((a >> 8) & 0xFF) + (((b >> 8) & 0xFF) - ((a >> 8) & 0xFF)) * t);
        int ab = (int) ((a & 0xFF) + ((b & 0xFF) - (a & 0xFF)) * t);
        return (clamp(aa) << 24) | (clamp(ar) << 16) | (clamp(ag) << 8) | clamp(ab);
    }

    /** 只画圆角矩形的**顶边**一条线（玻璃受光） */
    private void roundRectTopEdge(Render2DEvent e, int x, int y, int w, int r, int th, int color) {
        if (((color >>> 24) & 0xFF) == 0 || w <= 0) return;
        int rr = Math.min(r, w / 2);
        e.graphics.fill(x + rr, y, x + w - rr, y + th, color);
        // ★ 只画最上面 2 行的弧！之前循环画满整个圆角区（rr 行），
        //   顶部 13 行全刷成高光色、底部同理刷成暗色 → 上下两块颜色不一样，
        //   且分界线跟着圆角滑块动（圆角区高度 = 圆角值）。
        for (int i = 0; i < Math.min(rr, 2 * SS_FACTOR); i += SS_FACTOR) {
            double dy = rr - (i + SS_FACTOR / 2.0);
            int inset = (int) Math.round(
                rr - Math.sqrt(Math.max(0.0, (double) rr * rr - dy * dy)));
            int ww = w - inset * 2;
            if (ww <= 0) continue;
            e.graphics.fill(x + inset, y + i, x + inset + ww, y + i + SS_FACTOR, color);
        }
    }

    /** 只画圆角矩形的**底边**一条线（玻璃阴影） */
    private void roundRectBottomEdge(Render2DEvent e, int x, int y, int w, int r, int th, int color) {
        if (((color >>> 24) & 0xFF) == 0 || w <= 0) return;
        int rr = Math.min(r, w / 2);
        e.graphics.fill(x + rr, y + th - 1, x + w - rr, y + th, color);
        // ★ 只画最下面 2 行（同顶边）
        for (int i = 0; i < Math.min(rr, 2 * SS_FACTOR); i += SS_FACTOR) {
            double dy = rr - (i + SS_FACTOR / 2.0);
            int inset = (int) Math.round(
                rr - Math.sqrt(Math.max(0.0, (double) rr * rr - dy * dy)));
            int ww = w - inset * 2;
            if (ww <= 0) continue;
            e.graphics.fill(x + inset, y + th - SS_FACTOR - i,
                x + inset + ww, y + th - i, color);
        }
    }

    /** 一圈极细的圆角描边（不是 fill 的 outline，圆角是圆的） */
    private void roundRectOutline(Render2DEvent e, int x, int y, int w, int h, int r, int color) {
        if (((color >>> 24) & 0xFF) == 0) return;
        int rr = Math.min(r, Math.min(w, h) / 2);
        e.graphics.fill(x + rr, y, x + w - rr, y + 1, color);
        e.graphics.fill(x + rr, y + h - 1, x + w - rr, y + h, color);
        e.graphics.fill(x, y + rr, x + 1, y + h - rr, color);
        e.graphics.fill(x + w - 1, y + rr, x + w, y + h - rr, color);
        // ★ 同样在超采样空间里：行高必须 = SS_FACTOR（1 逻辑像素），
        //   否则 1 单位高的亚像素矩形会被光栅化丢掉 → 描边出现断口
        for (int i = 0; i < rr; i += SS_FACTOR) {
            double dy = rr - (i + SS_FACTOR / 2.0);
            int inset = (int) Math.round(
                rr - Math.sqrt(Math.max(0.0, (double) rr * rr - dy * dy)));
            int ww = w - inset * 2;
            if (ww <= 0) continue;
            e.graphics.fill(x + inset, y + i, x + inset + ww, y + i + SS_FACTOR, color);
            e.graphics.fill(x + inset, y + h - i - SS_FACTOR, x + inset + ww, y + h - i, color);
            e.graphics.fill(x + i, y + inset, x + i + SS_FACTOR, y + h - inset, color);
            e.graphics.fill(x + w - i - SS_FACTOR, y + inset, x + w - i, y + h - inset, color);
        }
    }

    /**
     * 环形进度。
     *
     * <p>MC 的 {@code fill} 只能画轴对齐矩形，所以**逐列**扫：
     * 每一列算出圆环的上下两段 y 区间，再判断该段的角度是否落在
     * {@code [0, frac×360°)} 里（12 点方向为 0，顺时针）。
     * 比"用小方块拼一圈"平滑得多。
     */
    private void ring(Render2DEvent e, int cx, int cy, int r, float frac, int lw, int color) {
        if (frac <= 0f || ((color >>> 24) & 0xFF) == 0) return;
        if (frac > 1f) frac = 1f;
        double rOut = r + lw / 2.0;
        double rIn = Math.max(0.0, r - lw / 2.0);
        double aMax = frac * Math.PI * 2.0;
        int x0 = (int) Math.floor(cx - rOut);
        int x1 = (int) Math.ceil(cx + rOut);
        for (int px = x0; px <= x1; px++) {
            double dx = px - cx;
            double do2 = rOut * rOut - dx * dx;
            if (do2 <= 0) continue;
            int ro = (int) Math.round(Math.sqrt(do2));
            int ri = 0;
            double di2 = rIn * rIn - dx * dx;
            if (di2 > 0) ri = (int) Math.round(Math.sqrt(di2));

            // 上半（12 点往右）
            double t1 = Math.atan2(dx, ro);
            if (t1 < 0) t1 += Math.PI * 2;
            if (t1 <= aMax) e.graphics.fill(px, cy - ro, px + 1, cy - ri, color);
            // 下半
            double t2 = Math.atan2(dx, -ro);
            if (t2 < 0) t2 += Math.PI * 2;
            if (t2 <= aMax) e.graphics.fill(px, cy + ri, px + 1, cy + ro, color);
        }
    }

    /**
     * 按像素宽度截断文字，超出部分用 {@code ..} 收尾。
     *
     * <p>视频里「Enchanted Gold..」就是这么处理的 ——
     * MC 的字体没有省略号字形，两个点最像。
     */
    private String fit(String s, int maxW) {
        if (s == null || s.isEmpty()) return "";
        if (mc.font.width(s) <= maxW) return s;
        String dots = "..";
        int dw = mc.font.width(dots);
        for (int i = s.length() - 1; i > 0; i--) {
            String cut = s.substring(0, i);
            if (mc.font.width(cut) + dw <= maxW) return cut + dots;
        }
        return dots;
    }

    /** 模糊精度 → 降采样倍率（1 / 2 / 4） */
    private static int qualityToDivisor(BlurQuality q) {
        if (q == BlurQuality.高) return 1;
        if (q == BlurQuality.低) return 4;
        return 2;
    }

    /**
     * 用「液态玻璃」画岛的底板 —— 抓身后的世界 → 高斯模糊 →
     * SDF 圆角 + 折射 + 色散 + 菲涅尔 + 投影（全部在 GPU 上一次画完）。
     *
     * <h2>坐标</h2>
     * {@code x/y/w/h/r} 都是**缩放空间**的（调用的地方在
     * {@code pose.scale(sc, sc)} 之后），而 {@link GlassService} 要的是
     * {@code Render2DEvent} 的屏幕坐标 → 乘 {@code sc} 换算回去。
     *
     * <h2>为什么可以取代 fill</h2>
     * 原来岛本体是 {@code roundRectGradient} 逐行画圆弧 —— fill 只吃整数坐标，
     * 圆角每行内缩取整就出楼梯台阶，所以才要 3 倍超采样去压。
     * 液态玻璃的圆角是 shader 里 {@code sdgBox} 的 SDF **解析**算出来的
     * （外加 1 像素 smoothstep 抗锯齿），比超采样还平滑，也就不需要那一套了。
     *
     * <h2>绘制时机</h2>
     * 此刻「世界已渲染完、GUI 还没开始画」，所以玻璃天然落在文字和图标下面。
     *
     * @return true = 画好了（调用方跳过自己的填充）；false = 画不了，请回退视觉模拟
     */
    private boolean liquidGlassIsland(Render2DEvent event,
                                      float x, float y, float w, float h, float r,
                                      int bg, float sc) {
        // ---- 诊断：状态**变化**时报一次（不刷屏），用来定位「不生效」----
        //   0=未初始化  1=开关没开  2=服务停用  3=矩形非法  10=生效  11=渲染失败
        int st;
        if (!this.liquidGlass.get())      st = 1;
        else if (!GlassService.isUsable()) st = 2;
        else if (w < 1f || h < 1f)         st = 3;
        else                               st = 0;

        if (st != 0) {
            if (st != LG_STATE) {
                LG_STATE = st;
                String why = (st == 1) ? "「液态玻璃」开关没打开（默认是关的）"
                           : (st == 2) ? "玻璃服务已停用 —— 看上面有没有「渲染失败」日志"
                           : "矩形尺寸非法：w=" + w + " h=" + h;
                System.out.println("[sanr 灵动岛] 液态玻璃跳过：" + why);
            }
            return false;
        }

        try {
            // ★ 帧令牌用 event.graphics —— Meteor 每帧 new 一个 GuiGraphicsExtractor，
            //   能可靠区分帧。**千万别传 event 本身**：Render2DEvent 是单例，
            //   拿它当令牌会导致清空永不执行（踩过，详见 GlassService.beginFrame）。
            //   ★ 第二个参数传 this（模块自己）—— 同帧去重按「帧 × 模块」做，
            //     两个模块同时开时，后跑的模块也要能画（踩过：只按帧去重 →
            //     第二个模块永远被跳过 → 用户报「液态玻璃失效」）。
            Object frameKey = event.graphics;
            // ★ 本模块本帧已经画过（Meteor preGui/postGui 各投一次）→ 跳过。
            //   返回 true = 玻璃已在第一次投递画好，调用方不要再画视觉模拟兜底。
            //   beginFrame 内部无论是否跳过都会把 currentOwner 更新成 this，
            //   避免紧接的 addWidget 把框记到别的模块名下（「只能显示一个」根因）。
            if (!GlassService.beginFrame(frameKey, this)) return true;
            GlassService.setBlurRadius(this.lgBlur.get());
            GlassService.setBlurDivisor(qualityToDivisor(this.lgQuality.get()));
            GlassService.syncHalfRes();   // 全局唯一开关（背包跟随，不再各设各的）

            int rgb = bg & 0x00FFFFFF;
            GlassService.Widget wd = GlassService.addWidget(
                x * sc, y * sc, (x + w) * sc, (y + h) * sc, r * sc,
                ((rgb >> 16) & 0xFF) / 255f,
                ((rgb >> 8) & 0xFF) / 255f,
                (rgb & 0xFF) / 255f,
                this.lgTint.get() / 100f);

            if (wd == null) {
                if (LG_STATE != 4) {
                    LG_STATE = 4;
                    System.out.println("[sanr 灵动岛] 液态玻璃跳过：方框登记失败"
                        + "（服务停用或超过 " + GlassService.MAX_WIDGETS + " 个上限）");
                }
                return false;
            }

            wd.shadowFactor = this.lgShadow.get() / 100f;
            // 0 = 关闭色散（shader 里走一次采样的快路径）
            wd.refDispersion = this.lgDispersion.get() / 100f * 20f;
            // ★ 2026-11-16：照新境盒的 ISLAND_SCALE=30 —— 胶囊只有 ~30px 高，
            //   通用折射强度在这么矮的框上几乎看不出来。降低「折射率」分母
            //   （1.4 → 2.0）让 thetaT 变小、thetaT−thetaI 变大，边缘位移肉眼可见。
            //   只用常量、不动 UBO 布局；背包那块仍是默认的 1.4。
            wd.refFactor = 2.0f;

            // 登记完当场画。同帧若「背包显示」也画，会复用同一份
            // 「干净世界 + 模糊图」，两块玻璃不会互相污染（修「两个一起开会闪」）
            boolean ok = GlassService.flush(mc.gameRenderer.mainRenderTarget(), frameKey, this);

            int res = ok ? 10 : 11;
            if (LG_STATE != res) {
                LG_STATE = res;
                System.out.println("[sanr 灵动岛] 液态玻璃 " + (ok ? "生效" : "渲染失败（已回退视觉模拟）")
                    + "：屏幕矩形=(" + Math.round(x * sc) + "," + Math.round(y * sc)
                    + ")-(" + Math.round((x + w) * sc) + "," + Math.round((y + h) * sc)
                    + ") 圆角=" + Math.round(r * sc) + " 缩放=" + sc
                    + " 模糊=" + this.lgBlur.get() + " 色调=" + this.lgTint.get());
            }
            return ok;
        }
        catch (Throwable t) {
            if (LG_STATE != 12) {
                LG_STATE = 12;
                System.out.println("[sanr 灵动岛] 液态玻璃异常：" + t);
            }
            return false;
        }
    }

    private static int argb(SettingColor c) {
        if (c == null) return 0;
        return ((c.a & 0xFF) << 24) | ((c.r & 0xFF) << 16)
             | ((c.g & 0xFF) << 8) | (c.b & 0xFF);
    }

    /** 两个 ARGB 颜色按 f(0..1) 做 RGB 线性插值（alpha 取 from 的）。 */
    private static int lerpColor(int from, int to, float f) {
        if (f <= 0f) return from;
        if (f >= 1f) return to;
        int fr = (from >> 16) & 0xFF, fg = (from >> 8) & 0xFF, fb = from & 0xFF;
        int tr = (to >> 16) & 0xFF, tg = (to >> 8) & 0xFF, tb = to & 0xFF;
        int r = Math.round(fr + (tr - fr) * f);
        int g = Math.round(fg + (tg - fg) * f);
        int b = Math.round(fb + (tb - fb) * f);
        return (from & 0xFF000000) | (r << 16) | (g << 8) | b;
    }

    /** 读 Baritone MineProcess 的私有字段 knownOreLocations 的大小（API 没暴露）。 */
    private static int readMineLeft(Object mineProcess) {
        try {
            java.lang.reflect.Field f =
                mineProcess.getClass().getDeclaredField("knownOreLocations");
            f.setAccessible(true);
            return ((java.util.List<?>) f.get(mineProcess)).size();
        }
        catch (Throwable t) {
            return -1;
        }
    }

    /** 附魔等级 → 罗马数字（时运 III 这种）。超出 1~10 就退回阿拉伯数字。 */
    private static String roman(int n) {
        switch (n) {
            case 1: return "I";
            case 2: return "II";
            case 3: return "III";
            case 4: return "IV";
            case 5: return "V";
            case 6: return "VI";
            case 7: return "VII";
            case 8: return "VIII";
            case 9: return "IX";
            case 10: return "X";
            default: return String.valueOf(n);
        }
    }

}
