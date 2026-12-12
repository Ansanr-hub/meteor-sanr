/*
 * sanr：MiniHUD 文本列表（可视化管理）
 */
package com.xiaohe66.mc.meteor.lotus;

import meteordevelopment.meteorclient.gui.GuiThemes;
import meteordevelopment.meteorclient.gui.WindowScreen;

/**
 * MiniHUD 文本列表：把当前显示的所有行列出来，**点一行就隐藏它**。
 *
 * <p>像歌单一样一列按钮：
 * <ul>
 *   <li>点某一行 → 该行的固定前缀加进「要删的文字」（MiniHUD 里立刻消失）；</li>
 *   <li>「刷新」→ 重新读取当前显示（隐藏掉的行不再出现）。</li>
 * </ul>
 *
 * <p>MiniHUD 的文本每帧重新生成，所以不能直接改值 ——
 * 这里做的是「点一下就不再显示」的等价操作。
 */
public class MiniHudLinesScreen extends WindowScreen {

    public MiniHudLinesScreen() {
        super(GuiThemes.get(), "MiniHUD 文本");
    }

    @Override
    public void initWidgets() {
        add(theme.label("§7点一行 = 直接改它（或隐藏）")).expandX();

        var refresh = add(theme.button("§e刷新")).expandX().widget();
        refresh.action = () -> {
            clear();
            initWidgets();
        };

        var ls = MiniHudTweaks.peekLines();
        if (ls == null || ls.isEmpty()) {
            add(theme.label("§c没有文本（先在游戏里让 MiniHUD 显示一帧）")).expandX();
            return;
        }

        for (String s : ls) {
            String shown = s.length() > 56 ? s.substring(0, 54) + "…" : s;
            var b = add(theme.button("§f" + shown)).expandX().widget();
            b.action = () -> meteordevelopment.meteorclient.MeteorClient.mc.gui
                .setScreen(new MiniHudEditScreen(s));
        }
    }
}
