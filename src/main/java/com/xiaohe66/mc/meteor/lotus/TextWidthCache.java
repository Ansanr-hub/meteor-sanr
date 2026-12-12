/*
 * sanr：字体宽度缓存（按字符串**内容**，不是引用）
 *
 * 为什么按内容：HUD 上的文本很多是每帧 new 出来的（进度百分比、
 * substring 截断、格式化数值），引用比较永远不命中，只能按内容。
 *
 * font.width(String) 在 26.2 里会走 FormattedText.of → bidi 视觉重排 →
 * 逐字形累加 advance，中文尤其贵。灵动岛每帧调十几次，缓存后
 * 命中时只剩一次 HashMap.get（短字符串的 hash 很便宜）。
 *
 * 容量上限：HUD 文本种类有限（几百个），512 足够；超了清空重来，
 * 避免长期挂着成千上万个一次性字符串。
 */
package com.xiaohe66.mc.meteor.lotus;

import net.minecraft.client.gui.Font;

import java.util.HashMap;
import java.util.Map;

public final class TextWidthCache {

    private static final int MAX = 512;
    private static final Map<String, Integer> CACHE = new HashMap<>(128);

    /** 当前 font 实例（资源包/字体重载会换实例，检测到就清缓存） */
    private static Font lastFont = null;

    private TextWidthCache() {
    }

    /** 取宽度；同内容 + 同字体实例直接返回缓存值 */
    public static int of(Font font, String s) {
        if (s == null || s.isEmpty()) return 0;
        if (font != lastFont) {
            lastFont = font;
            CACHE.clear();
        }
        Integer v = CACHE.get(s);
        if (v != null) return v;

        int w = font.width(s);
        if (CACHE.size() >= MAX) CACHE.clear();
        CACHE.put(s, w);
        return w;
    }

    /** 字体度量变化时手动清（比如资源包重载后字体实例没换的情况） */
    public static void clear() {
        CACHE.clear();
        lastFont = null;
    }
}
