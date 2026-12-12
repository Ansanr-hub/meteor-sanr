/*
 * sanr：隐藏盔甲值 ← 音乐播放器 的联动同步
 */
package com.xiaohe66.mc.meteor.lotus;

import meteordevelopment.meteorclient.events.meteor.ActiveModulesChangedEvent;
import meteordevelopment.meteorclient.events.render.Render2DEvent;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.orbit.EventHandler;

/**
 * 把「音乐播放器」的开关状态同步到「隐藏盔甲值」。
 *
 * <h2>为什么必须用全局订阅（而不是写在 HideArmor 里）</h2>
 * Meteor 的模块事件处理器<b>只在模块处于激活状态时才注册</b>。
 * 而本功能最核心的场景恰恰是「HideArmor <b>未激活</b>时、由音乐把它打开」——
 * 处理器没注册就永远收不到事件，联动从一开始就不会工作。
 *（{@code LyricsGlobal} 当初踩的是同一个坑。）
 *
 * <h2>★ 判据是「在不在播放」，不是「模块激不激活」</h2>
 * MusicPlayer 常常处于<b>未激活但正常播放</b>的状态
 *（播放链路走全局路由，不依赖模块激活；用户多半在设置面板里点播放按钮）。
 * 用 {@code isActive()} 判断会导致联动永远不触发 —— 已实测踩过。
 *
 * <h2>★ 只在音乐状态【变化】时才同步</h2>
 * 早期版本每 tick 无条件同步，结果是<b>手动开 HideArmor 会被立刻关掉</b>
 * （下一 tick 发现「音乐没开」→ want=false → disable），
 * 用户看到的现象是「点模块没反应」。
 *
 * <p>现在记住上一次的音乐状态 {@link #lastWant}，
 * <b>只有它变化时才动手</b>：
 * <ul>
 *   <li>音乐 开→关、关→开、暂停↔播放 → 同步一次</li>
 *   <li>用户手动开关 HideArmor → <b>不干预</b>（不会被覆盖）</li>
 * </ul>
 * 这样「跟随音乐」和「手动控制」不再互相打架。
 *
 * <h2>两个事件各管一段</h2>
 * <ul>
 *   <li>{@link ActiveModulesChangedEvent} —— 模块开关<b>立即</b>响应，
 *       在 Meteor 界面里切换也即时生效。</li>
 *   <li>{@link Render2DEvent} —— 兜底扫描，带 250ms 节流。
 *       选它而不是 {@code TickEvent}，是因为 <b>单人游戏打开界面时会暂停、
 *       tick 不再运行</b>；而渲染事件每帧都跑，暂停时也照常触发。
 *       （{@code LyricsGlobal} 用的也是渲染事件。）</li>
 * </ul>
 *
 * <h2>单向同步，不会回环</h2>
 * 只读音乐状态、只写 HideArmor 状态，不反向操作音乐。
 * 另用 {@link #syncing} 兜一层，防止自己触发的模块事件再次进来。
 */
public class HideArmorSync {

    /** 防递归：本类自己触发的模块状态变化不再处理一遍。 */
    private static boolean syncing = false;

    /**
     * 上一次看到的「音乐应当对应的隐藏状态」。
     *
     * <p>{@code null} = 还没有基准（首次同步时会建立）；
     * 关闭联动时会重置为 null，下次开启时重新建立基准。
     */
    private static Boolean lastWant = null;

    /** 渲染事件节流（毫秒）—— 每帧都查没必要。 */
    private static long lastCheckMs = 0L;
    private static final long CHECK_INTERVAL_MS = 250L;

    @EventHandler
    private void onActiveModulesChanged(ActiveModulesChangedEvent event) {
        sync();
    }

    @EventHandler
    private void onRender2D(Render2DEvent event) {
        long now = System.currentTimeMillis();
        if (now - lastCheckMs < CHECK_INTERVAL_MS) return;
        lastCheckMs = now;
        sync();
    }

    private static void sync() {
        if (syncing) return;

        HideArmor hide = HideArmor.get();
        if (hide == null) return;                       // 模块还没构造

        if (!hide.followMusic.get()) {
            lastWant = null;                            // 关掉联动 → 清基准
            return;
        }

        MusicPlayer music;
        try {
            music = Modules.get().get(MusicPlayer.class);
        }
        catch (Throwable t) {
            return;
        }
        if (music == null) return;

        // ---- 目标状态 ----
        //
        // ★★ 判据是「是否在出声」，【不是】模块的激活状态！
        //
        //   实测（日志 `音乐激活=false` 但播放一切正常）：
        //   MusicPlayer 常常处于「未激活但正在播放」的状态 ——
        //   它的播放链路走全局路由（LyricsGlobal → tickGlobal），
        //   压根不依赖模块激活；用户多半是在设置面板里点播放按钮，
        //   而不是左键激活模块。
        //   用 isActive() 判断会导致联动【永远不触发】。
        boolean want = music.isPlayingNow();          // playing && !paused

        // 「暂停时也关闭」关掉时，暂停不算关闭 —— 模块只要激活着就算开启
        if (!hide.closeWhenPaused.get() && music.isActive()) {
            want = true;
        }

        // ★★ 第一次同步（还没有基准）：只记录，不主动「关闭」。
        //
        //   为什么单独处理：用户刚把「跟随音乐模块」打开的那一刻也要走一次
        //   同步 —— 若此时音乐没开，want=false，直接按「变化」处理就会
        //   把用户眼前开着的模块关掉，看起来就是「按了这个开关模块就开不了」。
        //
        //   所以首次只建立基准；只在「音乐明确要求开启」时才顺手打开，
        //   绝不主动关闭。
        if (lastWant == null) {
            lastWant = want;

            System.out.println("[sanr 盔甲联动] 建立基准：播放中="
                + music.isPlayingNow() + " 模块激活=" + music.isActive()
                + " 隐藏当前=" + hide.isActive()
                + " 跟随开关=" + hide.followMusic.get());

            if (want && !hide.isActive()) {
                syncing = true;
                try {
                    hide.enable();
                }
                catch (Throwable t) {
                    System.out.println("[sanr 盔甲联动] 首次开启失败: " + t);
                }
                finally {
                    syncing = false;
                }
            }
            return;
        }

        // ★ 核心：只在音乐状态【变化】时才动手。
        //
        // ★ 这里【不能】给「模块开关事件」开旁路！
        //   上一版加过一个 force 参数绕过这个短路，结果是：
        //   用户手动开 HideArmor → 同样触发 ActiveModulesChangedEvent
        //   → sync 发现「音乐没开」→ want=false → 立刻把它关掉。
        //   ActiveModulesChangedEvent 是【全局】的，无法区分是谁被切换了，
        //   所以只能靠「音乐状态是否变化」来判断该不该动手。
        if (lastWant == want) return;

        lastWant = want;

        if (want == hide.isActive()) return;            // 已经一致，无需操作

        System.out.println("[sanr 盔甲联动] 音乐 -> "
            + (want ? "开启" : "关闭") + "，同步隐藏盔甲值"
            + "（播放中=" + music.isPlayingNow()
            + ", 模块激活=" + music.isActive() + "）");

        syncing = true;
        try {
            if (want) {
                hide.enable();
            }
            else {
                hide.disable();
            }
        }
        catch (Throwable t) {
            System.out.println("[sanr 盔甲联动] 同步失败: " + t);
        }
        finally {
            syncing = false;
        }
    }
}