/*
 * sanr：隐藏盔甲值
 */
package com.xiaohe66.mc.meteor.lotus;

import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.orbit.EventHandler;

/**
 * 「隐藏盔甲值」模块 —— 隐藏 HUD 上那条护甲值图标条（血量上方那排小盾牌）。
 *
 * <h2>★ 隐藏的是【HUD 数值条】，不是身上的盔甲模型</h2>
 * 血量（红心）和饥饿（鸡腿）还留着，只把护甲值那一条去掉。
 * 身上实际穿的盔甲、以及其他玩家身上的盔甲，都照常渲染。
 *
 * <h2>26.2 的实现方式</h2>
 * 26.2 把 HUD 绘制搬到了 {@code GuiGraphicsExtractor}（新架构），
 * 护甲条由 {@code Hud.extractArmor(GuiGraphicsExtractor, Player, int, int, int, int)}
 * 单独绘制 —— 只让这个方法不画任何东西即可，见 {@code mixin/HudArmorMixin}。
 *
 * <h2>跟随音乐模块（联动）</h2>
 * 方向是<b>单向的：音乐 → 本模块</b>。
 * <pre>
 *   音乐模块 开启  →  本模块 开启
 *   音乐模块 关闭  →  本模块 关闭
 *   音乐      暂停  →  本模块 关闭   （可由设置关掉）
 * </pre>
 *
 * <p>★ 真正的同步逻辑在 {@link HideArmorSync}（全局订阅者）里，
 * 不在这里 —— 因为 Meteor 的模块事件处理器<b>只在模块激活时才注册</b>，
 * 放在本类里就永远无法把「未激活的自己」打开。
 *
 * <p>★ 也<b>不会反向影响音乐</b>：手动开关本模块不会去动音乐播放器。
 */
public class HideArmor extends Module {

    /** 供 {@link HideArmorSync} 与 mixin 读取的静态引用。 */
    public static HideArmor INSTANCE;   // mixin 要读设置，公开出来

    /** 拿模块实例；还没构造完时返回 null（调用方需判空）。 */
    public static HideArmor get() {
        return INSTANCE;
    }

    public final SettingGroup sgMain;
    public final SettingGroup sgLink;

    /** 连空槽也不显示（默认只隐藏有值的，空槽保留） */
    public final Setting<Boolean> alsoHideEmpty = new BoolSetting.Builder()
        .name("也隐藏空槽")
        .description("护甲值为 0 时原版会画一排空盾牌图标。开启后连空槽一起隐藏，界面更干净。")
        .defaultValue(false)
        .build();

    /**
     * ★ 跟随音乐模块（本模块的主用法）
     */
    public final Setting<Boolean> followMusic = new BoolSetting.Builder()
        .name("跟随音乐模块")
        .description("音乐播放器开启时自动开启本模块；关闭时自动关闭。")
        .defaultValue(true)
        .build();

    /**
     * 暂停时也视为「关闭」。
     */
    public final Setting<Boolean> closeWhenPaused = new BoolSetting.Builder()
        .name("暂停时也关闭")
        .description("音乐暂停播放时，本模块一并关闭（恢复播放会自动开回来）。")
        .defaultValue(true)
        .visible(followMusic::get)
        .build();

    // ---- 音效隐藏（mixin 读） ----
    public static volatile boolean HIDE_CHEST_SOUND = false;
    public static volatile boolean HIDE_COPPER_GOLEM_SOUND = false;
    public static volatile boolean HIDE_OBSERVER_SOUND = false;
    public static volatile boolean HIDE_ENDERMAN_SOUND = false;
    public static volatile boolean HIDE_LIGHTNING = false;
    public static volatile boolean HIDE_HURT_TINT = false;
    public static volatile boolean HIDE_BUBBLES = false;
    public static volatile boolean DEBUG_SOUND = false;

    /** mixin 读：是否隐藏原版护甲条（跟随音乐只动这个，不动整个模块） */
    public static volatile boolean HIDE_BAR = false;

    /** 护甲条本体开关 */
    public final Setting<Boolean> hideArmorBar = new BoolSetting.Builder()
        .name("隐藏护甲条")
        .description("只控制原版护甲条；关掉它不会影响下面的分支功能。")
        .defaultValue(true)
        .build();

    // ---- 渲染隐藏（mixin 读） ----
    public static volatile boolean HIDE_BLOCKS = false;
    public static volatile boolean HIDE_PARTICLES = false;
    /**
     * 模块是否激活。mixin 在「每实体每帧」的热路径上先读这一个，
     * 关着的时候一次读就返回，不用再去读四个设置。
     */
    public static volatile boolean ACTIVE = false;
    public static volatile boolean HIDE_ENTITIES = false;
    public static volatile boolean HIDE_PLAYERS = false;
    /** 完全隐藏铜傀儡（本体 + 雕像方块），不看「要隐藏的生物」名单 */
    public static volatile boolean HIDE_COPPER_GOLEM = false;
    /** Xaero 小地图：不画铜傀儡的雷达图标（不影响其它实体图标） */
    public static volatile boolean HIDE_XAERO_COPPER_GOLEM = false;
    /** 连铜傀儡的客户端 tick 也跳过（进阶；解除隐藏会瞬移） */
    public static volatile boolean HIDE_COPPER_TICK = false;
    public static volatile boolean HIDE_SKY = false;
    public static volatile boolean HIDE_BEACON = false;

    public final SettingGroup sgRender;

    public final Setting<Boolean> hideBlocks = new BoolSetting.Builder()
        .name("隐藏方块").description("不画地形方块（只剩实体/UI）。").defaultValue(false).build();
    public final Setting<Boolean> hideParticles = new BoolSetting.Builder()
        .name("隐藏粒子").description("启用后，只隐藏「要隐藏的粒子」列表里选中的类型；列表为空则什么都不隐藏。")
        .defaultValue(false).build();
    public final Setting<Boolean> hideEntities = new BoolSetting.Builder()
        .name("隐藏生物").description("启用后，只隐藏「要隐藏的生物」列表里选中的类型；列表为空则什么都不隐藏。")
        .defaultValue(false).build();
    public final Setting<Boolean> hidePlayers = new BoolSetting.Builder()
        .name("隐藏玩家").description("启用后，只隐藏「要隐藏的玩家」列表里填的名字；列表为空则什么都不隐藏。")
        .defaultValue(false).build();
    public final Setting<Boolean> hideSky = new BoolSetting.Builder()
        .name("隐藏天空").description("不画天空（背景变纯色）。").defaultValue(false).build();
    public final Setting<Boolean> hideBeacon = new BoolSetting.Builder()
        .name("隐藏信标光柱").description("不画信标的光柱，方块本身还在。").defaultValue(false).build();
    public final Setting<Boolean> hideChestSound = new BoolSetting.Builder()
        .name("隐藏箱子开关声音").description("箱子/木桶/潜影盒 开合音效。").defaultValue(false).build();
    public final Setting<Boolean> hideCopperGolemSound = new BoolSetting.Builder()
        .name("隐藏铜傀儡翻箱声音").description("铜傀儡/铜箱子的音效。").defaultValue(false).build();

    public final Setting<Boolean> xaeroHideCopperGolem = new BoolSetting.Builder()
        .name("Xaero小地图隐藏铜傀儡图标")
        .description("只让 Xaero 小地图/radar 不画铜傀儡的图标点。\n"
            + "不影响世界里铜傀儡本体、不影响其它实体图标。")
        .defaultValue(false)
        .onChanged(v -> {
            HIDE_XAERO_COPPER_GOLEM = v;
            if (v) checkXaeroCompatibility();
        })
        .build();
    /** 白名单：这些方块在全隐藏时仍用线框标出（图标选择器，和 Meteor 一样） */
    public final Setting<java.util.List<net.minecraft.world.level.block.Block>> whiteList =
        new meteordevelopment.meteorclient.settings.BlockListSetting.Builder()
            .name("方块白名单")
            .description("隐藏方块时，这里列出的方块会用线框标出来。点开是图标列表，可直接勾选。")
            .defaultValue(java.util.List.of())
            .build();

    /** 生物白名单：隐藏生物时这些仍显示（图标选择器） */
    public final Setting<java.util.Set<net.minecraft.world.entity.EntityType<?>>> entityWhiteList =
        new meteordevelopment.meteorclient.settings.EntityTypeListSetting.Builder()
            .name("要隐藏的生物")
            .description("开启「隐藏生物」后，这里选中的类型才会被隐藏（其余照常显示）。")
            .defaultValue(java.util.Set.of())
            .build();

    /** 玩家白名单：按名字 */
    public final Setting<java.util.List<String>> playerWhiteList =
        new meteordevelopment.meteorclient.settings.StringListSetting.Builder()
            .name("要隐藏的玩家")
            .description("开启「隐藏玩家」后，这里填的名字才会被隐藏（填游戏 ID，其余照常显示）。")
            .defaultValue(java.util.List.of())
            .build();

    /**
     * 完全隐藏铜傀儡：本体 + 雕像方块。
     *
     * <p>★ 26.2 里「铜傀儡雕像」不是生物实体，是方块（CopperGolemStatueBlock +
     * 方块实体），所以只挡实体渲染是藏不干净的 —— 这个开关两条路都挡。
     */
    public final Setting<Boolean> hideCopperGolem = new BoolSetting.Builder()
        .name("完全隐藏铜傀儡")
        .description("铜傀儡本体、以及它老化后变成的铜傀儡雕像，全部不画。\n"
            + "不用加到「要隐藏的生物」里，开这个就整类消失。\n"
            + "只影响显示：AI、掉落、翻箱音效都照常（音效另有开关）。")
        .defaultValue(false)
        .build();

    /**
     * 进阶：连客户端 tick 也跳过。
     *
     * <p>渲染已经在 shouldRender 那层全省了；这个开关再把 20 次/秒的客户端
     * tick（位置插值、动画状态、推动、粒子）也停掉。
     *
     * <p>★ 代价：位置插值停了 → 取消隐藏的瞬间会瞬移一下。
     * ★ 只动客户端：{@code level().isClientSide()} 为假的线程（单人=集成服务器）
     * 一律放行，否则农场本身会被冻住。
     */
    public final Setting<Boolean> skipCopperTick = new BoolSetting.Builder()
        .name("跳过客户端 tick")
        .description("铜傀儡被隐藏后，连客户端的 tick 也不跑（动画/插值/推挤全停），再省一点 CPU。\n"
            + "★ 代价：取消隐藏的瞬间它们会瞬移一下（位置插值停了）。\n"
            + "只影响客户端，服务端 AI / 农场照常。默认关。")
        .defaultValue(false)
        .visible(this.hideCopperGolem::get)
        .build();

    /** 粒子白名单（图标选择器） */
    public final Setting<java.util.List<net.minecraft.core.particles.ParticleType<?>>> particleWhiteList =
        new meteordevelopment.meteorclient.settings.ParticleTypeListSetting.Builder()
            .name("要隐藏的粒子")
            .description("开启「隐藏粒子」后，这里选中的类型才会被隐藏（其余照常显示）。")
            .defaultValue(java.util.List.of())
            .build();

    /** 准星指向方块 → 一键加进白名单 */
    public final Setting<Boolean> addWhiteBtn = new ButtonSetting(
        "添加准星方块", "把准星正对着的方块加进白名单。", "加这个方块", () -> {
            try {
                if (mc.hitResult == null
                    || !(mc.hitResult instanceof net.minecraft.world.phys.BlockHitResult bhr)) {
                    return;
                }
                var st = mc.level.getBlockState(bhr.getBlockPos());
                if (st.isAir()) return;

                var list = new java.util.ArrayList<>(this.whiteList.get());
                if (!list.contains(st.getBlock())) {
                    list.add(st.getBlock());
                    this.whiteList.set(list);
                }
            }
            catch (Throwable ignored) {
            }
        });

    /** 清空白名单 */
    public final Setting<Boolean> clearWhiteBtn = new ButtonSetting(
        "清空白名单", "把白名单内容清空。", "清空", () -> {
            try {
                this.whiteList.set(new java.util.ArrayList<>());
            }
            catch (Throwable ignored) {
            }
        });

    public final Setting<Integer> whiteRadius = new IntSetting.Builder()
        .name("白名单范围")
        .description("扫描半径（格）。越大越卡。")
        .defaultValue(16).min(4).max(48).sliderRange(8, 32)
        .build();

    public final Setting<Boolean> debugSound = new BoolSetting.Builder()
        .name("音效调试")
        .description("把播放的音效 ID 打到日志（latest.log），用来查某个声音到底叫什么。")
        .defaultValue(false)
        .build();
    public final Setting<Boolean> hideObserverSound = new BoolSetting.Builder()
        .name("隐藏侦测器/发射器声音").description("侦测器、发射器/投掷器失败音、幽匿感测体、绊线等音效。").defaultValue(false).build();

    public final Setting<Boolean> hideBubbles = new BoolSetting.Builder()
        .name("隐藏气泡")
        .description("水下的氧气气泡图标（血条上方那排）。")
        .defaultValue(false)
        .onChanged(v -> HIDE_BUBBLES = v)
        .build();

    public final Setting<Boolean> hideEndermanSound = new BoolSetting.Builder()
        .name("隐藏末影人声音")
        .description("末影人的全部音效：叫声、受伤、死亡、尖叫、瞪视、传送。\n"
            + "不含末影螨（那是另一种生物）。")
        .defaultValue(false)
        .onChanged(v -> HIDE_ENDERMAN_SOUND = v)
        .build();

    public final Setting<Boolean> hideHurtTint = new BoolSetting.Builder()
        .name("隐藏受伤动画")
        .description("实体受伤时变红的闪烁不再显示（所有生物，含你自己）。\n"
            + "只影响外观，不影响受伤/死亡判定。")
        .defaultValue(false)
        .onChanged(v -> HIDE_HURT_TINT = v)
        .build();

    public final Setting<Boolean> hideLightning = new BoolSetting.Builder()
        .name("隐藏闪电")
        .description("闪电的显示和音效全部隐藏（雷声、击中声、闪电束本身）。\n"
            + "独立的开关，不受「隐藏实体」影响。")
        .defaultValue(false)
        .onChanged(v -> HIDE_LIGHTNING = v)
        .build();

    /** mixin 读：静默开关提示 */
    public static volatile boolean SILENT_TOGGLE = false;
    /** mixin 读：隐藏 Xaero 坐标 */
    public static volatile boolean HIDE_XAERO_COORDS = false;

    public final SettingGroup sgToggle;
    public final SettingGroup sgXaero;
    public final SettingGroup sgInv;

    // ---- 分支：物品栏界面（原「物品栏」模块并入，2026-11-18）----
    /** 打开物品栏时不画右侧药水效果列表 */
    public final Setting<Boolean> invHideEffects = new BoolSetting.Builder()
        .name("隐藏药水效果")
        .description("打开物品栏时，右侧不再显示药水效果列表。\n"
            + "只对物品栏界面有效，游戏内 HUD 的效果显示照旧。")
        .defaultValue(false)
        .build();

    /** 打开物品栏时不创建配方书（知识之书）按钮 */
    public final Setting<Boolean> invHideRecipeBook = new BoolSetting.Builder()
        .name("隐藏知识之书")
        .description("打开物品栏时，右上角那个绿色配方书按钮不再显示，点了也不会有反应。\n"
            + "只影响物品栏界面，工作台 / 熔炉的配方书照旧。")
        .defaultValue(false)
        .build();

    /** 把物品栏右侧的药水效果列表挪到自定义屏幕坐标 */
    public final Setting<Boolean> invCustomEffectPos = new BoolSetting.Builder()
        .name("自定义效果位置")
        .description("把物品栏界面的药水效果列表挪到指定的屏幕坐标。\n"
            + "（屏幕左上角为 0,0；默认原版位置在背包右侧）")
        .defaultValue(false)
        .visible(() -> !this.invHideEffects.get())
        .build();

    public final Setting<Integer> invEffectX = new IntSetting.Builder()
        .name("效果 X")
        .description("效果列表左上角的屏幕 X 坐标。")
        .defaultValue(0)
        .range(-2000, 4000)
        .sliderRange(-200, 1200)
        .visible(() -> this.invCustomEffectPos.get() && !this.invHideEffects.get())
        .build();

    public final Setting<Integer> invEffectY = new IntSetting.Builder()
        .name("效果 Y")
        .description("效果列表左上角的屏幕 Y 坐标。")
        .defaultValue(0)
        .range(-2000, 4000)
        .sliderRange(-200, 800)
        .visible(() -> this.invCustomEffectPos.get() && !this.invHideEffects.get())
        .build();


    /** 分支：静默模块开关提示 */
    public final Setting<Boolean> silentToggle = new BoolSetting.Builder()
        .name("静默开关提示")
        .description("吞掉聊天栏里的「Toggled xxx on/off」。只影响这一项。")
        .defaultValue(false)
        .build();

    /** 分支：隐藏小地图坐标 */
    public final Setting<Boolean> hideXaeroCoords = new BoolSetting.Builder()
        .name("隐藏小地图坐标")
        .description("把 Xaero 小地图上的坐标行藏掉。只影响这一项。")
        .defaultValue(false)
        .build();

    /** 打开本模块时自动打开「细节盔甲条」 */
    public final Setting<Boolean> detailLink = new BoolSetting.Builder()
        .name("细节盔甲条联动")
        .description("本模块开启时，如果「细节盔甲条」正在运行，就把它的「隐藏原版护甲条」打开，"
            + "避免两条叠在一起。\n**不会主动开启「细节盔甲条」**——你关掉它就一直是关的。")
        .defaultValue(true)
        .build();

    /** 白名单方块坐标缓存 */
    private final java.util.List<net.minecraft.core.BlockPos> whitePos = new java.util.ArrayList<>();
    private int whiteTick = 0;

    @EventHandler
    private void onTickWhite(meteordevelopment.meteorclient.events.world.TickEvent.Post event) {
        if (!HIDE_BLOCKS || mc.player == null || mc.level == null) return;
        if (++this.whiteTick < 10) return;
        this.whiteTick = 0;

        this.whitePos.clear();
        var list = this.whiteList.get();
        if (list == null || list.isEmpty()) return;

        int r = this.whiteRadius.get();
        var center = mc.player.blockPosition();
        var min = center.offset(-r, -r, -r);
        var max = center.offset(r, r, r);

        for (var pos : net.minecraft.core.BlockPos.betweenClosed(min, max)) {
            var st = mc.level.getBlockState(pos);
            if (st.isAir()) continue;
            if (list.contains(st.getBlock())) {
                this.whitePos.add(pos.immutable());
            }
        }
    }

    @EventHandler
    private void onRender3D(meteordevelopment.meteorclient.events.render.Render3DEvent event) {
        if (!HIDE_BLOCKS || this.whitePos.isEmpty()) return;
        var c = new meteordevelopment.meteorclient.utils.render.color.Color(255, 200, 60, 200);
        for (var p : this.whitePos) {
            double x1 = p.getX(), y1 = p.getY(), z1 = p.getZ();
            double x2 = x1 + 1, y2 = y1 + 1, z2 = z1 + 1;
            // 12 条棱
            event.renderer.line(x1, y1, z1, x2, y1, z1, c);
            event.renderer.line(x2, y1, z1, x2, y1, z2, c);
            event.renderer.line(x2, y1, z2, x1, y1, z2, c);
            event.renderer.line(x1, y1, z2, x1, y1, z1, c);
            event.renderer.line(x1, y2, z1, x2, y2, z1, c);
            event.renderer.line(x2, y2, z1, x2, y2, z2, c);
            event.renderer.line(x2, y2, z2, x1, y2, z2, c);
            event.renderer.line(x1, y2, z2, x1, y2, z1, c);
            event.renderer.line(x1, y1, z1, x1, y2, z1, c);
            event.renderer.line(x2, y1, z1, x2, y2, z1, c);
            event.renderer.line(x2, y1, z2, x2, y2, z2, c);
            event.renderer.line(x1, y1, z2, x1, y2, z2, c);
        }
    }

    @EventHandler
    private void onTickSync(meteordevelopment.meteorclient.events.world.TickEvent.Pre event) {
        syncFlags();
    }

    /**
     * 把设置镜像到静态字段（mixin 只读静态，避免每帧每实体都走 Setting.get()）。
     *
     * <p>★ 激活时也要调一次：否则「刚打开模块」到「第一个 tick」之间
     * （最多 50 ms）静态还是旧值，开关看起来有延迟。
     */
    private void syncFlags() {
        HIDE_BAR = this.hideArmorBar.get();
        SILENT_TOGGLE = this.silentToggle.get();
        HIDE_XAERO_COORDS = this.hideXaeroCoords.get();
        HIDE_BLOCKS = this.hideBlocks.get();
        HIDE_PARTICLES = this.hideParticles.get();
        HIDE_ENTITIES = this.hideEntities.get();
        HIDE_PLAYERS = this.hidePlayers.get();
        HIDE_COPPER_GOLEM = this.hideCopperGolem.get();
        HIDE_COPPER_TICK = this.skipCopperTick.get() && HIDE_COPPER_GOLEM;
        HIDE_SKY = this.hideSky.get();
        HIDE_BEACON = this.hideBeacon.get();
        HIDE_CHEST_SOUND = this.hideChestSound.get();
        HIDE_COPPER_GOLEM_SOUND = this.hideCopperGolemSound.get();
        HIDE_XAERO_COPPER_GOLEM = this.xaeroHideCopperGolem.get();
        HIDE_OBSERVER_SOUND = this.hideObserverSound.get();
        HIDE_ENDERMAN_SOUND = this.hideEndermanSound.get();
        HIDE_HURT_TINT = this.hideHurtTint.get();
        HIDE_BUBBLES = this.hideBubbles.get();
        HIDE_LIGHTNING = this.hideLightning.get();
        DEBUG_SOUND = this.debugSound.get();
    }

    @Override
    public void onDeactivate() {
        ACTIVE = false;
        HIDE_BAR = false;
        SILENT_TOGGLE = false;
        HIDE_XAERO_COORDS = false;
        HIDE_BLOCKS = false;
        HIDE_PARTICLES = false;
        HIDE_ENTITIES = false;
        HIDE_PLAYERS = false;
        HIDE_COPPER_GOLEM = false;
        HIDE_COPPER_TICK = false;
        HIDE_SKY = false;
        HIDE_BEACON = false;
        HIDE_CHEST_SOUND = false;
        HIDE_COPPER_GOLEM_SOUND = false;
        HIDE_XAERO_COPPER_GOLEM = false;
        HIDE_OBSERVER_SOUND = false;
        HIDE_ENDERMAN_SOUND = false;
        HIDE_HURT_TINT = false;
        HIDE_BUBBLES = false;
        HIDE_LIGHTNING = false;
        DEBUG_SOUND = false;
    }

    /**
     * Xaero 版本兼容性自检：两个注入点的方法名都找不到时明确提示，
     * 而不是让用户以为开关坏了（只查方法名，不依赖具体签名）。
     */
    private static void checkXaeroCompatibility() {
        try {
            boolean reader = false, renderer = false;
            try {
                var c = Class.forName("xaero.hud.minimap.radar.render.element.RadarElementReader");
                for (var m : c.getDeclaredMethods()) if (m.getName().equals("isHidden")) reader = true;
            }
            catch (Throwable ignored) {
            }
            try {
                var c = Class.forName("xaero.hud.minimap.radar.render.element.RadarRenderer");
                for (var m : c.getDeclaredMethods()) if (m.getName().equals("renderElement")) renderer = true;
            }
            catch (Throwable ignored) {
            }
            if (!reader && !renderer) {
                System.out.println("[sanr 隐藏] 没找到 Xaero radar 接口 —— 铜傀儡图标隐藏可能不生效（Xaero 版本不兼容？）");
            }
        }
        catch (Throwable ignored) {
        }
    }

    @Override
    public void onActivate() {
        ACTIVE = true;
        syncFlags();          // 别等第一个 tick，开关立刻生效
        // ★ 不要主动 enable「细节盔甲条」（2026-11-01 踩）
        //   原来这里是 `if (m != null && !m.isActive()) m.enable();`。
        //   后果：用户手动关掉细节盔甲条之后，只要「隐藏」被音乐联动重新激活，
        //   细节盔甲条又被拉起来 → 那条护甲图标怎么关都会回来。
        //   而且音乐模块 onActivate 里本来就会 disable 它，两边互相打架。
        //
        //   现在的语义：只做「避免两条叠加」——它**本来就在跑**时，
        //   才把它的「隐藏原版护甲条」打开；关着就保持关着，尊重用户选择。
        if (this.detailLink.get()) {
            try {
                var m = meteordevelopment.meteorclient.systems.modules.Modules.get()
                    .get(DetailArmorBar.class);
                boolean running = m != null && m.isActive();
                if (running && m.allowLink.get()) {
                    m.hideVanilla.set(true);   // 别让原版条和自定义条同时出现
                }
                System.out.println("[sanr 隐藏] 细节盔甲条联动: 当前运行=" + running + "（不主动开启）");
            }
            catch (Throwable ignored) {
            }
        }
    }

    public HideArmor() {
        // ★ super() 必须是第一句 —— Java 规定构造器里 super() 之前
        //   不能用 this、也不能给实例字段赋值。
        // ★ 2026-10-17 按用户要求改名：隐藏盔甲值 → 隐藏（并把「静默模块开关提示」并进来）
        super(Sanr.SANR, "隐藏",
            "隐藏 HUD 上的护甲值条（血量上方那排小盾牌），"
            + "还能静默聊天栏里的模块开关提示（Toggled xxx on/off）。可跟随音乐播放器自动开关。");

        INSTANCE = this;

        // SettingGroup 不能 new —— 从模块自己的 settings 里取/建。
        sgMain = this.settings.getDefaultGroup();
        sgMain.add((Setting) hideArmorBar);
        sgMain.add((Setting) alsoHideEmpty);
        sgMain.add((Setting) detailLink);

        sgRender = this.settings.createGroup("分支：渲染隐藏");
        sgRender.add((Setting) hideBlocks);
        sgRender.add((Setting) hideParticles);
        sgRender.add((Setting) particleWhiteList);
        sgRender.add((Setting) hideEntities);
        sgRender.add((Setting) entityWhiteList);
        sgRender.add((Setting) hidePlayers);
        sgRender.add((Setting) playerWhiteList);
        sgRender.add((Setting) hideCopperGolem);
        sgRender.add((Setting) skipCopperTick);
        sgRender.add((Setting) hideSky);
        sgRender.add((Setting) hideBeacon);
        sgRender.add((Setting) hideChestSound);
        sgRender.add((Setting) hideCopperGolemSound);
        sgRender.add((Setting) xaeroHideCopperGolem);
        sgRender.add((Setting) hideObserverSound);
        sgRender.add((Setting) hideBubbles);
        sgRender.add((Setting) hideLightning);
        sgRender.add((Setting) hideEndermanSound);
        sgRender.add((Setting) hideHurtTint);
        sgRender.add((Setting) debugSound);
        sgRender.add((Setting) whiteList);
        sgRender.add((Setting) addWhiteBtn);
        sgRender.add((Setting) clearWhiteBtn);
        sgRender.add((Setting) whiteRadius);

        sgInv = this.settings.createGroup("分支：物品栏界面");
        sgInv.add((Setting) invHideEffects);
        sgInv.add((Setting) invHideRecipeBook);
        sgInv.add((Setting) invCustomEffectPos);
        sgInv.add((Setting) invEffectX);
        sgInv.add((Setting) invEffectY);

        sgToggle = this.settings.createGroup("分支：开关提示");
        sgToggle.add((Setting) silentToggle);

        sgXaero = this.settings.createGroup("分支：小地图坐标");
        sgXaero.add((Setting) hideXaeroCoords);

        sgLink = this.settings.createGroup("跟随音乐");
        sgLink.add((Setting) followMusic);
        sgLink.add((Setting) closeWhenPaused);
    }
}