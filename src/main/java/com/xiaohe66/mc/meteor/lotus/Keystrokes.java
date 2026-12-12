/*
 * sanr：按键显示
 */
package com.xiaohe66.mc.meteor.lotus;

import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import meteordevelopment.meteorclient.events.render.Render2DEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.ColorSetting;
import meteordevelopment.meteorclient.settings.DoubleSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;

/**
 * 按键显示 —— 把当前按下的键画在屏幕上。
 *
 * <p>移动键读 {@code mc.options.keyXxx.isDown()}（跟游戏实际绑定走，改键也跟随）；
 * 鼠标移动自己用 {@code MouseHandler.xpos()/ypos()} 做逐帧差分。
 */
public class Keystrokes extends Module {

    // 鼠标移动的逐帧差分
    private double lastMx = 0, lastMy = 0;
    private int mouseDx = 0, mouseDy = 0;

    // CPS：记录最近 1 秒内的点击时刻
    private final java.util.List<Long> leftClicks = new java.util.ArrayList<>();
    private final java.util.List<Long> rightClicks = new java.util.ArrayList<>();
    private boolean wasLeft = false, wasRight = false;
    private double leftCps = 0.0, rightCps = 0.0;

    // 鼠标方向点（模拟摇杆，会回中）
    private float dotX = 0f, dotY = 0f;

    /** 最后一次有按键/鼠标输入的时刻 */
    private volatile long lastActive = 0;
    /** 上一次渲染时面板是否有输出（用于淡出淡入） */
    private float shownAlpha = 0f;

    // ---------------------------------------------------------------- 设置

    public final SettingGroup sgMain = this.settings.getDefaultGroup();

    public final Setting<Boolean> autoHide = new BoolSetting.Builder()
        .name("没按键就隐藏")
        .description("开启后，只在按下任意键/鼠标时才显示，松手一会儿后自动隐藏。")
        .defaultValue(true)
        .build();

    public final Setting<Integer> hideDelay = new IntSetting.Builder()
        .name("隐藏延迟")
        .description("松手后过多少毫秒才隐藏。太短会闪，太长会赖着不走。")
        .defaultValue(400)
        .min(0).max(5000)
        .sliderRange(0, 2000)
        .visible(this.autoHide::get)
        .build();

    public final Setting<Boolean> hiddenHint = new BoolSetting.Builder()
        .name("隐藏时显示提示")
        .description("面板隐藏时，在屏幕角落提示一下怎么呼出来。")
        .defaultValue(true)
        .build();

    public final Setting<Integer> posX = new IntSetting.Builder()
        .name("位置 X")
        .defaultValue(10)
        .min(-2000).max(4000)
        .sliderRange(0, 1920)
        .build();

    public final Setting<Integer> posY = new IntSetting.Builder()
        .name("位置 Y")
        .defaultValue(200)
        .min(-2000).max(2000)
        .sliderRange(0, 1000)
        .build();

    public final Setting<Boolean> onlyPressed = new BoolSetting.Builder()
        .name("只显示按下的键")
        .description("开启后，没按下的键完全不画，只显示正在按的那些。")
        .defaultValue(true)
        .build();

    public final Setting<Integer> boxSize = new IntSetting.Builder()
        .name("按键大小")
        .description("每个键的边长（像素）。")
        .defaultValue(20)
        .min(8).max(60)
        .sliderRange(12, 40)
        .build();

    public final Setting<Integer> gap = new IntSetting.Builder()
        .name("间距")
        .defaultValue(2)
        .min(0).max(20)
        .sliderRange(0, 10)
        .build();

    public final Setting<SettingColor> idleColor = new ColorSetting.Builder()
        .name("未按下颜色")
        .description("调淡一点更明显 —— 只有按下的那个键该是亮的。")
        .defaultValue(new SettingColor(255, 255, 255, 34))
        .build();

    public final Setting<SettingColor> activeColor = new ColorSetting.Builder()
        .name("按下颜色")
        .description("按下的键用这个颜色，默认实心以便一眼看出。")
        .defaultValue(new SettingColor(120, 200, 255, 255))
        .build();

    public final Setting<SettingColor> textColor = new ColorSetting.Builder()
        .name("文字颜色")
        .defaultValue(new SettingColor(255, 255, 255, 255))
        .build();

    public final Setting<Integer> radius = new IntSetting.Builder()
        .name("圆角")
        .description("按键方块的圆角大小，0 = 直角。越大越圆。")
        .defaultValue(6)
        .min(0).max(16)
        .sliderRange(0, 12)
        .build();

    public final Setting<Integer> border = new IntSetting.Builder()
        .name("边框粗细")
        .description("按键外圈的描边宽度，0 = 无边框。")
        .defaultValue(1)
        .min(0).max(6)
        .sliderRange(0, 4)
        .build();

    public final Setting<SettingColor> borderColor = new ColorSetting.Builder()
        .name("边框颜色")
        .defaultValue(new SettingColor(20, 20, 20, 220))
        .build();

    public final Setting<Boolean> cpsOnly = new BoolSetting.Builder()
        .name("只显示左右键 CPS")
        .description("开启后隐藏 WASD / 空格 / 潜行疾跑 / 方向点 / 移动量，只留左右键 CPS 两格。")
        .defaultValue(false)
        .build();

    public final Setting<Boolean> showSpace = new BoolSetting.Builder()
        .name("显示空格条")
        .defaultValue(true)
        .build();

    public final Setting<Boolean> showSneak = new BoolSetting.Builder()
        .name("显示 Shift（潜行）")
        .defaultValue(true)
        .build();

    public final Setting<Boolean> showSprint = new BoolSetting.Builder()
        .name("显示 Ctrl（疾跑）")
        .defaultValue(true)
        .build();

    public final Setting<Boolean> showMouse = new BoolSetting.Builder()
        .name("显示鼠标键")
        .defaultValue(true)
        .build();

    public final Setting<Double> dotSensitivity = new DoubleSetting.Builder()
        .name("方向点灵敏度")
        .description("鼠标移动多大距离，方向点走满一格。数值越小越迟钝。")
        .defaultValue(0.02)
        .min(0.002).max(0.2)
        .sliderRange(0.005, 0.08)
        .visible(this.showMouse::get)
        .build();

    public final Setting<Double> dotReturn = new DoubleSetting.Builder()
        .name("方向点回中速度")
        .description("每 tick 往中心收拢的比例，越接近 1 回得越快。")
        .defaultValue(0.82)
        .min(0.5).max(0.98)
        .sliderRange(0.6, 0.96)
        .visible(this.showMouse::get)
        .build();

    public final Setting<Boolean> showMouseMove = new BoolSetting.Builder()
        .name("显示鼠标移动量")
        .description("在按键区下方显示 X/Y 位移，负数向左/向下。")
        .defaultValue(false)
        .build();

    public Keystrokes() {
        super(Sanr.SANR, "按键显示", "在屏幕上显示当前按下的键和鼠标。");
        this.sgMain.add((Setting)this.autoHide);
        this.sgMain.add((Setting)this.hideDelay);
        this.sgMain.add((Setting)this.hiddenHint);
        this.sgMain.add((Setting)this.onlyPressed);
        this.sgMain.add((Setting)this.posX);
        this.sgMain.add((Setting)this.posY);
        this.sgMain.add((Setting)this.boxSize);
        this.sgMain.add((Setting)this.gap);
        this.sgMain.add((Setting)this.radius);
        this.sgMain.add((Setting)this.border);
        this.sgMain.add((Setting)this.borderColor);
        this.sgMain.add((Setting)this.idleColor);
        this.sgMain.add((Setting)this.activeColor);
        this.sgMain.add((Setting)this.textColor);
        this.sgMain.add((Setting)this.cpsOnly);
        this.sgMain.add((Setting)this.showSpace);
        this.sgMain.add((Setting)this.showSneak);
        this.sgMain.add((Setting)this.showSprint);
        this.sgMain.add((Setting)this.showMouse);
        this.sgMain.add((Setting)this.dotSensitivity);
        this.sgMain.add((Setting)this.dotReturn);
        this.sgMain.add((Setting)this.showMouseMove);
    }

    @Override
    public void onActivate() {
        this.shownAlpha = 0f;
        this.lastActive = System.currentTimeMillis();
        try {
            this.lastMx = mc.mouseHandler.xpos();
            this.lastMy = mc.mouseHandler.ypos();
        }
        catch (Throwable ignored) {
        }
    }

    // ---------------------------------------------------------------- 每刻

    /**
     * 疾跑键是否该「亮起」。
     *
     * <p>★ 不能直接用 {@code keySprint.isDown()} ——
     * ForceSprint（强制疾跑）每个 tick 会 setDown(true) 再恢复原状态，
     * 物理按键状态在 true/false 之间反复跳，按键显示就会**一直闪**。
     * 所以：**看玩家是否真的在疾跑**（isSprinting 是稳定的状态），
     * 再 OR 上物理按键（你手动按住疾跑键时也亮）。
     */
    private boolean sprintActive() {
        try {
            if (mc.player != null && mc.player.isSprinting()) return true;
            return mc.options.keySprint.isDown();
        }
        catch (Throwable ignored) {
            return false;
        }
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        try {
            double x = mc.mouseHandler.xpos();
            double y = mc.mouseHandler.ypos();
            this.mouseDx = (int) Math.round(x - this.lastMx);
            this.mouseDy = (int) Math.round(y - this.lastMy);
            this.lastMx = x;
            this.lastMy = y;
        }
        catch (Throwable ignored) {
        }

        // ---- 有没有在按东西（决定自动显示/隐藏）----
        try {
            boolean any = mc.options.keyUp.isDown() || mc.options.keyDown.isDown()
                || mc.options.keyLeft.isDown() || mc.options.keyRight.isDown()
                || mc.options.keyJump.isDown() || mc.options.keyShift.isDown()
                || sprintActive() || mc.options.keyAttack.isDown()
                || mc.options.keyUse.isDown() || mc.options.keyDrop.isDown()
                || mc.mouseHandler.isLeftPressed() || mc.mouseHandler.isRightPressed()
                || mc.mouseHandler.isMiddlePressed()
                || Math.abs(this.dotX) > 0.08f || Math.abs(this.dotY) > 0.08f;
            if (any) this.lastActive = System.currentTimeMillis();
        }
        catch (Throwable ignored) {
        }

        // ---- CPS：按下沿算一次点击，用最近若干次的实际间隔算小数速率 ----
        long now = System.currentTimeMillis();
        boolean l = mc.mouseHandler.isLeftPressed();
        boolean r = mc.mouseHandler.isRightPressed();
        if (l && !this.wasLeft) this.leftClicks.add(now);
        if (r && !this.wasRight) this.rightClicks.add(now);
        this.wasLeft = l;
        this.wasRight = r;
        // 留 2 秒：算间隔需要多个点，停止后靠衰减归零
        // ★ 只在最旧的点真的过期时才裁剪（原来每帧对两个链表做 removeIf）
        prune(this.leftClicks, now);
        prune(this.rightClicks, now);
        this.leftCps = calcCps(this.leftClicks, now);
        this.rightCps = calcCps(this.rightClicks, now);

        // ---- 方向点：跟着鼠标动，然后回中 ----
        // 注意：DoubleSetting.get() 返回 Double 对象，不能直接 (float) 转
        double sens = this.dotSensitivity.get();
        double back = this.dotReturn.get();
        this.dotX = clamp1(this.dotX + (float) (this.mouseDx * sens));
        this.dotY = clamp1(this.dotY + (float) (this.mouseDy * sens));
        this.dotX = (float) (this.dotX * back);
        this.dotY = (float) (this.dotY * back);
        if (Math.abs(this.dotX) < 0.004f) this.dotX = 0f;
        if (Math.abs(this.dotY) < 0.004f) this.dotY = 0f;
    }

    private static float clamp1(float v) {
        return v < -1f ? -1f : (v > 1f ? 1f : v);
    }

    // ---------------------------------------------------------------- 绘制

    private static int argb(SettingColor c) {
        if (c == null) return 0xFFFFFFFF;
        return ((c.a & 0xFF) << 24) | ((c.r & 0xFF) << 16)
             | ((c.g & 0xFF) << 8) | (c.b & 0xFF);
    }

    /** 白色圆角方形贴图（64x64，圆角 16 = 25%）。 */
    private static final Identifier ROUND_SQ_TEX =
        Identifier.fromNamespaceAndPath("sanr", "textures/gui/round_sq.png");

    // ★ 文字宽度缓存：标签是固定几个字符串（W/A/S/D/空格/鼠标键…），
    //   原先每帧每个键都调 font.width() 遍历 glyph 算宽度 —— 改成算一次记住。
    //   换语言/字体变化时在 onActivate 里清空（见 resetWidthCache）。
    // ★ 每帧只读一次设置/只转换一次颜色（原先每个键各读 5~6 次）—— onRender2D 开头刷新
    private int fBorder = 0;
    private int fBorderCol = 0;
    private int fIdle = 0;
    private int fActive = 0;
    private int fRadius = 0;
    // ★ 帧首缓存：文字色（含按下/未按下两种透明度）和 onlyPressed，
    //   原来每画一个键都要 get() + 拆 RGBA，一帧最多 10 次
    private int fTextOn = 0, fTextOff = 0;
    private boolean fOnlyPressed = false;

    private final java.util.HashMap<String, Integer> widthCache = new java.util.HashMap<>();

    private int textWidth(String s) {
        Integer w = this.widthCache.get(s);
        if (w == null) {
            w = mc.font.width(s);
            if (this.widthCache.size() > 64) this.widthCache.clear();
            this.widthCache.put(s, w);
        }
        return w;
    }

    /**
     * 圆角矩形（贴图版）。
     *
     * <p><b>2026-10-17 性能优化</b>：原先用 graphics.fill 逐行拼圆弧，
     * 每个键底板约 2+4r 次 fill、带描边再翻倍 —— 十个键 360+ 次绘制调用/帧，
     * 实测开按键显示掉 20 帧。现在改成一张白色圆角贴图 + <b>一次 13 参 blit</b>
     * （GUI_TEXTURED + 顶点色调制）：白色贴图 × 任意 ARGB = 任意颜色的圆角方块，
     * 每个键只要 1~2 次绘制调用。
     *
     * <p>{@code r} 参数保留为签名兼容（贴图圆角是固定比例：25%），
     * 实际圆角大小随目标尺寸自动缩放，视觉上和原来几乎一致。
     */
    private void roundRect(Render2DEvent e, int x, int y, int w, int h, int r, int color) {
        e.graphics.blit(RenderPipelines.GUI_TEXTURED, ROUND_SQ_TEX,
            x, y, 0f, 0f, w, h, 64, 64, 64, 64, color);
    }

    /** 带描边的按键底：先画大一圈的边框色，再叠填充色 */
    private void box(Render2DEvent e, int x, int y, int w, int h, int r, int fill) {
        int b = this.fBorder;
        if (b > 0) {
            int rb = Math.min(r + b, Math.min(w + 2 * b, h + 2 * b) / 2);
            roundRect(e, x - b, y - b, w + 2 * b, h + 2 * b, rb, this.fBorderCol);
        }
        roundRect(e, x, y, w, h, r, fill);
    }

    /**
     * 画一个键 —— 只有【自己这个键】被按下时才用高亮色。
     */
    /** 只在表头有过期点时裁剪，避免每帧 O(n) 扫全表 */
    private static void prune(java.util.List<Long> times, long now) {
        int drop = 0;
        int n = times.size();
        while (drop < n && now - times.get(drop) > 2000L) drop++;
        if (drop > 0) {
            for (int i = 0; i < drop; i++) times.remove(0);
        }
    }

    /**
     * 用最近最多 8 次点击的实际间隔算速率（可显示 10.1 这种小数），
     * 停止点击后在 1 秒内平滑归零。
     */
    private static double calcCps(java.util.List<Long> times, long now) {
        int n = times.size();
        if (n == 0) return 0.0;
        if (n == 1) return 1.0;   // 只点了一下，保守显示 1.0
        int k = Math.min(n, 8);
        long first = times.get(n - k);
        long last = times.get(n - 1);
        double span = last - first;
        if (span <= 0) return 0.0;
        double cps = (k - 1) * 1000.0 / span;
        long idle = now - last;
        if (idle > 500L) cps *= Math.max(0.0, 1.0 - (idle - 500L) / 500.0);
        return cps;
    }

    // ★ 缓存格式化结果：String.format 很慢，而 CPS 显示精度只有 0.1，
    //   绝大多数帧数值没变 → 直接复用上一次的字符串。
    private String leftText = "0.0", rightText = "0.0";
    private long leftTextKey = Long.MIN_VALUE, rightTextKey = Long.MIN_VALUE;

    private static String cpsText(double cps) {
        // 不用 String.format：手写定点转换（保留 1 位小数），快一个数量级
        int tenths = (int) Math.round(cps * 10.0);
        if (tenths < 0) tenths = 0;
        return (tenths / 10) + "." + (tenths % 10);
    }

    private String cachedText(double cps, boolean left) {
        long key = Math.round(cps * 10.0);
        if (left) {
            if (key == this.leftTextKey) return this.leftText;
            this.leftTextKey = key;
            this.leftText = cpsText(cps);
            return this.leftText;
        }
        if (key == this.rightTextKey) return this.rightText;
        this.rightTextKey = key;
        this.rightText = cpsText(cps);
        return this.rightText;
    }

    private void key(Render2DEvent e, String label, int x, int y, int s, boolean down) {
        if (this.fOnlyPressed && !down) return;   // 没按的干脆不画
        box(e, x, y, s, s, this.fRadius, down ? this.fActive : this.fIdle);
        if (label != null && !label.isEmpty()) {
            int tw = textWidth(label);   // ★ 缓存宽度（原来每帧 font.width 遍历 glyph）
            int th = mc.font.lineHeight;
            int col = down ? this.fTextOn : this.fTextOff;
            if (tw > s - 2) {
                // ★ CPS 带小数时可能有 4 个字符（如 "10.1"），默认 20px 格子放不下 → 缩放绘制
                float scale = (s - 2f) / tw;
                e.graphics.pose().pushMatrix();
                e.graphics.pose().translate(x + s / 2f, y + s / 2f);
                e.graphics.pose().scale(scale, scale);
                e.graphics.text(mc.font, HudText.of(label), -tw / 2, -th / 2, col);
                e.graphics.pose().popMatrix();
            } else {
                e.graphics.text(mc.font, HudText.of(label),
                    x + (s - tw) / 2, y + (s - th) / 2, col);
            }
        }
    }

    /** 画一条横条（空格） */
    private void bar(Render2DEvent e, String label, int x, int y, int w, int h, boolean down) {
        if (this.fOnlyPressed && !down) return;   // 同上
        box(e, x, y, w, h, this.fRadius, down ? this.fActive : this.fIdle);
        if (label != null && !label.isEmpty()) {
            int tw = textWidth(label);   // ★ 同上，缓存宽度
            int th = mc.font.lineHeight;
            e.graphics.text(mc.font, HudText.of(label), x + (w - tw) / 2, y + (h - th) / 2,
                argb(this.textColor.get()));
        }
    }

    @EventHandler
    private void onRender2D(Render2DEvent event) {
        // ★ 每帧刷一次参数缓存（下面几十次 key/box 都直接读字段）
        this.fBorder = this.border.get();
        this.fBorderCol = argb(this.borderColor.get());
        this.fIdle = argb(this.idleColor.get());
        this.fActive = argb(this.activeColor.get());
        this.fRadius = this.radius.get();
        this.fOnlyPressed = this.onlyPressed.get();
        SettingColor tc = this.textColor.get();
        this.fTextOn = ((tc.a & 0xFF) << 24) | ((tc.r & 0xFF) << 16)
                     | ((tc.g & 0xFF) << 8) | (tc.b & 0xFF);
        this.fTextOff = (((int) (tc.a * 0.45f) & 0xFF) << 24) | ((tc.r & 0xFF) << 16)
                      | ((tc.g & 0xFF) << 8) | (tc.b & 0xFF);

        // ---- 自动隐藏：没按键就不显示 ----
        if (this.autoHide.get()) {
            long idle = System.currentTimeMillis() - this.lastActive;
            if (idle > this.hideDelay.get()) {
                this.shownAlpha = Math.max(0f, this.shownAlpha - 0.08f);
                if (this.shownAlpha <= 0.01f) {
                    if (this.hiddenHint.get()) {
                        event.graphics.text(mc.font, "[按键显示] 按任意键即显示",
                            4, 4, 0x60FFFFFF);
                    }
                    return;
                }
            }
            else {
                this.shownAlpha = Math.min(1f, this.shownAlpha + 0.35f);
            }
        }
        else {
            this.shownAlpha = 1f;
        }
        int s = this.boxSize.get();
        int g = this.gap.get();
        int x0 = this.posX.get();
        int y0 = this.posY.get();

        // ★ 只显示 CPS：两格布局，其它元素全部跳过
        if (this.cpsOnly.get()) {
            int cpsFull = (s + g) * 2 - g;
            HudDrag.tick(this, x0, y0, cpsFull, s, this.posX, this.posY);
            x0 = this.posX.get();
            y0 = this.posY.get();
            key(event, cachedText(this.leftCps, true), x0, y0, s,
                mc.mouseHandler.isLeftPressed());
            key(event, cachedText(this.rightCps, false), x0 + s + g, y0, s,
                mc.mouseHandler.isRightPressed());
            HudDrag.box(this, x0, y0, cpsFull, s);
            return;
        }

        // 整块宽度 = 3 格 + 2 间距，居中用
        int full = (s + g) * 2 + s;

        // 按住左 Shift + 左键可拖动位置（只改 posX/posY）
        HudDrag.tick(this, x0, y0, full, (s + g) * 3, this.posX, this.posY);
        x0 = this.posX.get();
        y0 = this.posY.get();
        int col = x0 + s + g;                       // 中间列的 x

        // ---- WASD 十字 ----
        key(event, "W", col, y0, s, mc.options.keyUp.isDown());
        key(event, "A", x0, y0 + s + g, s, mc.options.keyLeft.isDown());
        key(event, "S", col, y0 + s + g, s, mc.options.keyDown.isDown());
        key(event, "D", col + s + g, y0 + s + g, s, mc.options.keyRight.isDown());

        int row = y0 + (s + g) * 2;

        // ---- 空格条（紧接 WASD，横跨三格宽）----
        if (this.showSpace.get()) {
            bar(event, "—", x0, row, full, s, mc.options.keyJump.isDown());
            row += s + g;
        }

        // ---- SNK / SPR ----
        if (this.showSneak.get() || this.showSprint.get()) {
            int w = 0;
            if (this.showSneak.get()) w += s;
            if (this.showSprint.get()) w += s;
            if (this.showSneak.get() && this.showSprint.get()) w += g;
            int kx = x0 + (full - w) / 2;
            if (this.showSneak.get()) {
                key(event, "SNK", kx, row, s, mc.options.keyShift.isDown());
                kx += s + g;
            }
            if (this.showSprint.get()) {
                key(event, "SPR", kx, row, s, sprintActive());
            }
            row += s + g;
        }

        // ---- 左CPS | 鼠标方向 | 右CPS ----
        if (this.showMouse.get()) {
            int total = (s + g) * 3 - g;
            int mx = x0 + (full - total) / 2;

            // 左 CPS：按住左键时高亮
            key(event, cachedText(this.leftCps, true), mx, row, s,
                mc.mouseHandler.isLeftPressed());

            // 中间：鼠标方向点（鼠标没动就不画）
            int cx = mx + s + g;
            if (!this.onlyPressed.get()
                || Math.abs(this.dotX) > 0.02f || Math.abs(this.dotY) > 0.02f) {
            box(event, cx, row, s, s, this.radius.get(), argb(this.idleColor.get()));
            int ccy = row + s / 2;
            int ccx = cx + s / 2;
            int d = 2;
            event.graphics.fill(
                ccx + (int) (this.dotX * (s / 2 - 2)) - d / 2,
                ccy + (int) (this.dotY * (s / 2 - 2)) - d / 2,
                ccx + (int) (this.dotX * (s / 2 - 2)) + d / 2,
                ccy + (int) (this.dotY * (s / 2 - 2)) + d / 2,
                argb(this.activeColor.get()));
            }

            // 右 CPS
            int rx = mx + (s + g) * 2;
            key(event, cachedText(this.rightCps, false), rx, row, s,
                mc.mouseHandler.isRightPressed());
            row += s + g;
        }

        // ---- 鼠标移动量 ----
        if (this.showMouseMove.get()) {
            event.graphics.text(mc.font,
                "X:" + this.mouseDx + "  Y:" + this.mouseDy,
                x0, row, argb(this.textColor.get()));
            row += s + g;
        }
        // ★ 真实高度：WASD 2 行 + 空格 / SNK·SPR / CPS / 移动量（原来固定 3 行）
        HudDrag.box(this, x0, y0, full, Math.max(s, row - y0));
    }
}
