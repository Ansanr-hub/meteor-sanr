/*
 * sanr：细节盔甲条（按 DetailArmorBar 的功能集重写）
 */
package com.xiaohe66.mc.meteor.lotus;

import meteordevelopment.meteorclient.events.render.Render2DEvent;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.EnumSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;

/**
 * 「细节盔甲条」—— DetailArmorBar 的功能移植。
 *
 * <p>原 mod 的核心功能：
 * <ul>
 *   <li>按护甲<b>材质</b>给条着色（皮革/锁链/铁/金/钻石/下界合金/海龟壳/鞘翅）</li>
 *   <li><b>低耐久警告</b>（剩余 ≤8% 时红白闪烁）</li>
 *   <li><b>保护附魔</b>光环（等级越高越亮，带呼吸脉动）</li>
 *   <li><b>荆棘</b>标记（橙色）</li>
 *   <li><b>经验修补</b>提示（绿色微光）</li>
 *   <li>反转槽位顺序 / 空槽显示</li>
 * </ul>
 *
 * <p>全部用 {@code GuiGraphicsExtractor.fill()} 画，不用贴图 —— 换资源包不会错位。
 */
public class DetailArmorBar extends Module {

    /** 给 HudArmorMixin 读：压掉原版护甲条 */
    public static volatile boolean SUPPRESS_VANILLA = false;

    // ---- 布局常量（原来散落为魔法数字）----
    private static final int BAR_W = 18;
    private static final int BAR_H = 3;
    private static final int BAR_GAP = 3;
    private static final int BAR_X_OFFSET = -91;   // 相对屏幕中线
    private static final int BAR_Y_OFFSET = -39;   // 相对屏幕底部
    private static final int PIP_W = 8;            // 贴图格间距
    private static final int ICON_SPACING = 20;     // 装备图标间距

    private boolean lastSuppress = false;
    private static net.minecraft.world.level.Level lastLevel = null;
    private static boolean loggedOnce = false;

    /** 特效速度（对应原 mod 的 Effect Speed） */
    public enum EffectSpeed {
        VERY_SLOW("很慢", 0.5f), SLOW("慢", 0.75f), NORMAL("正常", 1.0f),
        FAST("快", 1.25f), VERY_FAST("很快", 1.5f);
        private final String label; private final float mul;
        EffectSpeed(String l, float m) { this.label = l; this.mul = m; }
        public float mul() { return this.mul; }
        @Override public String toString() { return this.label; }
    }

    /** 保护附魔效果形式 */
    public enum ProtectionEffect {
        AURA("光环"), OUTLINE("描边");
        private final String label;
        ProtectionEffect(String l) { this.label = l; }
        @Override public String toString() { return this.label; }
    }

    /** 荆棘效果 */
    public enum ThornAnim {
        STATIC("静态"), ANIMATION("动画");
        private final String label;
        ThornAnim(String l) { this.label = l; }
        @Override public String toString() { return this.label; }
    }

    public final SettingGroup sgMain = this.settings.getDefaultGroup();
    public final SettingGroup sgEffects = this.settings.createGroup("特效");

    /** 允许音乐模块开启时自动关闭本模块 */
    public final Setting<Boolean> allowMusicClose = new BoolSetting.Builder()
        .name("可被音乐关闭")
        .description("开启音乐播放器时自动关掉本模块。关掉这个开关就不会被干扰。")
        .defaultValue(true)
        .build();

    /** 允许「隐藏」模块联动开启本模块 */
    public final Setting<Boolean> allowLink = new BoolSetting.Builder()
        .name("可被隐藏联动")
        .description("关掉后，「隐藏」模块的细节盔甲条联动不会自动开关本模块。")
        .defaultValue(true)
        .build();

    public final Setting<Boolean> hideVanilla = new BoolSetting.Builder()
        .name("隐藏原版护甲条")
        .defaultValue(true)
        .build();

    public final Setting<Boolean> armorTypes = new BoolSetting.Builder()
        .name("护甲材质着色")
        .description("按装备材质上色：皮革棕 / 锁链灰 / 铁白 / 金 / 钻石青 / 下界合金暗紫。")
        .defaultValue(true)
        .build();

    public final Setting<Boolean> showPercent = new BoolSetting.Builder()
        .name("显示百分比")
        .defaultValue(true)
        .build();

    public final Setting<Boolean> showTotal = new BoolSetting.Builder()
        .name("显示护甲总值")
        .defaultValue(true)
        .build();

    public final Setting<Boolean> emptyBar = new BoolSetting.Builder()
        .name("显示空槽")
        .description("没穿装备的格子也画一条暗灰底。")
        .defaultValue(true)
        .build();

    public final Setting<Boolean> reverse = new BoolSetting.Builder()
        .name("反转槽位")
        .description("从右往左排（靴→头）。")
        .defaultValue(false)
        .build();

    // ---------------- 特效 ----------------

    public final Setting<Boolean> protectionAura = new BoolSetting.Builder()
        .name("保护附魔光环")
        .description("有保护类附魔的护甲，条外面加一圈呼吸光。")
        .defaultValue(true)
        .build();

    public final Setting<Boolean> thornsMark = new BoolSetting.Builder()
        .name("荆棘标记")
        .description("有荆棘附魔的护甲，条右侧加橙色标记。")
        .defaultValue(true)
        .build();

    public final Setting<Boolean> mendingGlow = new BoolSetting.Builder()
        .name("经验修补提示")
        .description("有经验修补的护甲，条整体偏绿。")
        .defaultValue(true)
        .build();

    public final Setting<Boolean> lowDurabilityWarn = new BoolSetting.Builder()
        .name("低耐久警告")
        .description("剩余耐久 ≤ 8% 时红白闪烁。")
        .defaultValue(true)
        .build();

    public final Setting<EffectSpeed> effectSpeed = new EnumSetting.Builder<EffectSpeed>()
        .name("特效速度")
        .description("保护光环 / 低耐久警告的闪动速度。")
        .defaultValue(EffectSpeed.NORMAL)
        .build();

    public final Setting<ProtectionEffect> protectionStyle = new EnumSetting.Builder<ProtectionEffect>()
        .name("保护效果形式")
        .defaultValue(ProtectionEffect.AURA)
        .build();

    public final Setting<ThornAnim> thornAnim = new EnumSetting.Builder<ThornAnim>()
        .name("荆棘效果")
        .defaultValue(ThornAnim.STATIC)
        .build();

    public final Setting<Boolean> netheriteBar = new BoolSetting.Builder()
        .name("下界合金条")
        .description("穿下界合金装备时用专属暗紫色（带高光）。")
        .defaultValue(true)
        .build();

    public final Setting<Boolean> itemTypeBar = new BoolSetting.Builder()
        .name("物品类型条")
        .description("特殊物品（鞘翅）用单独配色。")
        .defaultValue(true)
        .build();

    public final Setting<Boolean> vanillaStyle = new BoolSetting.Builder()
        .name("原版风格")
        .description("关掉材质配色，统一灰白（更接近原版观感）。")
        .defaultValue(false)
        .build();

    public final Setting<Boolean> sortSpecial = new BoolSetting.Builder()
        .name("特殊物品排右侧")
        .description("鞘翅这类特殊物品排到最右。")
        .defaultValue(false)
        .build();

    public final Setting<Boolean> enchantGlow = new BoolSetting.Builder()
        .name("附魔紫色光晕")
        .description("装备带附魔时，图标外加一圈紫色发光。")
        .defaultValue(true)
        .build();

    public final Setting<Integer> glowStrength = new IntSetting.Builder()
        .name("光晕强度")
        .description("0~100，越高越亮。")
        .defaultValue(60)
        .min(0).max(100).sliderRange(0, 100)
        .visible(this.enchantGlow::get)
        .build();

    public final Setting<Boolean> showItemIcons = new BoolSetting.Builder()
        .name("显示装备图标")
        .description("直接画身上穿戴的头盔/胸甲/护腿/靴子图标，不是抽象格子。")
        .defaultValue(true)
        .build();

    public final Setting<Boolean> textureMode = new BoolSetting.Builder()
        .name("使用原版贴图")
        .description("实验性：用 DetailArmorBar 的精灵图画护甲格。图标是整件盔甲，观感可能不符。")
        .defaultValue(false)
        .build();

    public final Setting<Integer> offsetX = new IntSetting.Builder()
        .name("X 偏移")
        .defaultValue(0)
        .min(-500).max(500).sliderRange(-200, 200)
        .build();

    public final Setting<Integer> offsetY = new IntSetting.Builder()
        .name("Y 偏移")
        .defaultValue(0)
        .min(-200).max(200).sliderRange(-100, 100)
        .build();

    public DetailArmorBar() {
        super(Sanr.SANR, "细节盔甲条",
            "护甲耐久条 + 材质着色 + 保护光环/荆棘/经验修补/低耐久警告（移植 DetailArmorBar）。");

        SettingGroup g = this.sgMain;
        g.add((Setting) this.allowMusicClose);
        g.add((Setting) this.allowLink);
        g.add((Setting) this.hideVanilla);
        g.add((Setting) this.armorTypes);
        g.add((Setting) this.showPercent);
        g.add((Setting) this.showTotal);
        g.add((Setting) this.emptyBar);
        g.add((Setting) this.reverse);
        g.add((Setting) this.offsetX);
        g.add((Setting) this.offsetY);

        SettingGroup e = this.sgEffects;
        e.add((Setting) this.protectionAura);
        e.add((Setting) this.thornsMark);
        e.add((Setting) this.mendingGlow);
        e.add((Setting) this.lowDurabilityWarn);
        e.add((Setting) this.effectSpeed);
        e.add((Setting) this.protectionStyle);
        e.add((Setting) this.thornAnim);
        g.add((Setting) this.enchantGlow);
        g.add((Setting) this.glowStrength);
        g.add((Setting) this.showItemIcons);
        g.add((Setting) this.textureMode);
        g.add((Setting) this.netheriteBar);
        g.add((Setting) this.itemTypeBar);
        g.add((Setting) this.vanillaStyle);
        g.add((Setting) this.sortSpecial);
    }

    @Override
    public void onActivate() {
        SUPPRESS_VANILLA = this.hideVanilla.get();
    }

    @Override
    public void onDeactivate() {
        SUPPRESS_VANILLA = false;
    }

    /** DetailArmorBar 的精灵图（已放进 assets/sanr/textures/gui/） */
    private static final net.minecraft.resources.Identifier ARMOR_TEX =
        net.minecraft.resources.Identifier.fromNamespaceAndPath("sanr", "textures/gui/armor_bar.png");

    /** 图集 128x128；实测图标为 14x18，列间距 18：
     *  列 u = 9,27,45,63,81,99,117（材质），y=0..17 为满格 */
    private static final int TEX_SIZE = 128;
    private static final int ICON_W = 14, ICON_H = 18;
    private static final int V_FULL = 0;

    /** 材质 → 列偏移（按原图从左到右：黑→灰→青→绿→灰→灰→金→白） */
    private int materialColumn(ItemStack st) {
        if (st == null || st.isEmpty()) return 0;
        if (st.is(Items.NETHERITE_HELMET) || st.is(Items.NETHERITE_CHESTPLATE)
            || st.is(Items.NETHERITE_LEGGINGS) || st.is(Items.NETHERITE_BOOTS)) return 9;
        if (st.is(Items.DIAMOND_HELMET) || st.is(Items.DIAMOND_CHESTPLATE)
            || st.is(Items.DIAMOND_LEGGINGS) || st.is(Items.DIAMOND_BOOTS)) return 45;
        if (st.is(Items.GOLDEN_HELMET) || st.is(Items.GOLDEN_CHESTPLATE)
            || st.is(Items.GOLDEN_LEGGINGS) || st.is(Items.GOLDEN_BOOTS)) return 99;
        if (st.is(Items.LEATHER_HELMET) || st.is(Items.LEATHER_CHESTPLATE)
            || st.is(Items.LEATHER_LEGGINGS) || st.is(Items.LEATHER_BOOTS)) return 27;
        if (st.is(Items.TURTLE_HELMET)) return 63;
        return 81;   // 铁/锁链默认
    }

    /** 图标 UV（9x9, v=0 行）：
     *  u=0 轮廓(空) / u=9 半填 / u=45 灰色胸甲(满)
     *  u=18/27/36 是竖条方块，千万别用 */
    private int baseX0(meteordevelopment.meteorclient.events.render.Render2DEvent ev) {
        return ev.screenWidth / 2 + BAR_X_OFFSET + this.offsetX.get();
    }

    /** 第 point 点护甲落在哪件装备上 */
    private int slotAt(int[] cum, int point) {
        for (int k = 0; k < 4; k++) {
            if (point <= cum[k + 1]) return k;
        }
        return 3;
    }

    private int colorAt(int[] cum, EquipmentSlot[] slots, int point) {
        return materialColor(mc.player.getItemBySlot(slots[slotAt(cum, point)]));
    }

    /** 跨界格：左右颜色线性插值，逐列填充 → 没有分界竖线 */
    /** 跨界格：按列分别染色（图标形状保留，无背景框） */
    private void drawIconGradient(meteordevelopment.meteorclient.events.render.Render2DEvent ev,
                                  int x, int y, int type, int c1, int c2) {
        var g = ev.graphics;
        int u = 9;
        int v = type == 1 ? 0 : 9;
        try {
            for (int dx = 0; dx < 9; dx++) {
                int col = 0xFF000000 | (lerpColor(c1, c2, dx / 8f) & 0xFFFFFF);
                g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, ARMOR_TEX,
                    x + dx, y, (float) (u + dx), (float) v,
                    1, 9, 1, 9, TEX_SIZE, TEX_SIZE, col);
            }
        }
        catch (Throwable ignored) {
        }
    }

    /** 单色格：直接给图标染色（不画任何背景/边框） */
    private void drawIcon(meteordevelopment.meteorclient.events.render.Render2DEvent ev,
                          int x, int y, int type, int tint) {
        var g = ev.graphics;
        int u = 9;
        int v = type == 1 ? 0 : 9;
        try {
            g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, ARMOR_TEX,
                x, y, (float) u, (float) v,
                9, 9, 9, 9, TEX_SIZE, TEX_SIZE, tint);
        }
        catch (Throwable ignored) {
        }
    }

    // ================= 缓存 / 工具（误删后补回） =================

    private static final java.util.Map<net.minecraft.world.item.Item, Integer> COLOR_CACHE
        = new java.util.concurrent.ConcurrentHashMap<>();
    private static final java.util.Map<net.minecraft.world.item.Item, String> TAG_CACHE
        = new java.util.concurrent.ConcurrentHashMap<>();

    /** 标签预生成：tag × 0..100% 全预分配 —— 渲染时零拼接、零查找（性能优化） */
    private static final String[][] LABEL_TABLE = new String[6][101];
    static {
        String[] tags = { "下", "钻", "金", "铁", "皮", "甲" };
        for (int t = 0; t < tags.length; t++) {
            for (int p = 0; p <= 100; p++) {
                LABEL_TABLE[t][p] = tags[t] + " " + p + "%";
            }
        }
    }

    private static int tagIndex(String tag) {
        if (tag == null) return 5;
        switch (tag) {
            case "下": return 0;
            case "钻": return 1;
            case "金": return 2;
            case "铁": return 3;
            case "皮": return 4;
            default: return 5;
        }
    }

    private static String labelOf(String tag, int pct) {
        if (pct < 0) pct = 0;
        if (pct > 100) pct = 100;
        return LABEL_TABLE[tagIndex(tag)][pct];
    }

    /** 外发光：四角渐隐光点（不画整圈边框，避免连成一个方框） */
    private static void glowRing(net.minecraft.client.gui.GuiGraphicsExtractor g,
                          int x, int y, int size, int rgb, int alpha) {
        int a1 = Math.min(255, alpha / 2);
        int c1 = (a1 << 24) | (rgb & 0xFFFFFF);

        // ★ 四角直调（原来是方法内 new int[][] —— 每帧每件装备都分配一次）
        int right = x + size - 2;
        int bottom = y + size - 2;
        glowCorner(g, x - 1, y - 1, 1, 1, c1);        // 左上
        glowCorner(g, right, y - 1, -1, 1, c1);       // 右上
        glowCorner(g, x - 1, bottom, 1, -1, c1);      // 左下
        glowCorner(g, right, bottom, -1, -1, c1);     // 右下
    }

    /** 一个角的 L 形（横 + 竖 2 个 fill） */
    private static void glowCorner(net.minecraft.client.gui.GuiGraphicsExtractor g,
                                   int cx, int cy, int dx, int dy, int color) {
        g.fill(cx, cy, cx + (dx > 0 ? 3 : -1), cy + 1, color);
        g.fill(cx, cy, cx + 1, cy + (dy > 0 ? 3 : -1), color);
    }

    private static int lerpColor(int a, int b, float t) {
        int ar = (a >> 16) & 0xFF, ag = (a >> 8) & 0xFF, ab = a & 0xFF;
        int br = (b >> 16) & 0xFF, bg = (b >> 8) & 0xFF, bb = b & 0xFF;
        int r = (int) (ar + (br - ar) * t);
        int gg = (int) (ag + (bg - ag) * t);
        int bl = (int) (ab + (bb - ab) * t);
        return 0xFF000000 | (r << 16) | (gg << 8) | bl;
    }

    /** 材质 → 主色 */
    private int materialColor(ItemStack st) {
        if (st == null || st.isEmpty()) return 0xFF3A3A3A;
        Integer cached = COLOR_CACHE.get(st.getItem());
        if (cached != null) return cached;
        int c = materialColorRaw(st);
        COLOR_CACHE.put(st.getItem(), c);
        return c;
    }

    private int materialColorRaw(ItemStack st) {
        if (st.is(Items.LEATHER_HELMET) || st.is(Items.LEATHER_CHESTPLATE)
            || st.is(Items.LEATHER_LEGGINGS) || st.is(Items.LEATHER_BOOTS)) return 0xFF9C6B3F;
        if (st.is(Items.CHAINMAIL_HELMET) || st.is(Items.CHAINMAIL_CHESTPLATE)
            || st.is(Items.CHAINMAIL_LEGGINGS) || st.is(Items.CHAINMAIL_BOOTS)) return 0xFF8A8A8A;
        if (st.is(Items.IRON_HELMET) || st.is(Items.IRON_CHESTPLATE)
            || st.is(Items.IRON_LEGGINGS) || st.is(Items.IRON_BOOTS)) return 0xFFDCDCDC;
        if (st.is(Items.GOLDEN_HELMET) || st.is(Items.GOLDEN_CHESTPLATE)
            || st.is(Items.GOLDEN_LEGGINGS) || st.is(Items.GOLDEN_BOOTS)) return 0xFFFFD34D;
        if (st.is(Items.DIAMOND_HELMET) || st.is(Items.DIAMOND_CHESTPLATE)
            || st.is(Items.DIAMOND_LEGGINGS) || st.is(Items.DIAMOND_BOOTS)) return 0xFF4FE3D6;
        if (st.is(Items.NETHERITE_HELMET) || st.is(Items.NETHERITE_CHESTPLATE)
            || st.is(Items.NETHERITE_LEGGINGS) || st.is(Items.NETHERITE_BOOTS)) return 0xFF7A6A78;
        if (st.is(Items.TURTLE_HELMET)) return 0xFF3FA34D;
        if (st.is(Items.ELYTRA)) return 0xFF9A7BE0;
        return 0xFFB0B0B0;
    }

    private static String totalLabelCache = null;
    private static int totalLabelValue = -1;

    private static String totalLabel(int armor) {
        if (armor != totalLabelValue) {
            totalLabelValue = armor;
            totalLabelCache = "护甲 " + armor + "/20";
        }
        return totalLabelCache;
    }

    /** "0%".."100%" 预分配，避免每帧拼字符串 */
    private static final String[] PCT_CACHE = new String[101];
    static {
        for (int i = 0; i <= 100; i++) PCT_CACHE[i] = i + "%";
    }

    private static final EquipmentSlot[] EQUIP_ORDER = {
        EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };
    private static final EquipmentSlot[] EQUIP_ORDER_ELYTRA_LAST = {
        EquipmentSlot.HEAD, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.CHEST
    };
    private static final EquipmentSlot[] EQUIP_ORDER_REV = {
        EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD
    };
    private static final EquipmentSlot[] EQUIP_ORDER_ELYTRA_LAST_REV = {
        EquipmentSlot.CHEST, EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.HEAD
    };
    private static final EquipmentSlot[][] REVERSED = {
        EQUIP_ORDER_REV, EQUIP_ORDER_ELYTRA_LAST_REV
    };

    /** 统一解析槽位顺序（鞘翅排右 / 反转），三条渲染路径共用，零分配 */
    private EquipmentSlot[] resolveSlots() {
        EquipmentSlot[] slots = EQUIP_ORDER;
        if (this.sortSpecial.get()) {
            ItemStack chest = mc.player.getItemBySlot(EquipmentSlot.CHEST);
            if (chest != null && chest.is(Items.ELYTRA)) slots = EQUIP_ORDER_ELYTRA_LAST;
        }
        if (this.reverse.get()) slots = REVERSED[orderIndex(slots)];
        return slots;
    }

    private static int orderIndex(EquipmentSlot[] a) {
        return a == EQUIP_ORDER_ELYTRA_LAST ? 1 : 0;
    }

    @EventHandler
    private void onRender2D(Render2DEvent event) {
        if (mc.player == null || mc.level == null || mc.font == null) return;

        boolean wantSuppress = this.hideVanilla.get();
        if (wantSuppress != this.lastSuppress) {   // volatile 写入只在变化时发生
            this.lastSuppress = wantSuppress;
            SUPPRESS_VANILLA = wantSuppress;
        }

        var g = event.graphics;
        int armor = mc.player.getArmorValue();

        // ★ HudDrag 用屏幕绝对坐标，而 offsetX/offsetY 是「相对护甲条默认位置的偏移」。
        //   必须换算后写回，否则拖一次，元素和框会一起跳到别处。
        //   提前到分支前登记：图标模式和护甲条模式都有框。
        final int anchorX = event.screenWidth / 2 + BAR_X_OFFSET - 2;
        final int anchorY = event.screenHeight + BAR_Y_OFFSET - 2;
        HudDrag.tick(this,
            anchorX + this.offsetX.get(), anchorY + this.offsetY.get(), 9 * 9 + 4, 16,
            () -> anchorX + this.offsetX.get(),
            () -> anchorY + this.offsetY.get(),
            v -> this.offsetX.set(v - anchorX),
            v -> this.offsetY.set(v - anchorY));

        // ★ 真实包围盒：10 个贴图格（PIP_W=8）+ 上方标签，从 baseY-20 到 baseY
        {
            int realX = event.screenWidth / 2 + BAR_X_OFFSET + this.offsetX.get();
            int realY = event.screenHeight + BAR_Y_OFFSET + this.offsetY.get();
            HudDrag.box(this, realX - 2, realY - 22, 10 * PIP_W + 4, 24);
        }

        // ---- 优先：直接画身上装备图标 ----
        if (this.showItemIcons.get() && !this.textureMode.get()) {
            drawEquipmentIcons(event, baseX0(event), event.screenHeight + BAR_Y_OFFSET + this.offsetY.get());
            return;
        }

        int baseX = event.screenWidth / 2 + BAR_X_OFFSET + this.offsetX.get();
        int barTop = event.screenHeight + BAR_Y_OFFSET + this.offsetY.get();
        int baseY = event.screenHeight + BAR_Y_OFFSET + this.offsetY.get();

        EquipmentSlot[] slots = resolveSlots();
        final int barW = BAR_W;
        final int barH = BAR_H;
        final int gap = BAR_GAP;

        // ---- 贴图模式：画 10 个 9x9 护甲格（满/半），其余特效仍走纯色 ----
        if (this.textureMode.get()) {
            int pipY = baseY - 9;
            int col = 81;   // 贴图模式统一用灰列，避免出现钻石/金等杂色
            if (col == 81) {
                // 胸甲空着就按头盔/护腿猜
                ItemStack h = mc.player.getItemBySlot(EquipmentSlot.HEAD);
                if (h != null && !h.isEmpty()) col = materialColumn(h);
            }
            // ★ 逐格按「提供这 2 点护甲的那件装备」取色
            //   3 件合金 + 1 件钻 → 钻石那一段就是钻色
            int[] vals = new int[4];
            for (int si = 0; si < 4; si++) {
                vals[si] = armorOf(mc.player.getItemBySlot(slots[si]));
            }
            int[] cum = new int[5];
            for (int si = 0; si < 4; si++) cum[si + 1] = cum[si] + vals[si];

            for (int i = 0; i < 10; i++) {
                int need = i * 2 + 2;
                int px = baseX + i * PIP_W;
                int type = armor >= need ? 2 : (armor == need - 1 ? 1 : 0);
                if (type == 0) continue;

                // 这格覆盖第 2i、2i+1 两点：分别取所属装备的颜色
                int c1 = colorAt(cum, slots, i * 2);
                int c2 = colorAt(cum, slots, i * 2 + 1);
                if (!this.armorTypes.get()) { c1 = 0xFFFFFFFF; c2 = 0xFFFFFFFF; }

                ItemStack piece = mc.player.getItemBySlot(slots[slotAt(cum, i * 2 + 1)]);
                if (this.enchantGlow.get() && isEnchanted(piece)) {
                    // 附魔：把图标颜色往紫色混（强度 0~100 控制混入比例）
                    float f = Math.min(1f, this.glowStrength.get() / 150f);
                    c1 = lerpColor(c1 == 0xFFFFFFFF ? 0xFFE8E8E8 : c1, 0xFFA26BFF, f);
                    c2 = lerpColor(c2 == 0xFFFFFFFF ? 0xFFE8E8E8 : c2, 0xFFA26BFF, f);
                }

                if (c1 == c2) {
                    drawIcon(event, px, pipY, type, c1);
                }
                else {
                    drawIconGradient(event, px, pipY, type, c1, c2);   // 跨界：渐变，无竖线
                }
            }
            // 鞘翅（0 护甲）：在下一格位置画一个鞘翅小图标，表示穿着它
            ItemStack chestPiece = mc.player.getItemBySlot(EquipmentSlot.CHEST);
            if (chestPiece != null && chestPiece.is(Items.ELYTRA)) {
                int idx = Math.min(9, (armor + 1) / 2);   // 排在护甲格之后，与本条对齐
                int ex = baseX + idx * PIP_W;
                // 直接用原版 item/elytra.png（原始贴图，不走图集 → 不会崩）
                try {
                    g.blit(net.minecraft.resources.Identifier.fromNamespaceAndPath(
                            "minecraft", "textures/item/elytra.png"),
                        ex, pipY, ex + 9, pipY + 9, 0f, 1f, 0f, 1f);
                }
                catch (Throwable ignored) {
                }

            }
            if (this.showTotal.get()) {
                g.text(mc.font, totalLabel(armor), baseX, pipY - 11, 0xFFE0E0E0);
            }
            return;
        }

        // 呼吸脉动（保护光环 / 警告共用）
        long now = System.currentTimeMillis();
        float spd = this.effectSpeed.get().mul();
        float pulse = (float) ((Math.sin(now * spd / 380.0) + 1.0) / 2.0);   // 0..1

        for (int i = 0; i < slots.length; i++) {
            ItemStack st = mc.player.getItemBySlot(slots[i]);
            int x = baseX + i * (barW + gap);
            int y = baseY;
            boolean empty = st == null || st.isEmpty();

            if (empty) {
                if (this.emptyBar.get()) {
                    g.fill(x - 1, y - 1, x + barW + 1, y + barH + 1, 0x90000000);
                    g.fill(x, y, x + barW, y + barH, 0xFF2A2A2A);
                }
                continue;
            }

            // ---- 保护附魔光环（外框，呼吸） ----
            if (this.protectionAura.get()) {
                int prot = protectionLevel(st);
                if (prot > 0) {
                    int alpha = 0x30 + (int) (0x70 * pulse);
                    int aura = (alpha << 24) | 0x66CCFF;
                    if (this.protectionStyle.get() == ProtectionEffect.AURA) {
                        g.fill(x - 2, y - 2, x + barW + 2, y + barH + 2, aura);
                    }
                    else {
                        // 描边：只画 1px 边框
                        g.fill(x - 1, y - 1, x + barW + 1, y - 1 + 1, aura);
                        g.fill(x - 1, y + barH, x + barW + 1, y + barH + 1, aura);
                        g.fill(x - 1, y - 1, x - 1 + 1, y + barH + 1, aura);
                        g.fill(x + barW, y - 1, x + barW + 1, y + barH + 1, aura);
                    }
                }
            }

            // ---- 底板 ----
            g.fill(x - 1, y - 1, x + barW + 1, y + barH + 1, 0xA0000000);

            int max = st.getMaxDamage();
            int leftDmg = max - st.getDamageValue();
            float ratio = max <= 0 ? 1f : (float) leftDmg / (float) max;
            if (ratio < 0f) ratio = 0f;
            if (ratio > 1f) ratio = 1f;

            // ---- 底色：材质色 / 绿(经验修补) ----
            int base;
            if (this.vanillaStyle.get() || !this.armorTypes.get()) {
                base = 0xFFB9B9B9;
            }
            else {
                base = materialColor(st);
                if (!this.netheriteBar.get() && isNetherite(st)) base = 0xFF8E8E8E;
                if (!this.itemTypeBar.get() && st.is(Items.ELYTRA)) base = 0xFFB9B9B9;
            }
            if (this.mendingGlow.get() && hasEnchant(st, Enchantments.MENDING)) {
                base = blend(base, 0xFF55D07A, 0.55f);
            }

            g.fill(x, y, x + barW, y + barH, darker(base, 0.35f));
            int w = Math.max(1, Math.round(barW * ratio));
            g.fill(x, y, x + w, y + barH, base);

            // ---- 低耐久警告：红白闪 ----
            if (this.lowDurabilityWarn.get() && ratio <= 0.08f) {
                int a = 0x40 + (int) (0xB0 * pulse);
                g.fill(x, y, x + barW, y + barH, (a << 24) | 0xFF3B30);
            }

            // ---- 荆棘标记：右侧橙块 ----
            if (this.thornsMark.get() && hasEnchant(st, Enchantments.THORNS)) {
                int tc = 0xFFFF8A2A;
                if (this.thornAnim.get() == ThornAnim.ANIMATION) {
                    int a = 0x60 + (int) (0x9F * pulse);
                    tc = (a << 24) | 0x00FF8A2A;
                }
                g.fill(x + barW - 3, y, x + barW, y + barH, tc);
            }

            // ---- 百分比 ----
            if (this.showPercent.get()) {
                int p = Math.round(ratio * 100);
                if (p < 0) p = 0; if (p > 100) p = 100;
                int c = ratio > 0.2f ? 0xFFCFCFCF : 0xFFFF6666;
                g.text(mc.font, PCT_CACHE[p], x, y + barH + 1, c);
            }
        }

        if (this.showTotal.get()) {
            g.text(mc.font, totalLabel(armor), baseX, baseY - 11, 0xFFE0E0E0);
        }
    }

    private boolean isEnchanted(ItemStack st) {
        return enchData(st)[1] != 0;
    }


    /** 画 4 件装备图标 + 耐久条 */
    private void drawEquipmentIcons(meteordevelopment.meteorclient.events.render.Render2DEvent ev,
                                    int baseX, int baseY) {
        var g = ev.graphics;
        EquipmentSlot[] slots = resolveSlots();
        for (int i = 0; i < slots.length; i++) {
            ItemStack st = mc.player.getItemBySlot(slots[i]);
            if (st == null || st.isEmpty()) continue;
            int x = baseX + i * ICON_SPACING;
            int y = baseY - 18;

            if (this.enchantGlow.get() && isEnchanted(st)) {
                int alpha = (int) (this.glowStrength.get() * 2.55f);
                if (alpha < 0) alpha = 0; if (alpha > 255) alpha = 255;
                g.fill(x - 2, y - 2, x + 18, y + 18, (alpha << 24) | 0xA26BFF);
            }

            // 只画材质色描边（不留背景块）
            int c = materialColor(st);
            g.fill(x, y, x + 16, y + 1, c);
            g.fill(x, y + 15, x + 16, y + 16, c);
            g.fill(x, y, x + 1, y + 16, c);
            g.fill(x + 15, y, x + 16, y + 16, c);
            if (mc.font != null) {
                g.text(mc.font, materialTag(st), x + 5, y + 4, c);
            }

            if (st.isDamageableItem()) {
                int max = st.getMaxDamage();
                float ratio = max <= 0 ? 1f : (float) (max - st.getDamageValue()) / max;
                int w = Math.max(1, Math.round(16 * ratio));
                int bc = materialColor(st);
                if (!this.armorTypes.get()) bc = 0xFFB9B9B9;
                g.fill(x, y + 17, x + 16, y + 19, 0xFF262626);
                g.fill(x, y + 17, x + w, y + 19, bc);
                if (this.showPercent.get() && mc.font != null) {
                    int p = Math.round(ratio * 100);
                    if (p < 0) p = 0; if (p > 100) p = 100;
                    g.text(mc.font, labelOf(materialTag(st), p),
                        x, y + 20, ratio > 0.2f ? 0xFFCFCFCF : 0xFFFF6666);
                }
            }
        }
    }

    private int tintFor(EquipmentSlot slot) {
        ItemStack st = mc.player.getItemBySlot(slot);
        if (st == null || st.isEmpty()) return 0xFFFFFFFF;
        int c = materialColor(st);
        return this.armorTypes.get() ? c : 0xFFFFFFFF;
    }

    private static String materialTag(ItemStack st) {
        String cached = TAG_CACHE.get(st.getItem());
        if (cached != null) return cached;
        String t = materialTagRaw(st);
        TAG_CACHE.put(st.getItem(), t);
        return t;
    }

    private static String materialTagRaw(ItemStack st) {
        if (st.is(Items.NETHERITE_HELMET) || st.is(Items.NETHERITE_CHESTPLATE)
            || st.is(Items.NETHERITE_LEGGINGS) || st.is(Items.NETHERITE_BOOTS)) return "下";
        if (st.is(Items.DIAMOND_HELMET) || st.is(Items.DIAMOND_CHESTPLATE)
            || st.is(Items.DIAMOND_LEGGINGS) || st.is(Items.DIAMOND_BOOTS)) return "钻";
        if (st.is(Items.GOLDEN_HELMET) || st.is(Items.GOLDEN_CHESTPLATE)
            || st.is(Items.GOLDEN_LEGGINGS) || st.is(Items.GOLDEN_BOOTS)) return "金";
        if (st.is(Items.IRON_HELMET) || st.is(Items.IRON_CHESTPLATE)
            || st.is(Items.IRON_LEGGINGS) || st.is(Items.IRON_BOOTS)) return "铁";
        if (st.is(Items.LEATHER_HELMET) || st.is(Items.LEATHER_CHESTPLATE)
            || st.is(Items.LEATHER_LEGGINGS) || st.is(Items.LEATHER_BOOTS)) return "皮";
        return "甲";
    }

    /** 护甲值缓存：按 Item 缓存（属性修改器基本固定），避免每帧遍历属性修饰符 */
    private static final java.util.Map<net.minecraft.world.item.Item, Integer> ARMOR_CACHE
        = new java.util.concurrent.ConcurrentHashMap<>();

    /** 这件装备加多少护甲值（读属性修改器，不写死表）—— 结果按 Item 缓存 */
    private static int armorOf(ItemStack st) {
        if (st == null || st.isEmpty()) return 0;
        Integer c = ARMOR_CACHE.get(st.getItem());
        if (c != null) return c;
        int v = armorOfRaw(st);
        ARMOR_CACHE.put(st.getItem(), v);
        return v;
    }

    private static int armorOfRaw(ItemStack st) {
        if (st == null || st.isEmpty()) return 0;
        try {
            var mods = st.getOrDefault(
                net.minecraft.core.component.DataComponents.ATTRIBUTE_MODIFIERS,
                net.minecraft.world.item.component.ItemAttributeModifiers.EMPTY);
            double sum = 0;
            for (var e : mods.modifiers()) {
                if (e.attribute().equals(
                    net.minecraft.world.entity.ai.attributes.Attributes.ARMOR)) {
                    sum += e.modifier().amount();
                }
            }
            return (int) Math.round(sum);
        }
        catch (Throwable ignored) {
            return 0;
        }
    }

    private static boolean isNetherite(ItemStack st) {
        return st.is(Items.NETHERITE_HELMET) || st.is(Items.NETHERITE_CHESTPLATE)
            || st.is(Items.NETHERITE_LEGGINGS) || st.is(Items.NETHERITE_BOOTS);
    }

    /** 附魔数据缓存：ItemEnchantments 组件不可变，按组件引用缓存 → 装备不变时零查询（性能优化） */
    private static final java.util.IdentityHashMap<Object, int[]> ENCH_CACHE = new java.util.IdentityHashMap<>();

    /** 保护类附魔总等级（Protection / Fire / Blast / Projectile / Feather） */
    private int protectionLevel(ItemStack st) {
        return enchData(st)[0];
    }

    /** [0]=保护总等级 [1]=是否附魔；按附魔组件引用缓存（组件不可变 → 同装备零开销） */
    private int[] enchData(ItemStack st) {
        Object key;
        try {
            key = st.getOrDefault(net.minecraft.core.component.DataComponents.ENCHANTMENTS,
                net.minecraft.world.item.enchantment.ItemEnchantments.EMPTY);
        }
        catch (Throwable t) {
            key = st;
        }
        synchronized (ENCH_CACHE) {
            int[] v = ENCH_CACHE.get(key);
            if (v != null) return v;
        }
        boolean has;
        try {
            var e = st.getEnchantments();
            has = e != null && !e.isEmpty();
        }
        catch (Throwable t) {
            has = false;
        }
        int[] v = {
            level(st, Enchantments.PROTECTION)
                + level(st, Enchantments.FIRE_PROTECTION)
                + level(st, Enchantments.BLAST_PROTECTION)
                + level(st, Enchantments.PROJECTILE_PROTECTION)
                + level(st, Enchantments.FEATHER_FALLING),
            has ? 1 : 0
        };
        synchronized (ENCH_CACHE) {
            if (ENCH_CACHE.size() > 256) ENCH_CACHE.clear();
            ENCH_CACHE.put(key, v);
        }
        return v;
    }

    /** 附魔 Holder 缓存：registry 查找只在首次做一次，之后取字段 */
    private static final java.util.Map<Object, Object> HOLDER_CACHE = new java.util.concurrent.ConcurrentHashMap<>();
    private static boolean enchantUnavailable = false;

    @SuppressWarnings("unchecked")
    private int level(ItemStack st, Object ench) {
        if (mc.level == null) return 0;
        if (mc.level != lastLevel) {            // 换维度/重连：Holder 可能失效
            lastLevel = mc.level;
            HOLDER_CACHE.clear();
            enchantUnavailable = false;
        }
        if (enchantUnavailable) return 0;
        try {
            Object holder = HOLDER_CACHE.get(ench);
            if (holder == null) {
                var reg = mc.level.registryAccess()
                    .lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT);
                holder = reg.getOrThrow((net.minecraft.resources.ResourceKey) ench);
                HOLDER_CACHE.put(ench, holder);
            }
            return EnchantmentHelper.getItemEnchantmentLevel(
                (net.minecraft.core.Holder) holder, st);
        }
        catch (Throwable t) {
            enchantUnavailable = true;   // 只降级一次，别每帧抛异常
            if (!loggedOnce) {
                loggedOnce = true;
                System.out.println("[sanr 盔甲条] 附魔接口异常，已降级为不显示附魔特效: " + t);
            }
            return 0;
        }
    }

    private boolean hasEnchant(ItemStack st, Object ench) {
        return level(st, ench) > 0;
    }

    private static int darker(int argb, float f) {
        int a = (argb >>> 24) & 0xFF;
        int r = (int) (((argb >> 16) & 0xFF) * f);
        int gg = (int) (((argb >> 8) & 0xFF) * f);
        int b = (int) ((argb & 0xFF) * f);
        return (a << 24) | (r << 16) | (gg << 8) | b;
    }

    private static int blend(int c1, int c2, float t) {
        int a = (((c1 >>> 24) & 0xFF));
        int r = (int) (((c1 >> 16) & 0xFF) * (1 - t) + ((c2 >> 16) & 0xFF) * t);
        int g = (int) (((c1 >> 8) & 0xFF) * (1 - t) + ((c2 >> 8) & 0xFF) * t);
        int b = (int) ((c1 & 0xFF) * (1 - t) + (c2 & 0xFF) * t);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }
}
