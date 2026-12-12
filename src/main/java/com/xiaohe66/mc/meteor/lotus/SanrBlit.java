package com.xiaohe66.mc.meteor.lotus;

import meteordevelopment.meteorclient.events.render.Render2DEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/**
 * 用「白色圆角贴图 + 顶点色调制」画圆角矩形。
 *
 * <p>为什么不用 {@code graphics.fill} 逐行内缩：fill 只能画整数矩形，
 * 圆角每一行都要内缩取整 → 放大后是**楼梯台阶**（用户报「圆角是楼梯状的」）。
 * 贴图里的 alpha 是 8bit，缩放采样天然抗锯齿，圆角永远是平滑的。
 *
 * <p>做法是 9 宫格：四角按贴图原尺寸贴（不变形），四边和中心拉伸。
 * 贴图本身是纯白 + alpha，颜色靠 {@code blit} 的 color 参数乘上去
 * （{@code RenderPipelines.GUI_TEXTURED} 那个 13 参重载）。
 *
 * <p>★ 13 参 blit 的参数顺序（javap 反编译确认）：
 * {@code (pipeline, id, x, y, u, v, w, h, uWidth, vHeight, texW, texH, color)}
 * —— u/v 是**像素**单位，uWidth/vHeight 是取用的像素宽高，texW/texH 是整张贴图尺寸。
 */
public final class SanrBlit {
    private static final int TEX_W = 512;
    private static final int TEX_H = 48;

    private static final Identifier R4 = tex("classic_bar_r4.png");
    private static final Identifier R8 = tex("classic_bar_r8.png");
    private static final Identifier R12 = tex("classic_bar_r12.png");
    private static final Identifier R24 = tex("classic_bar_r24.png");

    private SanrBlit() {
    }

    private static Identifier tex(String name) {
        return Identifier.fromNamespaceAndPath("sanr", "textures/gui/" + name);
    }

    /**
     * 画一个圆角矩形。
     *
     * @param radius 圆角半径（**当前绘制坐标空间**的逻辑像素）
     * @param color  ARGB（含 alpha）
     */
    public static void roundRect(Render2DEvent e, int x, int y, int w, int h, int radius, int color) {
        if (w <= 0 || h <= 0) return;
        if (((color >>> 24) & 0xFF) == 0) return;

        int r = Math.min(radius, Math.min(w, h) / 2);
        if (r <= 0) {
            e.graphics.fill(x, y, x + w, y + h, color);
            return;
        }

        // 选最接近的圆角贴图；c = 贴图里「角块」的边长（= 那个贴图的半径）
        Identifier id;
        int c;
        if (r <= 5) {
            id = R4;
            c = 4;
        }
        else if (r <= 9) {
            id = R8;
            c = 8;
        }
        else if (r <= 16) {
            id = R12;
            c = 12;
        }
        else {
            id = R24;
            c = 24;
        }

        // 矩形比两倍角块还小 → 整图拉伸（仍然是抗锯齿的）
        if (w < c * 2 || h < c * 2 || c * 2 >= TEX_H) {
            blit(e, id, x, y, w, h, 0, 0, TEX_W, TEX_H, color);
            return;
        }

        int mw = TEX_W - c * 2;    // 贴图中段宽
        int mh = TEX_H - c * 2;    // 贴图中段高

        // 四角（原尺寸，不变形）
        blit(e, id, x, y, c, c, 0, 0, c, c, color);
        blit(e, id, x + w - c, y, c, c, TEX_W - c, 0, c, c, color);
        blit(e, id, x, y + h - c, c, c, 0, TEX_H - c, c, c, color);
        blit(e, id, x + w - c, y + h - c, c, c, TEX_W - c, TEX_H - c, c, c, color);

        // 四边（单向拉伸）
        blit(e, id, x + c, y, w - c * 2, c, c, 0, mw, c, color);
        blit(e, id, x + c, y + h - c, w - c * 2, c, c, TEX_H - c, mw, c, color);
        blit(e, id, x, y + c, c, h - c * 2, 0, c, c, mh, color);
        blit(e, id, x + w - c, y + c, c, h - c * 2, TEX_W - c, c, c, mh, color);

        // 中心
        blit(e, id, x + c, y + c, w - c * 2, h - c * 2, c, c, mw, mh, color);
    }

    private static void blit(Render2DEvent e, Identifier id,
                             int x, int y, int w, int h,
                             int u, int v, int uw, int vh, int color) {
        if (w <= 0 || h <= 0 || uw <= 0 || vh <= 0) return;
        e.graphics.blit(RenderPipelines.GUI_TEXTURED, id,
            x, y, (float) u, (float) v,
            w, h, uw, vh, TEX_W, TEX_H,
            color);
    }
}
