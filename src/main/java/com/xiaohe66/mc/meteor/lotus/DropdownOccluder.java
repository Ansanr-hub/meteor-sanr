package com.xiaohe66.mc.meteor.lotus;

/**
 * 「下拉弹层遮住它下面的东西」—— 记录弹层矩形，让渲染器跳过落在里面的内容。
 *
 * <h2>为什么需要这个</h2>
 * Meteor 的 GUI 渲染器 {@code GuiRenderer} 是**按类型分三批**画的：
 * <pre>
 *   1) r.render()     所有纯色底
 *   2) rTex.render()  所有贴图
 *   3) TextRenderer   所有文字（最后）
 * </pre>
 * 所以下拉弹层的背景（纯色）永远在文字下面 —— 不管在哪一步画、也不管透明度多少，
 * 弹层都盖不住它后面的文字。这是渲染器结构决定的，改不了单点。
 *
 * <h2>解法</h2>
 * 不去改绘制顺序（那等于重写整个 GUI 管线），而是**在弹层展开时，把落在弹层矩形里的
 * 那些控件内容直接跳过不画** —— 反正它们本来就被弹层盖住了，不画也看不见，
 * 画了反而会糊在弹层上。
 *
 * <p>时序：
 * <ul>
 *   <li>{@code WDropdown.render} 末尾（弹层展开时）登记矩形</li>
 *   <li>此后渲染的控件 → 命中矩形就不画</li>
 *   <li>{@code GuiRenderer.end()} 开头清空 —— 因为紧接着 postTasks 里就是**弹层自己**在画，
 *       不能把自己也跳过</li>
 * </ul>
 *
 * <p>只在弹层展开的那一帧生效，其余时间 {@link #active} 为 false，等于没有这个类。
 */
public final class DropdownOccluder {

    private DropdownOccluder() {
    }

    private static volatile boolean active = false;

    private static double rx, ry, rw, rh;

    /** 登记弹层矩形（GUI 坐标） */
    public static void set(double x, double y, double w, double h) {
        if (w <= 0 || h <= 0) {
            active = false;
            return;
        }
        rx = x;
        ry = y;
        rw = w;
        rh = h;
        active = true;
    }

    /** 清空（弹层收起 / 开始画弹层本身之前） */
    public static void clear() {
        active = false;
    }

    /** 文字：左上角落在弹层里就跳过 */
    public static boolean coversText(double x, double y) {
        if (!active) return false;
        return x >= rx - 1 && x <= rx + rw + 1 && y >= ry - 1 && y <= ry + rh + 1;
    }

    /** 方块：**完全**落在弹层里才跳过（部分重叠的保留，免得在弹层外面留缺口） */
    public static boolean coversQuad(double x, double y, double w, double h) {
        if (!active) return false;
        return x >= rx - 1 && y >= ry - 1
            && x + w <= rx + rw + 1 && y + h <= ry + rh + 1;
    }

    // ------------------------------------------------------------------
    // 反射读 WDropdown.root 的高度
    //
    // 为什么不直接 @Shadow：WDropdownRoot 是 **protected 内部类**，
    // 我们的包根本写不出这个类型名（javac 报「WDropdownRoot 在 WDropdown 中是 protected」）。
    // 字段本身是 protected，反射拿一下最省事，一帧一次，开销可以忽略。
    // ------------------------------------------------------------------

    private static java.lang.reflect.Field ROOT_FIELD;
    private static boolean rootFieldTried = false;

    /** 弹层高度（读不到就返回 0，调用方会当成「不展开」处理） */
    public static double rootHeight(Object dropdown) {
        if (dropdown == null) return 0;
        if (!rootFieldTried) {
            rootFieldTried = true;
            try {
                java.lang.reflect.Field f = meteordevelopment.meteorclient.gui.widgets.input.WDropdown.class
                    .getDeclaredField("root");
                f.setAccessible(true);
                ROOT_FIELD = f;
            }
            catch (Throwable ignored) {
                ROOT_FIELD = null;
            }
        }
        if (ROOT_FIELD == null) return 0;
        try {
            Object root = ROOT_FIELD.get(dropdown);
            return root instanceof meteordevelopment.meteorclient.gui.widgets.WWidget w ? w.height : 0;
        }
        catch (Throwable ignored) {
            return 0;
        }
    }
}
