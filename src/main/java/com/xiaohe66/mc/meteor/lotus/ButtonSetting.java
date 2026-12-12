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
    /** GUI 里对应的按钮（打开设置界面时赋值）——给需要外部刷新文字的地方用 */
    public volatile WButton widget;
    /** 动态文字来源；null = 用固定的 {@link #text} */
    private final java.util.function.Supplier<String> labelSupplier;

    static {
        try {
            SettingsWidgetFactory.registerCustomFactory(ButtonSetting.class,
                (GuiTheme theme) -> (WTable table, Setting<?> s) -> {
                    if (s instanceof ButtonSetting b) {
                        WButton btn = theme.button(b.currentText());
                        // ★ 动态文字：点完立刻刷新按钮上的字（「画质：480p」→「画质：500p」），
                        //   不用退出设置界面再进。
                        btn.action = () -> {
                            b.press();
                            btn.set(b.currentText());
                        };
                        b.widget = btn;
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
        this.labelSupplier = null;
        this.action = action;
    }

    /**
     * 「文字随状态变」的按钮（工厂方法）。
     *
     * <p>做成工厂而不是直接给构造器加一个 {@code Supplier} 重载：
     * 两个构造器签名都是 {@code (String, String, X, Runnable)}，直接传 lambda 时
     * javac 会误选 {@code String} 那个重载并报「String 不是函数接口」。
     *
     * <p>用来替代「选项很少的下拉框」：点一下切一档，不会有弹层压不住下面列表的问题。
     */
    public static ButtonSetting dynamic(String name, String description,
                                        java.util.function.Supplier<String> label,
                                        Runnable action) {
        return new ButtonSetting(name, description, label, action);
    }

    private ButtonSetting(String name, String description,
                          java.util.function.Supplier<String> label, Runnable action) {
        super(name, description, false, (Boolean v) -> { }, (Setting<Boolean> st) -> { },
            () -> true);
        this.text = "";
        this.labelSupplier = label;
        this.action = action;
    }

    /** 当前该显示的文字 */
    public String currentText() {
        if (this.labelSupplier == null) return this.text;
        try {
            String s = this.labelSupplier.get();
            return s == null ? "" : s;
        }
        catch (Throwable t) {
            return this.text;
        }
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
