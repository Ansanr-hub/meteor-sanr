/*
 * sanr：背包背景的 MP4 播放（纯 Java 解码，JCodec）
 */
package com.xiaohe66.mc.meteor.lotus;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

import java.nio.file.Path;

/**
 * 后台线程用 JCodec 逐帧解码 MP4，转成缩小的 RGB 像素数组；
 * 渲染线程把它上传到动态纹理再画。
 *
 * <p>限制：只支持 H.264 编码的 mp4/mov；不做音频。
 */
public final class VideoBg {

    private VideoBg() {
    }

    private static final int MAX_W = 640;

    /** 显示器刷新率（Hz），由渲染线程检测后缓存 */
    public static volatile int REFRESH_HZ = 0;

    /**
     * 读一次显示器刷新率（★ 必须是渲染线程调用，GLFW 不允许跨线程）。
     * 拿到之后用来把壁纸帧率「对齐」到刷新率的整数分之一（见 decodeLoop）。
     */
    private static void ensureRefreshRate() {
        if (REFRESH_HZ > 0) return;
        int hz = 0;
        try {
            long mon = org.lwjgl.glfw.GLFW.glfwGetPrimaryMonitor();
            var mode = org.lwjgl.glfw.GLFW.glfwGetVideoMode(mon);
            if (mode != null) hz = mode.refreshRate();
        }
        catch (Throwable ignored) {
        }
        if (hz < 24 || hz > 1000) hz = 60;
        REFRESH_HZ = hz;
        System.out.println("[sanr 视频背景] 显示器刷新率 " + hz + " Hz");
    }

    /** 把容器算出来的帧率吸附到最近的「标准帧率」（3% 以内），消掉 40.09 这种毛刺 */
    private static double snapToStandard(double fps) {
        double best = fps, bestErr = 0.03;
        for (double s : STD_FPS) {
            double err = Math.abs(fps - s) / s;
            if (err <= bestErr) {          // ★ 取最近的，不是第一个命中的
                bestErr = err;
                best = s;
            }
        }
        return best;
    }

    private static String fmt(double v) {
        return String.format(java.util.Locale.ROOT, "%.2f", v);
    }

    /**
     * 目标输出高度（0 = 按 MAX_W 规则缩放）。由 ItemDisplay 的「画质」设置同步。
     * <p>注意：H.264 解码开销与输出尺寸无关，所以提高它只增加「色彩转换 + 纹理上传」成本；
     * 超过源高度（这批壁纸是 480p）就是放大，不会更清晰。
     */
    public static volatile int TARGET_H = 0;

    /**
     * 超采样倍数：实际解码高度 ≤ 面板高度 × 这个值（≤0 表示不限制）。
     *
     * <p>★ 以 1080 档 + 664px 面板为例：照 1080 解就是每帧 8.3MB，但屏幕只显示 664px，
     * 多出来的 62% 纯浪费。**Vulkan 后端更贵**：`writeToTexture` 内部还要
     * `memcpy` 到 staging（512KB 一块，8.3MB 要 16 块），再 `vkCmdCopyBufferToImage`。
     * 1.0 = 解码到面板实际像素，视觉上几乎无差（省掉的是过度采样的那部分）。
     */
    public static volatile float SUPER_SAMPLE = 1.0f;
    /**
     * 帧率上限。★ 原来写 120，240fps 的素材会被当成 120 播 → 变成半速。
     * 这里只是「时间基准」的上限，实际显示多少帧由渲染决定（超了自动丢帧）。
     */
    private static final int MAX_FPS = 300;
    /**
     * 面板在屏幕上的像素高度（ItemDisplay 每帧写）。
     *
     * <p>解码高度不该无脑跟「壁纸画质」走：HUD 面板只有 200px 高时解 480p，
     * 多出来的像素既费 CPU（YUV→RGB 逐像素）又费上传带宽。取两者较小值。
     */
    public static volatile int PANEL_H = 0;

    /**
     * 面板宽高比（宽 ÷ 高），由 ItemDisplay 每帧写；≤0 = 未知。
     *
     * <p>★ 壁纸是 cover 模式：源比面板宽就裁左右、比面板高就裁上下，**裁掉的部分
     * 从来没显示过**。所以让它先 {@code crop} 再缩放，解码/上传的像素直接少一块
     * （16:9 的源铺进接近方形的面板时能省 40%）。
     */
    public static volatile float PANEL_ASPECT = 0f;

    /**
     * 自适应降档系数（1.0 = 原始画质）。
     *
     * <p>jcodec 是**单线程纯 Java 软解**：实测 480p60 在这台四核机器上最多
     * 跑到 ~50fps，环形缓冲长期欠载 → 壁纸看起来一卡一卡。
     * 欠载严重时自动把解码高度乘 0.75 / 0.5，直到能跑满；换视频时复位。
     */
    private static volatile double autoScale = 1.0;

    /** 当前解码会话所用的目标高度（用于「面板/画质变了就重开」判断） */
    private static volatile int sessionH = 0;
    /** 当前会话用的面板宽高比（比例变了要重开，否则裁剪区和面板对不上） */
    private static volatile float sessionAspect = 0f;

    /** ffmpeg 进程（换视频/关闭时要销毁，否则会留下孤儿进程） */
    private static volatile Process ffProc = null;
    /** ffmpeg 输出的 TCP 连接 */
    private static volatile java.nio.channels.SocketChannel ffSock = null;

    /** ffmpeg 路径缓存：null=还没探测，""=没有 */
    private static volatile String ffPath = null;
    private static volatile boolean ffWarned = false;

    /**
     * 实际解码高度。
     *
     * <p>低档（≤500）只和面板高度取小 —— 面板多高就解多高，最省。
     * 高档（720/1080）用「面板高度 × 超采样倍数」封顶：面板 664px、倍数 1.0 时
     * 1080 档实际解 664（每帧 8.3MB → 3.1MB），想更锐利就把倍数调大。
     */
    private static int effectiveTargetH() {
        int h = TARGET_H;
        int ph = PANEL_H;
        if (ph > 0) {
            if (h <= 500) {
                if (ph < h) h = ph;
            }
            else {
                float ss = SUPER_SAMPLE;
                if (ss > 0.01f) {
                    int lim = Math.round(ph * ss);
                    if (lim > 0 && lim < h) h = lim;
                }
            }
        }
        h = (int) Math.round(h * autoScale);
        return Math.max(160, Math.min(1200, h));
    }

    /** 帧率对齐刷新率开关（由 ItemDisplay 的「帧率对齐」设置同步） */
    public static volatile boolean ALIGN = true;
    /** 对齐允许的最大速度偏差：12%（60fps 在 200Hz 上要快 11.1% 才能整平） */
    private static final double ALIGN_TOL = 0.12;
    /** 常见视频帧率，用来把容器算出来的毛刺值（40.09 / 59.94 …）吸附回去 */
    private static final double[] STD_FPS = {
        23.976, 24, 25, 29.97, 30, 48, 50, 59.94, 60, 72, 75, 90, 100, 120, 144, 165, 200, 240
    };
    /**
     * 环形缓冲帧数。★ 不再「整段视频全缓存」——
     * 实测 480p 60fps 的壁纸整段缓存要 350 MB ~ 1.1 GB（牵丝戏 1309 帧 = 1.1 GB），
     * 换歌时分配这么多 → GC 风暴 + 解码线程占满一个核 10~22 秒 = 严重卡顿。
     * 40 帧（约 0.7 秒 @60fps）≈ 36 MB，够盖住「读完回到开头」的空档，
     * 又不会在切歌瞬间让解码线程猛冲太久（那会和渲染线程抢 CPU）。
     */
    private static final int RING_FRAMES = 40;

    /**
     * 环形缓冲**按字节**封顶的总量（默认 40 帧是给 480p 算的：40×1.6MB≈64MB）。
     *
     * <p>★ 1080p 每帧 8.3MB，照 40 帧算就是 332MB —— 一换壁纸就一堆大对象，
     * GC 会直接把帧数干下去。所以高分辨率下按这个上限自动缩帧数：
     * 128MB / 8.3MB ≈ 15 帧（0.25 秒 @60fps，抗抖动够用）。
     */
    private static final long RING_MAX_BYTES = 128L * 1024 * 1024;

    /** 给定单帧字节数，算这一轮环形缓冲最多存几帧（6 ≤ n ≤ 40） */
    private static int ringCap(int frameBytes) {
        int byBytes = (int) (RING_MAX_BYTES / Math.max(1, frameBytes));
        return Math.max(6, Math.min(RING_FRAMES, byBytes));
    }
    /** 起播门槛：先攒够这么多帧再开始放 */
    private static final int MIN_START_FRAMES = 16;

    /**
     * 帧缓冲池（**静态，跨视频复用**）。
     * ★ 踩过：每次切歌都新建 40~72 块 909 KB 的 int[]（36~65 MB）+ 丢掉旧的一批，
     *   切歌瞬间正好触发年轻代 GC，主线程跟着停 → 掉到几帧。
     *   现在池子常驻，切歌只换内容不换内存。
     */
    private static final java.util.ArrayDeque<int[]> FRAME_POOL = new java.util.ArrayDeque<>();
    /** 池子上限按「字节」算：分辨率一高，按块数算会吃掉上百 MB */
    private static final long POOL_MAX_BYTES = 64L * 1024 * 1024;
    private static long poolBytes = 0;

    private static void recycle(int[] buf) {
        if (buf == null) return;
        long b = (long) buf.length * 4L;
        synchronized (FRAME_POOL) {
            if (poolBytes + b > POOL_MAX_BYTES) return;
            FRAME_POOL.offer(buf);
            poolBytes += b;
        }
    }

    /** 取一块正好这个像素数的缓冲；尺寸不符的直接丢弃（宁可新建，别每帧错配） */
    private static int[] takeBuffer(int need) {
        synchronized (FRAME_POOL) {
            int guard = 0;
            while (!FRAME_POOL.isEmpty() && guard++ < 8) {
                int[] b = FRAME_POOL.poll();
                if (b == null) continue;
                if (b.length == need) {
                    poolBytes -= (long) b.length * 4L;
                    return b;
                }
            }
        }
        return null;
    }


    private static volatile boolean running = false;
    private static Thread worker = null;
    private static String currentPath = null;

    /**
     * 一帧画面。
     *
     * <p>{@code px} 是 jcodec 路径（解码完的 int[]，ABGR）；
     * {@code img} 是 ffmpeg 路径（**socket 直接读进 NativeImage 的原生内存**，
     * 上传时 {@code writeToTexture} 直接读它，整条链路零多余拷贝）。
     * 两者只有一个非空。
     */
    private record Frame(int[] px, com.mojang.blaze3d.platform.NativeImage img,
                         int w, int h, int gen) { }

    /** 还帧缓冲（int[] / NativeImage 两条路） */
    private static void recycleFrame(Frame f) {
        if (f == null) return;
        if (f.px != null) recycle(f.px);
        else if (f.img != null) recycleImg(f.img);
    }

    private static volatile Frame cur = null;
    /** 会话号：换视频 / 停止都 +1 —— 旧线程的写入全部作废（防两张壁纸交替闪） */
    private static volatile int session = 0;
    private static volatile long frameSeq = 0;
    private static volatile int frameCount = 0;
    /** 播放代次：每换一个视频 +1，帧缓冲带这个标记 */
    private static volatile int frameGen = 0;

    /** 渲染线程取帧用的共享状态（ring / 每帧时长 / 播放基准时刻 / 已显示帧号） */
    private static volatile java.util.ArrayDeque<Frame> ringRef = null;
    private static volatile long frameDurNs = 0;
    private static long playStartNs = 0;
    private static long shownIdx = 0;
    private static long lastPullNs = 0;
    /** 渲染节拍统计 */
    private static int pullCount = 0;
    /** 欠载次数（解码跟不上、环形缓冲被掏空）——每 10 秒统计窗口清零 */
    private static int underruns = 0;
    private static long lastStatNs = System.nanoTime();
    /**
     * 视口参数，一次设好避免多字段竞态。
     *
     * <p>★ 除了「纹理裁剪区」，还要带**屏幕上的目标矩形**——
     * 圆角必须按面板真正的圆角矩形（屏幕空间）去挖，不能按纹理像素估半径：
     * 估出来的半径取整 + 外扩会让挖角比面板大 1px，弧线外侧露一圈面板边缘 → 看着"角上有点白"。
     *
     * @param cropX/cropY/cropW/cropH 纹理上要显示的像素区
     * @param sx/sy/sw/sh             这块纹理贴到屏幕上的位置和大小
     * @param cornerR                 面板圆角半径（屏幕像素，可以是小数）
     */
    public record Viewport(int cropX, int cropY, int cropW, int cropH,
                           int sx, int sy, int sw, int sh, float cornerR) {
        public static final Viewport NONE = new Viewport(0, 0, 0, 0, 0, 0, 0, 0, 0f);
    }
    public static volatile Viewport vp = Viewport.NONE;

    /** 失败冷却：同一个路径报错后 15 秒内不再重启解码线程 */
    private static volatile long failCooldownUntil = 0;
    private static volatile String failPath = null;

    private static Identifier texId = null;
    private static DynamicTexture tex = null;
    private static int texW = 0, texH = 0;
    private static long uploadedSeq = -1;
    private static com.mojang.blaze3d.platform.NativeImage upImg = null;
    private static int upW = 0, upH = 0;

    private static String cleanPath(String s) {
        if (s == null) return null;
        s = s.trim();
        // 去掉用户粘贴时可能带上的非法字符，保留完整路径（含反斜杠）
        return s.replaceAll("[<>\"|?*]", "").trim();
    }

    public static synchronized void ensurePlaying(String path) {
        ensureRefreshRate();
        path = cleanPath(path);
        if (path == null || path.isBlank()) return;
        if (path.equals(failPath) && System.currentTimeMillis() < failCooldownUntil) return;
        if (path.equals(currentPath) && running) return;

        // ★ 换视频不闪：不调 stop()（那会清空当前帧 → 空白闪一下）。
        //   只把会话号 +1 让旧线程的写入全部作废，**旧视频最后一帧继续显示**，
        //   等新视频解出第一帧再整体换掉 —— 画面是「切」，不是「闪/两张交替」。
        int mySession = ++session;
        currentPath = path;
        running = true;
        final String p2 = path;
        worker = new Thread(() -> decodeLoop(p2, mySession), "sanr-video-bg");
        worker.setDaemon(true);
        worker.start();
    }

    /** 用户手动换画质档位时调用：把自适应降档复位，重新按新档位试跑 */
    public static void resetAutoScale() {
        autoScale = 1.0;
    }

    /**
     * 用当前画质参数就地重开解码（自适应降档用）。
     *
     * <p>不清 cur / ringRef：旧视频的最后一帧继续显示，新会话解出第一帧后再顶上来，
     * 画面不会闪白。
     */
    /**
     * 尺寸变化/自动降档时丢弃旧尺寸的池内帧。
     * IMG_POOL 按宽高精确匹配，分辨率一变旧帧永远取不到，
     * 不清理的话它们会一直占着 64MB 池子（1080p 一帧 8.3MB）。
     */
    private static void dropStaleImages() {
        java.util.List<com.mojang.blaze3d.platform.NativeImage> stale;
        synchronized (IMG_POOL) {
            stale = new java.util.ArrayList<>(IMG_POOL);
            IMG_POOL.clear();
            imgPoolBytes = 0;
        }
        for (com.mojang.blaze3d.platform.NativeImage im : stale) {
            try {
                im.close();
            }
            catch (Throwable ignored) {
            }
        }
    }

    private static void restartForQuality() {
        String p = currentPath;
        if (p == null) return;
        int s = ++session;              // 旧线程作废
        dropStaleImages();             // ★ 旧尺寸的帧立刻释放，不等 GC
        running = true;
        Thread t = new Thread(() -> decodeLoop(p, s), "sanr-video-bg");
        t.setDaemon(true);
        t.start();
    }

    /** 旧线程是否还有效（换视频后旧线程一律失效） */
    private static boolean alive(int mySession) {
        return running && session == mySession;
    }

    public static synchronized void stop() {
        session++;               // 旧线程作废
        java.nio.channels.SocketChannel sk = ffSock;
        if (sk != null) {
            try {
                sk.close();
            }
            catch (Throwable ignored) {
            }
        }
        ffSock = null;
        Process pr = ffProc;
        if (pr != null) {
            try {
                pr.destroy();
            }
            catch (Throwable ignored) {
            }
        }
        ffProc = null;
        running = false;
        currentPath = null;
        // ★ 当前帧 + 环形缓冲里的帧也要显式释放（原来直接置 null 等 GC，
        //   NativeImage 的 native 内存可能几百 MB 迟迟不回）
        Frame last = cur;
        cur = null;              // 彻底停（切图片/默认背景）才清帧
        if (last != null && last.img != null) {
            try {
                last.img.close();
            }
            catch (Throwable ignored) {
            }
        }
        java.util.ArrayDeque<Frame> oldRing = ringRef;
        ringRef = null;
        if (oldRing != null) drainRing(oldRing);
        dropStaleImages();       // ★ 最后清池：把 drainRing 刚还回来的帧也一起释放
        frameDurNs = 0;
        playStartNs = 0;
        shownIdx = 0;
        frameSeq++;
        frameCount = 0;
        autoScale = 1.0;         // 换视频重新从原始画质试
    }

    /** 掉帧诊断用：上一次取帧的纳秒时刻 / 上一次打诊断日志的毫秒时刻 */
    private static long lastTexCallNs = 0;
    private static long lastSlowLogMs = 0;

    /** 上传耗时累计（给 10 秒一条的统计用，看清楚"转换+上传"到底吃了多少） */
    private static long upCostNs = 0;
    private static long upCount = 0;

    /** 取当前帧纹理；没有可用帧时返回 null */
    public static Identifier texture() {
        pullFrameByTime();          // ★ 渲染线程按时间推进视频（不再有独立播放线程）
        Frame f = cur;
        long nowNs = System.nanoTime();
        long nowMs = System.currentTimeMillis();
        long gap = lastTexCallNs == 0 ? 0 : (nowNs - lastTexCallNs) / 1_000_000L;
        lastTexCallNs = nowNs;
        if (f == null || f.w <= 0 || f.h <= 0) return null;
        if (texId == null) {
            texId = Identifier.fromNamespaceAndPath("sanr", "dynamic/video");
        }
        if (uploadedSeq == frameSeq) return texId;
        long t0 = System.nanoTime();
        try {
            ensureTexture(f.w, f.h);
            if (f.img != null) {
                // ★ ffmpeg 路径：帧已经在 NativeImage 的原生内存里，挖完角直接上传，
                //   原来那次「byte[] → NativeImage」的 memcpy（1080p 8.3MB/帧）省掉了。
                applyCornersTo(f.img.getPointer(), f.w, f.h);
                uploadImage(f.w, f.h, f.img);
            }
            else {
                writePixels(upImg, f.px, f.w, f.h);
                applyCornersTo(upImg.getPointer(), f.w, f.h);
                uploadTexture(f.w, f.h);
            }
            uploadedSeq = frameSeq;
        }
        catch (Throwable t) {
            System.out.println("[sanr 视频背景] 上传纹理失败: " + t);
            uploadedSeq = frameSeq;
        }
        // ---- 掉帧诊断：主线程被卡住或上传太慢时打一行（2 秒最多一条）----
        upCostNs += System.nanoTime() - t0;
        upCount++;
        long cost = (System.nanoTime() - t0) / 1000000L;
        if (SanrLog.debug() && (gap >= 120 || cost >= 25) && nowMs - lastSlowLogMs > 2000) {
            lastSlowLogMs = nowMs;
            System.out.println("[sanr 视频背景] 掉帧诊断：距上次取帧 " + gap
                + " ms，本帧上传耗时 " + cost + " ms（" + f.w + "x" + f.h + "）");
        }
        return texId;
    }

    /** 确保 NativeImage 尺寸正确（只在尺寸变化时重建） */
    private static void ensureTexture(int w, int h) {
        if (upImg != null && upW == w && upH == h) return;
        if (tex != null) {
            try {
                Minecraft.getInstance().getTextureManager().release(texId);
            }
            catch (Throwable ignored) {
            }
            tex = null;
        }
        // ★ 旧的占位图显式释放（尺寸变化时会重建，不 close 就是一次 native 泄漏）
        if (upImg != null) {
            try {
                upImg.close();
            }
            catch (Throwable ignored) {
            }
        }
        // calloc=false：这块只是占位（jcodec 路径会整帧覆盖，ffmpeg 路径根本不用它的内容）
        upImg = new com.mojang.blaze3d.platform.NativeImage(w, h, false);
        upW = w;
        upH = h;
    }

    /**
     * 按「面板的圆角矩形（屏幕空间）」给纹理四角挖透明，带 1 像素软边。
     *
     * <p>★ 以前的算法是在**纹理像素**里估半径（ceil + 外扩 1px），和面板自己画的
     * 圆角（九宫格贴图缩放到 r×r）差半到一个像素：挖掉的范围比面板角大 →
     * 弧线外侧露出一圈面板边缘，看着就是「这个角有一点白」，而且是硬边、有台阶感。
     *
     * <p>现在把每个纹理像素映射回屏幕坐标，用圆角矩形的 SDF 判断内外，
     * 并按 0.5 像素羽化写 alpha —— 边界和面板弧线完全重合、且是软过渡。
     */
    /**
     * 圆角掩码缓存。
     *
     * <p>★ 原来每帧都在四个角块上重算 sqrt + {@code getPixel/setPixel}（那俩是 JNI 调用），
     * 1080p 纹理一帧几千次 → 0.3~0.8ms 的纯浪费。几何（尺寸/裁剪/半径/面板大小）
     * 一变才重算，之后每帧只用 Unsafe 按字节写 alpha（纯内存写，无 JNI）。
     */
    private static int[] cornerIdx = null;
    private static byte[] cornerAlpha = null;
    private static int ckW = -1, ckH = -1, ckCropX, ckCropY, ckCropW, ckCropH, ckSW, ckSH;
    private static float ckR = -1;

    /** @param addr 目标像素缓冲的原生地址（upImg 或 ffmpeg 那帧的 NativeImage） */
    private static void applyCornersTo(long addr, int w, int h) {
        Viewport v = vp;
        float R = v.cornerR();
        if (R <= 0.5f || v.sw() <= 0 || v.sh() <= 0) return;
        int cx = v.cropW() > 0 ? Math.max(0, v.cropX()) : 0;
        int cy = v.cropH() > 0 ? Math.max(0, v.cropY()) : 0;
        int cw = v.cropW() > 0 ? Math.min(w - cx, v.cropW()) : w;
        int ch = v.cropH() > 0 ? Math.min(h - cy, v.cropH()) : h;
        if (cw <= 0 || ch <= 0) return;

        int swi = v.sw(), shi = v.sh();
        if (w != ckW || h != ckH || cx != ckCropX || cy != ckCropY || cw != ckCropW
            || ch != ckCropH || swi != ckSW || shi != ckSH || R != ckR) {
            rebuildCornerMask(w, h, cx, cy, cw, ch, R, swi, shi);
        }
        int[] idx = cornerIdx;
        byte[] aa = cornerAlpha;
        if (idx == null || aa == null || idx.length == 0) return;
        if (addr == 0 || UNSAFE == null) return;

        // NativeImage 是 RGBA，alpha 在第 4 个字节 → 地址 + i*4 + 3
        for (int i = 0; i < idx.length; i++) {
            UNSAFE.putByte(addr + (long) idx[i] * 4L + 3L, aa[i]);
        }
    }

    /** 算一次四角掩码（只在几何变化时调），只存 alpha &lt; 255 的像素 */
    private static void rebuildCornerMask(int w, int h, int cx, int cy, int cw, int ch,
                                          float R, int sw, int sh) {
        // 纹理像素 → 屏幕像素 的比例（可能不是 1:1，壁纸会被缩放）
        double kx = sw / (double) cw;
        double ky = sh / (double) ch;
        // 只扫四个角块（半径换成纹理像素，多给 1 像素余量）
        int tw = Math.min(cw, (int) Math.ceil(R / kx) + 1);
        int th = Math.min(ch, (int) Math.ceil(R / ky) + 1);
        int cap = 4 * tw * th;
        int[] idx = new int[cap];
        byte[] aa = new byte[cap];
        int n = 0;
        for (int by = 0; by < 2; by++) {
            for (int bx = 0; bx < 2; bx++) {
                int x0 = bx == 0 ? 0 : cw - tw;      // 相对裁剪区
                int y0 = by == 0 ? 0 : ch - th;
                for (int yy = 0; yy < th; yy++) {
                    // 屏幕上的 y 偏移（相对面板左上角）
                    double sy = (y0 + yy + 0.5) * ky;
                    double dy = Math.max(Math.max(R - sy, 0), sy - (sh - R));
                    int py = cy + y0 + yy;
                    if (py < 0 || py >= h) continue;
                    for (int xx = 0; xx < tw; xx++) {
                        double sx = (x0 + xx + 0.5) * kx;
                        double dx = Math.max(Math.max(R - sx, 0), sx - (sw - R));
                        double dist = Math.sqrt(dx * dx + dy * dy);
                        // 圆内 → 1；圆外 → 0；交界 1 像素内平滑过渡
                        double a = R - dist + 0.5;
                        int alpha = a <= 0 ? 0 : (a >= 1 ? 255 : (int) Math.round(a * 255));
                        if (alpha >= 255) continue;          // 本来就不透明，不用动
                        int px = cx + x0 + xx;
                        if (px < 0 || px >= w) continue;
                        idx[n] = py * w + px;
                        aa[n] = (byte) alpha;
                        n++;
                    }
                }
            }
        }
        cornerIdx = java.util.Arrays.copyOf(idx, n);
        cornerAlpha = java.util.Arrays.copyOf(aa, n);
        ckW = w;
        ckH = h;
        ckCropX = cx;
        ckCropY = cy;
        ckCropW = cw;
        ckCropH = ch;
        ckSW = sw;
        ckSH = sh;
        ckR = R;
    }

    /** 只改 alpha，保留 RGB —— 否则透明区的 RGB=0 会被线性过滤采到，边缘发黑 */
    private static void setPixelAlpha(com.mojang.blaze3d.platform.NativeImage img,
                                      int x, int y, int alpha) {
        if (alpha >= 255) return;                     // 本来就不透明，不用动
        long addr = img.getPointer();
        if (UNSAFE != null && addr != 0) {
            long p = addr + ((long) y * img.getWidth() + x) * 4L;
            int old = UNSAFE.getInt(p);
            UNSAFE.putInt(p, (alpha << 24) | (old & 0x00FFFFFF));
            return;
        }
        int old = img.getPixel(x, y);
        img.setPixel(x, y, (alpha << 24) | (old & 0x00FFFFFF));
    }

    /** 上传纹理到 GPU */
    private static void uploadTexture(int w, int h) {
        if (tex == null) {
            tex = new DynamicTexture(() -> "sanr-video", upImg);
            Minecraft.getInstance().getTextureManager().register(texId, tex);
            texW = w;
            texH = h;
            // ★ 视频纹理改用【线性过滤】：DynamicTexture 默认是 NEAREST，
            //   864x480 的壁纸画到 500 像素宽的面板上是 0.58 倍缩小，
            //   最近邻会丢一半像素 → 每帧细节闪烁，看着就是「一抽一抽」。
            try {
                var f = net.minecraft.client.renderer.texture.AbstractTexture.class
                    .getDeclaredField("sampler");
                f.setAccessible(true);
                f.set(tex, com.mojang.blaze3d.systems.RenderSystem.getSamplerCache()
                    .getClampToEdge(com.mojang.blaze3d.textures.FilterMode.LINEAR));
                System.out.println("[sanr 视频背景] 纹理过滤：线性（缩小不再闪烁）");
            }
            catch (Throwable t) {
                System.out.println("[sanr 视频背景] 设置线性过滤失败（保持最近邻）: " + t);
            }
        }
        else {
            tex.upload();
        }
    }

    public static int width() {
        Frame f = cur;
        return f == null ? 0 : f.w;
    }

    public static int height() {
        Frame f = cur;
        return f == null ? 0 : f.h;
    }

    // ------------------------------------------------------------------
    /** 内存字节通道：循环 seek 零 IO，消除闪烁 */
    private static final class MemChannel implements org.jcodec.common.io.SeekableByteChannel {
        final byte[] data;
        long pos = 0;
        MemChannel(byte[] d) { this.data = d; }
        @Override public int read(java.nio.ByteBuffer dst) {
            if (pos >= data.length) return -1;
            long remaining = data.length - pos;
            int n = Math.min(dst.remaining(), (int) Math.min(remaining, Integer.MAX_VALUE));
            dst.put(data, (int) pos, n);
            pos += n;
            return n;
        }
        @Override public long position() { return pos; }
        @Override public org.jcodec.common.io.SeekableByteChannel setPosition(long p) {
            pos = Math.max(0, Math.min(p, data.length));
            return this;
        }
        @Override public long size() { return data.length; }
        @Override public int write(java.nio.ByteBuffer src) { throw new UnsupportedOperationException(); }
        @Override public org.jcodec.common.io.SeekableByteChannel truncate(long sz) { throw new UnsupportedOperationException(); }
        @Override public boolean isOpen() { return true; }
        @Override public void close() {}
    }

    /**
     * 解码入口：优先 ffmpeg 子进程，没有/失败才回退 jcodec。
     *
     * <p>为什么值得多带一个解码器：jcodec 是**单线程纯 Java**，实测 480p60 只有
     * 27 fps（要放 60fps）→ 环形缓冲长期欠载 → 壁纸一卡一卡。而 ffmpeg
     * 同机同片软解 **1288 fps**，还能硬件加速。
     *
     * <p>★ jar 里自带一份 ffmpeg（exe + dll 压成 zip），第一次用到时解压到
     * `config/sanr/ffmpeg/`，所以新用户**不用手动放文件**。用户自己放在
     * `config/sanr/ffmpeg.exe` 的旧文件仍然优先，不会被覆盖。
     */
    private static void decodeLoop(String path, int mySession) {
        if (decodeLoopFfmpeg(path, mySession)) return;
        decodeLoopJcodec(path, mySession);
    }

    /** 内嵌 ffmpeg 包（exe + 8 个 dll 打成一个 zip，随 jar 分发） */
    private static final String FF_BUNDLE = "/assets/sanr/ffmpeg/ffmpeg-win32.zip";
    /** 内嵌包解压目录（相对游戏目录） */
    private static final String FF_DIR = "config/sanr/ffmpeg";
    /**
     * 内嵌包的版本标签。**换 ffmpeg 时必须同时改这里和 make_ffmpeg_bundle.py**，
     * 否则老用户目录里那份不会被替换（标记文件内容一致就直接用）。
     */
    private static final String FF_TAG = "n4.4-i686-shared";

    /** 找 ffmpeg：系统属性 → 用户自备 → **jar 内嵌包** → PATH */
    private static String ffmpegPath() {
        String p = ffPath;
        if (p != null) return p.isEmpty() ? null : p;
        try {
            String prop = System.getProperty("sanr.ffmpeg");
            if (prop != null && !prop.isBlank()
                && java.nio.file.Files.isRegularFile(java.nio.file.Path.of(prop))) {
                ffPath = prop;
                System.out.println("[sanr 视频背景] 解码器：ffmpeg（系统属性）" + prop);
                return prop;
            }
            java.nio.file.Path gd = net.fabricmc.loader.api.FabricLoader.getInstance().getGameDir();
            for (String rel : new String[]{"config/sanr/ffmpeg.exe", "sanr/ffmpeg.exe", "ffmpeg.exe"}) {
                java.nio.file.Path c = gd.resolve(rel);
                if (java.nio.file.Files.isRegularFile(c)) {
                    ffPath = c.toAbsolutePath().toString();
                    System.out.println("[sanr 视频背景] 解码器：ffmpeg（" + rel + "）");
                    return ffPath;
                }
            }
            String bundled = extractBundledFfmpeg(gd);
            if (bundled != null) {
                ffPath = bundled;
                return bundled;
            }
            ProcessBuilder pb = new ProcessBuilder("ffmpeg", "-version");
            pb.redirectErrorStream(true);
            Process pr = pb.start();
            try (var in = pr.getInputStream()) {
                in.readAllBytes();
            }
            if (pr.waitFor(3, java.util.concurrent.TimeUnit.SECONDS) && pr.exitValue() == 0) {
                ffPath = "ffmpeg";
                System.out.println("[sanr 视频背景] 解码器：ffmpeg（PATH）");
                return "ffmpeg";
            }
        }
        catch (Throwable ignored) {
        }
        ffPath = "";
        if (!ffWarned) {
            ffWarned = true;
            System.out.println("[sanr 视频背景] 没找到 ffmpeg → 用内置 jcodec（480p60 只能解到约 27fps，会卡）。"
                + "jar 内嵌包解压失败时可以手动把 ffmpeg.exe 及其 dll 放到 config/sanr/。");
        }
        return null;
    }

    /**
     * 把 jar 内嵌的 ffmpeg 解压到 `config/sanr/ffmpeg/`，返回 exe 路径（失败返回 null）。
     *
     * <p>只在 Windows 上做（包里是 win32 构建）；已解压过同一版本就只读一个标记文件，
     * 不会每次启动都写 26MB。解压失败一律静默回退 jcodec —— 壁纸是附加功能，
     * 不能因为它让游戏起不来。
     */
    private static synchronized String extractBundledFfmpeg(java.nio.file.Path gd) {
        try {
            String os = System.getProperty("os.name", "");
            if (!os.toLowerCase(java.util.Locale.ROOT).contains("win")) return null;

            java.nio.file.Path dir = gd.resolve(FF_DIR).toAbsolutePath().normalize();
            java.nio.file.Path exe = dir.resolve("ffmpeg.exe");
            java.nio.file.Path tag = dir.resolve(".sanr-ffmpeg-tag");
            if (java.nio.file.Files.isRegularFile(exe) && java.nio.file.Files.isRegularFile(tag)) {
                String have;
                try {
                    have = java.nio.file.Files.readString(tag).trim();
                }
                catch (Throwable t) {
                    have = "";
                }
                if (FF_TAG.equals(have)) {
                    System.out.println("[sanr 视频背景] 解码器：ffmpeg（内置包，已解压）" + exe);
                    return exe.toString();
                }
            }

            java.io.InputStream raw = VideoBg.class.getResourceAsStream(FF_BUNDLE);
            if (raw == null) return null;       // 没有内嵌包（老 jar / 精简构建）

            System.out.println("[sanr 视频背景] 首次使用，正在解压内置 ffmpeg → " + dir);
            long t0 = System.currentTimeMillis();
            java.nio.file.Files.createDirectories(dir);
            int n = 0;
            long bytes = 0;

            // ★ 不能用 ZipFile（jar 内的 zip 拿不到 File），只能流式读
            try (java.util.zip.ZipInputStream z = new java.util.zip.ZipInputStream(
                     new java.io.BufferedInputStream(raw, 1 << 16))) {
                byte[] buf = new byte[1 << 16];
                java.util.zip.ZipEntry e;
                while ((e = z.getNextEntry()) != null) {
                    String name = e.getName();
                    // 只接受平铺文件名：防 zip slip（../）、防子目录
                    if (name.isEmpty() || name.indexOf('/') >= 0 || name.indexOf('\\') >= 0
                        || name.contains("..")) {
                        continue;
                    }
                    try (java.io.OutputStream out = java.nio.file.Files.newOutputStream(
                             dir.resolve(name),
                             java.nio.file.StandardOpenOption.CREATE,
                             java.nio.file.StandardOpenOption.TRUNCATE_EXISTING,
                             java.nio.file.StandardOpenOption.WRITE)) {
                        int r;
                        while ((r = z.read(buf)) > 0) {
                            out.write(buf, 0, r);
                            bytes += r;
                        }
                    }
                    n++;
                }
            }
            if (!java.nio.file.Files.isRegularFile(exe)) {
                System.out.println("[sanr 视频背景] 内嵌 ffmpeg 解压后没找到 ffmpeg.exe，放弃");
                return null;
            }
            java.nio.file.Files.writeString(tag, FF_TAG);
            System.out.println(String.format(java.util.Locale.ROOT,
                "[sanr 视频背景] 解码器：ffmpeg（内置包，%d 个文件 / %.1f MB / %d ms）%s",
                n, bytes / 1048576.0, System.currentTimeMillis() - t0, exe));
            return exe.toString();
        }
        catch (Throwable t) {
            System.out.println("[sanr 视频背景] 解压内置 ffmpeg 失败（回退 jcodec）：" + t);
            return null;
        }
    }

    /**
     * 起 ffmpeg 进程，**工作目录设成 exe 所在目录**。
     *
     * <p>共享版 ffmpeg 的 dll 是按 exe 目录找的；JDK 起子进程时工作目录默认是游戏目录，
     * 虽然 Windows 仍然会先搜 exe 目录，但显式设一下能避开「PATH 里有同名旧 dll」这类坑。
     */
    private static ProcessBuilder newFfPb(String ff, java.util.List<String> cmd) {
        ProcessBuilder pb = new ProcessBuilder(cmd);
        try {
            java.nio.file.Path dir = java.nio.file.Path.of(ff).getParent();
            if (dir != null) pb.directory(dir.toFile());
        }
        catch (Throwable ignored) {
        }
        return pb;
    }

    /**
     * ffmpeg 解码线程数。
     *
     * <p>★ 默认它按 CPU 核数开满（这台 8 线程），解码线程和渲染线程抢核，
     * 帧生成时间就忽长忽短。
     *
     * <p>实测（1080p 源 + 裁切 + 缩放 702×664，4 核 i3-10105）：
     * 1 线程 1.9× 实时、**2 线程 2.9× 实时（175fps）**、3 线程 3.7×、4 线程 3.9×。
     * 实时只要 60fps，所以 1080p 给 **2 线程**就够，多开的线程纯属跟游戏抢核。
     * 4K 源例外（实测 4 线程也只有 0.6~1.0× 实时），只能给满。
     */
    private static int decodeThreads(int srcH) {
        int cores = Runtime.getRuntime().availableProcessors();
        int want = srcH <= 1080 ? 2 : srcH <= 1600 ? 3 : 4;
        return Math.max(1, Math.min(want, Math.max(1, cores / 2)));
    }

    /** 用 ffmpeg 读源信息：返回 {宽, 高, 源帧率}，失败返回 null */
    private static String[] probeVideo(String ff, String path) {
        try {
            ProcessBuilder pb = newFfPb(ff, java.util.List.of(ff, "-hide_banner", "-i", path));
            pb.redirectErrorStream(true);
            Process pr = pb.start();
            byte[] out;
            try (var in = pr.getInputStream()) {
                out = in.readAllBytes();
            }
            pr.waitFor(5, java.util.concurrent.TimeUnit.SECONDS);
            String txt = new String(out, java.nio.charset.StandardCharsets.UTF_8);
            var reRes = java.util.regex.Pattern.compile("(\\d{2,5})x(\\d{2,5})");
            var reFps = java.util.regex.Pattern.compile("([\\d.]+) fps");
            for (String line : txt.split("\n")) {
                if (line.contains("Stream #") && line.contains("Video")) {
                    var mr = reRes.matcher(line);
                    if (mr.find()) {
                        var mf = reFps.matcher(line);
                        String fps = mf.find() ? mf.group(1) : "60";
                        return new String[]{mr.group(1), mr.group(2), fps};
                    }
                }
            }
        }
        catch (Throwable ignored) {
        }
        return null;
    }

    /** 让系统分配一个空闲端口（立刻释放，紧跟着给 ffmpeg 用） */
    private static int pickFreePort() {
        for (int i = 0; i < 8; i++) {
            try (java.net.ServerSocket ss = new java.net.ServerSocket(0)) {
                return ss.getLocalPort();
            }
            catch (Throwable ignored) {
            }
        }
        return 20000 + new java.util.Random().nextInt(30000);
    }

    /** ffmpeg 需要一点时间监听端口，这里重试连接 */
    private static java.nio.channels.SocketChannel connectWithRetry(int port, long timeoutMs) {
        long end = System.currentTimeMillis() + timeoutMs;
        while (System.currentTimeMillis() < end) {
            java.nio.channels.SocketChannel sc = null;
            try {
                sc = java.nio.channels.SocketChannel.open();
                // 接收缓冲在 connect 之前设才有效（内核要拿它协商窗口）
                sc.setOption(java.net.StandardSocketOptions.SO_RCVBUF, 4 << 20);
                sc.setOption(java.net.StandardSocketOptions.TCP_NODELAY, true);
                sc.connect(new java.net.InetSocketAddress("127.0.0.1", port));
                sc.configureBlocking(true);
                return sc;
            }
            catch (Throwable ignored) {
                try {
                    if (sc != null) sc.close();
                }
                catch (Throwable ignored2) {
                }
            }
            try {
                Thread.sleep(30);
            }
            catch (InterruptedException ignored) {
                return null;
            }
        }
        return null;
    }

    /**
     * 把一整帧读满到 {@code dst}。
     *
     * <p>★ {@code dst} 是 NativeImage 的原生内存（direct ByteBuffer），
     * {@code SocketChannel.read} 由 JVM 直接写进堆外内存 —— 从 socket 到显存
     * 一共只有一次内核拷贝，中间不再经过 Java byte[]。
     */
    private static boolean readFully(java.nio.channels.SocketChannel ch, java.nio.ByteBuffer dst)
        throws java.io.IOException {
        dst.clear();
        while (dst.hasRemaining()) {
            int n = ch.read(dst);
            if (n < 0) return false;
            if (n == 0) Thread.onSpinWait();
        }
        dst.flip();
        return true;
    }

    /**
     * ffmpeg 解码循环：让 ffmpeg 直接把视频解成 RGBA 原始帧，通过管道读进来。
     *
     * <p>关键是**把缩放/补帧都交给 ffmpeg**：{@code scale=W:H,fps=FPS}，
     * 输出帧率就等于播放帧率，渲染线程按时间取帧即可，节奏天然均匀。
     *
     * @return true = 这条链路跑过了（成功或中途结束）；false = 没条件用，让调用方回退 jcodec
     */
    private static boolean decodeLoopFfmpeg(String path, int mySession) {
        String ff = ffmpegPath();
        if (ff == null) return false;
        String[] info = probeVideo(ff, path);
        if (info == null) {
            System.out.println("[sanr 视频背景] ffmpeg 探测失败，回退 jcodec：" + path);
            return false;
        }
        double rawFps;
        int sw, sh;
        try {
            sw = Integer.parseInt(info[0]);
            sh = Integer.parseInt(info[1]);
            rawFps = Double.parseDouble(info[2]);
        }
        catch (Throwable t) {
            return false;
        }
        if (rawFps < 4 || rawFps > MAX_FPS) rawFps = 60.0;

        // 帧率对齐（和 jcodec 路径同一套规则）
        double stdFps = snapToStandard(rawFps);
        double playFps = stdFps;
        int hz = REFRESH_HZ;
        if (ALIGN && hz >= 40) {
            int bestK = 0;
            double bestFps = stdFps, bestErr = Double.MAX_VALUE;
            for (int k = 1; k <= 10; k++) {
                double cand = hz / (double) k;
                if (cand < 15) break;
                double err = Math.abs(cand - stdFps) / stdFps;
                if (err < bestErr - 1e-9) {
                    bestErr = err;
                    bestFps = cand;
                    bestK = k;
                }
            }
            if (bestK > 0 && bestErr <= ALIGN_TOL) playFps = bestFps;
        }

        int targetH = effectiveTargetH();
        // ★ 按面板比例先裁一刀再缩放：cover 模式下左右/上下超出的部分
        //   本来就被 uv 裁掉（从没显示过），先裁能让解码/上传的像素量直接少掉那一块。
        //   例：16:9 的源铺进 1.06 的面板 → 要裁掉 40% 的宽度。
        float pa = PANEL_ASPECT;
        if (pa < 0.2f || pa > 5f) pa = sw / Math.max(1f, (float) sh);
        if (pa < 0.2f) pa = 1f;
        int cw, ch0;
        if (sw / (double) sh > pa) {
            ch0 = sh;
            cw = Math.max(2, Math.round(sh * pa));
        }
        else {
            cw = sw;
            ch0 = Math.max(2, Math.round(sw / pa));
        }
        cw = Math.max(2, cw & ~1);              // yuv420 要求偶数
        ch0 = Math.max(2, ch0 & ~1);
        int cx = Math.max(0, (sw - cw) / 2);
        int cy = Math.max(0, (sh - ch0) / 2);
        sessionAspect = pa;

        int[] od = outDim(cw, ch0, targetH);
        int dw = Math.max(2, od[0] & ~1);       // yuv420 要求偶数
        int dh = Math.max(2, od[1] & ~1);
        final int frameBytes = dw * dh * 4;
        final int port = pickFreePort();
        final long frameDur = Math.max(1_000_000L, Math.round(1e9 / playFps));
        final double fps = playFps;

        System.out.println(String.format(java.util.Locale.ROOT,
            "[sanr 视频背景] ffmpeg 解码 %s | 源 %dx%d @ %.2ffps%s → 输出 %dx%d @ %.2ffps（%d KB/帧）",
            java.nio.file.Path.of(path).getFileName(), sw, sh, rawFps,
            (cw == sw && ch0 == sh) ? ""
                : String.format(java.util.Locale.ROOT, "（按面板 %.2f 裁到 %dx%d）", pa, cw, ch0),
            dw, dh, playFps, frameBytes / 1024));

        final int cap = ringCap(frameBytes);
        if (cap < RING_FRAMES) {
            System.out.println(String.format(java.util.Locale.ROOT,
                "[sanr 视频背景] 高分辨率：环形缓冲 %d → %d 帧（约 %d MB）", RING_FRAMES, cap,
                (long) cap * frameBytes / (1024 * 1024)));
        }
        java.util.ArrayDeque<Frame> ring = new java.util.ArrayDeque<>(cap + 8);
        int gen = ++frameGen;
        ringRef = ring;
        frameDurNs = frameDur;
        playStartNs = 0;
        shownIdx = 0;
        lastPullNs = 0;
        sessionH = targetH;

        Process proc = null;
        java.nio.channels.SocketChannel sock = null;   // ★ 提到 try 外，finally 才能只关自己这条
        int produced = 0;
        try {
            java.util.List<String> cmd = new java.util.ArrayList<>();
            cmd.add(ff);
            cmd.add("-hide_banner");
            cmd.add("-loglevel"); cmd.add("error");
            cmd.add("-nostdin");
            // ★ 限制 ffmpeg 的线程数：它默认按 CPU 核数开（8 线程），
            //   和渲染线程抢核 → 帧生成时间忽长忽短，看起来就是"抽"。
            //   ★ 按**源**高度给（sh）：解码成本取决于源分辨率，
            //     1080p 源配 480p 输出时仍然是在解 1080p。
            cmd.add("-threads"); cmd.add(String.valueOf(decodeThreads(sh)));
            // 滤镜（scale/fps）也默认多线程，这里只要 1 个：缩放本来就是 memory-bound
            cmd.add("-filter_threads"); cmd.add("1");
            // 本地文件探测不用 5MB/5 秒那么久：实测首帧启动 154ms → 134ms
            cmd.add("-probesize"); cmd.add("1000000");
            cmd.add("-analyzeduration"); cmd.add("2000000");
            cmd.add("-stream_loop"); cmd.add("-1");          // 无限循环，省掉 EOF 重开进程
            cmd.add("-i"); cmd.add(path);
            cmd.add("-an");
            // 滤镜链：crop（零成本，改指针）→ scale → fps（只有真需要时才加）
            StringBuilder vf = new StringBuilder();
            if (cw != sw || ch0 != sh) {
                vf.append("crop=").append(cw).append(':').append(ch0).append(':')
                    .append(cx).append(':').append(cy).append(',');
            }
            vf.append("scale=").append(dw).append(':').append(dh).append(":flags=bilinear");
            // ★ 源本身就是标准恒定帧率、且播放帧率没被对齐改动时，不要 fps 滤镜：
            //   那是个每帧都要算时间戳的空操作。VFR 源或对齐改过速度时仍要保留（转 CFR）。
            boolean cfr = Math.abs(rawFps - stdFps) / Math.max(0.001, stdFps) < 0.01;
            if (!cfr || Math.abs(stdFps - fps) > 0.01) {
                vf.append(",fps=").append(String.format(java.util.Locale.ROOT, "%.4f", fps));
            }
            cmd.add("-vf"); cmd.add(vf.toString());
            cmd.add("-f"); cmd.add("rawvideo");
            // ★ 必须 rgba，不能 bgra！
            //   NativeImage 是 RGBA（GL_RGBA，内存首字节 = R），jcodec 路径也是
            //   按 R,G,B,A 字节序写的。原来这里写 bgra，整幅画面红蓝互换：
            //   粉发变青、紫瞳变绿 —— 「颜色不对」就是这么来的。
            cmd.add("-pix_fmt"); cmd.add("rgba");
            // ★ 不用 stdout 管道：实测管道只有 ~57fps（98MB/s 带宽不够），
            //   换回环 TCP 后 260fps —— 同一个进程、同一份数据，只是传输方式不同。
            cmd.add("tcp://127.0.0.1:" + port + "?listen=1");

            ProcessBuilder pb = newFfPb(ff, cmd);
            pb.redirectErrorStream(false);
            // ★ stderr 必须丢掉：ffmpeg 解到坏帧会往 stderr 刷日志，
            //   没人读的话管道满了它自己就阻塞 → 画面冻住（而且很难查）。
            pb.redirectError(java.lang.ProcessBuilder.Redirect.DISCARD);
            proc = pb.start();
            ffProc = proc;

            sock = connectWithRetry(port, 5000L);
            if (sock == null) {
                System.out.println("[sanr 视频背景] ffmpeg TCP 端口连不上，回退 jcodec");
                return false;
            }
            ffSock = sock;
            // ★ 不走 InputStream：SocketChannel.read(directBuffer) 由 JVM 直接写进
            //   NativeImage 的原生内存，省掉「socket → byte[] → NativeImage」两次拷贝
            //   （1080p 一帧 8.3MB，两次就是 16.6MB/帧 的纯搬运）。
            while (alive(mySession)) {
                int sz;
                synchronized (ring) {
                    sz = ring.size();
                }
                if (sz >= cap) {
                    Thread.sleep(4);        // 缓冲够了就歇着
                    continue;
                }
                com.mojang.blaze3d.platform.NativeImage img = takeImg(dw, dh);
                if (!readFully(sock, img.getPixelBytes())) {
                    recycleImg(img);
                    break;
                }
                if (!alive(mySession)) {
                    recycleImg(img);
                    break;
                }
                synchronized (ring) {
                    ring.add(new Frame(null, img, dw, dh, gen));
                }
                produced++;
            }
        }
        catch (Throwable t) {
            System.out.println("[sanr 视频背景] ffmpeg 读帧异常: " + t);
        }
        finally {
            if (proc != null) {
                try {
                    proc.destroy();
                }
                catch (Throwable ignored) {
                }
            }
            // ★★ 2026-11-16 竞态修复：只关**自己**这条 socket（局部变量 sock）。
            //   原来这里读静态 ffSock —— 若期间发生了自动降档/尺寸变化，
            //   restartForQuality() 已让新线程把 ffSock 换成新 socket，
            //   旧线程在 finally 里就会把**新线程的 socket 关掉** →
            //   新线程读帧失败 → 连锁重开 → 每次降档都多留一个 ffmpeg 进程
            //   （表现就是内存/进程数只增不减）。
            if (sock != null) {
                try {
                    sock.close();
                }
                catch (Throwable ignored) {
                }
            }
            if (ffSock == sock) ffSock = null;
            if (ffProc == proc) ffProc = null;
            if (ringRef == ring) ringRef = null;
            drainRing(ring);
        }
        if (produced == 0) {
            System.out.println("[sanr 视频背景] ffmpeg 没产出任何帧，回退 jcodec：" + path);
            return false;
        }
        return true;
    }

    private static void decodeLoopJcodec(String path, int mySession) {
        System.out.println("[sanr 视频背景] 开始解码 " + path);
        final java.util.ArrayDeque<Frame> ring = new java.util.ArrayDeque<>(RING_FRAMES + 8);
        try {
            java.nio.file.Path fp = Path.of(path);
            long fileSize = java.nio.file.Files.size(fp);
            if (fileSize > 300L * 1024 * 1024) {
                System.out.println("[sanr 视频背景] 文件过大 " + (fileSize / 1048576) + " MB（上限 300 MB）");
                if (alive(mySession)) running = false;
                return;
            }
            byte[] fileData = java.nio.file.Files.readAllBytes(fp);

            // ---- 源帧率：不能写死（写死会放成倍速），也不能全信容器元数据 ----
            var fg0 = org.jcodec.api.FrameGrab.createFrameGrab(new MemChannel(fileData));
            double rawFps = 60.0;
            boolean fpsOk = false;
            try {
                var meta = fg0.getVideoTrack().getMeta();
                int tf = meta.getTotalFrames();
                double dur = meta.getTotalDuration();
                if (tf > 0 && dur > 0.05) {
                    rawFps = tf / dur;
                    fpsOk = true;
                }
            }
            catch (Throwable ignored) {
            }
            if (!fpsOk || rawFps < 4 || rawFps > MAX_FPS) rawFps = 60.0;
            final double srcFps = rawFps;
            // ★ 吸附标准帧率：容器算出来常是 40.09 / 59.94 / 23.976 这种毛刺，
            //   直接当时间基准会每 10 秒偏一帧，越放越飘（40.09 被当成 40.09 播 → 累计漂移）。
            final double stdFps = snapToStandard(rawFps);
            double playFps = stdFps;

            // ★ 帧率对齐刷新率：只有「刷新率 ÷ 整数」时，每帧才占同样多次刷新。
            //   200Hz 上 60fps = 每帧 3.33 次刷新（3,3,4,3,3,4 循环）→ 怎么排都不匀，这就是"抽"。
            //   对齐到 200/3 = 66.67fps（每帧正好 3 次刷新）→ 节奏完全均匀，代价是快 11%。
            //   24/25/30/40/50/100 这些本来就能整除的，速度变化都在 5% 以内。
            String alignNote;
            int hz = REFRESH_HZ;
            if (!ALIGN) {
                alignNote = "（帧率对齐已关 → 原速，除不尽的会 3,4 交替）";
            }
            else if (hz < 40) {
                alignNote = "（没读到刷新率 → 原速）";
            }
            else {
                int bestK = 0;
                double bestFps = stdFps, bestErr = Double.MAX_VALUE;
                for (int k = 1; k <= 10; k++) {
                    double cand = hz / (double) k;
                    if (cand < 15) break;
                    double err = Math.abs(cand - stdFps) / stdFps;
                    if (err < bestErr - 1e-9) {
                        bestErr = err;
                        bestFps = cand;
                        bestK = k;
                    }
                }
                if (bestK > 0 && bestErr <= ALIGN_TOL) {
                    playFps = bestFps;
                    alignNote = String.format(java.util.Locale.ROOT,
                        "（对齐 %dHz：每帧 %d 次刷新，速度 %+.1f%%）",
                        hz, bestK, (bestFps / stdFps - 1.0) * 100.0);
                }
                else {
                    alignNote = String.format(java.util.Locale.ROOT,
                        "（%dHz 除不尽 %.2ffps，保持原速 → 会 3,4 交替）", hz, stdFps);
                }
            }
            // ★ 目标高度在会话开始时**快照一次**：中途变化会让环形缓冲里同时存在
            //   两种尺寸的帧 → 纹理反复重建 + 画面跳。要换尺寸就重开会话。
            final int targetH = effectiveTargetH();
            sessionH = targetH;
            final long frameDur = Math.max(1_000_000L, Math.round(1e9 / playFps));
            // jcodec 路径拿不到确切的输出宽，按 16:9 估单帧字节，只用来限制环形缓冲帧数
            final int approxFrameBytes = (int) Math.max(64 * 1024L,
                (long) (targetH * (16.0 / 9.0)) * targetH * 4L);
            final int cap = ringCap(approxFrameBytes);
            System.out.println("[sanr 视频背景] 源帧率 " + fmt(srcFps) + " fps"
                + (Math.abs(srcFps - stdFps) > 0.001 ? " → 标准 " + fmt(stdFps) : "")
                + " → 播放 " + fmt(playFps) + " fps（每帧 "
                + (frameDur / 1_000_000L) + " ms）" + alignNote
                + "，输出高度 " + targetH + "p"
                + (autoScale < 0.999 ? "（已自适应降档 " + Math.round(autoScale * 100) + "%）" : "")
                + "，环形缓冲 " + cap + " 帧");

            // ---- ★ 播放权交给渲染线程：它按时间取帧，视频跟渲染时钟走 ----
            // 为什么不用独立播放线程：显示器 200Hz，30/60fps 都除不尽，
            // 播放线程自己定时 → 和渲染节拍互相拍频，看起来就是一抽一抽。
            frameGen++;
            ringRef = ring;
            frameDurNs = frameDur;
            playStartNs = 0;
            shownIdx = 0;
            lastPullNs = 0;

            Thread decoder = new Thread(() -> {
                int framesInRound = 0;
                var grab = fg0;
                try {
                    while (alive(mySession)) {
                        int sz;
                        synchronized (ring) {
                            sz = ring.size();
                        }
                        if (sz >= cap) {
                            Thread.sleep(4);      // 缓冲够了就歇着，别跟渲染线程抢 CPU
                            continue;
                        }
                        org.jcodec.common.model.Picture pic;
                        try {
                            pic = grab.getNativeFrame();
                        }
                        catch (java.io.EOFException eof) {
                            pic = null;
                        }
                        catch (Throwable t) {
                            System.out.println("[sanr 视频背景] 解码异常: " + t);
                            pic = null;
                        }
                        if (pic == null) {
                            if (!alive(mySession)) break;
                            if (framesInRound == 0) break;   // 这一轮一帧都没解出来 → 收工
                            framesInRound = 0;
                            // 读到头 → 从头再来（首尾帧几乎一样，接缝看不出来）
                            grab = org.jcodec.api.FrameGrab.createFrameGrab(new MemChannel(fileData));
                            continue;
                        }
                        int[] od = outDim(pic.getWidth(), pic.getHeight(), targetH);
                        int[] reuse = takeBuffer(od[0] * od[1]);
                        Frame frame = convertToPixels(pic, reuse, targetH);
                        if (frame == null) {
                            recycle(reuse);
                            break;
                        }
                        if (reuse != null && frame.px != reuse) recycle(reuse);   // 尺寸不符，还回去
                        if (!alive(mySession)) break;
                        framesInRound++;
                        synchronized (ring) {
                            ring.add(frame);
                        }
                    }
                }
                catch (Throwable t) {
                    System.out.println("[sanr 视频背景] 解码线程: " + t);
                }
                finally {
                    if (ringRef == ring) ringRef = null;
                    drainRing(ring);
                }
            }, "sanr-video-decode");
            decoder.setDaemon(true);
            try {
                // ★ 原来给 NORM-2，实测在四核 + 250 mod 环境里被渲染/区块线程长期挤掉，
            //   解码只有需求的一半 → 环形缓冲永远填不满（壁纸一卡一卡）。
            decoder.setPriority(Thread.NORM_PRIORITY);
            }
            catch (Throwable ignored) {
            }
            decoder.start();
        }
        catch (Throwable t) {
            t.printStackTrace();
            System.out.println("[sanr 视频背景] 解码结束: " + t);
            if (alive(mySession)) {          // 旧会话失败不影响新视频
                running = false;
                cur = null;                  // 解不出来 → 回默认背景
                failPath = path;
                failCooldownUntil = System.currentTimeMillis() + 15000L;
            }
        }
    }

    /**
     * 渲染线程每帧调一次：推进视频（★ 必须在读 width()/height() 之前调用，
     * 因为播放权已交给渲染线程，cur 只有在 pull 之后才有值）。
     */
    public static void tick() {
        // 面板大小 / 宽高比 / 画质 / 自适应降档 变化超过阈值 → 重开解码会话，
        // 否则环形缓冲里会混着两种尺寸的帧，纹理反复重建、画面跳。
        int want = effectiveTargetH();
        int cur = sessionH;
        boolean sizeChanged = cur > 0 && Math.abs(want - cur) > 32;
        // ★ 宽高比变了也要重开：解码时的 crop 是按旧比例裁的，不重开会画面错位/拉长
        float pa = PANEL_ASPECT;
        boolean aspectChanged = cur > 0 && pa > 0.2f && sessionAspect > 0.2f
            && Math.abs(pa - sessionAspect) > 0.04f;
        if (sizeChanged || aspectChanged) {
            restartForQuality();
        }
        pullFrameByTime();
    }

    /**
     * 渲染线程每帧调一次：按「现在应该是第几帧」从环形缓冲取帧。
     *
     * <p>这样视频的推进完全跟随渲染时钟 —— 渲染快就快、渲染慢就丢帧，
     * 不会出现「播放线程按 30fps 推、渲染按别的节奏采样」造成的拍频抖动。
     */
    private static void pullFrameByTime() {
        java.util.ArrayDeque<Frame> ring = ringRef;
        long durNs = frameDurNs;
        long now = System.nanoTime();
        // 渲染节拍统计（10 秒一条，用来判断到底是渲染慢还是视频慢）
        pullCount++;
        if (SanrLog.debug() && now - lastStatNs > 10_000_000_000L) {
            double rate = pullCount * 1e9 / Math.max(1L, now - lastStatNs);
            long uc = upCount;
            double uavg = uc > 0 ? upCostNs / 1_000_000.0 / uc : 0;
            upCount = 0;
            upCostNs = 0;
            System.out.println(String.format(java.util.Locale.ROOT,
                "[sanr 视频背景] 渲染节拍 %.1f fps（10 秒 %d 次取帧，已显示 %d 帧，缓冲 %d，"
                    + "目标 %s fps，欠载 %d 次，上传 %.2f ms/帧%s）",
                rate, pullCount, shownIdx, ring == null ? 0 : ring.size(),
                fmt(1e9 / Math.max(1L, durNs)), underruns, uavg,
                underruns > 5 ? " ★解码跟不上" : ""));
            int ur = underruns;
            lastStatNs = now;
            pullCount = 0;
            underruns = 0;
            // 10 秒里欠载 >30 次（平均每秒 3 次）= 解码产能明显不够；
            // 或者**每帧上传 >4ms**（60fps 就是 24% 的帧时间，1080p 档最容易踩到）
            // → 都会拖慢渲染。两种情况都降一档分辨率重开。最多降到 50%。
            boolean slowUpload = uavg >= 4.0;
            if ((ur > 30 || slowUpload) && autoScale > 0.52) {
                autoScale = Math.max(0.5, autoScale * 0.75);
                System.out.println("[sanr 视频背景] 跟不上（10 秒欠载 " + ur + " 次，上传 "
                    + fmt(uavg) + " ms/帧）→ 自动降到 "
                    + Math.round(autoScale * 100) + "% 分辨率重开解码");
                restartForQuality();
                return;
            }
        }
        if (ring == null || durNs <= 0) return;
        if (playStartNs == 0 || now - lastPullNs > 400_000_000L) {
            playStartNs = now;          // 首次 / 背包关了很久才开 → 重新起算
            shownIdx = 0;
        }
        lastPullNs = now;
        long due = (now - playStartNs) / durNs;
        int guard = 0;
        while (shownIdx < due && guard++ < 12) {
            Frame f;
            synchronized (ring) {
                f = ring.poll();
            }
            if (f == null) {
                underruns++;
                playStartNs = now - shownIdx * durNs;   // 欠载：暂停计时，别累积积压
                break;
            }
            Frame old = cur;
            cur = f;
            frameSeq++;
            shownIdx++;
            if (old != null && old != f) {
                if (old.gen == frameGen) recycleFrame(old);
                else if (old.img != null) {         // 旧会话帧：显式释放 native 内存
                    try {
                        old.img.close();
                    }
                    catch (Throwable ignored) {
                    }
                }
            }
            if (SanrLog.debug() && ++frameCount % 300 == 0) {
                System.out.println("[sanr 视频背景] 已显示 " + frameCount + " 帧");
            }
        }
    }

    /** 把环形缓冲里的帧缓冲还回静态池（跳过当前正在显示的那一帧） */
    private static void drainRing(java.util.ArrayDeque<Frame> ring) {
        Frame keep = cur;
        java.util.List<Frame> tmp = new java.util.ArrayList<>();
        synchronized (ring) {
            tmp.addAll(ring);
            ring.clear();
        }
        for (Frame f : tmp) {
            if (f == null || f == keep) continue;
            // ★ 2026-11-16：旧会话（降档/改尺寸前的）帧尺寸不同，回池后
            //   永远匹配不上新尺寸，白占 64MB 池子 → 直接 close。
            if (f.gen != frameGen) {
                if (f.img != null) {
                    try {
                        f.img.close();
                    }
                    catch (Throwable ignored) {
                    }
                }
                // jcodec 的 int[] 是 Java 堆，交给 GC 即可（不占 native 内存）
            }
            else {
                recycleFrame(f);
            }
        }
    }

    // ===== ffmpeg 路径用的 NativeImage 帧池 =====
    //
    // ★ 帧数据直接放在 NativeImage 的原生内存里（socket 直接读进去、上传时直接读出来），
    //   所以池子管的是 NativeImage，不是 byte[]。尺寸一变就换一批新的（旧的交给 GC 的
    //   Cleaner 释放），所以按宽高匹配而不是按字节数。
    private static final java.util.ArrayDeque<com.mojang.blaze3d.platform.NativeImage> IMG_POOL =
        new java.util.ArrayDeque<>();
    private static long imgPoolBytes = 0;

    private static com.mojang.blaze3d.platform.NativeImage takeImg(int w, int h) {
        synchronized (IMG_POOL) {
            for (java.util.Iterator<com.mojang.blaze3d.platform.NativeImage> it = IMG_POOL.iterator();
                 it.hasNext(); ) {
                com.mojang.blaze3d.platform.NativeImage im = it.next();
                if (im.getWidth() == w && im.getHeight() == h) {
                    it.remove();
                    imgPoolBytes -= (long) w * h * 4L;
                    return im;
                }
            }
        }
        // calloc=false：整帧马上会被 socket 读满，不需要先清零
        return new com.mojang.blaze3d.platform.NativeImage(w, h, false);
    }

    private static void recycleImg(com.mojang.blaze3d.platform.NativeImage im) {
        if (im == null) return;
        long b = (long) im.getWidth() * im.getHeight() * 4L;
        synchronized (IMG_POOL) {
            if (imgPoolBytes + b <= POOL_MAX_BYTES && IMG_POOL.size() < RING_FRAMES + 16) {
                IMG_POOL.add(im);
                imgPoolBytes += b;
                return;
            }
        }
        // ★ 2026-11-16：池满时原来直接 return，NativeImage 的 native 内存
        //   只能等 Cleaner（不确定何时跑）。1080p 一帧 8.3MB，自动降档时
        //   尺寸一换整池失效 → 短时间能堆上百 MB 原生内存。
        //   池外的一律显式 close，立刻归还 malloc 的内存。
        try {
            im.close();
        }
        catch (Throwable ignored) {
        }
    }

    /**
     * 把某一帧的 NativeImage 直接上传到已经建好的纹理。
     *
     * <p>★ 这是省掉「读进 byte[] 再 memcpy 到 upImg」两次搬运的关键。
     * GL 后端的实现就是同步的 {@code glTexSubImage2D(..., ByteBuffer)}，
     * 传完数据已经进显存，这块内存可以立刻复用。
     */
    private static void uploadImage(int w, int h,
                                    com.mojang.blaze3d.platform.NativeImage img) {
        // 第一次：先建纹理，**然后继续把这一帧传上去**（否则头一帧是黑的）
        if (tex == null) uploadTexture(w, h);
        if (tex == null) return;
        var gt = tex.getTexture();
        if (gt == null) return;
        com.mojang.blaze3d.systems.RenderSystem.getDevice()
            .createCommandEncoder().writeToTexture(gt, img);
    }

    /** RGBA 字节 → NativeImage（RGBA，同布局），一次 memcpy */
    private static void writePixels(com.mojang.blaze3d.platform.NativeImage img,
                                    byte[] data, int w, int h) {
        long addr = img.getPointer();
        int len = w * h * 4;
        if (addr != 0) {
            // ★ Unsafe.copyMemory 是纯内存拷贝（不进出 JNI），比 ByteBuffer.put(byte[])
            //   每帧省 0.2~0.4ms（1080p 一次 8.3MB）。拿不到 Unsafe 就退回原路。
            if (UNSAFE != null) {
                UNSAFE.copyMemory(data, sun.misc.Unsafe.ARRAY_BYTE_BASE_OFFSET, null, addr, len);
            }
            else {
                org.lwjgl.system.MemoryUtil.memByteBuffer(addr, len).put(data, 0, len);
            }
            return;
        }
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int i = (y * w + x) * 4;
                int r = data[i] & 0xFF, g = data[i + 1] & 0xFF, b = data[i + 2] & 0xFF;
                int a = data[i + 3] & 0xFF;
                // NativeImage 要的是 ABGR int（小端落盘 = R,G,B,A）
                img.setPixel(x, y, (a << 24) | (b << 16) | (g << 8) | r);
            }
        }
    }

    /** 输出尺寸：优先按 TARGET_H 定高，否则按 MAX_W 限制宽度 */
    private static int[] outDim(int sw, int sh, int targetH) {
        double k;
        int th = targetH;
        if (th > 0) k = th / (double) sh;
        else k = Math.min(1.0, MAX_W / (double) sw);
        // ★ 永不放大：源比目标分辨率小就保持原尺寸（放大只多花 CPU，不会更清楚）
        k = Math.min(k, 1.0);
        int dw = Math.max(1, (int) (sw * k));
        int dh = Math.max(1, (int) (sh * k));
        // ★ 宽上限 2048：1080p 是 1920 宽，原来卡 1600 会把 1080p 档偷偷缩成 1600x900
        if (dw > 2048) {                       // 安全上限
            dh = Math.max(1, (int) (dh * 2048.0 / dw));
            dw = 2048;
        }
        return new int[]{dw, dh};
    }

    // 缩放下标查表（同一个视频尺寸一直复用，避免每帧几万次除法）
    private static int[] SX = null, SY = null;
    private static int mapSW = -1, mapSH = -1, mapDW = -1, mapDH = -1;

    /**
     * YUV420 → ARGB（整数运算 + 下标查表）。
     *
     * <p>原来用 double 算 1.402/0.34414/…，每帧几万次浮点+除法。
     * 改成 BT.601 的定点系数后实测 **快 3.8 倍**，和旧算法逐像素对比：
     * 平均差 0.05、最大差 1（肉眼不可见）。
     */
    private static Frame convertToPixels(org.jcodec.common.model.Picture pic, int[] reuse,
                                         int targetH) {
        int sw = pic.getWidth(), sh = pic.getHeight();
        if (sw <= 0 || sh <= 0) return null;

        byte[] y = pic.getPlaneData(0);
        byte[] u = pic.getPlaneData(1);
        byte[] v = pic.getPlaneData(2);
        if (y == null || u == null || v == null) return null;

        int yStride = Math.max(sw, y.length / sh);
        int uvStride = sw / 2;   // ★ 正确值：w/2（不要用 u.length/uvH，那会错位）

        int[] od = outDim(sw, sh, targetH);
        int dw = od[0], dh = od[1];
        double k = dw / (double) sw;
        // 复用池里的缓冲（尺寸不符才新建）—— 避免每帧 909 KB 的分配
        int[] out = (reuse != null && reuse.length == dw * dh) ? reuse : new int[dw * dh];

        if (SX == null || sw != mapSW || sh != mapSH || dw != mapDW || dh != mapDH) {
            SX = new int[dw];
            SY = new int[dh];
            for (int dx = 0; dx < dw; dx++) SX[dx] = Math.min(sw - 1, (int) (dx / k));
            for (int dy = 0; dy < dh; dy++) SY[dy] = Math.min(sh - 1, (int) (dy / k));
            mapSW = sw; mapSH = sh; mapDW = dw; mapDH = dh;
        }
        final int[] sxMap = SX, syMap = SY;

        for (int dy = 0; dy < dh; dy++) {
            int sy = syMap[dy];
            int yRow = sy * yStride;
            int uvRow = (sy >> 1) * uvStride;
            int oRow = dy * dw;
            for (int dx = 0; dx < dw; dx++) {
                int sx = sxMap[dx];
                int ci = uvRow + (sx >> 1);
                // Y 平面在这个解码路径里带 -128 偏移，要加回来
                int yy = ((y[yRow + sx] & 0xFF) + 128) & 0xFF;
                int uu = u[ci];          // 有符号（已居中）
                int vv = v[ci];
                int r = clamp255(yy + ((359 * vv + 128) >> 8));
                int g = clamp255(yy - ((88 * uu + 183 * vv + 128) >> 8));
                int b = clamp255(yy + ((454 * uu + 128) >> 8));
                // ABGR 格式（IntBuffer 直写进 NativeImage 的内存布局）
                out[oRow + dx] = 0xFF000000 | (b << 16) | (g << 8) | r;
            }
        }
        return new Frame(out, null, dw, dh, frameGen);
    }

    private static int clamp255(int v) {
        return v < 0 ? 0 : v > 255 ? 255 : v;
    }


    // ===== 高速像素写入：Unsafe 直写原生内存（零 JNI 调用） =====
    private static final sun.misc.Unsafe UNSAFE = getUnsafe();
    private static sun.misc.Unsafe getUnsafe() {
        try {
            java.lang.reflect.Field f = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
            f.setAccessible(true);
            return (sun.misc.Unsafe) f.get(null);
        }
        catch (Throwable t) {
            return null;   // 退回慢速路径
        }
    }

    /**
     * 批量写像素到 NativeImage。
     * 用 IntBuffer 一次性拷贝（比逐像素 setPixel/memPutInt 快一个数量级）。
     * ARGB→ABGR 转换在 convertToPixels 里预做，这里零转换。
     */
    private static void writePixels(com.mojang.blaze3d.platform.NativeImage img,
                                     int[] data, int w, int h) {
        long addr = img.getPointer();
        if (addr != 0) {
            org.lwjgl.system.MemoryUtil.memByteBuffer(addr, w * h * 4)
                .asIntBuffer().put(data);
            return;
        }
        for (int y = 0; y < h; y++) {
            int row = y * w;
            for (int x = 0; x < w; x++) {
                img.setPixel(x, y, data[row + x]);
            }
        }
    }
}
