/*
 * sanr：HUD 元素通用拖动
 */
package com.xiaohe66.mc.meteor.lotus;

import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.events.meteor.MouseClickEvent;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.utils.misc.input.KeyAction;
import meteordevelopment.orbit.EventHandler;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * 通用 HUD 拖动：<b>按住左 Shift + 左键拖动</b>。
 *
 * <p>各模块在渲染里调一次 {@link #tick} 即可，不需要自己写鼠标逻辑：
 * <pre>
 *   HudDrag.tick(this, x, y, w, h, this.posX, this.posY);
 *   x = this.posX.get();
 *   y = this.posY.get();
 * </pre>
 *
 * <p>只改设置值，不改变任何模块原有的默认位置与渲染逻辑。
 */
public final class HudDrag {

    /** 各模块上一帧的命中框：owner → {x, y, w, h, stamp} */
    private static final Map<Object, int[]> RECT = Collections.synchronizedMap(new WeakHashMap<>());

    /**
     * 框的有效期（单位约 1ms）。元素必须每帧重新 tick 才算「活着」；
     * 超过这么久没登记 → 不画框、也不响应拖动。
     *
     * <p>原来 RECT 用 WeakHashMap 但 owner 全被模块/设置对象强引用，框永远不消失：
     * 模块关掉、元素挪走、设置改了，旧框还留在原地 —— 就是「HUD 编辑里好多框位置不对」。
     */
    public static final int FRESH = 200;

    /** 当前时间戳（约 1ms；int 回绕后取有符号差值，间隔小于 24 天即安全） */
    public static int stamp() {
        return (int) (System.nanoTime() >> 20);
    }

    /** 这个框近期是否还在被登记 */
    public static boolean isAlive(int[] r, int now) {
        if (r == null || r.length < 5) return false;
        int age = now - r[4];
        return age >= 0 && age <= FRESH;
    }

    /** 编辑模式：不用按 Shift，直接左键拖，并且画出所有元素的框 */
    public static volatile boolean editMode = false;

    private static Object dragOwner = null;
    private static double offX = 0, offY = 0;

    private HudDrag() {
    }

    /** 懒注册监听器（第一次 tick 时挂到事件总线） */
    private static final class Listener {
        @EventHandler
        private void onClick(MouseClickEvent event) {
            try {
                if (event.button() != 0) return;

                if (event.action == KeyAction.Release) {
                    dragOwner = null;
                    return;
                }
                if (event.action != KeyAction.Press) return;
                if (mc_() == null || mc_().gui.screen() != null) return;
                boolean edit = editMode;
                if (!edit && !mc_().options.keyShift.isDown()) return;   // 平时要按 Shift

                double[] m = mouseGui();
                int now = stamp();
                synchronized (RECT) {
                    for (Map.Entry<Object, int[]> e : RECT.entrySet()) {
                        int[] r = e.getValue();
                        if (r == null) continue;
                        // 编辑模式只命中「当前还在画」的框；平时 Shift 拖不过滤 ——
                        // 有些元素只在位置变化时才 tick（如帧率显示），过滤会让它们拖不动
                        if (edit && !isAlive(r, now)) continue;
                        if (m[0] >= r[0] && m[0] <= r[0] + r[2]
                            && m[1] >= r[1] && m[1] <= r[1] + r[3]) {
                            dragOwner = e.getKey();
                            offX = m[0] - r[0];
                            offY = m[1] - r[1];
                            if (edit) event.cancel();   // 编辑时别让点击穿透到游戏
                            return;
                        }
                    }
                }
            }
            catch (Throwable ignored) {
            }
        }
    }

    private static boolean subscribed = false;

    private static void ensureSubscribed() {
        if (subscribed) return;
        subscribed = true;
        try {
            MeteorClient.EVENT_BUS.subscribe(new Listener());
        }
        catch (Throwable ignored) {
        }
    }

    private static net.minecraft.client.Minecraft mc_() {
        return net.minecraft.client.Minecraft.getInstance();
    }

    /** 鼠标窗口坐标 → GUI 缩放坐标 */
    public static double[] mouseGui() {
        var mc = mc_();
        var win = mc.getWindow();
        double gx = mc.mouseHandler.xpos() * win.getGuiScaledWidth() / win.getScreenWidth();
        double gy = mc.mouseHandler.ypos() * win.getGuiScaledHeight() / win.getScreenHeight();
        return new double[]{gx, gy};
    }

    /**
     * 每帧调用一次：登记命中框；若正拖动自己，则把位置写回设置。
     */
    /**
     * 这个 owner 近期有没有真的登记过（编辑器据此判断要不要补占位框）。
     * ★ 原来是 containsKey —— 一旦登记过就永远 true，占位框会永远停在第一次的坐标。
     */
    public static boolean registered(Object owner) {
        return isAlive(RECT.get(owner), stamp());
    }

    public static void tick(Object owner, int x, int y, int w, int h,
                            Setting<Integer> sx, Setting<Integer> sy) {
        ensureSubscribed();
        // ★ 复用数组（原来每帧每元素 new int[4] —— 所有 HUD 元素每秒分配 60×N 个）
        int[] r = RECT.get(owner);
        if (r == null || r.length < 5) {
            r = new int[]{ x, y, Math.max(1, w), Math.max(1, h), stamp() };
            RECT.put(owner, r);
        }
        else {
            r[0] = x; r[1] = y;
            r[2] = Math.max(1, w); r[3] = Math.max(1, h);
            r[4] = stamp();
        }

        if (dragOwner != owner) return;

        double[] m = mouseGui();
        int nx = (int) Math.max(0, m[0] - offX);
        int ny = (int) Math.max(0, m[1] - offY);
        if (nx != sx.get()) sx.set(nx);
        if (ny != sy.get()) sy.set(ny);
    }

    /** 坐标不是「设置值本身」时用这个重载（例如按缩放换算） */
    public static void tick(Object owner, int x, int y, int w, int h,
                            java.util.function.IntSupplier getX,
                            java.util.function.IntSupplier getY,
                            java.util.function.IntConsumer setX,
                            java.util.function.IntConsumer setY) {
        ensureSubscribed();
        // 复用数组（同上面的重载）
        int[] r = RECT.get(owner);
        if (r == null || r.length < 5) {
            r = new int[]{ x, y, Math.max(1, w), Math.max(1, h), stamp() };
            RECT.put(owner, r);
        }
        else {
            r[0] = x; r[1] = y;
            r[2] = Math.max(1, w); r[3] = Math.max(1, h);
            r[4] = stamp();
        }

        if (dragOwner != owner) return;

        double[] m = mouseGui();
        int nx = (int) Math.max(0, m[0] - offX);
        int ny = (int) Math.max(0, m[1] - offY);
        if (nx != getX.getAsInt()) setX.accept(nx);
        if (ny != getY.getAsInt()) setY.accept(ny);
    }

    /**
     * 只用「真实包围盒」覆盖命中框，<b>不做拖动写回</b>。
     *
     * <p>元素在开头 {@link #tick} 负责拖动写回 + 初登记，绘制末尾知道自己
     * 到底画了多大之后再调一次 box 覆盖显示。这样框永远跟着实际内容，
     * 不用提前猜尺寸（缩放 / 居中 / 动态行数猜不准，就是「框位置不对」的根因）。
     */
    public static void box(Object owner, int x, int y, int w, int h) {
        ensureSubscribed();
        int[] r = RECT.get(owner);
        if (r == null || r.length < 5) {
            r = new int[]{ x, y, Math.max(1, w), Math.max(1, h), stamp() };
            RECT.put(owner, r);
        }
        else {
            r[0] = x; r[1] = y;
            r[2] = Math.max(1, w); r[3] = Math.max(1, h);
            r[4] = stamp();
        }
    }

    public static void cancel() {
        dragOwner = null;
    }

    /** 当前所有已注册元素（编辑器用来画框） */
    public static Map<Object, int[]> rects() {
        return RECT;
    }

    public static boolean isDragging(Object owner) {
        return dragOwner == owner;
    }
}
