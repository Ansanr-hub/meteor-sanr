/*
 * sanr：背包显示
 */
package com.xiaohe66.mc.meteor.lotus;

import meteordevelopment.meteorclient.events.render.Render2DEvent;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.ColorSetting;
import meteordevelopment.meteorclient.settings.DoubleSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuSampler;
import com.mojang.blaze3d.textures.GpuTextureView;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix3x2fStack;

/**
 * 「背包显示」模块 —— 在屏幕上列出背包里的物品（3D 图标）。
 *
 * <p>效果与 Meteor 内置的「Inventory」HUD 元素类似，但这里是<b>模块</b>形式：
 * 能在模块列表里开关、绑快捷键，位置和缩放都在设置里调。
 *
 * <h2>实现（26.2 的 HUD 绘制来自 GuiGraphicsExtractor）</h2>
 * <ul>
 *   <li>物品图标：{@code GuiGraphicsExtractor.item(ItemStack, x, y)} —— 16×16</li>
 *   <li>数量/耐久角标：{@code itemDecorations(Font, ItemStack, x, y)}</li>
 *   <li>缩放/位移：{@code graphics.pose()}（{@link Matrix3x2fStack}）
 *       → pushMatrix / translate / scale / popMatrix</li>
 * </ul>
 *
 * <h2>排列规则</h2>
 * 按「每行个数」自动换行。空槽默认隐藏 —— 也就是<b>只把有东西的格子紧凑排出来</b>，
 * 和截图里那种效果一致；关掉「隐藏空槽」则按原版格子位置排列。
 */
public class ItemDisplay extends Module {

    private static ItemDisplay INSTANCE;

    public static ItemDisplay get() {
        return INSTANCE;
    }

    /** 尺寸核对日志只打一次 */
    private static boolean DBG_LOGGED = false;

    public final SettingGroup sgLayout;
    public final SettingGroup sgContent;
    public final SettingGroup sgBackground;

    // ---------------------------------------------------------------- 布局

    public final Setting<Integer> posX = new IntSetting.Builder()
        .name("X 坐标")
        .description("物品栏左上角的屏幕 X 坐标（像素）。")
        .defaultValue(6)
        .range(-2000, 4000)
        .sliderRange(0, 800)
        .build();

    public final Setting<Integer> posY = new IntSetting.Builder()
        .name("Y 坐标")
        .description("物品栏左上角的屏幕 Y 坐标（像素）。")
        .defaultValue(6)
        .range(-2000, 4000)
        .sliderRange(0, 500)
        .build();

    public final Setting<Double> scale = new DoubleSetting.Builder()
        .name("缩放")
        .description("物品图标的大小倍数。1.0 = 原版 16×16。")
        .defaultValue(1.5)
        .range(0.5, 4.0)
        .sliderRange(0.5, 3.0)
        .build();

    public final Setting<Integer> columns = new IntSetting.Builder()
        .name("每行个数")
        .description("一行最多放几个物品，超出自动换行。")
        .defaultValue(9)
        .range(1, 18)
        .sliderRange(1, 12)
        .build();

    public final Setting<Integer> spacing = new IntSetting.Builder()
        .name("间距")
        .description("物品之间的空隙（缩放前的像素）。")
        .defaultValue(0)
        .range(0, 16)
        .sliderRange(0, 8)
        .build();

    // ---------------------------------------------------------------- 内容

    public final Setting<Boolean> showHotbar = new BoolSetting.Builder()
        .name("显示快捷栏")
        .description("包含快捷栏那 9 格。")
        .defaultValue(true)
        .build();

    public final Setting<Boolean> showMain = new BoolSetting.Builder()
        .name("显示主背包")
        .description("包含主背包那 27 格。")
        .defaultValue(true)
        .build();

    public final Setting<Boolean> hideEmpty = new BoolSetting.Builder()
        .name("隐藏空槽")
        .description("空格子不占位置，只把有东西的紧凑排在前面。")
        .defaultValue(true)
        .build();

    public final Setting<Boolean> showDecorations = new BoolSetting.Builder()
        .name("显示数量/耐久")
        .description("在图标角上画堆叠数量和耐久条。")
        .defaultValue(true)
        .build();

    // ---------------------------------------------------------------- 背景

    public final Setting<Boolean> background = new BoolSetting.Builder()
        .name("背景")
        .description("在物品栏后面画一块底色。")
        .defaultValue(false)
        .build();

    public final Setting<SettingColor> backgroundColor = new ColorSetting.Builder()
        .name("背景颜色")
        .description("背景的底色和透明度。")
        .defaultValue(new SettingColor(0, 0, 0, 120))
        .visible(background::get)
        .build();

    /** ★ 圆角半径（像素，0 = 直角） */
    public final Setting<Integer> cornerRadius = new IntSetting.Builder()
        .name("圆角")
        .description("背景四角的圆角半径（像素）。0 = 直角。\n"
            + "纯色 / 真毛玻璃模式均有效（真毛玻璃是按行裁贴纹理，真圆弧）。\n"
            + "视觉模拟模式暂未接入圆角。")
        .defaultValue(0)
        .range(0, 24)
        .sliderRange(0, 16)
        .visible(background::get)
        .build();

    /** 背景样式：关闭 / 视觉模拟 / 真毛玻璃 */
    public enum GlassMode {
        /** 纯色底 */
        OFF,
        /** 渐变 + 高光边（视觉模拟，零开销） */
        FAKE,
        /** 把身后的世界画面真正模糊后当背景（像素级毛玻璃） */
        REAL
    }

    public final Setting<GlassMode> glassMode = new meteordevelopment.meteorclient.settings.EnumSetting.Builder<GlassMode>()
        .name("液态玻璃")
        .description("关闭 = 纯色底；\n"
            + "视觉模拟 = 上亮下暗的渐变 + 顶部高光边（零开销）；\n"
            + "真毛玻璃 = 把身后的世界画面真正模糊掉再当背景。\n"
            + "（真毛玻璃每帧多一次全屏复制+模糊，轻微开销）")
        .defaultValue(GlassMode.OFF)
        .visible(background::get)
        .build();

    /**
     * 模糊强度 —— <b>暂时隐藏</b>。
     *
     * <p>原打算用「重复调用 PostChain.process」来加强模糊，但实测崩溃
     * （{@code Cannot wait on a fence for the current submit}，环形缓冲冲突）。
     * 加强模糊得换别的方式（比如改后处理的半径参数、或自己写多 pass 的
     * 后处理链），在那之前这个设置先藏起来，避免误导。
     */
    public final Setting<Integer> blurStrength = new IntSetting.Builder()
        .name("模糊强度")
        .description("（暂未生效）")
        .defaultValue(1)
        .range(1, 1)
        .visible(() -> false)
        .build();

    /** 供 GlassService 查询：是否需要真毛玻璃画面 */
    public boolean isRealGlass() {
        try {
            return this.background.get() && this.glassMode.get() == GlassMode.REAL;
        }
        catch (Throwable t) {
            return false;
        }
    }

    /** ★ 每格一个方框（像原版背包那样） */
    public final Setting<Boolean> showBorder = new BoolSetting.Builder()
        .name("显示边框")
        .description("给每个物品格子画一个方框。")
        .defaultValue(false)
        .build();

    public final Setting<SettingColor> borderColor = new ColorSetting.Builder()
        .name("边框颜色")
        .description("格子方框的颜色和透明度。")
        .defaultValue(new SettingColor(255, 255, 255, 90))
        .visible(showBorder::get)
        .build();

    public ItemDisplay() {
        super(Sanr.SANR, "背包显示", "在屏幕上列出背包里的物品。");

        INSTANCE = this;

        sgLayout = this.settings.createGroup("布局");
        sgLayout.add((Setting) posX);
        sgLayout.add((Setting) posY);
        sgLayout.add((Setting) scale);
        sgLayout.add((Setting) columns);
        sgLayout.add((Setting) spacing);

        sgContent = this.settings.createGroup("内容");
        sgContent.add((Setting) showHotbar);
        sgContent.add((Setting) showMain);
        sgContent.add((Setting) hideEmpty);
        sgContent.add((Setting) showDecorations);

        sgBackground = this.settings.createGroup("背景");
        sgBackground.add((Setting) background);
        sgBackground.add((Setting) cornerRadius);
        sgBackground.add((Setting) backgroundColor);
        sgBackground.add((Setting) glassMode);
        sgBackground.add((Setting) blurStrength);
        sgBackground.add((Setting) showBorder);
        sgBackground.add((Setting) borderColor);
    }

    @EventHandler
    private void onRender2D(Render2DEvent event) {
        if (mc.player == null) return;

        Inventory inv = mc.player.getInventory();
        float sc = this.scale.get().floatValue();
        int cols = Math.max(1, this.columns.get());
        int x0 = this.posX.get();
        int y0 = this.posY.get();

        // ★ 用【整数网格】排版 —— 关键修复。
        //
        //   之前是每格各自算 float 坐标再 Math.round，格子尺寸又单独取整，
        //   两个取整基准不一致 → 缩放不是整数倍时误差逐格累积，
        //   表现为「部分方框错位、互相重叠」。
        //   改成先算出一个整数步长，所有位置都由它相乘得到 ——
        //   相邻格严格相差一个步长，永远不会错位。
        int istep = Math.max(1, (int) Math.round((16.0 + this.spacing.get()) * sc));

        // ---- 先算需要画多少格，好画背景 ----
        int count = 0;
        int total = 0;
        for (int i = 0; i < 36; i++) {
            if (!shouldShow(i)) continue;
            total++;
            if (!this.hideEmpty.get() || !inv.getItem(i).isEmpty()) count++;
        }
        if (count == 0) return;

        int rows = (count + cols - 1) / cols;

        // ---- 背景 ----
        if (this.background.get()) {
            Color bg = this.backgroundColor.get();
            int bw = Math.min(cols, count) * istep + 2;
            int bh = rows * istep + 2;
            int bx0 = x0 - 1;
            int by0 = y0 - 1;

            GlassMode mode = this.glassMode.get();

            if (mode == GlassMode.REAL) {
                // ---- 真毛玻璃：用 GlassService 抓取+模糊好的画面 ----
                GpuTextureView tex = GlassService.blurredTexture();
                // ★ UV 的基准必须是【GUI 逻辑分辨率】，不是抓取纹理的物理尺寸！
                //   抓的是 1920x1079（物理像素），而这里的 bx0/bw 是 GUI 逻辑坐标
                //   （受 GUI Scale 影响，可能是 854x480）—— 两者要按比例换算，
                //   否则取样位置会整体偏移（实测表现：背景显示成灰白的边缘像素）。
                int sw = event.screenWidth;
                int sh = event.screenHeight;
                if (tex != null && sw > 0 && sh > 0) {
                    try {
                        // 诊断：确认「GUI 逻辑尺寸」与「抓取纹理尺寸」的关系（只打一次）
                        if (!DBG_LOGGED) {
                            DBG_LOGGED = true;
                            System.out.println("[sanr 背景] REAL 尺寸核对："
                                + "GUI逻辑=" + sw + "x" + sh
                                + " 抓取纹理=" + GlassService.width() + "x" + GlassService.height()
                                + " 背景框=(" + bx0 + "," + by0 + ")-(" + (bx0 + bw) + "," + (by0 + bh) + ")");
                        }
                        GpuSampler sampler = RenderSystem.getSamplerCache()
                            .getClampToEdge(FilterMode.LINEAR);
                        int rx1 = bx0 + bw;
                        int ry1 = by0 + bh;
                        // ★ blit 的参数语义（从 BlitRenderState 的字段顺序读出）：
                        //   坐标是 (x0, y0, x1, y1) —— 结束坐标，不是宽高；
                        //   UV 的顺序是 (u0, u1, v0, v1) —— u1 在 v0 前面。
                        float u0 = clamp01((float) bx0 / sw);
                        float u1 = clamp01((float) rx1 / sw);
                        // ★ V 必须翻转！framebuffer 纹理的原点在【左下】，
                        //   而 GUI 坐标的 y 向下增长 —— 不翻转画面就会上下颠倒
                        //   （实测用户反馈"怎么是反过来的"）。
                        float v0 = 1f - clamp01((float) ry1 / sh);
                        float v1 = 1f - clamp01((float) by0 / sh);
                        int rad = this.cornerRadius.get();
                        if (rad <= 0) {
                            event.graphics.blit(tex, sampler, bx0, by0, rx1, ry1, u0, u1, v0, v1);
                        }
                        else {
                            // ---- 圆角化：只对上下圆角区逐行 blit，中间一次过 ----
                            //
                            //   blit 没有裁剪参数，但每行可以单独 blit 一行（带自己的 uv）——
                            //   行宽按圆弧方程算，拼出来就是圆角，而且是"真裁剪纹理"，
                            //   不像 fill 拼色块那样只能做纯色底。
                            //   开销：2×半径 + 1 次 blit（半径 8 → 17 次），可接受。
                            blitRoundRect(event, tex, sampler, sw, sh,
                                bx0, by0, rx1, ry1, rad);
                        }

                        // ★ 光有模糊还不够「液态」——再叠一层光学特征：
                        //   顶部高光、底部暗边、左右侧反光（和视觉模拟版同一套，
                        //   但罩色更淡，免得压掉底下的模糊画面）。
                        drawGlassOverlay(event, bx0, by0, bw, bh, bg, this.cornerRadius.get());
                    }
                    catch (Throwable t) {
                        drawGlass(event, bx0, by0, bw, bh, bg);   // 兜底回视觉模拟
                    }
                }
                else {
                    // 画面还没准备好（比如刚开的那一帧）→ 先用视觉模拟顶着
                    drawGlass(event, bx0, by0, bw, bh, bg);
                }
            }
            else if (mode == GlassMode.FAKE) {
                drawGlass(event, bx0, by0, bw, bh, bg);
            }
            else {
                int r = this.cornerRadius.get();
                if (r > 0) {
                    fillRoundRect(event, bx0, by0, bw, bh, r, bg.getPacked());
                }
                else {
                    event.graphics.pose().pushMatrix();
                    event.graphics.pose().translate(x0 - 1, y0 - 1);
                    fillRect(event, 0, 0, bw, bh, bg);
                    event.graphics.pose().popMatrix();
                }
            }
        }

        // ---- 物品 ----
        int drawn = 0;
        for (int i = 0; i < 36; i++) {
            if (!shouldShow(i)) continue;

            ItemStack stack = inv.getItem(i);
            if (stack.isEmpty()) {
                if (this.hideEmpty.get()) continue;
                // 不隐藏空槽时也要占位（跳过绘制，但序号前进）
                drawn++;
                continue;
            }

            int col = drawn % cols;
            int row = drawn / cols;
            drawn++;

            int bx = x0 + col * istep;
            int by = y0 + row * istep;

            // ---- 每格边框（画在物品之前，免得盖住图标）----
            //
            // ★ 不用 GuiGraphicsExtractor.outline() —— 实测它的参数含义
            //   和 fill 不一致，画出来是一个细长竖条（截图为证）。
            //   改用 4 条 fill 拼方框：fill(x1,y1,x2,y2,color) 已经用在背景上，
            //   参数语义明确、行为可预测。
            if (this.showBorder.get()) {
                // 方框占满一个格子（istep），再向内缩 1px ——
                // 这样相邻格子的框之间留出细缝，不会两条边线糊成一条。
                int pad = 1;
                int x1 = bx + pad;
                int y1 = by + pad;
                int x2 = bx + istep - pad;
                int y2 = by + istep - pad;
                int t = Math.max(1, Math.round(sc));      // 线宽跟着缩放
                int bc = this.borderColor.get().getPacked();
                if (x2 > x1 && y2 > y1) {
                    try {
                        event.graphics.fill(x1, y1, x2, y1 + t, bc);          // 上
                        event.graphics.fill(x1, y2 - t, x2, y2, bc);          // 下
                        event.graphics.fill(x1, y1, x1 + t, y2, bc);          // 左
                        event.graphics.fill(x2 - t, y1, x2, y2, bc);          // 右
                    }
                    catch (Throwable ignored) {
                    }
                }
            }

            Matrix3x2fStack pose = event.graphics.pose();
            pose.pushMatrix();
            pose.translate((float) bx, (float) by);
            pose.scale(sc, sc);

            try {
                event.graphics.item(stack, 0, 0);
                if (this.showDecorations.get() && mc.font != null) {
                    event.graphics.itemDecorations(mc.font, stack, 0, 0);
                }
            }
            catch (Throwable ignored) {
            }

            pose.popMatrix();
        }
    }

    /** 该格子是否属于用户选择要显示的范围（快捷栏 0-8 / 主背包 9-35）。 */
    private boolean shouldShow(int slot) {
        if (slot < 9) return this.showHotbar.get();
        return this.showMain.get();
    }

    /**
     * 在「真毛玻璃」的模糊画面之上，叠加液态玻璃的光学特征。
     *
     * <p>模糊本身只给出"磨砂"的观感；玻璃的"液体感"来自边缘的高光与折射。
     * 这里用一个很淡的色调罩 + 顶部高光 + 底部暗边 + 左右侧反光来补齐，
     * 罩色刻意压得很淡，避免把底下的模糊画面盖掉。
     */
    private static void drawGlassOverlay(Render2DEvent event, int x, int y, int w, int h,
                                         Color c, int radius) {
        int x2 = x + w;
        int y2 = y + h;
        try {
            int r = Math.min(radius, Math.min(w / 2, h / 2));

            // 极淡的色调罩（让模糊画面偏冷一点，更有玻璃感）
            int tint = argb(28, clamp255((int) (c.r * 0.6)),
                clamp255((int) (c.g * 0.7)), clamp255((int) (c.b * 0.9)));
            if (r > 0) {
                fillRoundRect(event, x, y, w, h, r, tint);
            }
            else {
                event.graphics.fill(x, y, x2, y2, tint);
            }

            // 顶部高光（圆角时向内缩半径，避免溢出到角外）
            int hl = argb(110, 255, 255, 255);
            event.graphics.fill(x + 1 + r, y + 1, x2 - 1 - r, y + 3, hl);

            // 底部暗边
            int dk = argb(90, 0, 0, 0);
            event.graphics.fill(x + 1 + r, y2 - 3, x2 - 1 - r, y2 - 1, dk);

            // 左右侧壁反光
            int side = argb(45, 255, 255, 255);
            if (w > 8 && h > 8) {
                event.graphics.fill(x + 1, y + 3 + r, x + 2, y2 - 3 - r, side);
                event.graphics.fill(x2 - 2, y + 3 + r, x2 - 1, y2 - 3 - r, side);
            }
        }
        catch (Throwable ignored) {
        }
    }

    /**
     * 圆角化地贴一张纹理：中间一次 blit，上下圆角区逐行 blit。
     *
     * <p>blit 本身没有裁剪参数，但"每行单独 blit"时给出该行的窄矩形和对应 uv，
     * 效果就等同于把纹理裁成圆角。行宽由圆弧方程决定，是真圆弧而非色块。
     */
    private static void blitRoundRect(Render2DEvent event, GpuTextureView tex,
                                      GpuSampler sampler, int sw, int sh,
                                      int x0, int y0, int x1, int y1, int radius) {
        int w = x1 - x0;
        int h = y1 - y0;
        if (w <= 0 || h <= 0) return;

        final int r = Math.min(radius, Math.min(w / 2, h / 2));
        if (r <= 0) {
            blitPart(event, tex, sampler, sw, sh, x0, y0, x1, y1);
            return;
        }

        // 中间主体（一次搞定）
        if (h - 2 * r > 0) {
            blitPart(event, tex, sampler, sw, sh, x0, y0 + r, x1, y1 - r);
        }

        // ★ 上下圆角区：把 pose 放大 K 倍再逐行贴。
        //
        //   为什么：逐行贴的台阶粒度受"整数坐标"限制 —— 最小就是 1 个 GUI
        //   逻辑像素，而 GUI Scale 会把它放大成好几个物理像素，看着就是明显
        //   锯齿（用户反馈"不圆"）。
        //
        //   关键：pose 放大后，blit 的绘制坐标单位变成 1/K 逻辑像素 ——
        //   于是同一段圆弧可以用 K 倍密的行去逼近，台阶细到 1/K 逻辑像素。
        //   ★ 绘制坐标给【放大空间】的整数，uv 给【连续屏幕坐标】算的比例，
        //     两者各司其职（早先写反过：把屏幕坐标取整后又乘回去，等于白干）。
        final int K = 4;
        final int rk = r * K;
        final int wk = w * K;
        final int hk = h * K;

        Matrix3x2fStack pose = event.graphics.pose();
        pose.pushMatrix();
        pose.translate((float) x0, (float) y0);
        pose.scale((float) K, (float) K);

        for (int i = 0; i < rk; i++) {
            int dy = rk - 1 - i;
            long sq = (long) rk * rk - (long) dy * dy;
            int dx = (int) Math.round(rk - Math.sqrt((double) sq));

            // 绘制坐标（放大空间）
            int dxL = dx;
            int dxR = wk - dx;
            int dyTop0 = i;
            int dyTop1 = i + 1;
            int dyBot0 = hk - i - 1;
            int dyBot1 = hk - i;

            // 对应的屏幕坐标（连续小数；用于 uv）
            float sL = x0 + (float) dx / K;
            float sR = x1 - (float) dx / K;
            float sTop0 = y0 + (float) i / K;
            float sTop1 = y0 + (float) (i + 1) / K;
            float sBot0 = y1 - (float) (i + 1) / K;
            float sBot1 = y1 - (float) i / K;

            float uL = clamp01(sL / sw);
            float uR = clamp01(sR / sw);

            // 上圆弧
            event.graphics.blit(tex, sampler, dxL, dyTop0, dxR, dyTop1,
                uL, uR, 1f - clamp01(sTop1 / sh), 1f - clamp01(sTop0 / sh));
            // 下圆弧
            event.graphics.blit(tex, sampler, dxL, dyBot0, dxR, dyBot1,
                uL, uR, 1f - clamp01(sBot1 / sh), 1f - clamp01(sBot0 / sh));
        }

        pose.popMatrix();
    }

    private static float clamp01(float v) {
        return v < 0f ? 0f : (v > 1f ? 1f : v);
    }

    private static int clamp255(int v) {
        return v < 0 ? 0 : (v > 255 ? 255 : v);
    }

    /** 画一个纯色矩形（用 pose 变换后的坐标）。 */
    private static void fillRect(Render2DEvent event, float x, float y,
                                 float w, float h, Color color) {
        try {
            event.graphics.fill((int) x, (int) y, (int) (x + w), (int) (y + h), color.getPacked());
        }
        catch (Throwable t) {
            // 兜底：26.2 的方法名若有差异，不影响物品绘制
            System.out.println("[sanr 背包] 画背景失败: " + t);
        }
    }
}