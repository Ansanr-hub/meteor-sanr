/*
 * sanr：疾跑状态显示
 */
package com.xiaohe66.mc.meteor.lotus;

import meteordevelopment.meteorclient.events.meteor.MouseClickEvent;
import meteordevelopment.meteorclient.events.render.Render2DEvent;
import net.minecraft.util.FormattedCharSequence;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.ColorSetting;
import meteordevelopment.meteorclient.settings.DoubleSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.StringSetting;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.misc.input.KeyAction;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;

/**
 * 「疾跑显示」—— 屏幕上显示当前是否在疾跑。
 *
 * <p>可调：字体大小、X/Y、颜色、文字；支持 <b>Shift + 左键拖动</b>。
 */
public class SprintDisplay extends Module {

    public final SettingGroup sgGeneral = this.settings.getDefaultGroup();

    public final Setting<Double> fontSize = new DoubleSetting.Builder()
        .name("字体大小")
        .description("1.0 = 原版大小。")
        .defaultValue(1.0)
        .min(0.5).max(4.0).sliderRange(0.5, 3.0)
        .build();

    public final Setting<Integer> posX = new IntSetting.Builder()
        .name("X 位置")
        .defaultValue(10)
        .min(0).max(4000).sliderRange(0, 2000)
        .build();

    public final Setting<Integer> posY = new IntSetting.Builder()
        .name("Y 位置")
        .defaultValue(10)
        .min(0).max(4000).sliderRange(0, 2000)
        .build();

    public final Setting<SettingColor> textColor = new ColorSetting.Builder()
        .name("字体颜色")
        .defaultValue(new SettingColor(255, 255, 255))
        .build();

    public final Setting<String> sprintText = new StringSetting.Builder()
        .name("疾跑时文字")
        .defaultValue("疾跑：开")
        .build();

    public final Setting<String> walkText = new StringSetting.Builder()
        .name("未疾跑文字")
        .defaultValue("疾跑：关")
        .build();

    public final Setting<Boolean> draggable = new BoolSetting.Builder()
        .name("可拖动")
        .description("按住左 Shift，用左键拖动位置。")
        .defaultValue(true)
        .build();

    /** 和帧数显示一致：打开背包 / 聊天 / 设置等界面时不画 */
    public final Setting<Boolean> hideInScreens = new BoolSetting.Builder()
        .name("界面中隐藏")
        .description("打开背包、聊天、设置等任何界面时不显示疾跑状态。\n"
            + "★ HUD 编辑器不是界面，不受影响，仍能显示并拖动。")
        .defaultValue(true)
        .build();

    // ---- 拖动状态 ----
    private boolean dragging = false;
    private double dragOffX = 0, dragOffY = 0;

    public SprintDisplay() {
        super(Sanr.SANR, "疾跑显示", "显示是否处于疾跑状态，可调字号/位置/颜色，支持拖动。");
        this.sgGeneral.add((Setting) this.fontSize);
        this.sgGeneral.add((Setting) this.posX);
        this.sgGeneral.add((Setting) this.posY);
        this.sgGeneral.add((Setting) this.textColor);
        this.sgGeneral.add((Setting) this.sprintText);
        this.sgGeneral.add((Setting) this.walkText);
        this.sgGeneral.add((Setting) this.draggable);
        this.sgGeneral.add((Setting) this.hideInScreens);
    }

    @Override
    public void onDeactivate() {
        this.dragging = false;
    }

    private String currentText() {
        if (mc.player == null) return "";
        return mc.player.isSprinting() ? this.sprintText.get() : this.walkText.get();
    }

    /** 鼠标窗口坐标 → GUI 缩放坐标 */
    private double[] mouseGui() {
        var win = mc.getWindow();
        double gx = mc.mouseHandler.xpos() * win.getGuiScaledWidth() / win.getScreenWidth();
        double gy = mc.mouseHandler.ypos() * win.getGuiScaledHeight() / win.getScreenHeight();
        return new double[]{gx, gy};
    }

    @EventHandler
    private void onClick(MouseClickEvent event) {
        if (true) return;   // 拖动改由 HudDrag 统一处理
        if (mc.gui.screen() != null) return;                        // 开界面时不拖
        if (event.button() != 0) return;

        if (event.action == KeyAction.Release) {
            this.dragging = false;
            return;
        }
        if (event.action != KeyAction.Press) return;
        if (!mc.options.keyShift.isDown()) return;            // 必须按 Shift

        String text = currentText();
        if (text == null || text.isEmpty()) return;

        double s = this.fontSize.get();
        double w = mc.font.width(text) * s;
        double h = 8 * s;
        double x = this.posX.get(), y = this.posY.get();

        double[] m = mouseGui();
        if (m[0] >= x && m[0] <= x + w && m[1] >= y && m[1] <= y + h) {
            this.dragging = true;
            this.dragOffX = m[0] - x;
            this.dragOffY = m[1] - y;
        }
    }

    /** 宽度缓存：文字/字号没变就不重新测量（font.width 要逐字形遍历，中文尤其贵） */
    private String cachedText;
    private double cachedScale = -1;
    private int cachedWidth;

    private int textWidth(String text, double scale) {
        if (text.equals(this.cachedText) && scale == this.cachedScale) return this.cachedWidth;
        int w = Math.max(1, Math.round(mc.font.width(text) * (float) scale));
        this.cachedText = text;
        this.cachedScale = scale;
        this.cachedWidth = w;
        return w;
    }

    @EventHandler
    private void onRender2D(Render2DEvent event) {
        if (mc.player == null || mc.font == null) return;
        // 打开任何界面（背包/聊天/设置）时隐藏，避免压在 GUI 上面
        if (this.hideInScreens.get() && mc.gui != null && mc.gui.screen() != null) return;

        String text = currentText();
        if (text == null || text.isEmpty()) return;

        final double scale = this.fontSize.get();
        final int px = this.posX.get();
        final int py = this.posY.get();

        // 统一走 HudDrag：Shift+拖 与 HUD 编辑里都能拖
        int tw = textWidth(text, scale);
        int th = Math.max(1, Math.round(8 * (float) scale));
        HudDrag.tick(this, px, py, tw, th, this.posX, this.posY);

        int argb = this.textColor.get().getPacked();

        FormattedCharSequence seq = HudText.of(text);
        if (scale == 1.0) {
            // 默认字号：直接画 —— 省掉矩阵 push/scale/pop（每帧一次是白给的开销）
            event.graphics.text(mc.font, seq, px, py, argb);
            return;
        }

        var pose = event.graphics.pose();
        pose.pushMatrix();
        pose.translate((float) px, (float) py);
        pose.scale((float) scale, (float) scale);
        event.graphics.text(mc.font, seq, 0, 0, argb);
        pose.popMatrix();
    }
}
