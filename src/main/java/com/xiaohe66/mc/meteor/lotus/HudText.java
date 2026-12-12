/*
 * sanr：HUD 文本的 FormattedCharSequence 缓存
 *
 * 为什么要这个东西：
 *   26.2 的 {@code GuiGraphicsExtractor.text(Font, String, ...)} 每次调用都会：
 *     FormattedText.of(str)                 → new 一个匿名实现
 *     Language.getVisualOrder(FormattedText) → bidi 重排，再 new 一条序列
 *     → 才进真正的 glyph 流程
 *   HUD 一秒画几十上百次同样的字，等于每秒白造几百个对象 + 几百次 bidi。
 *
 * 用法：
 *   只在**字符串实例跨帧稳定**的地方用（常量字面量、设置里读出来的字符串、
 *   我们自己缓存起来的文本）。这样下面这个「按引用比较」的环形表才能命中；
 *   如果每帧都 new 一个拼接出来的 String，引用永远不同，用了也只是白扫一圈。
 *
 * 为什么不用 HashMap：这里只有十几个热字符串，16 槽线性比较（引用比较）
 * 比算 hash 更快，而且命中时零分配、无扩容、无 GC 压力。
 */
package com.xiaohe66.mc.meteor.lotus;

import net.minecraft.locale.Language;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;

public final class HudText {

    private static final int SIZE = 16;
    private static final String[] KEYS = new String[SIZE];
    private static final FormattedCharSequence[] VALS = new FormattedCharSequence[SIZE];
    private static int next = 0;

    private HudText() {
    }

    /** 只有渲染线程会调用，不需要同步 */
    public static FormattedCharSequence of(String s) {
        if (s == null) return null;
        for (int i = 0; i < SIZE; i++) {
            if (KEYS[i] == s) return VALS[i];   // 引用相同：跨帧缓存命中
        }
        FormattedCharSequence seq =
            Language.getInstance().getVisualOrder(FormattedText.of(s));
        KEYS[next] = s;
        VALS[next] = seq;
        next = (next + 1) % SIZE;
        return seq;
    }
}
