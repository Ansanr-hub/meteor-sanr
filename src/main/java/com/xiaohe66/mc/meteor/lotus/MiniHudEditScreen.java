/*
 * sanr：MiniHUD 单行编辑
 */
package com.xiaohe66.mc.meteor.lotus;

import meteordevelopment.meteorclient.gui.GuiThemes;
import meteordevelopment.meteorclient.gui.WindowScreen;

/**
 * MiniHUD 单行编辑窗口：点文本列表里的某一行后弹出来。
 *
 * <p>输入框里预填「这行里可以改的文字段」（{@code 229 帧/秒 → 帧/秒}），
 * 改它即可：
 * <ul>
 *   <li>改为文字 → 显示「新文字 + 原来的数值」（{@code 帧/秒 → FPS} 得 {@code 229 FPS}）；</li>
 *   <li>清空 → 这段删掉（{@code 229 帧/秒 → 229}）；</li>
 *   <li>整行都没文字可改（纯数字）时留空 = 隐藏整行。</li>
 * </ul>
 */
public class MiniHudEditScreen extends WindowScreen {

    private final String line;
    private final String part;

    public MiniHudEditScreen(String line) {
        super(GuiThemes.get(), "改这一行");
        this.line = line;
        this.part = MiniHudTweaks.editablePart(line);
    }

    @Override
    public void initWidgets() {
        add(theme.label("§7原文： §f" + line)).expandX();
        add(theme.label("§7框里是这行可以改的文字，直接改成你要的：")).expandX();
        add(theme.label("§8数字会原样保留；清空这段 = 只留数字")).expandX();

        var box = add(theme.textBox("")).expandX().widget();
        box.set(this.part);

        var ok = add(theme.button("§a确定")).expandX().widget();
        ok.action = () -> {
            String v = box.get();
            if (v == null) v = "";
            if (MiniHudTweaks.INSTANCE != null) {
                if (this.part.isEmpty()) {
                    // 整行没有可改的文字（纯数字行）：只能隐藏
                    MiniHudTweaks.INSTANCE.hideLine(this.line);
                }
                else {
                    MiniHudTweaks.INSTANCE.applyEdit(this.part, v);
                }
            }
            clear();
            add(theme.label("§a已应用（关掉窗口看效果）")).expandX();
        };

        var back = add(theme.button("§7返回列表")).expandX().widget();
        back.action = () -> meteordevelopment.meteorclient.MeteorClient.mc.gui
            .setScreen(new MiniHudLinesScreen());
    }
}
