package com.xiaohe66.mc.meteor.lotus;

import meteordevelopment.meteorclient.gui.GuiThemes;
import meteordevelopment.meteorclient.gui.WindowScreen;

/**
 * 标题界面右下角「Sanr by Ansanr」点开的小窗（彩蛋）。
 *
 * <p>Meteor 的 credit 只有在 addon 同时声明了
 * {@code getRepo()} 和 {@code getCommit()} 时才可点 —— 点开本来是 CommitsScreen
 * （看 GitHub 提交记录）。我们借这个入口，由
 * {@code TitleScreenCreditsMixin} 把它换成这扇窗。
 *
 * <p>用 Meteor 自己的 {@link WindowScreen} 而不是原版 Screen：
 * 主题、滚动、Esc 关闭都是现成的，也不用赌 26.2 原版 Screen 的渲染签名。
 */
public class SanrAboutScreen extends WindowScreen {

    public SanrAboutScreen() {
        super(GuiThemes.get(), "Sanr");
    }

    @Override
    public void initWidgets() {
        add(theme.label("人生若只遇初见"));
    }
}
