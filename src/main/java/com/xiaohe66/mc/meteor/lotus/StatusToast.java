/*
 * sanr：状态提示（自由相机开/关时短暂显示一行字）
 *
 * 性能设计（2026-11-18 优化）：
 *  1) Freecam 模块引用只解析一次并缓存 —— 原实现每帧走 Modules.get().get(Class)
 *     的 HashMap 查找，即使提示根本没在显示。
 *  2) 文字的字形序列（FormattedCharSequence）+ 测量宽度只在**状态切换那一帧**算一次，
 *     之后每帧只用缓存值 —— 原实现每帧 render() 都调 font.width(s)，
 *     那会逐字形遍历 + bidi 重排，中文尤其贵。
 *  3) 到期的帧直接 return，不碰 pose / fill / font。
 *
 * 计时仍用 nanoTime（「显示时长」可带小数，tick 粒度太粗）。
 */
package com.xiaohe66.mc.meteor.lotus;

import meteordevelopment.meteorclient.events.render.Render2DEvent;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import net.minecraft.client.Minecraft;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;

public final class StatusToast {

    /** Freecam 模块引用：找到就缓存；找不到每隔一段时间重试（启动期可能还没注册） */
    private static Module freecam = null;
    private static long nextFreecamTryNs = 0L;

    private static boolean lastFreecam = false;
    private static boolean inited = false;

    /** 到期时间（nanoTime）；0 = 不显示 */
    private static long untilNs = 0L;

    /**
     * 界面打开期间「按住」计时：在慧星 GUI 里点模块开关时，提示会被界面挡住，
     * 等关掉界面的 3 秒早过完了 —— 这就是「有时候不弹」的真正原因。
     * true = 计时一直在续期，直到界面关闭才开始倒数。
     */
    private static boolean holdUntilScreenClosed = false;
    /** 续期用的时长（毫秒），切换时记下 */
    private static long holdMs = 3000L;
    // ---- 相机脱离检测的抖动抑制 ----
    private static double lastCamDist = -1;      // 最近一次算出的相机-眼睛距离（格）
    private static boolean camRawLast = false;   // 上一帧原始判定
    private static int camSameFrames = 0;        // 连续相同帧数
    private static boolean camStableOn = false;  // 去抖后的结果


    // ---- 切换时算好的显示快照（显示期间不再重算）----
    private static FormattedCharSequence cachedSeq = null;
    private static int cachedWidth = -1;       // 未缩放的字体宽度
    private static int cachedHeight = -1;

    private StatusToast() {
    }

    // ---- Tweakeroo 的自由相机（很多整合包里玩家用的是它，不是 Meteor 的）----
    private static java.lang.reflect.Field fTweakFreecam = null;
    private static boolean tweakResolved = false;

    /**
     * 扫「当前激活的模块」里有没有名字叫 Freecam / 自由相机 的。
     *
     * <p>比按 class 取实例更可靠：不管它是慧星本体的、还是某个附件按同名注册的，
     * 只要它现在是激活状态就能抓到。
     */
    private static boolean activeFreecamModule() {
        try {
            java.util.Collection<Module> act = Modules.get().getActive();
            if (act == null) return false;
            for (Module m : act) {
                if (m == null) continue;
                String n = (m.name == null ? "" : m.name.toLowerCase(java.util.Locale.ROOT));
                String t = (m.title == null ? "" : m.title.toLowerCase(java.util.Locale.ROOT));
                if (n.contains("freecam") || t.contains("freecam")
                    || n.contains("free cam") || n.contains("自由相机")
                    || n.contains("自由视角") || n.contains("freecamera")) {
                    return true;
                }
            }
        }
        catch (Throwable ignored) {
        }
        return false;
    }

    /**
     * ★★ 直接看「相机有没有脱离玩家」—— 不依赖任何模块名字。
     *
     * <p>慧星的 Freecam 把相机从玩家身上挪开（javap 确认它操作
     * {@code GameRenderer.mainCamera().position()}），并且会强制切回第一人称。
     * 所以判据是：**第一人称 + 相机位置离玩家眼睛超过 0.6 格**。
     *
     * <p>排除项：
     * <ul>
     *   <li>第三人称（F5）—— 相机本来就在身后，但那时 {@code getCameraType()}
     *       不是第一人称，直接排除</li>
     *   <li>骑乘（船/马）—— 相机挂在载具上，会误判</li>
     * </ul>
     */
    private static boolean cameraDetached() {
        try {
            Minecraft mc = Minecraft.getInstance();
            if (mc == null || mc.player == null || mc.gameRenderer == null) return false;
            if (mc.player.getVehicle() != null) return false;

            net.minecraft.client.CameraType ct = mc.options.getCameraType();
            if (ct == null || !ct.isFirstPerson()) return false;

            net.minecraft.client.Camera cam = mc.gameRenderer.mainCamera();
            if (cam == null) return false;
            net.minecraft.world.phys.Vec3 pos = cam.position();
            if (pos == null) return false;

            lastCamDist = Math.sqrt(pos.distanceToSqr(mc.player.getEyePosition()));
            // ★ 滞回：开要 >2 格（真正飞出去了），关要 <0.8 格。
            //   单阈值会抖（相机位置每帧和玩家插值不完全同步），实测一秒能翻 20 次。
            final double threshold = camStableOn ? 0.8 : 2.0;
            return lastCamDist > threshold;
        }
        catch (Throwable t) {
            return false;
        }
    }

    // ---- Tweelix 的自由相机（ink.mingyuan.tweelix，中文社区常用的那个）----
    private static Object tweelixInst = null;
    private static java.lang.reflect.Method mTweelixActive = null;
    private static boolean tweelixResolved = false;

    /**
     * Tweelix 的自由相机是否开着。
     *
     * <p>★ 为什么必须加：你这台机器上同时装了
     * Meteor / Tweakeroo / Tweelix 三套自由相机，实测 Meteor 的 Freecam
     * 从来没有被激活过（modules.nbt 里连条目都没有），真正在用的是
     * {@code ink.mingyuan.tweelix.feature.FreeCam}（单例，{@code isActive()}）。
     * 只监听 Meteor 就永远收不到状态变化。
     */
    private static boolean tweelixFreecam() {
        if (!tweelixResolved) {
            tweelixResolved = true;
            try {
                Class<?> c = Class.forName("ink.mingyuan.tweelix.feature.FreeCam");
                Object inst = c.getMethod("getInstance").invoke(null);
                tweelixInst = inst;
                mTweelixActive = c.getMethod("isActive");
            }
            catch (Throwable ignored) {
            }
        }
        if (mTweelixActive == null || tweelixInst == null) return false;
        try {
            return Boolean.TRUE.equals(mTweelixActive.invoke(tweelixInst));
        }
        catch (Throwable t) {
            return false;
        }
    }

    /**
     * Tweakeroo 的自由相机是否开着。
     *
     * <p>★ 为什么必须查它：日志实测 Meteor 的 Freecam 模块能找到、但
     * {@code isActive()} 永远是 false —— 玩家按的是 Tweakeroo 的快捷键
     * （整合包里它更常用）。只监听 Meteor 等于完全收不到状态变化。
     *
     * <p>Tweakeroo 的开关是 {@code FeatureToggle.TWEAK_FREE_CAMERA}（枚举），
     * 读它的 {@code getBooleanValue()}。
     */
    private static boolean tweakerooFreecam() {
        if (!tweakResolved) {
            tweakResolved = true;
            try {
                Class<?> ft = Class.forName("fi.dy.masa.tweakeroo.config.FeatureToggle");
                fTweakFreecam = ft.getField("TWEAK_FREE_CAMERA");
            }
            catch (Throwable ignored) {
            }
        }
        if (fTweakFreecam == null) return false;
        try {
            Object toggle = fTweakFreecam.get(null);
            java.lang.reflect.Method m = toggle.getClass().getMethod("getBooleanValue");
            return Boolean.TRUE.equals(m.invoke(toggle));
        }
        catch (Throwable t) {
            return false;
        }
    }

    /**
     * Freecam 模块：找到就永久缓存；找不到**每 2 秒重试一次**。
     * ★ 之前只试一次并永久缓存 null —— 如果第一次调用时 Meteor 还没注册完
     *   Freecam，这一整局都拿不到模块，状态提示完全失效（"一直开着却没用"）。
     */
    private static Module freecam() {
        if (freecam != null) return freecam;
        long now = System.nanoTime();
        if (now < nextFreecamTryNs) return null;
        nextFreecamTryNs = now + 2_000_000_000L;
        try {
            freecam = Modules.get().get(
                meteordevelopment.meteorclient.systems.modules.render.Freecam.class);
        }
        catch (Throwable ignored) {
        }
        return freecam;
    }

    /**
     * 每帧调一次：检测自由相机状态变化。
     * 只做一次布尔比较 + 一次 isActive()，其余什么都不碰。
     */
    public static void update(HardcoreHearts h) {
        Module fc = freecam();
        boolean meteorOn = false;
        if (fc != null) {
            try {
                meteorOn = fc.isActive();
            }
            catch (Throwable ignored) {
            }
        }
        // ★ 其它模组的自由相机（Tweelix / Tweakeroo）—— 默认也认，
        //   因为你这台机器上真正在用的很可能是 Tweelix 那个
        boolean otherOn = false;
        if (!meteorOn && h.toastWatchOtherFreecam.get()) {
            otherOn = tweelixFreecam() || tweakerooFreecam();
        }
        // ★ 相机脱离检测（带去抖）：任何实现只要把相机挪开就会命中
        final boolean rawCam = cameraDetached();
        if (rawCam == camRawLast) {
            if (camSameFrames < 1000) camSameFrames++;
        }
        else {
            camRawLast = rawCam;
            camSameFrames = 1;
        }
        if (camSameFrames >= 10) camStableOn = rawCam;   // 连续 10 帧一致才认
        final boolean cameraOn = camStableOn;

        final boolean modSweep = activeFreecamModule();
        boolean on = meteorOn || otherOn || cameraOn || modSweep;

        // ★ 界面还开着就不断把到期时间往后推 → 关掉界面才开始真正倒数 3 秒
        final boolean screenOpen = isScreenOpen();
        if (holdUntilScreenClosed) {
            if (screenOpen) {
                untilNs = System.nanoTime() + holdMs * 1_000_000L;
            }
            else {
                holdUntilScreenClosed = false;
            }
        }



        if (!inited) {
            inited = true;
            lastFreecam = on;
            return;                           // 首次只记状态，不弹提示
        }
        if (on == lastFreecam) return;        // ← 99.9% 的帧走这里就结束，连设置都不读
        lastFreecam = on;

        // ★ 只有切换这一帧才读设置
        double durationSec = h.toastDuration.get();

        // ---- 以下都是「这次变化要不要弹」的过滤，逐条说明理由 ----
        // ① 世界/玩家没了（退出存档、切维度）—— 这时的关闭不是用户操作
        Minecraft mc0 = Minecraft.getInstance();
        if (mc0 == null || mc0.level == null || mc0.player == null) {
            return;
        }
        // ② 玩家死了 —— 慧星 Freecam 的「死亡时自动关闭」会触发一次关闭，
        //    这不是用户按的，是最常见的「不知道为什么弹了一行」
        if (mc0.player.isDeadOrDying()) {
            return;
        }
        // ③ 用户自己关掉了这一侧的提示
        if (on && !h.toastOnEnable.get()) return;
        if (!on && !h.toastOnDisable.get()) return;

        String onText = h.toastOnText.get();
        String offText = h.toastOffText.get();
        String t = on ? onText : offText;
        if (t == null || t.isEmpty()) {
            untilNs = 0L;
            cachedSeq = null;
            return;                           // 文字留空 = 这次不显示
        }

        // ★ 只在切换这一帧做 bidi + 字形测量，之后整段显示期直接复用
        try {
            Minecraft mc = Minecraft.getInstance();
            cachedSeq = (mc == null || mc.font == null)
                ? null
                : Language.getInstance().getVisualOrder(FormattedText.of(t));
            cachedWidth = (cachedSeq == null) ? -1 : mc.font.width(cachedSeq);
            cachedHeight = (mc == null || mc.font == null) ? 9 : mc.font.lineHeight;
        }
        catch (Throwable e) {
            cachedSeq = null;
        }

        long ms = Math.max(200L, Math.round(durationSec * 1000.0));
        untilNs = cachedSeq == null ? 0L : System.nanoTime() + ms * 1_000_000L;
        if (untilNs != 0L && screenOpen) {
            // 在界面里切的（最常见就是在慧星模块列表点一下）→ 先按住，
            // 等玩家关掉界面再把完整时长走完
            holdMs = ms;
            holdUntilScreenClosed = true;
        }
    }

    /**
     * 给渲染循环用的一站式入口：显示期外只做一次 nanoTime 比较就返回，
     * 连设置都不去读（避免每帧 10 次 Setting.get()）。
     * 显示期内才读样式设置。
     */
    public static void renderIfVisible(Render2DEvent event, HardcoreHearts h) {
        // ★ HUD 编辑模式下常显示例文字，否则 3 秒到期后框消失，根本拖不到
        boolean editing = HudDrag.editMode;
        if (!editing && !visible()) return;

        if (editing && cachedSeq == null) {
            try {
                Minecraft mc = Minecraft.getInstance();
                String demo = h.toastOnText.get();
                if (demo == null || demo.isEmpty()) demo = "状态提示";
                cachedSeq = (mc == null || mc.font == null)
                    ? null : Language.getInstance().getVisualOrder(FormattedText.of(demo));
                cachedWidth = (cachedSeq == null) ? -1 : mc.font.width(cachedSeq);
                cachedHeight = (mc == null || mc.font == null) ? 9 : mc.font.lineHeight;
            }
            catch (Throwable ignored) {
            }
        }

        render(event, h,
            h.toastX.get(), h.toastY.get(), h.toastScale.get(),
            h.toastColor.get().getPacked(),
            h.toastBgColor.get().getPacked(),
            h.toastBgOn.get(), editing);
    }

    /**
     * 立刻显示一次（给「测试提示」按钮用）。
     *
     * <p>完全绕开自由相机状态检测，直接走「arm → 到期」这条路，
     * 所以能单独验证：绘制/位置/颜色是否正常。
     * 按钮是在 GUI 里点的，界面打开期间会自动续期，关掉界面才开始倒数。
     */
    public static void showNow(HardcoreHearts h) {
        String txt = h.toastOnText.get();
        if (txt == null || txt.isEmpty()) txt = "状态提示";
        try {
            Minecraft mc = Minecraft.getInstance();
            if (mc == null || mc.font == null) return;
            cachedSeq = Language.getInstance().getVisualOrder(FormattedText.of(txt));
            cachedWidth = mc.font.width(cachedSeq);
            cachedHeight = mc.font.lineHeight;
            double d = h.toastDuration.get();
            holdMs = Math.max(200L, Math.round(d * 1000.0));
            untilNs = System.nanoTime() + holdMs * 1_000_000L;
            holdUntilScreenClosed = isScreenOpen();
        }
        catch (Throwable ignored) {
        }
    }

    /** 当前是否开着任意界面（26.2 用 mc.gui.screen()，mc.screen 不可访问） */
    private static boolean isScreenOpen() {
        try {
            Minecraft mc = Minecraft.getInstance();
            return mc != null && mc.gui != null && mc.gui.screen() != null;
        }
        catch (Throwable t) {
            return false;
        }
    }

    /** 还该不该画（一次 nanoTime 比较，无分配） */
    public static boolean visible() {
        return untilNs != 0L && System.nanoTime() < untilNs;
    }

    /** 立刻隐藏（模块关闭 / 关掉开关时用） */
    public static void reset() {
        untilNs = 0L;
        cachedSeq = null;
        cachedWidth = -1;
        inited = false;
        lastFreecam = false;
    }

    /**
     * 画在屏幕指定位置（逻辑坐标，和原版 HUD 同一套）。
     * 显示期外直接返回；显示期内也只用缓存的序列和宽度，不碰 font.width。
     */
    public static void render(Render2DEvent event, HardcoreHearts owner,
                              int x, int y, double scale,
                              int textArgb, int bgArgb, boolean showBg,
                              boolean force) {
        if (!force && !visible()) return;     // ← 到期的帧零开销
        FormattedCharSequence seq = cachedSeq;
        if (seq == null || cachedWidth < 0) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.font == null) return;

        float sc = (float) Math.max(0.2, scale);
        int w = Math.round(cachedWidth * sc);
        int h = Math.round(cachedHeight * sc);

        // ★ 登记到 HUD 编辑：可以在「HUD 编辑器」里拖动，坐标写回设置
        if (owner != null) {
            HudDrag.tick(owner, x, y, w, h, owner.toastX, owner.toastY);
            x = owner.toastX.get();
            y = owner.toastY.get();
        }


        if (showBg && ((bgArgb >>> 24) & 0xFF) > 0) {
            event.graphics.fill(x - 3, y - 2, x + w + 3, y + h + 2, bgArgb);
        }

        var pose = event.graphics.pose();
        pose.pushMatrix();
        pose.translate(x, y);
        pose.scale(sc, sc);
        event.graphics.text(mc.font, seq, 0, 0, textArgb);
        pose.popMatrix();
    }
}
