/*
 * sanr：sparkle 收藏模型列表 —— 每个模型后面一个「应用」按钮
 *
 * 用 Meteor 的 WindowScreen：主题、滚动、Esc 关闭都是现成的。
 * 列表数据来自 FakePlayerModel.starModels()（优先 SPM 内存，其次本地 json）。
 */
package com.xiaohe66.mc.meteor.lotus;

import meteordevelopment.meteorclient.gui.GuiThemes;
import meteordevelopment.meteorclient.gui.WindowScreen;
import meteordevelopment.meteorclient.gui.widgets.containers.WTable;
import meteordevelopment.meteorclient.gui.widgets.pressable.WButton;

public class StarPickScreen extends WindowScreen {

    public StarPickScreen() {
        super(GuiThemes.get(), "sparkle 收藏模型");
    }

    @Override
    public void initWidgets() {
        WButton refresh = add(theme.button("重新扫描收藏")).widget();
        refresh.action = this::reload;

        add(theme.label(" "));

        java.util.List<String> list = FakePlayerModel.starModels();
        if (list.isEmpty()) {
            add(theme.label("没有读到收藏模型。"));
            add(theme.label("先在 sparkle 界面把想要的模型点星标，再回来点「重新扫描」。"));
            return;
        }

        add(theme.label("共 " + list.size() + " 个（点右边「应用」即套到假人身上）"));
        add(theme.label(" "));

        WTable table = add(theme.table()).expandX().widget();
        for (String name : list) {
            table.add(theme.label(name)).expandX();
            WButton apply = table.add(theme.button("应用")).widget();
            apply.action = () -> {
                FakePlayerModel.applyStarModel(name);
                reload();
            };
        }
    }
}
