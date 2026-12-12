/*
 * sanr：使用教程的阅读界面
 *
 * 用 Meteor 自己的 WindowScreen：主题、滚动（WWindow.view）、Esc 关闭都是现成的，
 * 不用赌 26.2 原版 Screen 的渲染签名。
 *
 * 正文来自 config/sanr/使用教程.txt（可编辑），本界面只负责显示。
 * 顶部固定一个「重新载入」按钮：用记事本改完文件回来点一下就能看到新内容。
 */
package com.xiaohe66.mc.meteor.lotus;

import meteordevelopment.meteorclient.gui.GuiThemes;
import meteordevelopment.meteorclient.gui.WindowScreen;
import meteordevelopment.meteorclient.gui.widgets.pressable.WButton;

public class TutorialScreen extends WindowScreen {

    public TutorialScreen() {
        super(GuiThemes.get(), "使用教程");
    }

    @Override
    public void initWidgets() {
        // ---- 顶部操作行 ----
        WButton reload = add(theme.button("重新载入文件")).widget();
        reload.action = () -> {
            SanrTutorial.invalidate();
            reload();
        };

        WButton edit = add(theme.button("用记事本编辑")).widget();
        edit.action = SanrTutorial::openExternal;

        add(theme.label(" "));   // 和正文之间空一行

        // ---- 正文 ----
        for (String line : SanrTutorial.lines()) {
            if (line.isEmpty()) {
                add(theme.label(" "));   // 空行也要占一行高度
            }
            else {
                add(theme.label(line));
            }
        }
    }
}
