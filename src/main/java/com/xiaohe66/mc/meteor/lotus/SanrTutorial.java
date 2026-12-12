/*
 * sanr：使用教程（可编辑的「记事本」文件）
 *
 * 设计和用户要求一致：**正文由用户自己写**，所以它不是一个写死在代码里的文档，
 * 而是一份放在游戏目录里的纯文本：
 *
 *     .minecraft/config/sanr/使用教程.txt
 *
 *   - 首次运行（模块构造时调 ensure()）自动生成一份模板，别人下载 mod 后
 *     进游戏就有了，不用另外找、也不用装资源包。
 *   - 之后**永远不会被覆盖**（只有主动点「恢复默认模板」才重置），
 *     用记事本随便改，改完回游戏点「重新载入」即可，不用重新打包。
 *   - 内置的 assets/sanr/tutorial.txt 只是初始模板来源。
 *   - 读文件按 mtime 缓存：没改过就零 IO。
 */
package com.xiaohe66.mc.meteor.lotus;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class SanrTutorial {

    /** jar 内的初始模板 */
    private static final String RES = "/assets/sanr/tutorial.txt";
    /** 游戏目录里的可编辑文件（config/sanr/ 下） */
    private static final String FILE_NAME = "使用教程.txt";

    /** 换行宽度（按「显示列数」算，中文占 2 列） */
    private static final int MAX_COLS = 78;

    private static String cachedText;
    private static long cachedMtime = Long.MIN_VALUE;
    private static String[] cachedLines;

    private SanrTutorial() {
    }

    public static Path file() {
        return FabricLoader.getInstance().getGameDir()
            .resolve("config").resolve("sanr").resolve(FILE_NAME);
    }

    public static Path dir() {
        return file().getParent();
    }

    /** jar 里的初始模板 */
    public static String defaultText() {
        try (InputStream in = SanrTutorial.class.getResourceAsStream(RES)) {
            if (in == null) return "（内置教程模板缺失）\n";
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        catch (Throwable t) {
            return "（读取内置教程失败：" + t.getClass().getSimpleName() + "）\n";
        }
    }

    /** 文件不存在就生成一份模板；已存在则**绝不覆盖**。返回是否新建 */
    public static boolean ensure() {
        Path p = file();
        try {
            if (Files.exists(p)) return false;
            Files.createDirectories(p.getParent());
            Files.writeString(p, defaultText(), StandardCharsets.UTF_8);
            invalidate();
            return true;
        }
        catch (Throwable t) {
            System.out.println("[sanr教程] 生成失败: " + t);
            return false;
        }
    }

    /** 当前正文：优先读文件（按 mtime 缓存），文件没了才退回内置模板 */
    public static String text() {
        Path p = file();
        try {
            if (Files.exists(p)) {
                long m = Files.getLastModifiedTime(p).toMillis();
                if (cachedText != null && m == cachedMtime) return cachedText;
                String s = Files.readString(p, StandardCharsets.UTF_8);
                cachedText = s;
                cachedMtime = m;
                cachedLines = null;
                return s;
            }
        }
        catch (Throwable ignored) {
            // 读失败（被占用/编码问题）就用上次的缓存，不要弹错
        }
        if (cachedText != null) return cachedText;
        return defaultText();
    }

    /** 手动让缓存失效（点了「重新载入」、或外部改过文件） */
    public static void invalidate() {
        cachedText = null;
        cachedMtime = Long.MIN_VALUE;
        cachedLines = null;
    }

    /** 「重新载入」按钮：清缓存 + 回一行反馈，让用户确认真的读到了 */
    public static void reload() {
        invalidate();
        ensure();
        int n = lines().length;
        msg("教程已重新载入（" + n + " 行）");
    }

    /** 按显示宽度折行后的行数组（界面直接用） */
    public static String[] lines() {
        if (cachedLines != null) return cachedLines;
        cachedLines = wrap(text(), MAX_COLS);
        return cachedLines;
    }

    /** 打开内置阅读界面 */
    public static void open() {
        ensure();
        Minecraft mc = Minecraft.getInstance();
        TutorialScreen s = new TutorialScreen();
        try {
            s.parent = (mc.gui == null) ? null : mc.gui.screen();
        }
        catch (Throwable ignored) {
        }
        mc.setScreenAndShow(s);
    }

    /** 用系统默认程序（通常是记事本）打开，改完回游戏点「重新载入」 */
    public static void openExternal() {
        Path p = file();
        try {
            if (!Files.exists(p)) ensure();
            boolean ok = WinOpen.run(p.toAbsolutePath().toString(), "", null);
            if (!ok) WinOpen.openFolder(dir().toFile());
            msg("已打开教程文件：config/sanr/" + FILE_NAME);
        }
        catch (Throwable t) {
            msg("打开失败：" + t.getClass().getSimpleName());
        }
    }

    /** 打开所在文件夹 */
    public static void openFolder() {
        try {
            if (!Files.exists(file())) ensure();
            WinOpen.openFolder(dir().toFile());
        }
        catch (Throwable ignored) {
        }
    }

    /** 恢复成内置模板（会覆盖当前文件，只在用户主动点的时候做） */
    public static void resetToDefault() {
        try {
            Path p = file();
            Files.createDirectories(p.getParent());
            Files.writeString(p, defaultText(), StandardCharsets.UTF_8);
            invalidate();
            msg("教程已恢复默认模板（原内容已覆盖）");
        }
        catch (Throwable t) {
            msg("恢复失败：" + t.getClass().getSimpleName());
        }
    }

    private static void msg(String s) {
        try {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null) {
                mc.player.sendSystemMessage(Component.literal("[sanr] " + s));
            }
        }
        catch (Throwable ignored) {
        }
    }

    // ------------------------------------------------------------------
    // 折行：按「显示列数」，中文/全角算 2 列
    // ------------------------------------------------------------------

    private static String[] wrap(String text, int maxCols) {
        List<String> out = new ArrayList<>();
        String[] raw = text.replace("\r\n", "\n").replace('\r', '\n').split("\n", -1);
        for (String line : raw) {
            if (line.isEmpty()) {
                out.add("");
                continue;
            }
            int start = 0;
            int cols = 0;
            for (int i = 0; i < line.length(); ) {
                int cp = line.codePointAt(i);
                int w = width(cp);
                if (cols + w > maxCols && i > start) {
                    out.add(line.substring(start, i));
                    start = i;
                    cols = 0;
                }
                cols += w;
                i += Character.charCount(cp);
            }
            out.add(line.substring(start));
        }
        return out.toArray(new String[0]);
    }

    private static int width(int cp) {
        if (cp < 0x1100) return 1;
        boolean wide = cp <= 0x115F
            || (cp >= 0x2E80 && cp <= 0xA4CF)
            || (cp >= 0xAC00 && cp <= 0xD7A3)
            || (cp >= 0xF900 && cp <= 0xFAFF)
            || (cp >= 0xFE30 && cp <= 0xFE6F)
            || (cp >= 0xFF00 && cp <= 0xFF60)
            || (cp >= 0xFFE0 && cp <= 0xFFE6);
        return wide ? 2 : 1;
    }
}
