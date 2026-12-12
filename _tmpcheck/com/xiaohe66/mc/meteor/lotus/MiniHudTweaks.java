/*
 * sanr：MiniHUD 调整
 */
package com.xiaohe66.mc.meteor.lotus;

import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.DoubleSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * 调整 MiniHUD 的字体缩放与位置。
 *
 * <p>MiniHUD 自带设置里**没有行距**这一项，只有 {@code fontScale}；
 * 而它放大字形时行距不变，于是文字互相重叠。
 * 本模块把「行距」换算成「字体缩放」来管 ——
 * {@code fontScale ≤ 1.0} 就不会重叠。
 *
 * <p>用反射改配置，不把 MiniHUD / MaLiLib 变成编译依赖。
 */
public class MiniHudTweaks extends Module {

    private static final String GENERIC =
        "fi.dy.masa.minihud.config.Configs$Generic";

    /** 模块启动时记下的原始值，「还原」用 */
    private Double origFontScale = null;
    private Integer origPosX = null;
    private Integer origPosY = null;
    private String lastError = null;

    // ---------------------------------------------------------------- 设置

    public final SettingGroup sgMain = this.settings.getDefaultGroup();

    public final Setting<Boolean> applyFontScale = new BoolSetting.Builder()
        .name("接管字体缩放")
        .description("开启后用下面的值覆盖 MiniHUD 的 fontScale。")
        .defaultValue(true)
        .build();

    public final Setting<Double> fontScale = new DoubleSetting.Builder()
        .name("字体缩放")
        .description("1.0 = 原版大小。MiniHUD 没有行距设置，"
            + "字放大后行距不变会互相重叠，所以建议不超过 1.0。")
        .defaultValue(1.0)
        .min(0.4).max(2.0)
        .sliderRange(0.5, 1.5)
        .visible(this.applyFontScale::get)
        .build();

    public final Setting<Boolean> applyPos = new BoolSetting.Builder()
        .name("接管文字位置")
        .defaultValue(false)
        .build();

    public final Setting<Integer> posX = new IntSetting.Builder()
        .name("文字 X")
        .defaultValue(1)
        .min(-200).max(1000)
        .visible(this.applyPos::get)
        .build();

    public final Setting<Integer> posY = new IntSetting.Builder()
        .name("文字 Y")
        .defaultValue(1)
        .min(-200).max(1000)
        .visible(this.applyPos::get)
        .build();

    public final Setting<Boolean> debug = new BoolSetting.Builder()
        .name("调试")
        .description("在屏幕上显示当前读到的 MiniHUD 配置值。")
        .defaultValue(false)
        .build();

    public MiniHudTweaks() {
        super(Sanr.SANR, "MiniHUD调整", "调整 MiniHUD 的字体缩放与文字位置。");
        this.sgMain.add((Setting)this.applyFontScale);
        this.sgMain.add((Setting)this.fontScale);
        this.sgMain.add((Setting)this.applyPos);
        this.sgMain.add((Setting)this.posX);
        this.sgMain.add((Setting)this.posY);
        this.sgMain.add((Setting)this.debug);
    }

    // ---------------------------------------------------------------- 反射工具

    private static Object field(String name) {
        try {
            Class<?> c = Class.forName(GENERIC);
            Field f = c.getField(name);
            return f.get(null);
        }
        catch (Throwable t) {
            return null;
        }
    }

    private static Double readDouble(String name) {
        Object o = field(name);
        if (o == null) return null;
        for (String mn : new String[]{"getDoubleValue", "getValue"}) {
            try {
                Method m = o.getClass().getMethod(mn);
                Object v = m.invoke(o);
                if (v instanceof Number n) return n.doubleValue();
            }
            catch (Throwable ignored) {
            }
        }
        return null;
    }

    private static Integer readInt(String name) {
        Object o = field(name);
        if (o == null) return null;
        for (String mn : new String[]{"getIntegerValue", "getIntValue", "getValue"}) {
            try {
                Method m = o.getClass().getMethod(mn);
                Object v = m.invoke(o);
                if (v instanceof Number n) return n.intValue();
            }
            catch (Throwable ignored) {
            }
        }
        return null;
    }

    private static boolean write(String name, double value) {
        Object o = field(name);
        if (o == null) return false;
        // ★ 真实方法名是 setDoubleValue / setIntegerValue，不是 setValue
        try {
            Method m = o.getClass().getMethod("setDoubleValue", double.class);
            m.invoke(o, value);
            return true;
        }
        catch (Throwable ignored) {
        }
        try {
            Method m = o.getClass().getMethod("setIntegerValue", int.class);
            m.invoke(o, (int) Math.round(value));
            return true;
        }
        catch (Throwable ignored) {
        }
        return false;
    }

    // ---------------------------------------------------------------- 生命周期

    @Override
    public void onActivate() {
        // 记下原始值，供「还原」用
        this.origFontScale = readDouble("FONT_SCALE");
        this.origPosX = readInt("TEXT_POS_X");
        this.origPosY = readInt("TEXT_POS_Y");
        this.lastError = null;
        if (this.origFontScale == null) {
            this.lastError = "读不到 MiniHUD 配置（类没找到或版本不同）";
        }
    }

    @Override
    public void onDeactivate() {
        // 还原 MiniHUD 自己的值，别把别人的模组留在改过的状态
        restore();
    }

    private void restore() {
        if (this.origFontScale != null) write("FONT_SCALE", this.origFontScale);
        if (this.origPosX != null) write("TEXT_POS_X", this.origPosX);
        if (this.origPosY != null) write("TEXT_POS_Y", this.origPosY);
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (this.applyFontScale.get()) {
            Double want = this.fontScale.get();
            Double before = readDouble("FONT_SCALE");
            if (!write("FONT_SCALE", want)) {
                this.lastError = "写不进 FONT_SCALE（MiniHUD 版本可能变了）";
            }
            else {
                Double after = readDouble("FONT_SCALE");
                this.lastError = (after == null || Math.abs(after - want) > 0.001)
                    ? "写完读回是 " + after + "（可能被它覆盖）"
                    : null;
            }
        }
        if (this.applyPos.get()) {
            write("TEXT_POS_X", this.posX.get());
            write("TEXT_POS_Y", this.posY.get());
        }
    }

    @EventHandler
    private void onRender(meteordevelopment.meteorclient.events.render.Render2DEvent event) {
        if (!this.debug.get()) return;
        Double fs = readDouble("FONT_SCALE");
        Integer px = readInt("TEXT_POS_X");
        Integer py = readInt("TEXT_POS_Y");
        int c = this.lastError == null ? 0x55FF55 : 0xFF5555;
        event.graphics.text(mc.font,
            "MiniHUD fontScale=" + fs + " pos=(" + px + "," + py + ")", 2, 2, c);
        if (this.lastError != null) {
            event.graphics.text(mc.font, "MiniHUD 调整: " + this.lastError, 2, 13, 0xFF5555);
        }
    }
}
