/*
 * sanr：按键显示
 */
package com.xiaohe66.mc.meteor.lotus;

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
    private int leftCps = 0, rightCps = 0;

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

        // ---- CPS：按下沿算一次点击，统计最近 1 秒 ----
        long now = System.currentTimeMillis();
        boolean l = mc.mouseHandler.isLeftPressed();
        boolean r = mc.mouseHandler.isRightPressed();
        if (l && !this.wasLeft) this.leftClicks.add(now);
        if (r && !this.wasRight) this.rightClicks.add(now);
        this.wasLeft = l;
        this.wasRight = r;
        this.leftClicks.removeIf(t -> now - t > 1000L);
        this.rightClicks.removeIf(t -> now - t > 1000L);
        this.leftCps = this.leftClicks.size();
        this.rightCps = this.rightClicks.size();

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

    /**
     * 圆角矩形 —— 逐行算圆弧，是**真正的圆**而不是阶梯方块。
     *
     * <p>第 i 行的横向收缩量 = r - round(sqrt(r² - (r-1-i)²))。
     * `graphics.fill` 只能画轴对齐矩形，所以圆角只能一行一行拼。
     */
    private void roundRect(Render2DEvent e, int x, int y, int w, int h, int r, int color) {
        if (r <= 0) {
            e.graphics.fill(x, y, x + w, y + h, color);
            return;
        }
        int rr = Math.min(r, Math.min(w, h) / 2);
        if (rr < 1) {
            e.graphics.fill(x, y, x + w, y + h, color);
            return;
        }
        e.graphics.fill(x + rr, y, x + w - rr, y + h, color);
        e.graphics.fill(x, y + rr, x + w, y + h - rr, color);
        for (int i = 0; i < rr; i++) {
            double dy = rr - i - 1;
            int inset = rr - (int) Math.round(
                Math.sqrt(Math.max(0.0, (double) rr * rr - dy * dy)));
            if (inset < 0) inset = 0;
            if (inset >= rr) continue;
            e.graphics.fill(x + inset, y + i, x + w - inset, y + i + 1, color);
            e.graphics.fill(x + inset, y + h - i - 1, x + w - inset, y + h - i, color);
            e.graphics.fill(x + i, y + inset, x + i + 1, y + h - inset, color);
            e.graphics.fill(x + w - i - 1, y + inset, x + w - i, y + h - inset, color);
        }
    }

    /** 带描边的按键底：先画大一圈的边框色，再叠填充色 */
    private void box(Render2DEvent e, int x, int y, int w, int h, int r, int fill) {
        int b = this.border.get();
        if (b > 0) {
            int rb = Math.min(r + b, Math.min(w + 2 * b, h + 2 * b) / 2);
            roundRect(e, x - b, y - b, w + 2 * b, h + 2 * b, rb,
                argb(this.borderColor.get()));
        }
        roundRect(e, x, y, w, h, r, fill);
    }

    /**
     * 画一个键 —— 只有【自己这个键】被按下时才用高亮色。
     */
    private void key(Render2DEvent e, String label, int x, int y, int s, boolean down) {
        if (this.onlyPressed.get() && !down) return;   // 没按的干脆不画
        box(e, x, y, s, s, this.radius.get(),
            argb(down ? this.activeColor.get() : this.idleColor.get()));
        if (label != null && !label.isEmpty()) {
            int tw = mc.font.width(label);
            int th = mc.font.lineHeight;
            // get() 返回 SettingColor 对象（不是 int）
            SettingColor c = this.textColor.get();
            int a = down ? c.a : (int) (c.a * 0.45f);   // 未按下时文字减淡
            int col = ((a & 0xFF) << 24) | ((c.r & 0xFF) << 16)
                     | ((c.g & 0xFF) << 8) | (c.b & 0xFF);
            e.graphics.text(mc.font, label,
                x + (s - tw) / 2, y + (s - th) / 2, col);
        }
    }

    /** 画一条横条（空格） */
    private void bar(Render2DEvent e, String label, int x, int y, int w, int h, boolean down) {
        if (this.onlyPressed.get() && !down) return;   // 同上
        box(e, x, y, w, h, this.radius.get(),
            argb(down ? this.activeColor.get() : this.idleColor.get()));
        if (label != null && !label.isEmpty()) {
            int tw = mc.font.width(label);
            int th = mc.font.lineHeight;
            e.graphics.text(mc.font, label, x + (w - tw) / 2, y + (h - th) / 2,
                argb(this.textColor.get()));
        }
    }

    @EventHandler
    private void onRender2D(Render2DEvent event) {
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

        // 整块宽度 = 3 格 + 2 间距，居中用
        int full = (s + g) * 2 + s;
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
            key(event, String.valueOf(this.leftCps), mx, row, s,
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
            key(event, String.valueOf(this.rightCps), rx, row, s,
                mc.mouseHandler.isRightPressed());
            row += s + g;
        }

        // ---- 鼠标移动量 ----
        if (this.showMouseMove.get()) {
            event.graphics.text(mc.font,
                "X:" + this.mouseDx + "  Y:" + this.mouseDy,
                x0, row, argb(this.textColor.get()));
        }
    }
}
