/*
 * sanr：音乐播放引擎（MC OpenAL 静态缓冲 + 自管暂停/恢复）
 */
package com.xiaohe66.mc.meteor.lotus;

import com.mojang.blaze3d.audio.Channel;
import com.mojang.blaze3d.audio.Library;
import com.mojang.blaze3d.audio.SoundBuffer;
import com.xiaohe66.mc.meteor.lotus.mixin.SoundEngineAccessor;
import com.xiaohe66.mc.meteor.lotus.mixin.SoundManagerAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.sounds.ChannelAccess;
import net.minecraft.client.sounds.SoundEngine;

import javax.sound.sampled.AudioFormat;
import java.nio.ByteBuffer;
import org.lwjgl.system.MemoryUtil;

/**
 * 用 MC 自己的 OpenAL 播放**整段 PCM**（静态缓冲，不是流式）。
 *
 * <h2>暂停/恢复是自己管的状态，不依赖 OpenAL 的 pause</h2>
 *
 * <p>为什么：MC 在打开/关闭界面时会 {@code SoundManager.pauseAllExcept(...)}
 * / {@code SoundManager.resume()}，而 {@code resume()} 会**遍历所有通道并 unpause**，
 * 把我们设的暂停解掉（表现就是「暂停后退出 Meteor 界面又响起来」）。
 *
 * <p>所以本类改成：<b>暂停 = 记下位置 + 彻底 stop 掉通道</b>，
 * <b>恢复 = 从记下的字节偏移重建一个静态缓冲继续播</b>。
 * 暂停期间**根本没有通道**，MC 想 resume 也无从下手。
 *
 * <p>用 JavaSound 播歌之前也试过 —— 它和游戏抢同一设备，游戏运行时开不了 line。
 */
public class PcmPlayer {

    /**
     * 通道池满时的重试次数与间隔。
     *
     * <p>MC 的静态通道池（{@code Library$CountingChannelPool}）是**有硬上限**的：
     * <pre>
     *   public Channel acquire() {
     *       if (activeChannels.size() >= limit) return null;   // ★ 满了直接返回 null
     *       ...
     *   }
     * </pre>
     * 池子里同时还有 MC 自己的音效（脚步/挖掘/受伤…），
     * 所以「恢复播放」时申请通道**可能失败** —— 表现为「有时有声音有时没有」。
     * 失败不要放弃，隔一会儿重试几次即可（MC 的音效播完就还回来了）。
     */
    private static final int MAX_HANDLE_ATTEMPTS = 12;
    private static final long HANDLE_RETRY_DELAY_MS = 250L;

    private volatile ChannelAccess.ChannelHandle handle;
    private volatile SoundBuffer soundBuffer;
    private volatile boolean finished = false;
    private volatile boolean pauseFlag = false;
    private volatile float volume = 1f;
    private volatile boolean looping = false;
    private volatile boolean started = false;

    // ---- 自管暂停/恢复需要的状态 ----
    private volatile byte[] pcm;              // 当前整段 PCM（重建缓冲用）
    private volatile AudioFormat fmt;
    private volatile int playOffset = 0;      // 本次播放从哪个字节开始
    /**
     * 真正开始出声的时刻（在 ch.play() 之后才设置）。
     *
     * <p>★ 不能用 playFrom() 里的时刻 —— 大缓冲（30MB）的上传 + 通道创建
     * 是异步的，可能几百毫秒到几秒。之前用那个时刻计时，会把「上传耗时」
     * 算成「已播放」，导致 pausedOffset 系统性偏大，反复暂停/恢复会一路叠加上去，
     * 最后超过整段长度 → 恢复时静默不播（这就是「继续播放没声音」的主因）。
     */
    private volatile long playStartNanos = 0;

    /**
     * 建通道保护期：2 秒。
     *
     * <p>为什么是 2 秒：几十 MB 的静态缓冲要上传给 OpenAL，
     * 音频线程还得排队拿到通道。资源包加载把主线程堵住时，
     * 这个窗口会被拉得更长，但 2 秒足以覆盖正常情况，
     * 又不会长到让「真的播完了」迟迟不切歌。
     */
    private static final long START_GRACE_NANOS = 2_000_000_000L;
    private volatile int pausedOffset = 0;    // 暂停时的字节位置
    private volatile long playRequestNanos = 0;  // 发起本次播放请求的时刻（看门狗用）
    /**
     * 播放请求代际号。
     *
     * <p>★ 解决「快速连点暂停/恢复 → 声音时有时无」：
     * {@code createHandle} 是异步的，如果用户在它返回前又按了暂停/恢复，
     * 那个**过期请求完成时仍会把自己设成当前通道并开始播放** ——
     * 于是「已暂停却有声」、通道还会泄漏（静态池有限）。
     * 每次发起请求时 +1，回调里比对，过期的**立刻释放并且不出声**。
     */
    private final java.util.concurrent.atomic.AtomicInteger playGen =
        new java.util.concurrent.atomic.AtomicInteger();
    // ★ 这里原本有个 pendingRelease 列表（攒着句柄、每帧统一 release）——
    //   **已删除**。原因是 MC 的 ChannelHandle.release() 只把 channel 置空、
    //   不把自己从 ChannelAccess.channels 里摘掉，调过就变成僵尸句柄，
    //   之后每 tick 刷一条 updateStream 的 NPE（实测 4917 条）。
    //   正确做法是只 ch.stop()，让 MC 的 scheduleTick 自己 release + 摘集合。
    //   详见 drainPendingRelease() 的注释。

    /** 没有通道可挂靠时暂存的 SoundBuffer，延后处理 */
    private final java.util.List<SoundBuffer> pendingBuffers =
        new java.util.concurrent.CopyOnWriteArrayList<>();

    private static ChannelAccess access() {
        try {
            Minecraft mc = Minecraft.getInstance();
            net.minecraft.client.sounds.SoundManager sm = mc.getSoundManager();
            SoundEngine se = ((SoundManagerAccessor) sm).sanr$soundEngine();
            return ((SoundEngineAccessor) se).sanr$channelAccess();
        }
        catch (Throwable t) {
            return null;
        }
    }

    /**
     * 一个「采样帧」的字节数（16 位 × 声道数）。
     *
     * <p>★ `alBufferData` 要求 size 必须是它的整数倍，
     * 否则直接返回 **AL_INVALID_VALUE**，数据根本写不进缓冲 ——
     * 表现为「源在播、状态全对、就是没声音」。
     */
    private int frameBytes() {
        AudioFormat f = this.fmt;
        if (f == null) return 4;
        return Math.max(1, f.getChannels()) * 2;
    }

    /** 把字节偏移向下对齐到采样帧边界 */
    private int alignToFrame(int bytes) {
        int fb = frameBytes();
        if (fb <= 1) return Math.max(0, bytes);
        if (bytes < 0) return 0;
        return bytes / fb * fb;
    }

    private int bytesPerSecond() {
        AudioFormat f = this.fmt;
        if (f == null) return 44100 * 2 * 2;
        return (int) f.getSampleRate() * Math.max(1, f.getChannels()) * 2;
    }

    /** 开始播放整段 PCM（从头）。 */
    public synchronized void start(byte[] pcm, AudioFormat fmt, float vol, boolean loop) {
        stopChannel();
        this.pcm = pcm;
        this.fmt = fmt;
        this.volume = Math.max(0f, Math.min(1f, vol));
        this.looping = loop;
        this.finished = false;
        this.pauseFlag = false;
        this.pausedOffset = 0;
        playFrom(0);
    }

    /**
     * 从指定字节偏移开始播（把 pcm[offset:] 塞进一个新的静态缓冲）。
     * 这是「暂停后恢复」的核心 —— 不依赖 OpenAL 的暂停态。
     */
    private void playFrom(int offsetBytes) {
        byte[] data = this.pcm;
        AudioFormat f = this.fmt;
        if (data == null || data.length == 0 || f == null) {
            this.finished = true;
            return;
        }
        if (offsetBytes < 0) offsetBytes = 0;

        // ★★ 关键：把偏移量对齐到「采样帧」边界。
        //    pausedOffset 是用「已播时长 × 每秒字节数」算出来的任意整数，
        //    很可能不是帧大小（16 位立体声 = 4 字节）的倍数。
        //    而 alBufferData 要求 size 必须是帧大小的整数倍，
        //    否则返回 AL_INVALID_VALUE —— 数据压根没写进缓冲，
        //    源却照样在"播放"一个空缓冲：
        //        状态全对、playing() 返回 true、但完全没声音。
        //    日志铁证：
        //        [Sound engine/ERROR]: Assigning buffer data: Invalid parameter parameter value.
        //    这就是「暂停后恢复时声音时有时无」的真正原因
        //    —— 对齐了就响，没对齐就哑，纯随机。
        int rawOffset = offsetBytes;
        offsetBytes = alignToFrame(offsetBytes);
        if (rawOffset != offsetBytes) {
            // 直接证据：对齐前后的差值（0~3 字节）。
            // 之前这个差值会让 alBufferData 返回 AL_INVALID_VALUE → 静默无声。
            System.out.println("[sanr 音乐] 偏移对齐 " + rawOffset
                + " → " + offsetBytes + "（帧 " + frameBytes() + " 字节）");
        }

        if (offsetBytes >= data.length) {
            // 已经播到头（例如在结尾暂停），视作播完
            this.finished = true;
            return;
        }

        stopChannel();

        ChannelAccess ca = access();
        if (ca == null) {
            this.finished = true;
            System.err.println("[sanr 音乐] 拿不到 SoundEngine.channelAccess");
            return;
        }

        final int gen = this.playGen.incrementAndGet();
        this.playOffset = offsetBytes;
        this.playRequestNanos = System.nanoTime();
        this.playStartNanos = 0;      // 等 ch.play() 之后再置，见下面的注释
        this.finished = false;
        // ★ 必须在这里【同步】把 started 置位！
        //   之前只在 createHandle().thenAccept 回调里置 —— 那是异步的，
        //   中间会有一段时间 started==false，而 isFinished() 第一行就是
        //   if (!started) return true → onTick 立刻判成「播放完毕」，
        //   把 playing 砍掉。表现为「点播放没反应，必须点上一首/下一首」。
        this.started = true;

        final int off = offsetBytes;
        // 尾巴也截到帧边界（data.length 本身一般已经是整数倍，
        // 但解码结果不一定，保险起见）
        int remaining = (data.length - offsetBytes) / frameBytes() * frameBytes();
        if (remaining <= 0) {
            this.finished = true;
            return;
        }

        // ★ 必须用【直接内存】！堆内 ByteBuffer 喂 alBufferData 会
        //   让 OpenAL.dll 访问违规，整局游戏崩（EXCEPTION_ACCESS_VIOLATION）。
        //   memAlloc/put 也放进 try —— 万一分配失败（OOM），
        //   异常会冒到渲染线程，而 started 已置 true、handle 是 null，
        //   表现为「界面说在播、就是没声音」，很难查。
        final ByteBuffer bb;
        try {
            bb = MemoryUtil.memAlloc(remaining);
            bb.put(data, off, remaining);
            bb.flip();
        }
        catch (Throwable t) {
            this.started = false;
            this.finished = true;
            System.err.println("[sanr 音乐] 分配音频缓冲失败（" + remaining + " 字节）: " + t);
            return;
        }

        connect(bb, f, gen, 0);
    }

    /**
     * 申请通道并挂上缓冲；池满时**自动重试**。
     *
     * <p>这是「有时没声音」的关键修复：MC 的静态通道池满了会让
     * {@code createHandle} 返回一个 null 通道，直接放弃就会静默无声。
     * 这里改成隔 {@value #HANDLE_RETRY_DELAY_MS}ms 重试
     * {@value #MAX_HANDLE_ATTEMPTS} 次（最多约 3 秒）。
     *
     * <p>{@code bb} 的生命周期：**成功挂上缓冲后**由播放线程释放；
     * 彻底失败（重试用尽/过期）时在这里释放 —— 保证恰好释放一次。
     */
    private void connect(ByteBuffer bb, AudioFormat f, int gen, int attempt) {
        final ChannelAccess ca = access();
        if (ca == null) {
            MemoryUtil.memFree(bb);
            this.started = false;
            this.finished = true;
            System.err.println("[sanr 音乐] 拿不到 SoundEngine.channelAccess");
            return;
        }

        try {
            ca.createHandle(Library.Pool.STATIC).thenAccept(h -> {
                // ★ 通道池满：MC 的 acquire() 会直接返回 null
                if (h == null) {
                    if (gen == this.playGen.get() && attempt < MAX_HANDLE_ATTEMPTS) {
                        final int next = attempt + 1;
                        System.out.println("[sanr 音乐] 通道池满，"
                            + HANDLE_RETRY_DELAY_MS + "ms 后重试（第 " + next + " 次）");
                        Thread t = new Thread(() -> {
                            try {
                                Thread.sleep(HANDLE_RETRY_DELAY_MS);
                            }
                            catch (InterruptedException ignored) {
                            }
                            connect(bb, f, gen, next);
                        }, "sanr-music-retry");
                        t.setDaemon(true);
                        t.start();
                        return;                       // bb 交给下一轮
                    }
                    MemoryUtil.memFree(bb);
                    this.finished = true;
                    this.started = false;
                    System.err.println("[sanr 音乐] 通道申请失败（池满，已重试 "
                        + attempt + " 次）");
                    return;
                }

                // ★ 代际校验：这次请求是不是已经过期了？
                //   （用户在 createHandle 返回前又按了暂停/恢复/换歌）
                if (gen != this.playGen.get()) {
                    try {
                        h.execute(Channel::stop);
                    }
                    catch (Throwable ignored) {
                    }
                    // ★ 这里**不能**再 release() —— 会留下僵尸句柄刷 NPE。
                    //   ch.stop() 之后 MC 下一 tick 自己会 release + 摘集合。
                    //   详见 drainPendingRelease() 的注释。
                    MemoryUtil.memFree(bb);
                    System.out.println("[sanr 音乐] 丢弃过期的播放请求 #" + gen);
                    return;
                }

                this.handle = h;
                // started 已在 playFrom 里同步置位，这里不用再设
                h.execute(ch -> {
                    try {
                        SoundBuffer sb = new SoundBuffer(bb, f);
                        this.soundBuffer = sb;
                        ch.attachStaticBuffer(sb);
                        ch.setRelative(true);
                        ch.disableAttenuation();
                        ch.setLooping(this.looping);
                        ch.setVolume(this.volume);
                        ch.play();
                        // ★ 计时起点必须在真正 play() 之后 —— 上传大缓冲的耗时
                        //   不能算成已播放时长（见 playStartNanos 的注释）
                        this.playStartNanos = System.nanoTime();
                    }
                    catch (Throwable ex) {
                        this.finished = true;
                        System.err.println("[sanr 音乐] 播放失败: " + ex);
                    }
                    finally {
                        // ★ 只能 memFree 这块直接内存；绝不能 discardAlBuffer()，
                        //   AL buffer 还被源引用着。它的释放交给 stopChannel()。
                        MemoryUtil.memFree(bb);
                    }
                });
            }).exceptionally(t -> {
                MemoryUtil.memFree(bb);
                this.finished = true;
                this.started = false;
                System.err.println("[sanr 音乐] 打开音频通道异常: " + t);
                return null;
            });
        }
        catch (Throwable t) {
            MemoryUtil.memFree(bb);
            this.finished = true;
            this.started = false;
        }
    }

    public synchronized void setLooping(boolean v) {
        this.looping = v;
        ChannelAccess.ChannelHandle h = this.handle;
        if (h != null) {
            try {
                h.execute(ch -> ch.setLooping(v));
            }
            catch (Throwable ignored) {
            }
        }
    }

    public synchronized void setVolume(float v) {
        this.volume = Math.max(0f, Math.min(1f, v));
        ChannelAccess.ChannelHandle h = this.handle;
        final float vv = this.volume;
        if (h != null) {
            try {
                h.execute(ch -> ch.setVolume(vv));
            }
            catch (Throwable ignored) {
            }
        }
    }

    /** 暂停 = 记下当前字节位置，然后彻底停掉通道。 */
    /**
     * 暂停 = 记下当前字节位置，然后彻底停掉通道。
     *
     * @return 暂停是否真的生效（false 说明当前根本没在播）
     */
    public synchronized boolean pause() {
        if (this.pauseFlag) return true;               // 已经暂停了
        if (!this.started || this.pcm == null) {
            // ★ 这里**不能**只是 return —— 那样 pauseFlag 不会置位，
            //   接着 resume() 会因为 !pauseFlag 静默 return，界面却说「继续播放」，
            //   用户看到的就是「点了继续播放没有声音」。
            //   所以照样把 pauseFlag 置起来，让 resume 有路可走。
            this.pauseFlag = true;
            this.pausedOffset = Math.max(0, Math.min(this.pausedOffset,
                this.pcm == null ? 0 : Math.max(0, this.pcm.length - 1)));
            System.out.println("[sanr 音乐] 暂停（此时无通道，位置保持 "
                + this.pausedOffset + "）");
            return false;
        }

        // 算当前位置：本次播放起点 + 已播时长换算的字节数
        long start = this.playStartNanos;
        long elapsedNanos = start > 0 ? System.nanoTime() - start : 0L;
        long elapsedBytes = elapsedNanos * (long) bytesPerSecond() / 1_000_000_000L;
        int total = this.pcm.length;
        long pos = (long) this.playOffset + elapsedBytes;
        if (this.looping) {
            pos %= total;                              // 单曲循环：对整段取模
        }
        // ★ 夹到 [0, total-1] —— 夹到 total 会让恢复时
        //   playFrom 走 offset>=length 分支而静默不播
        if (pos < 0) pos = 0;
        if (pos > total - 1) pos = Math.max(0, total - 1);
        this.pausedOffset = (int) pos;
        this.pauseFlag = true;
        this.playGen.incrementAndGet();                // ★ 作废所有在途的播放请求

        stopChannel();                                 // 释放通道 → MC 无从 resume
        System.out.println("[sanr 音乐] 暂停于字节 " + this.pausedOffset + " / " + total);
        return true;
    }

    /** 当前采样格式下的每秒字节数（外部换算播放位置用）。 */
    public synchronized int bytesPerSecondPublic() {
        return this.bytesPerSecond();
    }

    /**
     * 当前播放位置（字节）。没在播时返回 pausedOffset（暂停点）或0。
     *
     * <p>★ 歌词逐字进度必须用这个，而不是自己用墙钟累加：
     * 墙钟累加会因解码启动延迟、每帧舍入而系统性地越走越慢，
     * 歌词高亮就比人声落后一大截（用户反馈「逐字速度太慢」）。
     *
     * <p>单曲循环时这里返回的是**本轮内**的位置（已对总长取模），
     * 正好和歌词时间轴0~总长 对得上。
     */
    public synchronized long positionBytes() {
        if (this.pcm == null) return 0L;
        int total = this.pcm.length;
        if (total <= 0) return 0L;
        if (this.pauseFlag || !this.started) {
            return Math.max(0, Math.min(this.pausedOffset, total - 1));
        }
        long start = this.playStartNanos;
        long elapsedNanos = start > 0 ? System.nanoTime() - start : 0L;
        long elapsedBytes = elapsedNanos * (long) bytesPerSecond() / 1_000_000_000L;
        long pos = (long) this.playOffset + elapsedBytes;
        if (this.looping) {
            pos %= total;
        }
        return Math.max(0, Math.min(pos, total - 1));
    }

    /**
     * 重置到开头继续播（不是暂停）。
     *
     * <p>复用已经解码好的 {@code pcm}，<b>不重新解码</b>，所以是瞬间的。
     * 走 {@code play()} 那条路会重新开解码线程、再等 1~3 秒 ——
     * 对「只想重听一遍开头」太慢，而且会重复占一份 PCM 内存。
     *
     * <p>与 {@code resume()} 的区别：resume 从 {@code pausedOffset} 继续；
     * restart 一律从 0 开始，并顺手清掉暂停态（重置后应当是播放态）。
     *
     * @return 是否真的从头播了
     */
    /**
     * 跳到指定字节位置继续播（复用已解码的 PCM，不重新解码）。
     *
     * <p>用于「恢复上次播放进度」：先把整首解码好，再定位到上次的位置。
     * 内部就是把 pcm[offset:] 重新塞进缓冲区（走已有的 playFrom）。
     *
     * @param byteOffset 目标字节位置；越界会自动夹到合法范围
     * @return 是否成功开始播放（没有已解码的 PCM 时返回 false）
     */
    public synchronized boolean seekTo(long byteOffset) {
        if (this.pcm == null || this.fmt == null || this.pcm.length <= 0) {
            System.out.println("[sanr 音乐] seekTo 失败：没有已解码的 PCM");
            return false;
        }
        int off = (int) Math.max(0L, Math.min(byteOffset, this.pcm.length - 1L));
        this.pauseFlag = false;
        this.pausedOffset = off;
        playFrom(off);
        System.out.println("[sanr 音乐] 已定位到字节 " + off + " / " + this.pcm.length);
        return true;
    }

    public synchronized boolean restart() {
        int total = this.pcm == null ? 0 : this.pcm.length;
        if (total <= 0 || this.fmt == null) {
            System.out.println("[sanr 音乐] restart 失败：没有已解码的 PCM，需重新解码");
            return false;
        }
        this.pauseFlag = false;
        this.pausedOffset = 0;
        playFrom(0);
        System.out.println("[sanr 音乐] 已重置到开头（复用 PCM，" + total + " 字节）");
        return true;
    }

    /**
     * 恢复 = 从暂停位置重建缓冲继续播。
     *
     * @return 是否真的开始了播放
     */
    public synchronized boolean resume() {
        if (!this.pauseFlag) {
            System.out.println("[sanr 音乐] resume 被忽略：当前不处于暂停态");
            return false;
        }
        this.pauseFlag = false;

        int total = this.pcm == null ? 0 : this.pcm.length;
        int off = this.pausedOffset;
        // 越界保护：宁可从头播，也不要静默不出声
        if (total <= 0) {
            System.out.println("[sanr 音乐] resume 失败：没有 PCM 数据");
            return false;
        }
        if (off >= total) {
            System.out.println("[sanr 音乐] resume：位置 " + off + " 越界，回到开头");
            off = 0;
        }
        this.pausedOffset = off;
        playFrom(off);
        System.out.println("[sanr 音乐] 从字节 " + off + " / " + total + " 恢复播放");
        return true;
    }

    /** 诊断用：当前有没有通道 */
    public boolean hasHandle() {
        return this.handle != null;
    }

    public boolean isPaused() {
        return this.pauseFlag;
    }

    /**
     * 整段是否播完（静态缓冲下 stopped() 只在真正播完时才 true）。
     *
     * <p>★★ 「加载资源包会自动切下一首」的修复点★★
     *
     * <p><b>原bug</b>：第一行 {@code if (!this.started) return true;} ——
     * 「还没开播」被当成「已经播完」。
     *
     * <p><b>触发链路</b>（用户实测，日志证实）：
     * <pre>
     *   1. 资源包重载把游戏主线程【阻塞】几秒~几十秒 → runTick()不跑，
     *      切歌判定暂停（这是对的）
     *   2. 但解码线程独立在跑，MP3 解完就调player.start()
     *   3. start() 里 playFrom() 是【异步】的 —— 走 h.execute(...) 交给音频线程，
     *      started 字段此刻还没被置位
     *   4. 资源包加载完、主线程恢复 → maybeNext() 执行
     *      此时 decoding 已置false、lastPlayMs 已过 1.5 秒，两道闸都放行
     *   5. started 仍是 false（音频线程还没轮到执行那一大坨）
     *      → isFinished() 返回 true → 判「播完」→ next() → 自动切歌
     * </pre>
     *
     * <p>所以现象是：<b>资源包越重、卡得越久，越容易触发</b>。
     * 同一窗口里 notAudible() 也查不到 OpenAL，于是那条
     * 「检测到无声音（通道=有）」会一起误报 —— <b>同一个根因</b>，不是两个bug。
     *
     * <p><b>修法</b>：给「刚发出播放请求」开一段保护期。
     * 大缓冲（几十MB）上传 + 建通道本来就是异步的，2 秒内started
     * 还是 false 完全正常，此时绝不能判播完。
     */
    public boolean isFinished() {
        ChannelAccess.ChannelHandle h = this.handle;
        if (!this.started) {
            // ★ 关键修复：播放请求刚发出、音频线程还没接手时，
            //   started 为 false 是【正常状态】而不是「播完了」。
            //   playRequestNanos 在 playFrom() 入口同步置位，
            //   正好标出「请求刚发出、还没建起通道」这段窗口。
            long req = this.playRequestNanos;
            if (req > 0L && System.nanoTime() - req < START_GRACE_NANOS) {
                return false;                       // 保护期内 → 不算播完
            }
            return true;
        }
        if (h == null) return false;
        try {
            return h.isStopped();
        }
        catch (Throwable t) {
            return false;
        }
    }

    public boolean isPlaying() {
        return this.started && !this.finished && this.handle != null && !this.pauseFlag;
    }

    /**
     * 看门狗：播放请求发出超过 {@code millis} 毫秒了，**但始终没出声**。
     *
     * <p>★★ 这一版【不再向音频线程发查询】，纯读字段判断 ——
     * 因为原来的写法同时造成了「卡顿」和「误报」两个问题。
     *
     * <p><b>原写法</b>：
     * <pre>
     *   h.execute(ch -&gt; playing[0] = ch.playing());   // 排队给音频线程
     *   latch.await(200, MILLISECONDS);                 // ★ 渲染线程阻塞干等
     * </pre>
     *
     * <p><b>问题① 卡顿</b>：{@code execute} 的任务要排在音频线程队列里，
     * 而音频线程正忙着上传几十 MB 的静态缓冲。{@code await} 让
     * <b>渲染线程</b>同步等它 —— 队列一积压就掉帧、界面顿挫。
     *
     * <p><b>问题② 误报</b>：{@code await} 超时<b>不抛异常</b>，
     * {@code playing[0]} 停在初始值 {@code false}，代码就当成「源没在播」。
     * 实际只是音频线程暂时没排到而已 —— 恰恰在大缓冲上传期间最易发生。
     * 用户日志实测：19:28:51 上传完 47.8 MB，19:29:09 就报了「检测到无声音」。
     *
     * <p><b>现在的判据</b>：{@code playStartNanos} 才是「真正出声」的时刻，
     * 它在 {@code ch.play()} 之后才置位。所以
     * 「请求发出很久了，但 playStartNanos 还是 0」= 真的没出声。
     * <b>纯 volatile 字段读取，零阻塞、零跨线程。</b>
     */
    public boolean notAudible(long millis) {
        if (!this.started || this.finished) return false;
        if (this.pauseFlag) return false;
        long req = this.playRequestNanos;
        if (req <= 0) return false;
        // 还在途中（刚请求、或还在保护期内）
        long elapsed = System.nanoTime() - req;
        if (elapsed < millis * 1_000_000L) return false;
        if (elapsed < START_GRACE_NANOS) return false;
        // ★ 已经出声过（playStartNanos 在 ch.play() 之后才置位）
        if (this.playStartNanos > 0L) return false;
        // ★ 请求已久、且从来没置过 playStartNanos → 确实没出声
        System.out.println("[sanr 音乐] 看门狗：请求发出 " + millis
            + "ms 后仍未开始出声（未跨线程查询，避免阻塞渲染线程）");
        return true;
    }

    /** 静态缓冲拿不到精确进度 */
    public float progress() {
        return 0f;
    }

    /**
     * 当前播放位置（秒）。
     *
     * <p>暂停时返回暂停位置；播放中按「真正开播时刻」推算。
     * 用于在聊天栏给出「从 xx 继续」的反馈 —— 这也是确认
     * 恢复逻辑有没有正确工作的最直接证据。
     */
    public double positionSeconds() {
        int total = this.pcm == null ? 0 : this.pcm.length;
        if (total <= 0) return 0;
        int bps = bytesPerSecond();
        if (bps <= 0) return 0;
        int bytes;
        if (this.pauseFlag) {
            bytes = this.pausedOffset;
        }
        else {
            long start = this.playStartNanos;
            long elapsed = start > 0 ? System.nanoTime() - start : 0L;
            long e = (long) this.playOffset + elapsed * bps / 1_000_000_000L;
            bytes = (int) Math.max(0, Math.min((long) total - 1, e));
        }
        return bytes / (double) bps;
    }

    /**
     * 停止通道（但保留 pcm/fmt，供恢复用）。
     *
     * <p><b>★★ 这个方法的正确语义是「只停、不释放」—— 释放交给 MC 自己。</b>
     * 早期版本在这里调过 {@code handle.release()}，那是错的，会留下永远清不掉的
     * 僵尸句柄，之后每 tick 抛一条 NPE（实测 4 分钟刷了 4917 条、日志被打满）。
     *
     * <p><b>老注释把原因写成了「release 不能从渲染线程调，要排到音效线程」——
     * 那个结论是错的、写窄了，而且正是它把后来的人（我）带偏。</b>
     * 真实情况跟线程无关：
     * {@code ChannelHandle.release()} 只做
     * {@code stopped=true; library.releaseChannel(channel); channel=null;}，
     * <b>它不会把自己从 {@code ChannelAccess.channels} 集合里摘掉</b>。
     * 而那个集合是 {@code scheduleTick} 每 tick 遍历的、遍历时不判 null：
     * <pre>
     *   handle.channel.updateStream();                              // ← 在这里 NPE
     *   if (handle.channel.stopped()) { handle.release(); it.remove(); }
     * </pre>
     * 只有那句 {@code it.remove()} 才真正摘集合。
     * 所以<b>不论在哪个线程、提前多久</b>调 {@code release()}，都会留下
     * {@code channel == null} 的僵尸句柄，每 tick 刷一条 NPE。
     *
     * <p>正确做法：<b>只 {@code ch.stop()}</b> → AL 状态变 AL_STOPPED →
     * {@code stopped()} 返回 true → MC 下一 tick 自己
     * {@code release() + remove()}，干干净净。详见 {@link #drainPendingRelease()}。
     *
     * <p>为什么仍然要 {@code h.execute(...)} 排到音效线程：
     * {@code ch.stop()} 和 {@code SoundBuffer.discardAlBuffer()} 都是
     * <b>直接操作 OpenAL</b> 的（后者字节码就是 {@code AL10.alDeleteBuffers}），
     * OpenAL 上下文不是线程安全的 —— MC 自己所有 AL 调用都在
     * ChannelAccess.executor 这条音效线程上，必须跟它排同一条队列。
     * （这一条是原本就对的，跟僵尸句柄是两个独立问题。）
     */
    private void stopChannel() {
        final ChannelAccess.ChannelHandle h = this.handle;
        final SoundBuffer sb = this.soundBuffer;
        this.handle = null;
        this.soundBuffer = null;

        if (h != null) {
            // ★★ 关键：停源、删 AL 缓冲、释放通道 —— 三件事都必须
            //    在【音效线程】上按顺序做。
            //
            //    为什么：SoundBuffer.discardAlBuffer() 的字节码就是
            //        AL10.alDeleteBuffers(new int[]{ this.alBuffer });
            //        OpenAlUtil.checkALError("Deleting stream buffers");
            //    —— **直接在调用线程上操作 OpenAL**。
            //    而 OpenAL 上下文不是线程安全的：MC 自己所有 AL 调用
            //    都在 ChannelAccess.executor 这条音效线程上。
            //    从渲染线程调 alDeleteBuffers 会与音效线程正在进行的
            //    AL 操作相撞 → AL 内部状态被破坏 → 之后的
            //    alBufferData / alSourcePlay 静默失败 → **听不到声音**。
            //
            //    这正是「暂停后恢复时声音时有时无」的根因：
            //    撞上就哑，错开就正常，所以是随机的。
            //    日志里那条 Deleting stream buffers: Invalid operation（缓冲已被删过）
            //    就是它留下的痕迹。
            h.execute(ch -> {
                try {
                    ch.stop();
                }
                catch (Throwable ignored) {
                }
                if (sb != null) {
                    try {
                        sb.discardAlBuffer();
                    }
                    catch (Throwable ignored) {
                    }
                }
            });
            // ★ 到这一步就够了 —— 不要自己 release()！
            //   上面 ch.stop() 执行后 AL 状态变 AL_STOPPED，stopped() 返回 true，
            //   MC 的 scheduleTick 下一 tick 会自己 release + 从 channels 集合摘掉。
            //   自己 release 只会留下僵尸句柄，每 tick 刷 NPE
            //   （详见 drainPendingRelease 的注释）。
        }
        else if (sb != null) {
            // 没有通道却有缓冲（极少见）：仍然不能从渲染线程删，
            // 挂到待释放列表，下一帧在 drainPendingRelease 里处理
            this.pendingBuffers.add(sb);
        }
        this.started = false;
    }

    /**
     * 释放上一帧标记的通道。每帧调一次（由上层在渲染事件里调）。
     *
     * <p>为什么要延后：见 stopChannel() 里关于 updateStream NPE 的说明。
     */
    /**
     * 每帧的延后清理。
     *
     * <p><b>★★ 这里绝对不能调 {@code ChannelHandle.release()} ——
     * 这是刷了 4917 条 NPE 的根因，写在这里防止再犯。</b>
     *
     * <p>MC 的 {@code ChannelHandle.release()} 只做三件事：
     * <pre>
     *     stopped = true;
     *     library.releaseChannel(channel);
     *     channel = null;
     * </pre>
     * 它<b>不会</b>把自己从 {@code ChannelAccess.channels} 集合里摘掉。而那个集合
     * 是 {@code scheduleTick} 每 tick 都遍历的，遍历时<b>不判 null</b>：
     * <pre>
     *     handle.channel.updateStream();                      // ← 这里 NPE
     *     if (handle.channel.stopped()) { handle.release(); it.remove(); }
     * </pre>
     * 于是只要调过一次 {@code release()}，就留下一个「channel == null 的僵尸句柄」，
     * <b>之后每一 tick 抛一次 NPE，永不停息</b>（实测 4 分钟 4917 条，刷满日志）。
     *
     * <p>MC 自己的回收路径就在上面那句 {@code it.remove()} ——
     * <b>那一步才是真正把句柄从集合里摘掉的</b>。
     * 所以正确做法：<b>我们只负责把源停掉</b>
     * （{@code stopChannel()} 里的 {@code ch.stop()} 已经做了 →
     * AL 状态变 AL_STOPPED → {@code stopped()} 返回 true），
     * <b>剩下的交给 MC 下一 tick 自己收走</b>，我们碰都不碰。
     *
     * <p>安全性：MC 在判 {@code stopped()} 之前会先调一次
     * {@code Channel.updateStream()}，但那对非流式通道是空操作
     * （方法体第一行就是 {@code if (this.stream != null)}，我们从没设过 stream），
     * 所以多调一次完全无害。
     *
     * <p>历史：这段代码原本挂在模块的渲染事件上，而模块长期是关闭状态 ——
     * 所以它<b>从来没执行过</b>，这个坑一直潜伏着。搬到全局路由后才第一次真正跑起来，
     * 一跑就炸。教训同前面几次：<b>激活死代码 == 给它做首次实测。</b>
     */
    public void drainPendingRelease() {
        // 没有通道可挂靠的缓冲：延后到这里删（仍在渲染线程，但此时
        // 已经没有在播的通道引用它了，风险最小）
        if (this.pendingBuffers.isEmpty()) return;
        for (SoundBuffer sb : this.pendingBuffers) {
            try {
                sb.discardAlBuffer();
            }
            catch (Throwable ignored) {
            }
        }
        this.pendingBuffers.clear();
    }

    /** 完全停止（清掉 pcm/fmt，不可恢复） */
    public synchronized void stop() {
        this.playGen.incrementAndGet();                // ★ 作废所有在途请求
        stopChannel();
        this.pcm = null;
        this.fmt = null;
        this.pauseFlag = false;
        this.finished = false;
        this.pausedOffset = 0;
        this.playOffset = 0;
    }

    public static double secondsOf(int bytes, int rate, int channels) {
        if (rate <= 0 || channels <= 0) return 0;
        return bytes / (double) (rate * channels * 2L);
    }
}
