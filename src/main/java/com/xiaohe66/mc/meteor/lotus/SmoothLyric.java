/*
 * sanr：平滑歌词字体（TrueType → GPU 纹理缓存）
 *
 * ★ 为什么需要它：
 *   Minecraft 的 mc.font 是 16×16 位图字，放大后一格一格。系统里的
 *   msyh.ttc（微软雅黑）是 TrueType 矢量字，渲染出来是平滑的。
 *
 * ★ 帧数最高的做法：
 *   Java2D 渲染很慢（一次几毫秒），所以**绝不能每帧渲染**。
 *   这里只在「文本/字号/颜色」变化时渲染一次并上传 GPU，
 *   之后每帧调用方只做一次 blit（零 CPU 渲染开销）。
 *   歌词一秒才换几行，所以实际每秒只渲染几次。
 *
 * ★ 生命周期：
 *   - 缓存上限 12 张（歌词最多 8 行 + 逐字高亮的几个变体）
 *   - 超限时关掉最久没用的纹理（GpuTexture.close）
 *   - 字体加载失败自动返回 null，调用方回退 mc.font（不影响歌词显示）
 */
package com.xiaohe66.mc.meteor.lotus;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuSampler;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.textures.AddressMode;
import com.mojang.blaze3d.textures.FilterMode;
import net.minecraft.client.Minecraft;

import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.LinkedHashMap;
import java.util.Map;

public final class SmoothLyric {

    private SmoothLyric() {
    }

    /** 一个渲染好的歌词纹理 */
    public static final class Text {
        public final GpuTexture texture;
        public final GpuTextureView view;
        public final int width;          // 纹理像素宽（物理像素）
        public final int height;         // 纹理像素高
        /**
         * ★ 让「字形」正好 8 逻辑像素高（= 原版中文字形高）时，纹理该画多高。
         * 纹理里 ascent 只占 h 的一部分（剩下是 descent），直接按 h 画会矮一截。
         */
        public final int drawLogicalH;
        /** 像素的绘制逻辑宽（= drawLogicalH × 纹理宽高比），预先算好省每帧浮点除法 */
        public final int drawLogicalW;
        public long lastUsedNs;

        // ★ 热路径零分配：记住源字符串引用/字号/颜色，命中时只做 == 和数值比较，
        //   不需要每帧拼 key 字符串（原实现每帧 new 1~2 个 String）。
        final String srcText;
        final int srcScale100;
        final int srcArgb;
        final int srcSpacing;

        Text(GpuTexture t, GpuTextureView v, int w, int h,
             int dLH, String text, int scale100, int argb, int spacing) {
            this.texture = t;
            this.view = v;
            this.width = w;
            this.height = h;
            this.drawLogicalH = Math.max(1, dLH);
            this.drawLogicalW = Math.max(1,
                Math.round(this.drawLogicalH * (float) this.width / Math.max(1, this.height)));
            this.srcText = text;
            this.srcScale100 = scale100;
            this.srcArgb = argb;
            this.srcSpacing = spacing;
            this.lastUsedNs = System.nanoTime();
        }

        boolean matches(String text, int scale100, int argb, int spacing) {
            return this.srcText == text && this.srcScale100 == scale100
                && this.srcArgb == argb && this.srcSpacing == spacing;
        }

        public void close() {
            try {
                view.close();
            }
            catch (Throwable ignored) {
            }
            try {
                texture.close();
            }
            catch (Throwable ignored) {
            }
        }
    }

    private static final int MAX_CACHE = 20;
    /**
     * 纹理最大宽度（物理像素）。一整段无换行的超长歌词会算出几万像素宽，
     * 超过 GPU 上限后 createTexture 会失败 → 静默回退原版字。
     * 提前拦下来，行为更可预期（这类文本本来就该用原版字）。
     */
    private static final int MAX_TEX_WIDTH = 8192;
    private static final LinkedHashMap<String, Text> CACHE = new LinkedHashMap<>(16, 0.75f, false);

    /** 系统字体：优先微软雅黑，其次黑体/宋体，再不行用 Java 默认 */
    private static volatile Font font = null;
    private static volatile boolean fontTried = false;
    /** ★ 渲染失败一次就永久停用：绝不允许「每帧重试」再发生（上次就是这么把内存吃干的） */
    private static volatile boolean broken = false;
    /**
     * ★ 每帧新建纹理的预算：多行歌词同时首次出现时，一帧内连做 8 次
     *   Java2D 渲染（每次 5~10ms）会明显掉帧。限制每帧只做 1 张，
     *   本帧超预算的行返回 null（那一帧先用原版字），下一帧再转平滑，
     *   视觉上 0.1 秒内全部完成，几乎无感。
     */
    /**
     * ★ 每帧最多新建 2 张：逐字高亮一帧要「未唱色」+「已唱色」两张，
     *   只给 1 张时第二张永远拿不到 → 逐字失效、回退原版字（看着更大更粗）。
     */
    private static final int BUDGET_PER_FRAME = 2;
    private static int frameBudget = BUDGET_PER_FRAME;

    /** 上次渲染用的 GUI 缩放（纹理按 physScale 渲染，缩放一变旧纹理分辨率就不匹配） */
    private static float lastGuiScale = -1f;

    /** 每帧调一次（由渲染线程）：重置新建预算 + GUI 缩放变化时清缓存 */
    public static void beginFrame() {
        if (frameBudget <= 0) frameBudget = BUDGET_PER_FRAME;
        try {
            float gui = net.minecraft.client.Minecraft.getInstance()
                .getWindow().getGuiScale();
            if (lastGuiScale < 0f) {
                lastGuiScale = gui;
            }
            else if (Math.abs(gui - lastGuiScale) > 0.5f) {
                lastGuiScale = gui;
                // ★ 缩放变了：缓存纹理是按旧缩放渲染的，继续用会模糊 —— 清掉重建
                clear();
            }
        }
        catch (Throwable ignored) {
        }
    }

    private static volatile GpuSampler sampler = null;

    /**
     * ★ 上一次命中的纹理。歌词同一句会连续几十帧命中同一项，
     *   先比它就能跳过 20 项遍历（每行每帧省 19 次比较）。
     */
    private static Text lastHit = null;

    /** 加载 TrueType 字体（只做一次，失败就永久回退） */
    private static Font font() {
        if (fontTried) return font;
        fontTried = true;
        String[] candidates = {
            "C:/Windows/Fonts/msyh.ttc",
            "C:/Windows/Fonts/msyhbd.ttc",
            "C:/Windows/Fonts/simhei.ttf",
            "C:/Windows/Fonts/simsun.ttc"
        };
        for (String p : candidates) {
            try {
                File f = new File(p);
                if (!f.isFile()) continue;
                font = Font.createFont(Font.TRUETYPE_FONT, f);
                diag("字体加载成功: " + p + " family=" + font.getFamily());
                return font;
            }
            catch (Throwable t) {
                diag("字体加载失败 " + p + ": " + t);
            }
        }
        diag("没有可用字体，回退原版");
        return null;
    }

    /** 缓存 key：文本 + 字号 + 颜色（逐字高亮时同一句会有多个颜色变体） */
    private static String key(String text, float scale, int argb, int spacing) {
        return text + '\u0000' + Math.round(scale * 100) + '\u0000' + argb
            + '\u0000' + spacing;
    }

    /**
     * 取一句歌词的平滑纹理。返回 null = 不可用（字体加载失败 / 渲染异常），
     * 调用方应回退到 mc.font。
     */

    /** ★ 独立日志文件：PCL 不捕获 stdout，排查必须落到文件（参考 HudEditor 的写法） */
    public static void diag(String line) {
        System.out.println("[sanr 平滑歌词] " + line);
        try {
            java.io.File dir = net.minecraft.client.Minecraft.getInstance().gameDirectory;
            if (dir == null) return;
            try (java.io.FileWriter w = new java.io.FileWriter(
                    new java.io.File(dir, "sanr-smoothfont.log"), true)) {
                w.write(java.time.LocalDateTime.now() + " " + line + "\n");
            }
        }
        catch (Throwable ignored) {
        }
    }

    public static Text get(String text, float scale, int argb, int spacing) {
        if (broken) return null;
        if (text == null || text.isEmpty()) return null;
        if (font() == null) return null;

        int s100 = Math.round(scale * 100);
        Text fast = lastHit;
        if (fast != null && fast.matches(text, s100, argb, spacing)) {
            fast.lastUsedNs = System.nanoTime();
            return fast;
        }
        // ★ 快路径：引用比较，零分配（歌词字符串跨帧稳定，必命中）
        synchronized (CACHE) {
            for (Text t : CACHE.values()) {
                if (t.matches(text, s100, argb, spacing)) {
                    t.lastUsedNs = System.nanoTime();
                    lastHit = t;
                    return t;
                }
            }
        }

        if (frameBudget <= 0) return null;      // 本帧预算用完，下一帧再建
        frameBudget--;

        String k = key(text, scale, argb, spacing);
        Text made = render(text, scale, argb, s100, spacing);
        if (made == null) return null;

        synchronized (CACHE) {
            // 双重检查：并发时另一个线程可能已经渲染了同一句
            Text hit = CACHE.get(k);
            if (hit != null) {
                made.close();
                return hit;
            }
            CACHE.put(k, made);
            lastHit = made;
            while (CACHE.size() > MAX_CACHE) {
                String oldest = null;
                long oldestT = Long.MAX_VALUE;
                for (Map.Entry<String, Text> e : CACHE.entrySet()) {
                    if (e.getValue().lastUsedNs < oldestT) {
                        oldestT = e.getValue().lastUsedNs;
                        oldest = e.getKey();
                    }
                }
                if (oldest == null) break;
                Text drop = CACHE.remove(oldest);
                if (drop != null) {
                    if (drop == lastHit) lastHit = null;
                    drop.close();
                }
            }
        }
        return made;
    }

    /** Java2D 渲染 → NativeImage → GpuTexture（只在缓存未命中时调用） */
    private static Text render(String text, float scale, int argb, int s100, int spacing) {
        try {
            float physScale = physScale(scale);
            int fontPx = fontPx(physScale);
            Font f = font().deriveFont(Font.PLAIN, (float) fontPx);
            BufferedImage img = paint(text, f, argb, spacing, physScale);
            if (img == null) return null;
            return upload(img, text, s100, argb, physScale, ascentOf(f), spacing);
        }
        catch (Throwable t) {
            broken = true;               // ★ 一次失败就永久停用，防止每帧重试泄漏
            diag("渲染失败，已永久停用并回退原版字体: " + t);
            return null;
        }
    }

    /**
     * 物理缩放 = 歌词缩放 × GUI 缩放。
     * GUI 坐标最终要乘 guiScale（1080p 下通常是 4），而 pose.scale(sc) 再乘歌词缩放，
     * 纹理按这个倍数渲染、绘制时再除回去，才能物理 1:1 采样（清晰不糊）。
     */
    private static float physScale(float scale) {
        float gui = 1f;
        try {
            gui = net.minecraft.client.Minecraft.getInstance().getWindow().getGuiScale();
        }
        catch (Throwable ignored) {
        }
        if (gui < 1f) gui = 1f;
        return Math.max(0.01f, scale * gui);
    }

    /**
     * 两遍定字号：先按 9×phys 渲染量出 ascent，再按
     * 「让 ascent == 原版中文字形高（8 逻辑像素 × phys）」反推字号。
     * 原版中文像素字实测 38px @ phys=4.8 → 7.9 逻辑，取 8。
     */
    private static int fontPx(float physScale) {
        int pxTry = Math.max(8, Math.round(9f * physScale));
        Font fTry = font().deriveFont(Font.PLAIN, (float) pxTry);
        BufferedImage probe = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
        Graphics2D pg = probe.createGraphics();
        pg.setFont(fTry);
        int ascTry = pg.getFontMetrics().getAscent();
        pg.dispose();
        if (ascTry <= 0) return pxTry;
        float targetAsc = 8f * physScale;
        return Math.max(8, Math.round(pxTry * targetAsc / ascTry));
    }

    /** 用 Java2D 把整句画到 ARGB 图（超宽返回 null，交给调用方回退原版字） */
    private static BufferedImage paint(String text, Font f, int argb,
                                       int spacing, float physScale) {
        BufferedImage probe = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
        Graphics2D pg = probe.createGraphics();
        pg.setFont(f);
        FontMetrics fm = pg.getFontMetrics();
        // ★ 字间距：spacing 是逻辑像素，渲染时要乘物理缩放
        final int gapPx = Math.round(spacing * physScale);
        int w;
        if (gapPx == 0) {
            w = Math.max(1, fm.stringWidth(text) + 4);
        }
        else {
            int pen = 0;
            for (int ci = 0; ci < text.length(); ci++) {
                pen += fm.charWidth(text.charAt(ci)) + gapPx;
            }
            w = Math.max(1, pen + 4);
        }
        if (w > MAX_TEX_WIDTH) {
            pg.dispose();
            return null;                        // 超宽：回退原版字（有兜底，不会崩）
        }
        // 纹理高 = ascent + descent（不含 leading）。
        //   · 裁到 ascent+2 → 中文字形下伸部分被切（「悉」「温」的底）
        //   · 固定 9×phys 且基线放 7×phys → 雅黑 ascent 会顶出上沿
        int baseline = Math.max(1, fm.getAscent());
        // ★ 高度 = ascent + descent（完整行高，与句子内容无关）：
        //   · asc+3 盖不住中文字形的下伸笔画 → 底部被切
        //   · 只有 asc 更会切
        //   绘制高由 upload 按 8×bh/ascent 折算，所以带 descent 也不会把字形压小。
        int h = Math.max(1, fm.getAscent() + fm.getDescent());
        pg.dispose();

        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setFont(f);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
            RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_ALPHA_INTERPOLATION,
            RenderingHints.VALUE_ALPHA_INTERPOLATION_QUALITY);
        g.setColor(new java.awt.Color(
            (argb >>> 16) & 0xFF, (argb >>> 8) & 0xFF, argb & 0xFF, (argb >>> 24) & 0xFF));
        if (gapPx == 0) {
            g.drawString(text, 2, baseline);
        }
        else {
            // ★ 逐字绘制：每个字后额外拉开 gapPx 物理像素
            int pen = 2;
            for (int ci = 0; ci < text.length(); ci++) {
                g.drawString(text.substring(ci, ci + 1), pen, baseline);
                pen += fm.charWidth(text.charAt(ci)) + gapPx;
            }
        }
        g.dispose();
        return img;
    }

    /**
     * 裁到字形实际范围（去掉四周留白）+ 转 RGBA + 上传纹理。
     *
     * <p>不裁的话纹理底部带着 descent 留白，按比例放大后正好压住进度条。
     * <p>★ 2026-11-16 崩溃根因：漏了 USAGE_COPY_DST → writeToTexture 抛异常，
     * 而异常在 ni.close() 之前 → 每次失败泄漏一块 NativeImage 原生内存，
     * 缓存因渲染失败永不命中 → 每帧重试 → 6.7 万次 → 系统内存耗尽。
     * 现在 try-with-resources 保证 ni 一定释放，tex 也在异常时 close。
     */
    /** 取字体 ascent（用于把纹理高折算成绘制高） */
    private static int ascentOf(Font f) {
        BufferedImage p = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = p.createGraphics();
        g.setFont(f);
        int a = g.getFontMetrics().getAscent();
        g.dispose();
        return Math.max(1, a);
    }

    private static Text upload(BufferedImage img, String text, int s100, int argb,
                              float physScale, int fontAscent, int spacing) {
        final int w = img.getWidth();
        final int h = img.getHeight();
        // 一次批量取全部像素（逐像素 getRGB 会走 2.5 万次 JNI）
        final int[] px = img.getRGB(0, 0, w, h, null, 0, w);

        // ★★ 裁到字形实际边界（上下左右都裁）：
        //   · 不裁上下 → 字形在纹理里偏下，绘制后整体下移压住进度条
        //   · 裁了 → 纹理顶部就是字形顶部，sy 对齐原版
        //   绘制高固定 8 逻辑（见下），所以不会因 bbox 不同而忽大忽小。
        int minX = w, minY = h, maxX = -1, maxY = -1;
        for (int yy = 0; yy < h; yy++) {
            int row = yy * w;
            for (int xx = 0; xx < w; xx++) {
                if (((px[row + xx] >>> 24) & 0xFF) > 4) {
                    if (xx < minX) minX = xx;
                    if (xx > maxX) maxX = xx;
                    if (yy < minY) minY = yy;
                    if (yy > maxY) maxY = yy;
                }
            }
        }
        if (maxX < minX || maxY < minY) return null;      // 全透明 = 没画出字
        final int bw = maxX - minX + 1;
        final int bh = maxY - minY + 1;
        final int bx = minX;
        final int by = minY;

        GpuTexture tex = null;
        try (NativeImage ni = new NativeImage(bw, bh, false)) {
            long addr = ni.getPointer();
            if (addr == 0) return null;
            java.nio.ByteBuffer dst = org.lwjgl.system.MemoryUtil.memByteBuffer(addr, bw * bh * 4);
            for (int y = 0; y < bh; y++) {
                int dstOff = y * bw * 4;
                int srcRow = (by + y) * w + bx;
                for (int x = 0; x < bw; x++) {
                    int argbPix = px[srcRow + x];                          // 0xAARRGGBB
                    dst.put(dstOff, (byte) ((argbPix >>> 16) & 0xFF));     // R
                    dst.put(dstOff + 1, (byte) ((argbPix >>> 8) & 0xFF));  // G
                    dst.put(dstOff + 2, (byte) (argbPix & 0xFF));          // B
                    dst.put(dstOff + 3, (byte) ((argbPix >>> 24) & 0xFF)); // A
                    dstOff += 4;
                }
            }

            tex = RenderSystem.getDevice().createTexture(
                "sanr 平滑歌词",
                GpuTexture.USAGE_TEXTURE_BINDING | GpuTexture.USAGE_COPY_DST,
                com.mojang.blaze3d.GpuFormat.RGBA8_UNORM, bw, bh, 1, 1);
            RenderSystem.getDevice().createCommandEncoder().writeToTexture(tex, ni);

            GpuTextureView view = RenderSystem.getDevice().createTextureView(tex);
            // ★★ 绘制高 = 8 × 纹理高 / ascent。
            //   纹理高固定为 ascent+3（与内容无关），所以这个值对所有句子**完全一致**
            //   → 不会忽大忽小；同时保证字形显示高度正好 8 逻辑像素（原版 7.92）。
            // ★ 绘制高固定 8 逻辑像素（物理 8×4.8 = 38.4px，原版实测 38px）。
            //   · 纹理已裁到字形紧贴 → 顶部对齐 sy，底部 = sy+8，不压进度条
            //   · 固定值 → 所有句子字高完全一致，不会忽大忽小
            //   （"一二三"这类字形本身矮的句子会被轻微拉伸，和 MC 位图字统一行高一致）
            int dLH = 8;
            return new Text(tex, view, bw, bh, dLH, text, s100, argb, spacing);
        }
        catch (Throwable t) {
            if (tex != null) {
                try {
                    tex.close();
                }
                catch (Throwable ignored) {
                }
            }
            throw t;
        }
    }

    /** 取采样器（线性过滤，让缩放后的字也平滑） */
    public static GpuSampler sampler() {
        if (sampler == null) {
            try {
                // ★★ 第 5 个参数是 anisotropy，必须 >=1！传 0 会抛
                //   IllegalArgumentException（createSampler 里有校验），
                //   被 catch 吞掉后 sampler 永远是 null → 绘制直接回退原版字，
                //   表现就是「纹理生成成功但完全不生效」。
                sampler = RenderSystem.getDevice().createSampler(
                    AddressMode.CLAMP_TO_EDGE, AddressMode.CLAMP_TO_EDGE,
                    FilterMode.LINEAR, FilterMode.LINEAR, 1, java.util.OptionalDouble.empty());
            }
            catch (Throwable ignored) {
            }
        }
        return sampler;
    }

    /** 切歌/禁用时清空缓存（可选，缓存本身有上限，不清也不会泄漏） */
    public static void clear() {
        synchronized (CACHE) {
            for (Text t : CACHE.values()) t.close();
            CACHE.clear();
            lastHit = null;      // ★ 必须清：否则命中已 close 的纹理 → 用已释放的 GPU 资源
        }
    }
}
