/*
 * sanr：游戏内文件夹浏览
 */
package com.xiaohe66.mc.meteor.lotus;

import meteordevelopment.meteorclient.gui.GuiThemes;
import meteordevelopment.meteorclient.gui.WindowScreen;

/**
 * 游戏内的文件夹浏览窗 —— 不切回桌面、不弹资源管理器。
 *
 * <p>像资源管理器一样列出目录：目录在前，文件按名称排；
 * 每行 名字 / 大小 / 修改时间，内容超长可滚动（{@code WView}）。
 * 替代各模块原来的「Desktop.open(path)」。
 */
public class FileBrowserScreen extends WindowScreen {

    private final java.io.File dir;

    public FileBrowserScreen(String title, java.io.File dir) {
        super(GuiThemes.get(), title);
        this.dir = dir;
    }

    @Override
    public void initWidgets() {
        if (!dir.isDirectory()) dir.mkdirs();
        add(theme.label("§7" + dir.getAbsolutePath())).expandX();

        var view = add(theme.view()).expandX().widget();
        view.maxHeight = 220.0;             // 约 15 行，超出滚动
        view.scrollOnlyWhenMouseOver = false;

        var files = dir.listFiles();
        if (files == null || files.length == 0) {
            view.add(theme.label("§8（空文件夹）")).expandX();
            return;
        }

        var list = new java.util.ArrayList<java.io.File>(files.length);
        for (var f : files) list.add(f);
        // 目录在前，再按名称（不区分大小写）
        list.sort((a, b) -> {
            boolean da = a.isDirectory(), db = b.isDirectory();
            if (da != db) return da ? -1 : 1;
            return a.getName().compareToIgnoreCase(b.getName());
        });

        int shown = 0;
        for (var f : list) {
            if (shown++ >= 500) {
                view.add(theme.label("§8…（还有更多）")).expandX();
                break;
            }
            String name = f.getName();
            if (name.length() > 42) name = name.substring(0, 40) + "…";
            String size = f.isDirectory()
                ? "§e[目录]"
                : (f.length() >= 1048576L
                    ? String.format(java.util.Locale.ROOT, "%.1f MB", f.length() / 1048576.0)
                    : String.format(java.util.Locale.ROOT, "%.0f KB", f.length() / 1024.0));
            String time = new java.text.SimpleDateFormat("MM-dd HH:mm", java.util.Locale.ROOT)
                .format(new java.util.Date(f.lastModified()));
            view.add(theme.label("§f" + name + "  §7" + size + "  §8" + time)).expandX();
        }

        // 底部垫一条固定宽度，避免文件很少时窗口太窄
        add(theme.label("§8────────────────────────────────────────────")).expandX();
    }
}
