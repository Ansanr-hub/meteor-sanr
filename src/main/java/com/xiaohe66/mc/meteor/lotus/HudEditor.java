/*
 * sanr：HUD 布局编辑模式
 */
package com.xiaohe66.mc.meteor.lotus;

import meteordevelopment.meteorclient.events.game.OpenScreenEvent;
import meteordevelopment.meteorclient.events.meteor.KeyInputEvent;
import meteordevelopment.meteorclient.events.meteor.MouseClickEvent;
import meteordevelopment.meteorclient.events.render.Render2DEvent;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.ColorSetting;
import meteordevelopment.meteorclient.settings.DoubleSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.misc.input.KeyAction;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.gui.screens.PauseScreen;
import org.lwjgl.glfw.GLFW;

import java.util.Map;

/**
 * 「HUD 编辑」—— 打开后进入布局编辑模式。
 *
 * <p>开启时自动释放鼠标（不用按 Esc 就能点），所有已接入 {@link HudDrag}
 * 的元素画黄框并可直接拖动；右上角有「退出编辑」按钮。
 */
public class HudEditor extends Module {


    public final meteordevelopment.meteorclient.settings.SettingGroup sgXaero =
        this.settings.createGroup("Xaero 小地图");

    public final meteordevelopment.meteorclient.settings.SettingGroup sgEditor =
        this.settings.createGroup("编辑界面");

    public final meteordevelopment.meteorclient.settings.Setting<Integer> xaeroDx =
        new meteordevelopment.meteorclient.settings.IntSetting.Builder()
            .name("小地图 X 偏移")
            .defaultValue(0)
            .min(-2000).max(2000).sliderRange(-500, 500)
            .build();

    public final meteordevelopment.meteorclient.settings.Setting<Integer> xaeroDy =
        new meteordevelopment.meteorclient.settings.IntSetting.Builder()
            .name("小地图 Y 偏移")
            .defaultValue(0)
            .min(-2000).max(2000).sliderRange(-500, 500)
            .build();

    public final meteordevelopment.meteorclient.settings.Setting<Boolean> xaeroDrag =
        new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
            .name("可拖动小地图")
            .defaultValue(true)
            .build();

    /** 默认关：那片清单文字会盖住帧率等真实 HUD 元素，看起来像「位置不对」 */
    public final Setting<Boolean> showElementList =
        new BoolSetting.Builder()
            .name("显示元素清单")
            .description("左上角列出已接入元素名与坐标。默认关；需要排查时再打开。")
            .defaultValue(false)
            .build();

    /** Esc 直接退出编辑，不再弹暂停菜单把模糊顶掉 */
    public final Setting<Boolean> escToExit =
        new BoolSetting.Builder()
            .name("Esc 退出编辑")
            .description("编辑时按 Esc 直接关闭 HUD 编辑，不弹暂停菜单。\n"
                + "★ 避免「暂停菜单打开 → 背景模糊消失，但编辑还开着」的状态。")
            .defaultValue(true)
            .build();

    // ---- 编辑时的背景模糊 ----
    public final Setting<Boolean> bgBlur =
        new BoolSetting.Builder()
            .name("背景模糊")
            .description("编辑时把游戏世界画面虚化，让黄框更清楚。")
            .defaultValue(true)
            .build();

    public final Setting<Integer> blurRadius =
        new IntSetting.Builder()
            .name("模糊强度")
            .description("0 = 不模糊，10 = 最糊。\n"
                + "★ 实现上临时接管原版「菜单背景模糊」选项，退出编辑会自动还原你的原设置。")
            .defaultValue(6).min(0).max(10).sliderRange(0, 10)
            .build();

    public final Setting<SettingColor> overlay =
        new ColorSetting.Builder()
            .name("蒙层颜色")
            .description("模糊之上叠的颜色，用来压暗/提亮背景。")
            .defaultValue(new SettingColor(10, 12, 18))
            .build();

    public final Setting<Double> overlayAlpha =
        new DoubleSetting.Builder()
            .name("蒙层浓度")
            .description("0 = 完全不叠色，1 = 纯色盖满。")
            .defaultValue(0.35).min(0.0).max(1.0).sliderRange(0.0, 1.0)
            .build();

    // ---- 对齐网格（点线） ----
    public final Setting<Boolean> showGrid =
        new BoolSetting.Builder()
            .name("对齐网格")
            .description("编辑时画等间距的点线网格，方便把元素摆整齐。")
            .defaultValue(true)
            .build();

    public final Setting<Integer> gridSpacing =
        new IntSetting.Builder()
            .name("网格间距")
            .description("相邻两条网格线的像素距离。调太小会因绘制量过大而自动不显示。")
            .defaultValue(64).min(16).max(256).sliderRange(16, 160)
            .build();

    public final Setting<Integer> gridPeriod =
        new IntSetting.Builder()
            .name("虚线周期")
            .description("点线的重复周期（像素）。越小点越密，越大越稀。")
            .defaultValue(8).min(4).max(32).sliderRange(4, 24)
            .build();

    public final Setting<SettingColor> gridColor =
        new ColorSetting.Builder()
            .name("网格颜色")
            .description("点线的颜色。")
            .defaultValue(new SettingColor(215, 220, 235))
            .build();

    public final Setting<Double> gridAlpha =
        new DoubleSetting.Builder()
            .name("网格不透明度")
            .description("0 = 看不见，1 = 完全不透明。")
            .defaultValue(0.45).min(0.0).max(1.0).sliderRange(0.0, 1.0)
            .build();

    /** 进入编辑前的原版模糊值；非空说明当前由我们接管 */
    private Integer savedBlurriness = null;
    private int lastAppliedRadius = -1;
    /** 一帧只 blur 一次（GuiRenderState 第二次调用会抛异常） */
    private long lastBlurFrame = -1L;
    /** 模糊诊断日志节流（2 秒一条，只在 HUD 编辑开着时写） */
    private long lastBlurLogMs = 0L;
    /** ★ 直接调用 processBlurEffect 的最小间隔保护：绝不允许一帧跑两次 PostChain */
    private long lastDirectBlurNs = 0L;
    /** 由 HudEditorBlurMixin 在「世界已画完、GUI 还没画」时累加，用来做诊断 */
    private int worldBlurRuns = 0;
    private int lastLoggedBlurRuns = 0;

    /** 把模糊状态写进游戏目录，出问题不用靠猜 */
    private void logBlur(String state, int radius, int opt, String screen, boolean first) {
        long now = System.currentTimeMillis();
        if (now - this.lastBlurLogMs < 2000L) return;
        this.lastBlurLogMs = now;
        try {
            java.io.File dir = mc.gameDirectory;
            if (dir == null) return;
            try (java.io.FileWriter w = new java.io.FileWriter(
                    new java.io.File(dir, "sanr-hudblur.log"), true)) {
                w.write(java.time.LocalDateTime.now() + " blur=" + state
                    + " radius=" + radius + " opt=" + opt
                    + " saved=" + (this.savedBlurriness != null)
                    + " first=" + first + " screen=" + screen + "\n");
            }
        }
        catch (Throwable ignored) {
        }
    }

    /** owner → 短名字（原来直接 toString()，输出 com.xxx.Module@hash 把屏幕糊满） */
    private static String shortName(Object o) {
        if (o == null) return "?";
        if (o instanceof String s) return s;
        try {
            java.lang.reflect.Field f = o.getClass().getField("name");
            Object v = f.get(o);
            if (v instanceof String str && !str.isEmpty()) return str;
        }
        catch (Throwable ignored) {
        }
        return o.getClass().getSimpleName();
    }

    /** 退出按钮的屏幕位置（每帧重算） */
    private int exitX = 0, exitY = 0, exitW = 0, exitH = 0;

    public HudEditor() {
        super(Sanr.SANR, "HUD 编辑", "显示 HUD 元素边框，直接拖动；自动释放鼠标，右上角一键退出。");
        this.sgEditor.add((Setting) this.showElementList);
        this.sgEditor.add((Setting) this.escToExit);
        this.sgEditor.add((Setting) this.bgBlur);
        this.sgEditor.add((Setting) this.blurRadius);
        this.sgEditor.add((Setting) this.overlay);
        this.sgEditor.add((Setting) this.overlayAlpha);
        this.sgEditor.add((Setting) this.showGrid);
        this.sgEditor.add((Setting) this.gridSpacing);
        this.sgEditor.add((Setting) this.gridPeriod);
        this.sgEditor.add((Setting) this.gridColor);
        this.sgEditor.add((Setting) this.gridAlpha);
        this.sgXaero.add((meteordevelopment.meteorclient.settings.Setting) this.xaeroDx);
        this.sgXaero.add((meteordevelopment.meteorclient.settings.Setting) this.xaeroDy);
        this.sgXaero.add((meteordevelopment.meteorclient.settings.Setting) this.xaeroDrag);
    }

    @Override
    public void onActivate() {
        HudDrag.editMode = true;

        // 记住原版的「菜单背景模糊」值，编辑期间由我们临时接管
        this.savedBlurriness = null;
        this.lastAppliedRadius = -1;
        this.lastBlurFrame = -1L;
        this.lastDirectBlurNs = 0L;
        try {
            this.savedBlurriness = mc.options.menuBackgroundBlurriness().get();
        }
        catch (Throwable ignored) {
        }

        try {
            mc.mouseHandler.releaseMouse();     // 唤出鼠标指针
        }
        catch (Throwable ignored) {
        }
    }

    @Override
    public void onDeactivate() {
        HudDrag.editMode = false;
        HudDrag.cancel();
        restoreBlurriness();

        try {
            if (mc.gui.screen() == null && !mc.mouseHandler.isMouseGrabbed()) {
                mc.mouseHandler.grabMouse();    // 回到游戏视角控制
            }
        }
        catch (Throwable ignored) {
        }
    }

    @EventHandler
    private void onClick(MouseClickEvent event) {
        if (!HudDrag.editMode) return;
        // ★ 有界面（彗星 GUI / 背包 / 设置）时，点击归界面处理。
        //   之前没判：在 GUI 里点到「退出」按钮所在的坐标，会把 HUD 编辑一起关掉。
        if (mc.gui != null && mc.gui.screen() != null) return;
        if (event.button() != 0) return;
        if (event.action == KeyAction.Release) return;

        double[] m = HudDrag.mouseGui();
        if (m[0] >= exitX && m[0] <= exitX + exitW
            && m[1] >= exitY && m[1] <= exitY + exitH) {
            event.cancel();
            this.toggle();      // 点退出按钮 = 关闭模块
        }
    }

    /**
     * Esc → 直接退出 HUD 编辑（**仅限没开界面时**）。
     *
     * <p>Meteor 的 {@code KeyboardHandlerMixin} 在 keyPress 的 HEAD 投递
     * {@code KeyInputEvent}；cancel 它会连带 {@code CallbackInfo.cancel()}，
     * 于是原版「Esc 打开暂停菜单」根本不会发生 —— 背景模糊也就不会被
     * {@code mc.gui.screen() != null} 判掉。
     *
     * <p>★ 2026-11-11 踩：HUD 编辑里打开彗星 GUI，按 Esc 想关掉 GUI，
     * 这一下会被本方法抢先吃掉并 {@code toggle()} → 退出 GUI 后编辑模式也没了。
     * 现在有界面时直接放行，Esc 归界面自己处理；关掉 GUI 后编辑模式还在。
     */
    @EventHandler
    private void onKey(KeyInputEvent event) {
        if (!HudDrag.editMode || !this.escToExit.get()) return;
        if (event.action != KeyAction.Press) return;
        if (event.key() != GLFW.GLFW_KEY_ESCAPE) return;
        if (mc.gui != null && mc.gui.screen() != null) return;
        event.cancel();
        this.toggle();
    }

    /** 兜底：键盘事件没投递时，暂停菜单要被打开也拦下来，同样退出编辑 */
    @EventHandler
    private void onOpenScreen(OpenScreenEvent event) {
        if (!HudDrag.editMode || !this.escToExit.get()) return;
        if (!(event.screen instanceof PauseScreen)) return;
        // 已经在某个界面里（例如从彗星 GUI 按 Esc）→ 暂停菜单是界面切换的副产物，
        // 不该顺带把 HUD 编辑关掉。只有「无界面时按 Esc 弹暂停菜单」才退出编辑。
        if (mc.gui != null && mc.gui.screen() != null) return;
        event.cancel();
        this.toggle();
    }

    /** 退出编辑时还原原版模糊选项，不污染玩家自己的视频设置 */
    private void restoreBlurriness() {
        if (this.savedBlurriness == null) return;
        try {
            mc.options.menuBackgroundBlurriness().set(this.savedBlurriness);
        }
        catch (Throwable ignored) {
        }
        this.savedBlurriness = null;
        this.lastAppliedRadius = -1;
    }

    // --------------------------------------------------------------------
    // 给 HudEditorBlurMixin 调用：模糊必须在「主 GuiRenderer.render() 的 HEAD」
    // 执行。那一刻 mainRenderTarget 里只有 renderLevel() 画好的世界，物品栏 /
    // 小地图 / 准心这些 HUD 元素还只是 guiRenderState 里的待绘制数据；
    // 若在 Render2DEvent（render 的 TAIL）才跑，HUD 已经画进 framebuffer，
    // 会被一起糊掉（用户 2026-11-12 反馈「物品栏和地图糊了」）。
    // --------------------------------------------------------------------

    /** @return 当前是否该由 mixin 执行背景模糊 */
    public boolean wantsWorldBlur() {
        if (!HudDrag.editMode || this.savedBlurriness == null) return false;
        if (!this.bgBlur.get() || this.blurRadius.get() <= 0) return false;
        try {
            return mc.gui == null || mc.gui.screen() == null;
        }
        catch (Throwable ignored) {
            return false;
        }
    }

    /** 由 mixin 在 GUI 绘制之前调用；内部做帧内去重，绝不重复跑 PostChain */
    public void runWorldBlur() {
        long now = System.nanoTime();
        if (now - this.lastDirectBlurNs < 1_000_000L) return;
        this.lastDirectBlurNs = now;
        try {
            mc.gameRenderer.processBlurEffect();
            this.worldBlurRuns++;
        }
        catch (Throwable ignored) {
        }
    }

    /** 诊断用：累计执行次数 */
    public int worldBlurRuns() {
        return this.worldBlurRuns;
    }

    /**
     * 编辑界面的背景：临时接管原版模糊半径 + 叠一层可自定义的蒙层。
     *
     * <p>26.2 真正的模糊 GPU pass 是 {@code GameRenderer.processBlurEffect()}
     * （{@code blur.json} → {@code box_blur.fsh}），半径取自
     * {@code GlobalSettingsUniform.MenuBlurRadius}，源头就是
     * {@code Options.menuBackgroundBlurriness}（0..10）。所以「强度可调」=
     * 编辑期间临时设置该选项，退出时由 {@link #restoreBlurriness()} 还原。
     *
     * <p><b>★ 模糊不在本方法执行</b>，而是由 {@code HudEditorBlurMixin} 注入
     * 主 {@code GuiRenderer.render()} 的 HEAD 调 {@link #runWorldBlur()}。
     * 那一刻 {@code mainRenderTarget} 里只有 {@code renderLevel()} 画好的世界；
     * 物品栏 / 小地图 / 准心还只是 {@code guiRenderState} 里的待绘制数据，
     * 会在模糊之后才画出来，因此保持清晰。<br>
     * 在 {@code Render2DEvent}（render 的 TAIL）跑是错的：那时 HUD 已经画进
     * framebuffer，会被一起糊掉（2026-11-12 用户反馈「物品栏和地图糊了」）。<br>
     * 往 {@code event.graphics} 插 {@code blurBeforeThisStratum()} 也不行：
     * 它绑的是 Meteor 自己 {@code new} 的独立 {@code GuiRenderState}，消费方
     * {@code MeteorMcGuiRenderer.draw()} 不会稳定产出模糊。<br>
     * ★ 有界面时交给原版 {@code Screen.extractBlurredBackground}，mixin 会让路。
     */
    /** @return 本帧是不是第一次绘制（调用方据此避免半透明内容叠两遍） */
    private boolean applyBackdrop(Render2DEvent event) {
        var g = event.graphics;
        int radius = this.bgBlur.get() ? this.blurRadius.get() : 0;

        // ★ 每帧确认「菜单背景模糊」还是我们设的值。
        int optNow = -1;
        if (this.savedBlurriness != null) {
            try {
                optNow = mc.options.menuBackgroundBlurriness().get();
                if (optNow != radius) mc.options.menuBackgroundBlurriness().set(radius);
                this.lastAppliedRadius = radius;
            }
            catch (Throwable ignored) {
            }
        }

        long stamp = 0L;
        try {
            stamp = mc.getFrameTimeNs();
        }
        catch (Throwable ignored) {
        }
        if (stamp == 0L) stamp = System.identityHashCode(g);
        boolean firstThisFrame = (stamp != this.lastBlurFrame);
        this.lastBlurFrame = stamp;

        // 每帧状态写 sanr-hudblur.log：head=N（mixin 本帧真的跑了几次）、
        // chain（post chain 是否可用）、snap（渲染状态里真实的 MenuBlurRadius）。
        if (firstThisFrame) {
            String state;
            String screenName = "?";
            try {
                var scr = (mc.gui == null) ? null : mc.gui.screen();
                screenName = (scr == null) ? "null" : scr.getClass().getSimpleName();
                boolean meteorGui = scr instanceof meteordevelopment.meteorclient.gui.WidgetScreen;

                int snap = -1;
                try {
                    snap = mc.gameRenderer.gameRenderState()
                        .optionsRenderState.menuBackgroundBlurriness;
                }
                catch (Throwable ignored) {
                }

                int runs = this.worldBlurRuns - this.lastLoggedBlurRuns;
                this.lastLoggedBlurRuns = this.worldBlurRuns;

                String chain;
                try {
                    chain = (mc.getShaderManager().getPostChain(
                            net.minecraft.resources.Identifier.withDefaultNamespace("blur"),
                            net.minecraft.client.renderer.LevelTargetBundle.MAIN_TARGETS) != null)
                            ? "ok" : "null";
                }
                catch (Throwable t) {
                    chain = "err:" + t.getClass().getSimpleName();
                }

                if (radius <= 0) {
                    state = "radius0";
                }
                else if (scr != null) {
                    state = meteorGui ? "meteor-gui" : "screen";
                }
                else {
                    state = (runs > 0) ? ("head=" + runs) : "head=NONE";
                }
                state += "/chain=" + chain + "/snap=" + snap;
            }
            catch (Throwable t) {
                state = "busy:" + t.getClass().getSimpleName();
            }
            logBlur(state, radius, optNow, screenName, true);
        }

        if (!firstThisFrame) return false;   // 蒙层/网格也不能一帧画两次，否则浓度翻倍

        double a = this.overlayAlpha.get();
        if (a > 0.0) {
            int alpha = (int) Math.round(Math.max(0.0, Math.min(1.0, a)) * 255.0);
            if (alpha > 0) {
                int rgb = this.overlay.get().getPacked() & 0x00FFFFFF;
                try {
                    g.fill(0, 0, event.screenWidth, event.screenHeight, (alpha << 24) | rgb);
                }
                catch (Throwable ignored) {
                }
            }
        }
        return true;
    }

    /** 等间距点线网格：画在蒙层之上、黄框之下，只在本帧第一次绘制时画 */
    private void drawGrid(Render2DEvent event) {
        if (!this.showGrid.get()) return;
        var g = event.graphics;
        int w = event.screenWidth;
        int h = event.screenHeight;
        if (w <= 0 || h <= 0) return;

        int step = Math.max(16, this.gridSpacing.get());
        int period = Math.max(4, this.gridPeriod.get());
        int dot = Math.max(1, period / 4);

        // ★ 上限保护：间距/周期调太小会让 g.fill 次数爆炸（4K 屏 + 8px 能到十万级）
        long count = (long) (w / step) * (h / period)
                   + (long) (h / step) * (w / period);
        if (count > 20000L) return;

        double a = this.gridAlpha.get();
        int alpha = (int) Math.round(Math.max(0.0, Math.min(1.0, a)) * 255.0);
        if (alpha <= 0) return;
        int argb = (alpha << 24) | (this.gridColor.get().getPacked() & 0x00FFFFFF);

        try {
            // 26.2 的 fill 四个 int 是「两个角坐标」，不是 (x,y,w,h)
            for (int x = step; x < w; x += step) {
                for (int y = 0; y < h; y += period) {
                    g.fill(x, y, x + 1, Math.min(y + dot, h), argb);
                }
            }
            for (int y = step; y < h; y += step) {
                for (int x = 0; x < w; x += period) {
                    g.fill(x, y, Math.min(x + dot, w), y + 1, argb);
                }
            }
        }
        catch (Throwable ignored) {
        }
    }

    /**
     * ★ 帧开头就把模糊半径写回。26.2 的 GameRenderer 在帧开始时把
     *   {@code Options.getMenuBackgroundBlurriness()} 快照进
     *   {@code OptionsRenderState.menuBackgroundBlurriness}，再喂给
     *   GlobalSettingsUniform。只在 Render2DEvent（帧末）设太晚 ——
     *   退出彗星 GUI 那几帧的快照可能仍是 0 → 模糊半径 0 → 画面不糊。
     *   TickEvent 每 tick 都来，比渲染帧开头更早，兜住这个时序。
     */
    @EventHandler
    private void onTickBlur(meteordevelopment.meteorclient.events.world.TickEvent.Post event) {
        if (this.savedBlurriness == null || !HudDrag.editMode) return;
        int radius = this.bgBlur.get() ? this.blurRadius.get() : 0;
        try {
            if (mc.options.menuBackgroundBlurriness().get() != radius) {
                mc.options.menuBackgroundBlurriness().set(radius);
            }
        }
        catch (Throwable ignored) {
        }
    }

    // 不需要抢事件优先级：模糊 pass 由本模块直接执行，不依赖别的模块的绘制顺序。
    @EventHandler
    private void onRender2D(Render2DEvent event) {
        if (!HudDrag.editMode || mc.font == null) return;

        // 某些情况下 MC 会重新捕获鼠标，这里每帧兜一次
        try {
            if (mc.mouseHandler.isMouseGrabbed()) mc.mouseHandler.releaseMouse();
        }
        catch (Throwable ignored) {
        }

        var g = event.graphics;
        int screenW = event.screenWidth;
        int screenH = event.screenHeight;

        // 模糊 pass 已由 HudEditorBlurMixin 在主 GuiRenderer.render() 的 HEAD 跑完；
        // 这里只负责画蒙层 / 网格 / 黄框等编辑层内容（它们画在模糊之后，保持清晰）。
        boolean firstFrame = applyBackdrop(event);
        if (firstFrame) drawGrid(event);   // 网格也要去重，否则半透明叠两遍变浓

        int now = HudDrag.stamp();
        synchronized (HudDrag.rects()) {
            for (Map.Entry<Object, int[]> e : HudDrag.rects().entrySet()) {
                int[] r = e.getValue();
                if (r == null || r[2] <= 0 || r[3] <= 0) continue;
                // ★ 只画这一帧真的登记过的元素；旧位置/已关闭模块的框 200ms 后自动消失
                if (!HudDrag.isAlive(r, now)) continue;

                g.fill(r[0] - 1, r[1] - 1, r[0] + r[2] + 1, r[1], 0xFFE8C33A);
                g.fill(r[0] - 1, r[1] + r[3], r[0] + r[2] + 1, r[1] + r[3] + 1, 0xFFE8C33A);
                g.fill(r[0] - 1, r[1] - 1, r[0], r[1] + r[3] + 1, 0xFFE8C33A);
                g.fill(r[0] + r[2], r[1] - 1, r[0] + r[2] + 1, r[1] + r[3] + 1, 0xFFE8C33A);

                // 小框不画标签：好几个框叠在一起时标签会糊成一片
                if (r[2] >= 60) {
                    g.text(mc.font, shortName(e.getKey()), r[0],
                        Math.max(0, r[1] - 10), 0xFFE8C33A);
                }
            }
        }

        // ★ 歌词 / 进度条的框改由 MusicPlayer 自己在 HUD 编辑时每帧登记
        //   （见 registerHudBoxes）。这里以前用硬编码 320x32 / 未乘 scale 的尺寸
        //   补占位框，尺寸位置都不对；而且只在 registered() 失效那一帧补，
        //   stamp 一刷新又停，200ms 后失效 → 框周期性闪烁。不要再在这里补。

        // ---- 灵动岛：只在岛自己没登记时补；坐标和岛实际绘制位置一致 ----
        try {
            var isl = meteordevelopment.meteorclient.systems.modules.Modules.get()
                .get(DynamicIsland.class);
            // ★ 必须判 isActive()：模块没开时它根本不渲染，也不该补占位框。
            //   原来漏了这个判断 → 灵动岛没开启，编辑界面里依然有个"岛"的框一直在。
            if (isl != null && isl.isActive() && !HudDrag.registered(isl)) {
                double sc = Math.max(0.05, isl.scale.get());
                int w = (int) Math.round(200 * sc);
                int h = (int) Math.round(48 * sc);
                // 岛画在 (offset/sc) 的缩放空间 → 屏幕坐标恰好是 xOffset/yOffset
                HudDrag.tick("island-ph", isl.xOffset.get(), isl.yOffset.get(), w, h,
                    isl.xOffset, isl.yOffset);
            }
        }
        catch (Throwable ignored) {
        }

        // ---- Xaero 小地图：偏移 + 拖动框 ----
        XaeroMinimapOffset.tickDrag(event, "xaero", this.xaeroDx, this.xaeroDy,
            this.xaeroDrag.get());

        // ---- 左侧：已接入元素清单（默认关，会盖住帧率等真实 HUD） ----
        if (this.showElementList.get()) {
            java.util.List<String> lines = new java.util.ArrayList<>();
            synchronized (HudDrag.rects()) {
                for (Map.Entry<Object, int[]> e : HudDrag.rects().entrySet()) {
                    int[] r = e.getValue();
                    if (!HudDrag.isAlive(r, now)) continue;
                    String nm = shortName(e.getKey());
                    if ("xaero".equals(nm)) nm = "Xaero 小地图";
                    lines.add(nm + "  " + r[0] + "," + r[1]);
                }
            }
            lines.sort(String::compareTo);

            int ly = 6;
            g.text(mc.font, "已接入元素：" + lines.size(), 6, ly, 0xFFFFE082);
            ly += 11;
            for (int i = 0; i < lines.size() && i < 14; i++) {
                String s = lines.get(i);
                if (s.length() > 48) s = s.substring(0, 48);
                g.text(mc.font, "· " + s, 6, ly, 0xFFE0E0E0);
                ly += 10;
            }
        }

        // ---- 右上角「退出编辑」按钮 ----
        String label = "退出编辑";
        int tw = mc.font.width(label);
        exitW = tw + 10;
        exitH = 14;
        exitX = screenW - exitW - 6;
        exitY = 6;

        double[] m = HudDrag.mouseGui();
        boolean hover = m[0] >= exitX && m[0] <= exitX + exitW
            && m[1] >= exitY && m[1] <= exitY + exitH;

        g.fill(exitX, exitY, exitX + exitW, exitY + exitH,
            hover ? 0xE0C62828 : 0xC0303030);
        g.fill(exitX, exitY, exitX + exitW, exitY + 1, 0xFFFF8A80);
        g.fill(exitX, exitY + exitH - 1, exitX + exitW, exitY + exitH, 0xFFFF8A80);
        g.text(mc.font, label, exitX + 5, exitY + 3, 0xFFFFFFFF);

        g.text(mc.font, "HUD 编辑：左键拖动元素 · 右上角退出",
            6, screenH - 14, 0xFFFFE082);
    }
}
