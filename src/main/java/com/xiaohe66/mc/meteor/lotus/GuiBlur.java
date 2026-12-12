/*
 * 26.2 新增：Meteor 界面背景模糊（可自定义风格）
 */
package com.xiaohe66.mc.meteor.lotus;

import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.gui.GuiThemes;
import meteordevelopment.meteorclient.gui.screens.ModulesScreen;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.DoubleSetting;
import meteordevelopment.meteorclient.settings.EnumSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;

/**
 * 「星云界面」模块
 *
 * <p>开启后自动打开 Meteor 的模块列表界面，并把背景替换为可自定义的模糊：
 * <ul>
 *   <li><b>分白</b>：模糊之上叠一层白色蒙层，界面偏亮</li>
 *   <li><b>黑色</b>：模糊之上叠一层黑色蒙层，界面偏暗</li>
 * </ul>
 * 蒙层浓度分别可调，模糊强度另有一项。
 *
 * <p>绘制由 mixin {@code MeteorScreenBlurMixin} 完成，它每帧直接读本实例
 * （{@link #INSTANCE}），所以改设置立刻生效。
 */
public class GuiBlur extends Module {

    /** 背景蒙层风格 */
    public enum Style {
        /** 分白：模糊 + 白色蒙层 */
        WHITE("分白"),
        /** 黑色：模糊 + 黑色蒙层 */
        BLACK("黑色");

        private final String label;

        Style(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return this.label;
        }
    }

    /** mixin 每帧直接读这个实例；模块未启用时为 null */
    public static volatile GuiBlur INSTANCE = null;

    public final SettingGroup sgGeneral;

    public final Setting<Boolean> openOnToggle = new BoolSetting.Builder()
        .name("开启时打开界面")
        .description("启用本模块时自动打开 Meteor 的模块列表界面。")
        .defaultValue(true)
        .build();

    public final Setting<Boolean> blurred = new BoolSetting.Builder()
        .name("背景模糊")
        .description("用模糊代替原版的暗色遮罩。关闭则只保留纯色蒙层。")
        .defaultValue(true)
        .build();

    public final Setting<Style> styleSetting = new EnumSetting.Builder<Style>()
        .name("蒙层风格")
        .description("分白：叠白色蒙层；黑色：叠黑色蒙层。")
        .defaultValue(Style.WHITE)
        .build();

    public final Setting<Double> whiteAlpha = new DoubleSetting.Builder()
        .name("分白浓度")
        .description("分白风格下白色蒙层的不透明度。0 = 全透明，1 = 全白。")
        .defaultValue(0.30)
        .min(0.0)
        .max(1.0)
        .build();

    public final Setting<Double> blackAlpha = new DoubleSetting.Builder()
        .name("黑色浓度")
        .description("黑色风格下黑色蒙层的不透明度。0 = 全透明，1 = 全黑。")
        .defaultValue(0.45)
        .min(0.0)
        .max(1.0)
        .build();

    public final Setting<Double> blurScale = new DoubleSetting.Builder()
        .name("模糊强度")
        .description("0 = 完全不模糊；1 = 跟随游戏选项「菜单背景模糊」的强度；越大越糊。")
        .defaultValue(1.0)
        .min(0.0)
        .max(3.0)
        .build();

    public GuiBlur() {
        super(Sanr.SANR, "星云界面", "打开 Meteor 界面并把背景设为可自定义的模糊。");

        // 26.2 的 SettingGroup 构造器不是 public，跨包只能���默认组
        this.sgGeneral = this.settings.getDefaultGroup();
        this.sgGeneral.add((Setting)this.openOnToggle);
        this.sgGeneral.add((Setting)this.blurred);
        this.sgGeneral.add((Setting)this.styleSetting);
        this.sgGeneral.add((Setting)this.whiteAlpha);
        this.sgGeneral.add((Setting)this.blackAlpha);
        this.sgGeneral.add((Setting)this.blurScale);

        INSTANCE = this;
    }

    @Override
    public void onActivate() {
        INSTANCE = this;
        if (this.openOnToggle.get()) openGui();
    }

    @Override
    public void onDeactivate() {
        INSTANCE = null;
    }

    /** 是否启用模糊（每帧问一次，改设置立刻生效） */
    public static boolean isBlurOn() {
        GuiBlur self = INSTANCE;
        return self != null && self.blurred.get();
    }

    /** 是否叠加蒙层 */
    public static boolean overlayOn() {
        GuiBlur self = INSTANCE;
        if (self == null) return false;
        return self.styleSetting.get() == Style.BLACK
            ? self.blackAlpha.get() > 0.0
            : self.whiteAlpha.get() > 0.0;
    }

    /** 模糊强度倍率，0 = 不模糊 */
    public static double blurScale() {
        GuiBlur self = INSTANCE;
        return self == null ? 0.0 : self.blurScale.get();
    }

    /** 当前风格的蒙层 ARGB */
    public static int overlayColor() {
        GuiBlur self = INSTANCE;
        if (self == null) return 0;
        boolean black = self.styleSetting.get() == Style.BLACK;
        double a = black ? self.blackAlpha.get() : self.whiteAlpha.get();
        int alpha = (int) Math.round(Math.max(0.0, Math.min(1.0, a)) * 255.0);
        return (alpha << 24) | (black ? 0x000000 : 0xFFFFFF);
    }

    /** 打开 Meteor 的模块列表界面（26.2 里 setScreen 已改名 setScreenAndShow） */
    public void openGui() {
        if (MeteorClient.mc == null) return;
        try {
            MeteorClient.mc.setScreenAndShow(new ModulesScreen(GuiThemes.get()));
        }
        catch (Throwable ignored) {
        }
    }
}
