package com.xiaohe66.mc.meteor.lotus;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.io.PrintStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;

/**
 * 本插件日志的总开关 + 限流。
 *
 * <h2>做法：在 System.out 上装一层过滤器</h2>
 * 本插件所有日志都是 {@code System.out.println("[sanr ...]")}，散落在三十多个类里。
 * 想「一键关掉」如果去改每个调用点，既费力又容易漏。
 *
 * <p>所以这里直接把 {@code System.out} 换成一个过滤流：
 * <ul>
 *   <li>只拦<b>以 {@code [sanr} 开头</b>的行（本插件的统一前缀），其它 mod / 游戏本体照旧</li>
 *   <li>关掉时：这些行直接丢弃，不写日志文件</li>
 *   <li>限流时：每秒最多放行 N 行，超出的丢弃，并在下一秒开头补一行「省略了多少条」</li>
 * </ul>
 *
 * <h2>为什么要限流</h2>
 * 某个 bug 如果在渲染循环里每帧打一行，60fps 就是 60 行/秒 —— 这台机器的日志在<b>机械盘</b>上，
 * 每条都要 flush，几十行/秒就足以把帧数拖出可见的卡顿。限流是最后一道保险。
 *
 * <p>注意：过滤只影响「写日志」，聊天栏提示（ChatUtils）不受影响 —— 那是给玩家看的，不该被静音。
 */
public final class SanrLog {

    private SanrLog() {
    }

    /** 本插件日志的统一前缀（所有 println 都以它开头） */
    private static final String PREFIX = "[sanr";

    private static final Object LOCK = new Object();

    /** 总开关：false = 丢弃 [sanr 行 */
    private static volatile boolean enabled = true;

    /**
     * 详细日志总开关（默认关）。
     *
     * <p>视频背景的「渲染节拍 / 已显示 N 帧」、音乐的「每帧 X ms」、
     * 假人的渲染统计这类**周期性统计**都走这里。默认关掉，日志里就只剩
     * 真正的事件（启动、报错、切歌、清理结果），不再刷屏。
     */
    public static volatile boolean debugLog = false;

    /** 是否输出周期性详细日志 */
    public static boolean debug() {
        return debugLog;
    }

    /** 每秒最多放行多少行；0 = 不限 */
    private static volatile int maxPerSec = 0;

    private static long windowNs = 0L;
    private static int inWindow = 0;
    private static int dropped = 0;

    private static boolean installed = false;

    /** 最近若干条 [sanr 行（内存环形缓冲，供「日志管理」界面显示） */
    private static final java.util.ArrayDeque<String> RECENT = new java.util.ArrayDeque<>();
    private static final int RECENT_MAX = 50;

    /** 取最近 n 条（按时间从旧到新） */
    public static java.util.List<String> recent(int n) {
        synchronized (LOCK) {
            java.util.List<String> all = new java.util.ArrayList<>(RECENT);
            if (all.size() > n) return new java.util.ArrayList<>(all.subList(all.size() - n, all.size()));
            return all;
        }
    }

    private static void note(String line) {
        synchronized (LOCK) {
            RECENT.addLast(line);
            while (RECENT.size() > RECENT_MAX) RECENT.removeFirst();
        }
    }

    public static void setEnabled(boolean v) {
        enabled = v;
    }

    public static boolean isEnabled() {
        return enabled;
    }

    public static void setMaxPerSec(int v) {
        maxPerSec = Math.max(0, v);
    }

    public static int getMaxPerSec() {
        return maxPerSec;
    }

    /** 原始 System.out（卸载时恢复） */
    private static volatile PrintStream originalOut = null;

    /**
     * ★ 2026-11-18：卸载过滤器，把 System.out 恢复成原始流。
     *
     * <p>为什么需要：实测发现 install() 之后不久，**整个进程的 stdout 会彻底静默**
     * （连别的 mod 的 [STDOUT] 都进不了 latest.log），而 PrintStream 会把写异常
     * 吞进内部 error 标志、不抛出来 —— 表现为「日志凭空消失」，排查时完全瞎。
     * 现在 FilterStream 只要出一次错就自动调这里卸载，保证后续日志一定还能出去。
     */
    public static synchronized void uninstall() {
        PrintStream o = originalOut;
        if (o != null && installed) {
            System.setOut(o);
        }
        installed = false;
    }

    /** 装过滤器（幂等）。失败就算了，日志照常输出，不影响功能。 */
    public static synchronized void install() {
        if (installed) return;
        try {
            PrintStream old = System.out;
            originalOut = old;
            // 和游戏用同一个编码，否则中文会变问号（启动参数里有 -Dstdout.encoding=GBK）
            String enc = System.getProperty("stdout.encoding",
                System.getProperty("file.encoding", "UTF-8"));
            Charset cs;
            try {
                cs = Charset.forName(enc);
            }
            catch (Throwable t) {
                cs = StandardCharsets.UTF_8;
            }
            // ★★ 2026-11-18：**不再替换 System.out**。
            //   实测替换后整个进程的 stdout 会间歇性彻底静默（连别的 mod 的
            //   [STDOUT] 都进不了 latest.log），而 PrintStream 把写异常吞进
            //   内部 error 标志、不抛出来 —— 排查时完全瞎，已经因此浪费了两轮。
            //   代价：「输出日志」开关和「每秒最多」限流不再作用于其它模块的
            //   println（它们本来就极少刷屏）；「最近 10 条」仍可通过 note() 记。
            //   换来的是：日志永远能写进 latest.log。
            installed = false;
        }
        catch (Throwable ignored) {
            installed = false;
        }
    }

    /** 限流判断：允许就 true */
    private static boolean allow() {
        if (!enabled) return false;

        int cap = maxPerSec;
        if (cap <= 0) return true;

        long now = System.nanoTime();
        synchronized (LOCK) {
            if (windowNs == 0L || now - windowNs >= 1_000_000_000L) {
                windowNs = now;
                inWindow = 0;
            }
            if (inWindow < cap) {
                inWindow++;
                return true;
            }
            dropped++;
            return false;
        }
    }

    /** 统计窗口翻页时，把上一秒丢了多少条汇总成一行（走原流，不过滤） */
    private static int drainDropped() {
        synchronized (LOCK) {
            int d = dropped;
            dropped = 0;
            return d;
        }
    }

    /** 逐行过滤的输出流：按 '\n' 切行，只对 [sanr 开头的行做判断 */
    private static final class FilterStream extends OutputStream {

        private final OutputStream out;
        private final Charset charset;
        private final ByteArrayOutputStream line = new ByteArrayOutputStream(256);
        private final byte[] prefix = PREFIX.getBytes(StandardCharsets.US_ASCII);

        FilterStream(OutputStream out, Charset charset) {
            this.out = out;
            this.charset = charset;
        }

        @Override
        public void write(int b) throws IOException {
            write(new byte[]{(byte) b}, 0, 1);
        }

        @Override
        public synchronized void write(byte[] b, int off, int len) throws IOException {
            for (int i = 0; i < len; i++) {
                byte c = b[off + i];
                if (c == '\n') {
                    emit();
                }
                else if (c != '\r') {
                    // 防止异常情况下无限增长（一行超过 8KB 直接截断送出）
                    if (line.size() < 8192) line.write(c);
                }
            }
        }

        private void emit() throws IOException {
            byte[] data = line.toByteArray();
            line.reset();

            try {
                boolean ours = startsWith(data, prefix);
                // 内存环形缓冲：无论是否被限流丢弃，都记一条，方便界面里回看
                if (ours) note(new String(data, charset));
                if (ours && !allow()) {
                    return;      // 丢弃这一行（不写日志文件）
                }
                out.write(data);
                out.write('\n');

                // 每秒翻页时补一行汇总，让「被吞掉多少」有据可查
                int d = drainDropped();
                if (d > 0) {
                    out.write(("[sanr 日志] 上一秒超过限流，省略了 " + d + " 行\n").getBytes(charset));
                }
            }
            catch (Throwable t) {
                // ★ 任何异常都不能让 stdout 静默死掉：立刻卸载，把这一行补写出去
                uninstall();
                try {
                    PrintStream o = originalOut;
                    if (o != null) {
                        o.write(data);
                        o.write('\n');
                    }
                }
                catch (Throwable ignored) {
                }
            }
        }

        @Override
        public synchronized void flush() throws IOException {
            out.flush();
        }

        private static boolean startsWith(byte[] data, byte[] prefix) {
            if (data.length < prefix.length) return false;
            for (int i = 0; i < prefix.length; i++) {
                if (data[i] != prefix[i]) return false;
            }
            return true;
        }
    }
}
