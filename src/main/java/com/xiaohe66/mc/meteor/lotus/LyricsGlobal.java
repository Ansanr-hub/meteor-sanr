/*
 * 26.2：音乐播放器的「全局路由」
 *
 * ★ 为什么需要它：
 *   Meteor 的模块只有在【激活状态】下才会注册它的事件处理器
 *   （@EventHandler 的方法在模块关闭时根本不会收到事件）。
 *   而这个模块在部分环境下开不起来（GUI 点不动 / 命令中文名难输入），
 *   于是「歌在放、模块没激活」就变成一堆莫名其妙的现象：
 *
 *     - 歌词不显示                       → 已由本类接管
 *     - 歌放完不自动切下一首，卡在最后一秒 → 已由本类接管
 *     - 有词没声（歌词从头再滚一遍）        → 同一个根因，已接管
 *     - 「关闭原版音乐」不生效             → 已接管
 *     - 通道不释放，越漏越多               → 已接管
 *
 *   这个类由 Sanr 的入口直接订阅到 Meteor 的事件总线，
 *   **完全不依赖任何模块的激活状态** —— 只要装了 Sanr 就正常工作。
 *
 * ★ 教训（本项目踩了三次）：必须常驻的功能，一律注册全局监听，不要塞在模块里。
 */
package com.xiaohe66.mc.meteor.lotus;

import meteordevelopment.meteorclient.events.render.Render2DEvent;
import meteordevelopment.orbit.EventHandler;

/**
 * 播放器的全局路由：每帧驱动「播放维护」并渲染歌词。
 *
 * <p>由 {@code Sanr} 在初始化时通过
 * {@code MeteorClient.EVENT_BUS.subscribe(new LyricsGlobal())} 订阅。
 *
 * <p>用 Render2D 而不是 TickEvent：单人游戏开着界面时
 * {@code Minecraft.runTick()} 会提前 return，TickEvent 根本不触发，
 * 而渲染事件每帧都会来。
 */
public class LyricsGlobal {

    /** 节流：避免异常时刷屏 */
    private static long LAST_ERR = 0;

    /**
     * 性能探针：音乐模块（tickGlobal + 歌词渲染）每帧到底吃多少。
     *
     * <p>为什么要有它：歌词这条链路已经被压到「每帧 1~3 次文本、0 次 bidi、0 个 lambda」，
     * 再往下全是 μs 级 —— 继续凭感觉改没有意义，得先知道真实占比。
     * 10 秒打一条，配合壁纸那条「上传 X ms/帧」就能判断该往哪使劲。
     */
    private static long accNs = 0;
    private static long frames = 0;
    private static long lastStatMs = 0;

    @EventHandler
    private void onRender2D(Render2DEvent event) {
        long t0 = System.nanoTime();
        try {
            MusicPlayer mp = MusicPlayer.INSTANCE;
            if (mp == null) return;
            // ★ 先维护（播完自动切歌 / 音量 / 通道释放），再画歌词。
            //   顺序不能反：切歌会换掉 this.lyrics，先画就是用旧歌词渲染一帧。
            mp.tickGlobal();
            mp.renderLyricsGlobal(event);
        }
        catch (Throwable t) {
            long now = System.currentTimeMillis();
            if (now - LAST_ERR > 10000L) {
                LAST_ERR = now;
                try {
                    System.out.println("[sanr] 全局路由出错: " + t);
                }
                catch (Throwable ignored) {
                }
            }
        }
        finally {
            accNs += System.nanoTime() - t0;
            frames++;
            long ms = System.currentTimeMillis();
            if (lastStatMs == 0) lastStatMs = ms;
            if (SanrLog.debug() && ms - lastStatMs >= 10_000L) {
                if (frames > 0) {
                    System.out.println(String.format(java.util.Locale.ROOT,
                        "[sanr 音乐] 每帧 %.3f ms（10 秒 %d 帧，含歌词+维护）",
                        accNs / 1_000_000.0 / frames, frames));
                }
                accNs = 0;
                frames = 0;
                lastStatMs = ms;
            }
        }
    }
}
