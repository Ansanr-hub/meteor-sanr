/*
 * sanr：歌词解析（LRC / 纯文本）
 */
package com.xiaohe66.mc.meteor.lotus;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 一首歌的歌词。
 *
 * <p>从与歌曲同名的 {@code .lrc} 读取（也接受 {@code .txt}）。
 * LRC 行格式：{@code [mm:ss.xx]文本}，一行可以有多个时间标签。
 * 解析失败或没有时间标签时，退化成「纯文本」，此时 {@link #isTimed()} 为 false，
 * 播放器会一次性显示全部行而不是跟着时间滚。
 */
public final class Lyrics {

    /** 一行歌词 */
    public static final class Line {
        public final long timeMs;
        public final String text;

        Line(long timeMs, String text) {
            this.timeMs = timeMs;
            this.text = text;
        }
    }

    /** [mm:ss.xx] / [mm:ss] —— 一行可能有多个 */
    private static final Pattern TAG = Pattern.compile(
        "\\[(\\d{1,3}):(\\d{1,2})(?:[.:](\\d{1,3}))?\\]");

    private final List<Line> lines = new ArrayList<>();
    private final List<String> plain = new ArrayList<>();
    private boolean timed = false;
    private String source = "";

    private Lyrics() {
    }

    public boolean isEmpty() {
        return this.timed ? this.lines.isEmpty() : this.plain.isEmpty();
    }

    public boolean isTimed() {
        return this.timed;
    }

    public String sourceName() {
        return this.source;
    }

    /** 纯文本模式下的所有行（定时模式下返回空） */
    public List<String> plainLines() {
        return this.plain;
    }

    /** 歌词总行数（HUD 用） */
    public int lineCount() {
        return this.timed ? this.lines.size() : this.plain.size();
    }

    /**
     * 取 {@code seconds} 这一刻该显示的那一行。
     *
     * @return 定时模式返回当前行文本；还没到第一句时返回空串
     */
    /**
     * 当前句的【开始时间】（秒）—— 用于逐字进度。
     * 例如 pos=10.5 时返回第 3 句的 10.05 秒。
     */
    public double currentStartSeconds(double seconds) {
        if (!this.timed || this.lines.isEmpty()) return 0.0;
        long ms = (long) (seconds * 1000.0);
        int i = lastIndexAtOrBefore(ms);
        return i < 0 ? 0.0 : this.lines.get(i).timeMs / 1000.0;
    }

    /** 最后一句的时间（秒）—— 用来判断"播放位置是否已经超出歌词结尾" */
    public double lastTimeSeconds() {
        if (!this.timed || this.lines.isEmpty()) return 0.0;
        return this.lines.get(this.lines.size() - 1).timeMs / 1000.0;
    }

    public String lineAt(double seconds) {
        if (!this.timed || this.lines.isEmpty()) return "";
        long ms = (long) (seconds * 1000.0);
        int i = lastIndexAtOrBefore(ms);
        return i < 0 ? "" : this.lines.get(i).text;
    }

    /**
     * 二分：找最后一个 {@code timeMs <= ms} 的行下标，没有则 -1。
     *
     * <p>歌词行在 {@code load()} 里已经按时间排过序，所以可以二分。
     * 渲染时每帧要问好几次「现在该显示哪句 / 这句从什么时候开始 / 下一句什么时候」，
     * 线性扫在长歌词（几百行）上是白花的。
     */
    private int lastIndexAtOrBefore(long ms) {
        int lo = 0, hi = this.lines.size() - 1, ans = -1;
        while (lo <= hi) {
            int mid = (lo + hi) >>> 1;
            if (this.lines.get(mid).timeMs <= ms) {
                ans = mid;
                lo = mid + 1;
            }
            else {
                hi = mid - 1;
            }
        }
        return ans;
    }

    /** 下一个有词的时间点（用于显示进度，可空） */
    public double nextTimeAt(double seconds) {
        if (!this.timed) return -1;
        long ms = (long) (seconds * 1000.0);
        // 二分：找第一个 timeMs > ms 的行
        int lo = 0, hi = this.lines.size();
        while (lo < hi) {
            int mid = (lo + hi) >>> 1;
            if (this.lines.get(mid).timeMs > ms) hi = mid;
            else lo = mid + 1;
        }
        return lo < this.lines.size() ? this.lines.get(lo).timeMs / 1000.0 : -1;
    }

    /**
     * 找歌曲对应的歌词并解析。
     *
     * @param song 歌曲文件（如 {@code 伦桑 - 龙武盛唐.ogg}）
     * @return 找不到歌词时返回一个 {@link #isEmpty()} 为 true 的对象（**不返回 null**，
     *         省得调用方到处判空）
     */
    public static Lyrics load(File song) {
        Lyrics out = new Lyrics();
        if (song == null) return out;

        File lrc = sibling(song, ".lrc");
        File txt = lrc != null ? lrc : sibling(song, ".txt");
        if (txt == null) return out;

        out.source = txt.getName();
        try {
            // ★ 自动识别编码 —— 中文歌词站下载的 .lrc 大量是 GBK，
            //   硬按 UTF-8 读会全是乱码。
            //   顺序：BOM（UTF-8/UTF-16）→ 严格 UTF-8 → GBK 兜底。
            byte[] bytes;
            try (java.io.FileInputStream in = new java.io.FileInputStream(txt)) {
                bytes = in.readAllBytes();
            }
            String content;
            if (bytes.length >= 3 && (bytes[0] & 0xFF) == 0xEF
                && (bytes[1] & 0xFF) == 0xBB && (bytes[2] & 0xFF) == 0xBF) {
                content = new String(bytes, 3, bytes.length - 3, StandardCharsets.UTF_8);
            }
            else if (bytes.length >= 2 && (bytes[0] & 0xFF) == 0xFF
                && (bytes[1] & 0xFF) == 0xFE) {
                content = new String(bytes, 2, bytes.length - 2, StandardCharsets.UTF_16LE);
            }
            else if (bytes.length >= 2 && (bytes[0] & 0xFF) == 0xFE
                && (bytes[1] & 0xFF) == 0xFF) {
                content = new String(bytes, 2, bytes.length - 2, StandardCharsets.UTF_16BE);
            }
            else {
                String dec = null;
                try {
                    dec = StandardCharsets.UTF_8.newDecoder()
                        .onMalformedInput(java.nio.charset.CodingErrorAction.REPORT)
                        .onUnmappableCharacter(java.nio.charset.CodingErrorAction.REPORT)
                        .decode(java.nio.ByteBuffer.wrap(bytes)).toString();
                }
                catch (Throwable notUtf8) {
                    dec = new String(bytes, java.nio.charset.Charset.forName("GBK"));
                }
                content = dec;
            }

            for (String raw : content.split("\r?\n")) {
                String line = raw.trim();
                if (line.isEmpty()) continue;

                List<Long> stamps = new ArrayList<>();
                Matcher m = TAG.matcher(line);
                int end = 0;
                while (m.find()) {
                    long min = Long.parseLong(m.group(1));
                    long sec = Long.parseLong(m.group(2));
                    String frac = m.group(3);
                    long msPart = 0;
                    if (frac != null) {
                        // 两位是厘秒，三位是毫秒
                        msPart = frac.length() == 1
                            ? Long.parseLong(frac) * 100
                            : (frac.length() == 2
                                ? Long.parseLong(frac) * 10
                                : Long.parseLong(frac));
                    }
                    stamps.add((min * 60 + sec) * 1000 + msPart);
                    end = m.end();
                }

                String text = line.substring(end).trim();
                if (stamps.isEmpty()) {
                    // 没有时间标签 —— 当作纯文本行（LRC 的元信息行也走这里）
                    if (!text.isEmpty() && !text.startsWith("[")
                        && !looksLikeMeta(text)) {
                        out.plain.add(text);
                    }
                    continue;
                }
                if (text.isEmpty()) continue;     // 空歌词行忽略
                for (long t : stamps) out.lines.add(new Line(t, text));
            }
        }
        catch (Throwable t) {
            System.err.println("[sanr 音乐] 读取歌词失败 " + txt.getName() + ": " + t);
            return new Lyrics();
        }

        if (!out.lines.isEmpty()) {
            out.timed = true;
            out.lines.sort((a, b) -> Long.compare(a.timeMs, b.timeMs));
        }
        else if (!out.plain.isEmpty()) {
            out.timed = false;
        }
        return out;
    }

    private static boolean looksLikeMeta(String t) {
        // [ti:xxx] [ar:xxx] [al:xxx] [by:xxx] [offset:xxx]
        String s = t.toLowerCase(java.util.Locale.ROOT);
        return s.startsWith("ti:") || s.startsWith("ar:") || s.startsWith("al:")
            || s.startsWith("by:") || s.startsWith("offset:") || s.startsWith("re:")
            || s.startsWith("ve:");
    }

    /** 找同名的另一个扩展名文件 */
    private static File sibling(File song, String ext) {
        String n = song.getName();
        int dot = n.lastIndexOf('.');
        String base = dot > 0 ? n.substring(0, dot) : n;
        File f = new File(song.getParentFile(), base + ext);
        return f.isFile() ? f : null;
    }
}
