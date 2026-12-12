/*
 * sanr：本地音乐解码
 */
package com.xiaohe66.mc.meteor.lotus;

import net.minecraft.client.sounds.AudioStream;
import net.minecraft.client.sounds.JOrbisAudioStream;

import javazoom.jl.decoder.Bitstream;
import javazoom.jl.decoder.BitstreamException;
import javazoom.jl.decoder.Decoder;
import javazoom.jl.decoder.DecoderException;
import javazoom.jl.decoder.Header;
import javazoom.jl.decoder.Obuffer;
import javazoom.jl.decoder.SampleBuffer;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.UnsupportedAudioFileException;
import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Locale;

/**
 * 把本地音乐文件解成 MC 的 {@link AudioStream}。
 *
 * <p>MC 的 {@code AudioStream} 是<b>拉</b>模型（{@code read(bytes)}），
 * 而 JLayer 是<b>推</b>模型（一帧一帧往外吐），
 * 所以 MP3 这里用 {@link Mp3Stream} 做了一层缓冲包装。
 */
public final class AudioLoader {

    private AudioLoader() {}

    /** 超过这个大小的音频直接截断（保护内存，约 13 分钟） */
    public static final int MAX_PCM_BYTES = 176400 * 60 * 13;

    /** 解码出来的格式信息 */
    public static final class PcmData {
        public int rate = 44100;
        public int channels = 2;
        public boolean bigEndian = false;
        /** ★ 解码期间周期性调用；true = 播放请求已过期，立即中止释放内存 */
        public java.util.function.BooleanSupplier abort = null;
    }

    /**
     * 一次性把整个文件解码成 16bit PCM，交给 {@link PcmPlayer} 自己播。
     *
     * <p>不再做「流式喂 OpenAL」—— 那条路要和 MC 的 ChannelAccess 抢通道生命周期，
     * 连踩五类坑（异步竞态 / 自动 release / 续流 / AL_SOURCE_LOOPING 冲突 / 通道泄漏）。
     */
    public static byte[] decodeAll(File file, PcmData out) throws IOException {
        String n = file.getName().toLowerCase(Locale.ROOT);
        AudioStream raw;
        if (n.endsWith(".ogg")) raw = openOgg(file);
        else if (n.endsWith(".mp3")) raw = new Mp3Stream(file);
        else if (n.endsWith(".wav")) raw = openWav(file);
        else if (n.endsWith(".flac")) raw = openFlac(file);
        else throw new IOException("不支持的格式（只支持 ogg / mp3 / wav / flac）");

        // ★★ 按需扩容的裸 byte[]：避免 ByteArrayOutputStream + toByteArray() 双份常驻。
        //   不用「按文件大小一次性预分配」：实测歌文件 8~13MB，×16 估出来
        //   128~200MB，比 PCM 实际 30~40MB 大 4~6 倍，整首歌期间白占着，更费。
        //   4MB 起步 + 1.5 倍扩容，峰值只在扩容一瞬间，平时就是实际大小。
        byte[] buf = new byte[1 << 22];
        int len = 0;
        try {
            AudioFormat f = raw.getFormat();
            out.rate = (int) f.getSampleRate();
            out.channels = Math.max(1, f.getChannels());
            out.bigEndian = f.isBigEndian();
            // ★ 这里必须有「连续空读」保护。
            //   MC 的 FloatSampleSource.read() 在某些情况下会返回 remaining()==0 的
            //   buffer（而不是 null），原来的 `if (b.remaining() <= 0) continue;`
            //   会无限循环 —— 表现为「起播了但永远不出『已就绪』」= 卡死。
            int empty = 0;
            long lastReportMb = 0;
            while (len < MAX_PCM_BYTES) {
                // ★ 切歌后旧线程立即中止，别白解完整首歌
                if (out.abort != null && out.abort.getAsBoolean()) {
                    throw new java.io.IOException("播放请求已过期，中止旧解码");
                }
                ByteBuffer b = raw.read(1 << 18);
                if (b == null) break;
                if (b.remaining() <= 0) {
                    // 连续 8 次空读就认定到头了（正常 EOF 只会偶发一两次）
                    if (++empty >= 8) break;
                    continue;
                }
                empty = 0;
                int need = b.remaining();
                // 预分配不够时的兜底扩容（正常歌不会走到）
                if (len + need > buf.length) {
                    int cap = Math.min(MAX_PCM_BYTES,
                        Math.max(len + need, buf.length + (buf.length >> 1)));
                    buf = java.util.Arrays.copyOf(buf, cap);
                }
                b.get(buf, len, need);
                len += need;

                // ★ 按 8 MB 步进报进度（不是按时间）。
                //   日志量天然有上限：30 MB 的歌最多 4 行。
                //   以前是「1.5 秒一次」—— 一旦有多个解码线程同时跑
                //   （见 MusicPlayer.decoding 那个坑），日志会被刷到几千行。
                //   按步进就不会：同一个进度点只报一次。
                //   「卡没卡」照样看得出来 —— 卡住就是数字不再往上走。
                long mb = len / 1048576;
                if (mb >= lastReportMb + 8) {
                    lastReportMb = mb;
                    System.out.println("[sanr 音乐] 解码中: " + mb + " MB");
                }
            }
            if (len == 0) throw new IOException("解码结果为空（" + n + "）");
        }
        finally {
            try {
                raw.close();
            }
            catch (Throwable ignored) {
            }
        }
        return len == buf.length ? buf : java.util.Arrays.copyOf(buf, len);
    }

    /**
     * 包一层，只为多记一个「解码器已经读完」的状态。
     *
     * <p>为什么需要：原来靠 OpenAL 的「缓冲耗尽 -> 源变成 stopped」来判定
     * 一首放完了。但那是<em>间接</em>信号 —— 缓冲耗尽会有延迟（最多 4 秒静音），
     * 任何抖动也会被误判成「放完了」，于是出现「1 秒连切两次」。
     * 解码器自己知道什么时候 EOF，那才是<em>直接</em>信号。
     */
    public static final class TrackedStream implements AudioStream {
        private final AudioStream src;
        private volatile boolean finished = false;
        /** 已经吐给 OpenAL 的总字节数 */
        private volatile long bytesRead = 0;
        /** 最后一次吐出数据的时间戳（nanoTime） */
        private volatile long lastReadAt = System.nanoTime();

        /** 累计产出的字节数 */
        public long bytesRead() {
            return this.bytesRead;
        }

        /** 距离上次产出数据过了多少毫秒（从没产出过则返回 -1） */
        public long idleMillis() {
            long t = this.lastReadAt;
            if (t <= 0L) return -1L;
            return (System.nanoTime() - t) / 1000000L;
        }

        TrackedStream(AudioStream src) {
            this.src = src;
        }

        /** 解码器是否已经返回过 null（= 整首读完） */
        public boolean isFinished() {
            return this.finished;
        }

        @Override
        public AudioFormat getFormat() {
            return this.src.getFormat();
        }

        @Override
        public ByteBuffer read(int n) throws IOException {
            ByteBuffer b = this.src.read(n);
            if (b == null) {
                this.finished = true;
            }
            else {
                this.bytesRead += b.remaining();
                this.lastReadAt = System.nanoTime();
            }
            return b;
        }

        @Override
        public void close() throws IOException {
            this.src.close();
        }
    }

    /**
     * OGG —— MC 自带 JOrbis（com.jcraft.jorbis）。
     * {@code JOrbisAudioStream} 实现了 {@code FloatSampleSource}，
     * 它继承 {@code AudioStream}，{@code read(int)} 已经把 float 样本转成 16bit PCM 了，
     * 这里什么都不用做。
     */
    private static AudioStream openOgg(File f) throws IOException {
        return new JOrbisAudioStream(
            new BufferedInputStream(new FileInputStream(f), 1 << 16));
    }

    /**
     * WAV —— 用 JDK 的 AudioSystem 读，统一转成 16bit 小端 PCM。
     * （Java 自带只认 PCM/ULAW/ADPCM 这类，压缩格式会抛，交给上层报错）
     */
    /**
     * FLAC：靠打包进 jar 的 jFLAC SPI（org.kc7bfi.jflac.sound.spi）让 AudioSystem 认得。
     * 和 WAV 一样统一转成 16bit 小端 PCM（FLAC 常见 24bit，PcmPlayer 只吃 16bit）。
     */
    private static AudioStream openFlac(File f) throws IOException {
        AudioInputStream raw;
        try {
            raw = AudioSystem.getAudioInputStream(f);
        }
        catch (UnsupportedAudioFileException e) {
            throw new IOException("无法识别的 FLAC（jFLAC 解码器可能没打进 jar）");
        }
        AudioFormat src = raw.getFormat();
        AudioFormat pcm = new AudioFormat(
            AudioFormat.Encoding.PCM_SIGNED,
            src.getSampleRate() > 0 ? src.getSampleRate() : 44100f,
            16,
            Math.max(1, src.getChannels()),
            Math.max(1, src.getChannels()) * 2,
            src.getSampleRate() > 0 ? src.getSampleRate() : 44100f,
            false);
        // ★★ 两个坑（2026-11-28 实测）：
        //   ① AudioSystem.getAudioInputStream(File) 对 FLAC 只返回**原始文件字节流**
        //      （frameSize = -1，读到的字节数正好等于文件大小），根本没解码。
        //      必须再过一次 FormatConversionProvider（转 PCM_SIGNED）才真正解码。
        //   ② 转成 16bit 会抛 IllegalArgumentException —— jFLAC 的转换器只做同格式，
        //      24bit → 16bit 的降位深不支持。
        //   所以：先转 PCM_SIGNED（保持原位深，触发解码），再自己降位深到 16bit。
        AudioInputStream decoded = raw;
        try {
            decoded = AudioSystem.getAudioInputStream(AudioFormat.Encoding.PCM_SIGNED, raw);
        }
        catch (IllegalArgumentException ignored) {
            // 转换器不认 → 下面用 frameSize 检查兜底
        }

        AudioFormat df = decoded.getFormat();
        if (df.getFrameSize() <= 0) {
            // frameSize <= 0 = 还是那个"原始字节流"，说明 jFLAC 没真正生效
            raw.close();
            throw new IOException("FLAC 解码器未生效（frameSize<0，jFLAC 没打进 jar？）");
        }

        int bits = df.getSampleSizeInBits();
        int ch = Math.max(1, df.getChannels());
        if (bits == 16) {
            return new RawStream(decoded, pcm);
        }
        return new RawStream(
            new AudioInputStream(
                new DepthDownStream(decoded, bits, df.isBigEndian()),
                pcm, AudioSystem.NOT_SPECIFIED),
            pcm);
    }

    /**
     * 位深降采样流：任意位深（8/24/32）的 PCM → 16bit 小端。
     *
     * <p>24bit 小端 [b0,b1,b2] 取 [b1,b2]（丢掉最低字节，等于除以 256，无精度损失以外的失真）；
     * 8bit 是无符号，先减 128 再左移 8 位。
     */
    private static final class DepthDownStream extends java.io.InputStream {
        private final java.io.InputStream in;
        private final int bps;
        private final boolean big;
        private final byte[] raw = new byte[3 * 4096 * 4];
        private final byte[] out = new byte[2 * 4096 * 4];
        private int pos = 0, len = 0;

        DepthDownStream(java.io.InputStream in, int bits, boolean big) {
            this.in = in;
            this.bps = Math.max(1, bits / 8);
            this.big = big;
        }

        @Override
        public int read() throws IOException {
            if (!fill()) return -1;
            return this.out[this.pos++] & 0xFF;
        }

        @Override
        public int read(byte[] b, int off, int l) throws IOException {
            if (l <= 0) return 0;
            if (!fill()) return -1;
            int n = Math.min(l, this.len - this.pos);
            System.arraycopy(this.out, this.pos, b, off, n);
            this.pos += n;
            return n;
        }

        private boolean fill() throws IOException {
            if (this.pos < this.len) return true;
            int want = this.raw.length / this.bps * this.bps;
            int total = 0;
            while (total < want) {
                int r = this.in.read(this.raw, total, want - total);
                if (r < 0) break;
                total += r;
            }
            if (total <= 0) return false;
            int samples = total / this.bps;
            for (int i = 0; i < samples; i++) {
                int o = i * this.bps;
                int lo, hi;
                if (this.bps == 1) {
                    int s = ((this.raw[o] & 0xFF) - 128) << 8;
                    lo = s; hi = s >> 8;
                }
                else if (this.big) {
                    lo = this.raw[o]; hi = this.raw[o + 1];
                }
                else {
                    lo = this.raw[o + this.bps - 2]; hi = this.raw[o + this.bps - 1];
                }
                this.out[i * 2] = (byte) lo;
                this.out[i * 2 + 1] = (byte) hi;
            }
            this.pos = 0;
            this.len = samples * 2;
            return this.len > 0;
        }

        @Override
        public void close() throws IOException {
            this.in.close();
        }
    }

    private static AudioStream openWav(File f) throws IOException {
        AudioInputStream raw;
        try {
            raw = AudioSystem.getAudioInputStream(f);
        }
        catch (UnsupportedAudioFileException e) {
            throw new IOException("无法识别的 WAV 文件");
        }
        AudioFormat src = raw.getFormat();
        AudioFormat pcm = new AudioFormat(
            AudioFormat.Encoding.PCM_SIGNED,
            src.getSampleRate() > 0 ? src.getSampleRate() : 44100f,
            16,
            Math.max(1, src.getChannels()),
            Math.max(1, src.getChannels()) * 2,
            src.getSampleRate() > 0 ? src.getSampleRate() : 44100f,
            false);
        AudioInputStream converted;
        try {
            converted = AudioSystem.getAudioInputStream(pcm, raw);
        }
        catch (IllegalArgumentException e) {
            raw.close();
            throw new IOException("无法解码 WAV（格式太特殊：" + src.getEncoding() + "）");
        }
        return new RawStream(converted, pcm);
    }

    // ------------------------------------------------------------------ 原始 PCM

    /** 已经统一成 16bit 小端 PCM 的流，直接按字节搬 */
    private static final class RawStream implements AudioStream {
        private final AudioInputStream in;
        private final AudioFormat fmt;

        RawStream(AudioInputStream in, AudioFormat fmt) {
            this.in = in;
            this.fmt = fmt;
        }

        @Override
        public AudioFormat getFormat() {
            return this.fmt;
        }

        @Override
        public ByteBuffer read(int n) throws IOException {
            if (n <= 0) return null;
            byte[] tmp = new byte[n];
            int total = 0;
            while (total < n) {
                int r = this.in.read(tmp, total, n - total);
                if (r < 0) break;
                total += r;
            }
            if (total <= 0) return null;
            return ByteBuffer.wrap(tmp, 0, total).order(ByteOrder.LITTLE_ENDIAN);
        }

        @Override
        public void close() throws IOException {
            this.in.close();
        }
    }

    // ------------------------------------------------------------------ MP3

    /**
     * MP3 —— JLayer 解码，包成 AudioStream 的拉模型。
     *
     * <p>JLayer 1.0.1 的 API（javap 实测，和网上常见的写法不一样）：
     * <pre>
     *   Bitstream.readFrame() -&gt; Header          （不是 readHeader）
     *   Decoder.setOutputBuffer(Obuffer)
     *   Decoder.decodeFrame(Header, Bitstream) -&gt; Obuffer   （返回 null = 到头了）
     *   SampleBuffer(int channels, int bufSize)   （getBuffer() 是交错好的 short[]）
     *   Bitstream.closeFrame()
     * </pre>
     */
    private static final class Mp3Stream implements AudioStream {
        /*
         * ★★ 采样率 / 声道数只能走 JLayer 的【公开方法】，不要反射 Header 的私有字段！
         *
         * 这一版之前是反射 h_channels / h_sample_frequency，结果 MP3 从来没响过。
         * javap 实测 + 独立测试程序复现，一共三个必炸的坑：
         *
         *   ① Header 里【根本没有 h_channels 这个字段】——
         *      声道模式存在 h_mode 里（0=STEREO 1=JOINT_STEREO 2=DUAL 3=SINGLE）。
         *      getDeclaredField("h_channels") 必抛 NoSuchFieldException，
         *      于是每次播 MP3 都直接 IOException「JLayer 结构与预期不符」，
         *      表现就是「切到 MP3 那首 → 没声音，歌词还停在上一首」。
         *
         *   ② h_sample_frequency 存的是【索引 0/1/2】，不是 Hz！
         *      拿它当采样率会建出 AudioFormat(0 Hz) 这种废格式。
         *      公开方法 frequency() 才返回真实 Hz（内部查 frequencies[version][index]，
         *      实测 320kbps/44.1kHz 的文件返回 44100）。
         *
         *   ③ SampleBuffer 的构造器签名是 (采样率, 声道数)，
         *      不是 (声道数, 缓冲大小)。它内部 bufferp 固定 new int[2]，
         *      按 for (i < 第二个参数) 填 —— 传 1<<14 会在构造器里直接
         *      ArrayIndexOutOfBoundsException。
         *
         * 另外还要保证 jar 里有 javazoom/jl/decoder/sfd.ser
         * （SynthesisFilter 的静态初始化要读它，缺了会 ExceptionInInitializerError）。
         * 见 package_sanr.py 的 JLayer 打包段。
         */

        private final Bitstream bitstream;
        private final Decoder decoder = new Decoder();
        private final SampleBuffer sample;
        private final AudioFormat fmt;

        private short[] buf = new short[1 << 15];
        private int bufLen = 0;      // 有效数据长度（short 数）
        private int bufPos = 0;      // 读游标
        private boolean eof = false;

        Mp3Stream(File f) throws IOException {
            this.bitstream = new Bitstream(
                new BufferedInputStream(new FileInputStream(f), 1 << 16));
            Header h;
            try {
                h = this.bitstream.readFrame();
            }
            catch (BitstreamException e) {
                throw new IOException("MP3 帧头损坏：" + e.getMessage());
            }
            if (h == null) throw new IOException("不是有效的 MP3（读不到帧头）");

            // 公开 API：frequency() = 真实 Hz；mode() 里判单声道
            int freq = h.frequency();
            if (freq <= 0) freq = 44100;
            int ch = (h.mode() == Header.SINGLE_CHANNEL) ? 1 : 2;

            this.fmt = new AudioFormat(freq, 16, ch, true, false);
            this.sample = new SampleBuffer(freq, ch);   // ★ 顺序：(采样率, 声道数)
            this.decoder.setOutputBuffer(this.sample);
            try {
                if (!decode(h)) this.eof = true;
            }
            catch (Throwable t) {
                // 最常见的是缺 javazoom/jl/decoder/sfd.ser 导致
                // SynthesisFilter 静态初始化失败（ExceptionInInitializerError）
                throw new IOException("MP3 解码器初始化失败（jar 里可能缺 sfd.ser）：" + t, t);
            }
        }

        /** 解一帧进缓冲；返回 false 表示到头 / 出错 */
        private boolean decode(Header h) {
            Obuffer ob;
            try {
                ob = this.decoder.decodeFrame(h, this.bitstream);
            }
            catch (DecoderException e) {
                return false;
            }
            this.bitstream.closeFrame();
            if (ob == null) return false;

            int len = this.sample.getBufferLength();
            if (len <= 0) return true;                 // 空帧，继续下一帧
            if (this.bufLen + len > this.buf.length) {
                int cap = Math.max(this.buf.length * 2, this.bufLen + len);
                short[] nb = new short[cap];
                System.arraycopy(this.buf, 0, nb, 0, this.bufLen);
                this.buf = nb;
            }
            System.arraycopy(this.sample.getBuffer(), 0, this.buf, this.bufLen, len);
            this.bufLen += len;
            return true;
        }

        /** 缓冲里不够就读更多（先把已消费的挪到前面） */
        private void ensure(int shorts) {
            int guard = 0;
            while (this.bufLen - this.bufPos < shorts && !this.eof && guard++ < 4096) {
                if (this.bufPos > 0) {
                    System.arraycopy(this.buf, this.bufPos, this.buf, 0,
                        this.bufLen - this.bufPos);
                    this.bufLen -= this.bufPos;
                    this.bufPos = 0;
                }
                Header h;
                try {
                    h = this.bitstream.readFrame();
                }
                catch (BitstreamException e) {
                    this.eof = true;
                    break;
                }
                if (h == null) {
                    this.eof = true;
                    break;
                }
                if (!decode(h)) {
                    this.eof = true;
                    break;
                }
            }
        }

        @Override
        public AudioFormat getFormat() {
            return this.fmt;
        }

        @Override
        public ByteBuffer read(int n) throws IOException {
            int shorts = n / 2;
            if (shorts <= 0) return null;
            ensure(shorts);
            int avail = this.bufLen - this.bufPos;
            if (avail <= 0) return null;
            int take = Math.min(shorts, avail);
            ByteBuffer bb = ByteBuffer.allocateDirect(take * 2)
                .order(ByteOrder.LITTLE_ENDIAN);
            for (int i = 0; i < take; i++) {
                bb.putShort(this.buf[this.bufPos + i]);
            }
            bb.flip();
            this.bufPos += take;
            return bb;
        }

        @Override
        public void close() throws IOException {
            try {
                this.bitstream.close();
            }
            catch (BitstreamException ignored) {
            }
        }
    }
}
