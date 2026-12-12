/*
 * sanr：Tab 列表 footer 文本的捕获点
 *
 * 为什么要单独一个类：
 *   PlayerTabOverlay.tabList 在 Hud 里（private final），而 Minecraft.gui 是 Gui 类型，
 *   从模块侧反射 Hud.tabList.get(mc.gui) 会抛 IllegalArgumentException（实例类型不符）。
 *   mixin 里能直接拿到 tabList 实例，所以由它把 footer 文本抓出来放这里。
 *
 * mixin 类不能有非 private 静态字段，所以这个容器必须是普通类。
 */
package com.xiaohe66.mc.meteor.lotus;

import net.minecraft.network.chat.Component;

public final class TabRef {

    /** Tab 列表底部文本（Carpet 会把 `TPS: 20.0 MSPT: 1.23` 放在这里）。空 = 没有。 */
    public static volatile String footerText = "";

    private static java.lang.reflect.Field fFooter = null;
    private static boolean probed = false;

    /** ★ 每帧都抓一次太浪费：反射 + Component.getString() 要遍历整棵组件树建字符串。
     *  footer 一秒最多变几次，200ms 抓一次足够，肉眼无差别。 */
    private static final long CAPTURE_INTERVAL_NS = 200_000_000L;
    private static long lastAtNs = 0L;

    /** 诊断：footer 原文写到 gameDir/sanr-tab-footer.log，前 20 次且内容变化才写 */
    private static int logged = 0;
    private static String lastLogged = null;

    private TabRef() {
    }

    /** 由 ForceTabMixin 在渲染 Tab 列表时调用（只传本次真实的 PlayerTabOverlay 实例） */
    public static void capture(Object tabOverlay) {
        long now = System.nanoTime();
        if (lastAtNs != 0L && now - lastAtNs < CAPTURE_INTERVAL_NS) return;
        lastAtNs = now;
        try {
            if (!probed) {
                probed = true;
                fFooter = tabOverlay.getClass().getDeclaredField("footer");
                fFooter.setAccessible(true);
            }
            Object o = fFooter.get(tabOverlay);
            footerText = (o instanceof Component c) ? c.getString() : "";

            if (!footerText.isEmpty() && !footerText.equals(lastLogged) && logged < 20) {
                lastLogged = footerText;
                logged++;
                dump(logged, footerText);
            }
        } catch (Throwable ignored) {
            footerText = "";
        }
    }

    private static void dump(int n, String text) {
        try {
            String line = "==== #" + n + "\n" + text + "\n\n";
            java.nio.file.Path p = java.nio.file.Paths.get("sanr-tab-footer.log");
            java.nio.file.Files.write(p, line.getBytes(java.nio.charset.StandardCharsets.UTF_8),
                java.nio.file.StandardOpenOption.CREATE,
                java.nio.file.StandardOpenOption.APPEND);
        } catch (Throwable ignored) {
        }
    }
}
