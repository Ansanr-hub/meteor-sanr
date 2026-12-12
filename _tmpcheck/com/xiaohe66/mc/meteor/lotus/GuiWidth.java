/*
 * 26.2 新增：界面列宽
 *
 * 给 Catppuccin 主题加一个「列宽」调节（原版没有这个设置）。
 * 原理：拦主题的文字缩放 TextScale.get() 乘系数 ——
 * 文字和列宽会一起缩，所以列变窄的同时文字不会溢出列框。
 */
package com.xiaohe66.mc.meteor.lotus;

import meteordevelopment.meteorclient.settings.DoubleSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;

/**
 * 「界面列宽」模块
 *
 * <p><b>只在 Catppuccin 主题生效</b>（它改的是那个主题的文字缩放）。
 *
 * <p>调小 → 文字和模块列一起变窄 → 同样的屏幕能塞下更多分类。
 * 和主题自带的「Scale」的区别：Scale 缩的是整个界面（含窗口边框），
 * 这个是缩列宽。
 *
 * <p>系数 = 1.0 时完全不干预（原样返回），所以不开这个模块/系数为 1 时零影响。
 */
public class GuiWidth extends Module {

    /**
     * 列宽系数 —— mixin（CatppuccinTextScaleMixin）读这个值。
     *
     * <p>注意：这个字段放在<b>模块</b>里而不是 mixin 里 ——
     * Mixin 规范要求 mixin 类自己声明的字段必须是 private，
     * 公共状态放普通类里最省事。
     */
    public static volatile double factor = 1.0;

    /**
     * 诊断用：mixin 每次被调用就 +1。
     * 打开模块后如果这个数一直是 0，说明 mixin 没挂上（和 Catppuccin 版本不匹配等）。
     */
    public static final java.util.concurrent.atomic.AtomicLong MIXIN_HITS =
        new java.util.concurrent.atomic.AtomicLong();

    private final SettingGroup sgGeneral = this.settings.getDefaultGroup();

    public final Setting<Double> width = new DoubleSetting.Builder()
        .name("列宽")
        .description("Catppuccin 主题的列宽系数。\n"
            + "调小 → 文字和列一起缩 → 同理能塞下更多分类。\n"
            + "（这个主题里列宽就是由文字测量决定的，两者没法分开调 ——\n"
            + "  只缩列会导致文字错位，所以这里是一起缩。）\n"
            + "1.0 = 原样。只在 Catppuccin 主题生效。\n"
            + "别调太小 —— 太小了长模块名会顶出列框。")
        .defaultValue(1.0)
        .min(0.5)
        .max(2.0)
        .sliderRange(0.5, 2.0)
        .onChanged(v -> apply())
        .build();

    public GuiWidth() {
        super(Sanr.SANR, "界面列宽",
            "调整 Catppuccin 主题的列宽（变窄可塞下更多分类）。只在 Catppuccin 主题生效。");
        this.sgGeneral.add((Setting) this.width);
    }

    private void apply() {
        try {
            this.factor = this.width.get();
        }
        catch (Throwable ignored) {
        }
    }

    @Override
    public void onActivate() {
        apply();
    }

    @Override
    public String getInfoString() {
        return String.format("%.2f", this.width.get());
    }

    @Override
    public void onDeactivate() {
        this.factor = 1.0;
    }
}
