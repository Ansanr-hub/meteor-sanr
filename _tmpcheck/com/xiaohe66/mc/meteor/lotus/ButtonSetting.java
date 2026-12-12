/*
 * sanr：能在设置界面里点一下就执行的按钮
 */
package com.xiaohe66.mc.meteor.lotus;

import meteordevelopment.meteorclient.gui.GuiTheme;
import meteordevelopment.meteorclient.gui.utils.SettingsWidgetFactory;
import meteordevelopment.meteorclient.gui.widgets.containers.WTable;
import meteordevelopment.meteorclient.gui.widgets.pressable.WButton;
import meteordevelopment.meteorclient.settings.Setting;
import net.minecraft.nbt.CompoundTag;

/**
 * 「按一下就做事」的设置项 —— 在 GUI 里渲染成真正的按钮。
 *
 * <p>这个版本的 Meteor <b>没有</b> {@code ButtonSetting}，但提供了公开扩展点：
 * <pre>
 *   SettingsWidgetFactory.registerCustomFactory(Class, Function&lt;GuiTheme, Factory&gt;)
 *   Factory.create(WTable table, Setting&lt;?&gt; setting)
 *   GuiTheme.button(String) -&gt; WButton      // 主题自带的按钮外观
 *   WPressable.action                          // public Runnable 字段
 * </pre>
 *
 * <p><b>只在自己这个类上注册</b>，所以绝不会影响游戏里任何其它设置项。
 *
 * <p>另外覆写了 {@link #set}：万一某个主题下自定义控件没被用上、
 * 它被当成普通开关渲染，点一下同样会触发动作（并立刻复位，不会被存成 true）。
 */
public class ButtonSetting extends Setting<Boolean> {

    public final String text;
    public final Runnable action;

    static {
        try {
            SettingsWidgetFactory.registerCustomFactory(ButtonSetting.class,
                (GuiTheme theme) -> (WTable table, Setting<?> s) -> {
                    if (s instanceof ButtonSetting b) {
                        WButton btn = theme.button(b.text);
                        btn.action = b::press;
                        table.add(btn);
                    }
                });
        }
        catch (Throwable ignored) {
            // 注册失败也不会影响别的设置，只是这个按钮退化成普通开关
        }
    }

    public ButtonSetting(String name, String description, String text, Runnable action) {
        super(name, description, false, (Boolean v) -> { }, (Setting<Boolean> st) -> { },
            () -> true);
        this.text = text;
        this.action = action;
    }

    /** 执行按钮动作（按键绑定也可以直接调这个） */
    public void press() {
        if (this.action != null) this.action.run();
    }

    @Override
    public boolean set(Boolean value) {
        boolean ok = super.set(value);
        if (ok && Boolean.TRUE.equals(value)) {
            super.set(Boolean.FALSE);   // 立刻复位，别被存进配置文件
            this.press();
        }
        return ok;
    }

    // ---- Setting 的抽象方法：按钮没有「值」，全部走空实现 ----

    @Override
    protected Boolean parseImpl(String s) {
        return Boolean.parseBoolean(s);
    }

    @Override
    protected boolean isValueValid(Boolean v) {
        return true;
    }

    @Override
    protected CompoundTag save(CompoundTag tag) {
        return tag;
    }

    @Override
    protected Boolean load(CompoundTag tag) {
        return Boolean.FALSE;
    }
}
