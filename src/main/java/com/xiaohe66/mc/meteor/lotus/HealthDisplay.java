/*
 * sanr：血量显示（静态工具类，设置项在「显示」模块的「血量显示」组里）
 *
 * 2026-11-14 并入「显示」模块 —— 原来是个独立模块，用户要求合到一个入口里。
 * 设置、默认值（小数 2 位 / 0.7 号 / 1,87 / 绿）都是按他原来那套配置写的。
 *
 * ★ 性能（v1.5.20 再加一条）：
 *   1) 设置快照：label / decimals / fontSize / 颜色 / 界面隐藏 只在
 *      onChanged 或每 128 帧兜底重读；绘制路径只读普通字段。
 *      posX / posY 仍每帧读（HudDrag 会直接改它们）。
 *   2) 帧去重：用 event.graphics 的引用判定「同一帧重复投递」——
 *      26.2 每次 meteor$render2D 都会 new 一个 GuiGraphicsExtractor，
 *      跨帧引用必然不同，所以这一个比较既便宜又够用（不再取 nanoTime）。
 *   3) 文本 → FormattedCharSequence **缓存**：GuiGraphicsExtractor.text(Font, String, …)
 *      每次都会走 FormattedText.of + Language.getVisualOrder（bidi 重排 + 两个临时对象），
 *      血量的文本一秒才变几次，缓存后热路径只剩一次 text(序列) 调用。
 *   4) HudDrag.tick 按需：只在编辑模式 / 拖动中 / 框几何变化 / 首次时登记。
 *   5) 文本只在血量字符串真的变了才重建，宽度也跟着缓存。
 *
 *   ★ retained-mode：renderState 每帧 reset，所以每帧必须重新登记一次 text，
 *     这部分省不掉。
 */
package com.xiaohe66.mc.meteor.lotus;

import meteordevelopment.meteorclient.events.render.Render2DEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;

public final class HealthDisplay {

    /** 不用 static final 缓存实例：万一本类在 Minecraft 还没构造好时被加载，
     *  会永久拿到 null。getInstance() 只是一次静态字段读，JIT 会内联。 */
    private static Minecraft mc() {
        return Minecraft.getInstance();
    }

    /** HudDrag 的 owner：必须强引用持有，否则被 GC 掉就拖不动了 */
    private static final Object DRAG_KEY = new Object();

    // ---- 设置快照 ----
    private static boolean snapshotDirty = true;
    private static String snapLabel = "";
    private static int snapDecimals = 2;
    private static double snapScale = 1.0;
    private static int snapArgb = 0xFFFFFFFF;
    private static boolean snapHide = true;

    // ---- 文本 / 尺寸缓存 ----
    private static String cachedText = null;
    private static FormattedCharSequence cachedSeq = null;
    private static float cachedHealth = Float.NaN;
    private static double cachedScale = -1;
    private static int cachedWidth = -1;

    private static Object lastGraphics = null;
    private static int frameCounter = 0;

    /** 上次登记给 HudDrag 的命中框几何 */
    private static int lastBoxX = Integer.MIN_VALUE, lastBoxY = Integer.MIN_VALUE;
    private static int lastBoxW = -1, lastBoxH = -1;

    private HealthDisplay() {
    }

    /** 设置变了：下一帧重读快照 */
    public static void invalidate() {
        snapshotDirty = true;
    }

    /** 只在设置变化（或每 128 帧兜底）时读一次 Setting */
    private static void refreshSnapshot(HardcoreHearts h) {
        String lb = h.hLabel.get();
        snapLabel = (lb == null) ? "" : lb;
        int d = h.hDecimals.get();
        snapDecimals = Math.max(0, Math.min(2, d));
        snapScale = h.hFontSize.get();
        snapArgb = h.hTextColor.get().getPacked();
        snapHide = h.hHideInScreens.get();
        snapshotDirty = false;
        cachedText = null;      // 标签 / 小数位变了要重建文本
        cachedSeq = null;
        cachedWidth = -1;
    }

    /** 血量没变就复用上次的字符串与序列；格式化只在变化那一帧跑 */
    private static void buildText() {
        Minecraft mc = mc();
        float hp = (mc.player == null) ? 0f : mc.player.getHealth();
        if (cachedText != null && hp == cachedHealth) return;

        String num = switch (snapDecimals) {
            case 0 -> Integer.toString(Math.round(hp));
            case 2 -> String.format(java.util.Locale.ROOT, "%.2f", hp);
            default -> String.format(java.util.Locale.ROOT, "%.1f", hp);
        };
        cachedText = snapLabel + num;
        // ★ 序列跟文本一起重建：之后每帧直接 text(序列)，不再做 bidi 转换
        cachedSeq = Language.getInstance().getVisualOrder(FormattedText.of(cachedText));
        cachedHealth = hp;
        cachedWidth = -1;
    }

    /** 文字/字号没变就不重新测量（font.width 要逐字形遍历，中文尤其贵） */
    private static int textWidth(double scale) {
        if (cachedWidth >= 0 && scale == cachedScale) return cachedWidth;
        cachedWidth = Math.max(1,
            (int) Math.round(mc().font.width(cachedText) * (float) scale));
        cachedScale = scale;
        return cachedWidth;
    }

    /**
     * 命中框登记按需进行：
     * - 非编辑模式时 HudDrag 的点击命中不检查"新鲜度"，所以位置没变就不必重登记；
     * - 编辑模式要每帧登记（HudEditor 画黄框要求 isAlive）；
     * - 拖动中要每帧登记（tick 内部把鼠标位置写回 X/Y）。
     */
    private static void updateHitBox(HardcoreHearts h, int x, int y, int w, int hh) {
        boolean changed = x != lastBoxX || y != lastBoxY || w != lastBoxW || hh != lastBoxH;
        if (lastBoxW > 0 && !changed && !HudDrag.editMode && !HudDrag.isDragging(DRAG_KEY)) return;

        HudDrag.tick(DRAG_KEY, x, y, w, hh, h.hPosX, h.hPosY);
        lastBoxX = x;
        lastBoxY = y;
        lastBoxW = w;
        lastBoxH = hh;
    }

    /** 由「显示」模块每帧调用（模块那边已经判过 hEnabled） */
    public static void render(Render2DEvent event) {
        Minecraft mc = mc();
        if (mc.player == null || mc.font == null) return;

        // 同一帧重复投递：26.2 每次都 new 一个 GuiGraphicsExtractor，引用相同即重复
        Object gfx = event.graphics;
        if (gfx == lastGraphics) return;
        lastGraphics = gfx;

        HardcoreHearts h = HardcoreHearts.get();
        if (h == null) return;

        if (snapshotDirty || (++frameCounter & 127) == 0) refreshSnapshot(h);
        // 打开任何界面（背包/聊天/设置）时隐藏
        if (snapHide && mc.gui != null && mc.gui.screen() != null) return;

        buildText();
        if (cachedText.isEmpty()) return;

        int px = h.hPosX.get();     // 不缓存：HudDrag 会直接改这两个设置
        int py = h.hPosY.get();

        int tw = textWidth(snapScale);
        int th = Math.max(1, (int) Math.round(9 * snapScale));
        updateHitBox(h, px, py, tw, th);
        px = h.hPosX.get();         // 拖动可能刚改过坐标
        py = h.hPosY.get();

        if (snapScale == 1.0) {
            // 默认字号直接画，省掉矩阵 push/scale/pop
            event.graphics.text(mc.font, cachedSeq, px, py, snapArgb);
            return;
        }

        var pose = event.graphics.pose();
        pose.pushMatrix();
        pose.translate((float) px, (float) py);
        pose.scale((float) snapScale, (float) snapScale);
        event.graphics.text(mc.font, cachedSeq, 0, 0, snapArgb);
        pose.popMatrix();
    }
}
