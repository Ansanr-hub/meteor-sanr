/*
 * sanr：Xaero 小地图坐标偏移（供 HUD 编辑使用，不再是独立模块）
 */
package com.xiaohe66.mc.meteor.lotus;

import meteordevelopment.meteorclient.events.render.Render2DEvent;
import meteordevelopment.meteorclient.settings.Setting;

/**
 * Xaero 小地图偏移的<b>状态容器</b>（不是模块）。
 *
 * <p>偏移由「HUD 编辑」模块的 xaeroDx / xaeroDy 设置驱动，
 * 这里的静态字段只给 mixin 每帧读，避免 mixin 去拿模块实例。
 */
public final class XaeroMinimapOffset {

    public static volatile int offX = 0;
    public static volatile int offY = 0;

    // ---- mixin 回填的原始坐标 ----
    private static volatile int rawX = 0, rawY = 0, rawW = 0, rawH = 0;
    private static volatile int pendingW = 0;
    private static volatile long lastFrame = 0;

    private XaeroMinimapOffset() {
    }

    public static void recordX(int v) { rawX = v; }
    public static void recordY(int v) { rawY = v; lastFrame = System.currentTimeMillis(); }
    public static void recordW(int v) { rawW = v; }
    public static void recordH(int v) { rawH = v; }
    public static void noteSize(int w) { pendingW = w; }

    /** 放大版小地图不参与偏移 */
    public static boolean isNormalSize() { return pendingW >= 8 && pendingW <= 400; }

    /** 供 HUD 编辑每帧登记拖动框 */
    public static void tickDrag(Render2DEvent event, Object owner,
                                Setting<Integer> sx, Setting<Integer> sy,
                                boolean enabled) {
        offX = sx.get();
        offY = sy.get();
        if (!enabled) return;
        if (System.currentTimeMillis() - lastFrame > 500) return;
        if (rawW <= 0 || rawH <= 0) return;
        if (!isNormalSize()) return;

        // ★ sx/sy 存的是「相对小地图默认位置的偏移」，而 tick 的 x/y 是屏幕绝对坐标。
        //   直接把鼠标绝对坐标写回 sx/sy，小地图和框会同时跳位 → 用换算重载。
        HudDrag.tick(owner, rawX + offX, rawY + offY, rawW, rawH,
            () -> rawX + sx.get(),
            () -> rawY + sy.get(),
            v -> sx.set(v - rawX),
            v -> sy.set(v - rawY));
    }
}
