/*
 * sanr：内存优化
 */
package com.xiaohe66.mc.meteor.lotus;

import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.StringSetting;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;

import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.SymbolLookup;
import java.lang.foreign.ValueLayout;
import java.lang.invoke.MethodHandle;

/**
 * 「内存优化」模块 —— 定期清理进程的工作集，降低任务管理器里显示的内存占用。
 *
 * <h2>原理</h2>
 * 调用 Windows 的 {@code EmptyWorkingSet(GetCurrentProcess())}
 * （即 PCL 启动器「内存优化」用的是同一个 API）：
 * 把本进程的物理内存页<b>换出到页面文件</b>，工作集（任务管理器里那个数）立刻大幅下降。
 *
 * <p>实测：本机一个持有 320MB 数组的测试进程，
 * 工作集从 <b>448 MB 降到 5.35 MB</b>，且内存并没有丢
 * （再次访问时由操作系统自动换回）。
 *
 * <h2>⚠️ 代价：换出的内存要重新读回来</h2>
 * 优化后首次访问那些页会触发磁盘 IO，<b>表现为一次短暂卡顿</b>。
 * 所以：
 * <ul>
 *   <li>默认间隔是 5 分钟，不要设得太短；</li>
 *   <li>「优化前先 GC」可以让 JVM 先把垃圾释放掉，换出的量更实在。</li>
 * </ul>
 *
 * <h2>实现方式：JDK 25 的 FFM API</h2>
 * 用 {@code java.lang.foreign}（JDK 22 起的正式 API）直接调 Windows DLL，
 * <b>不需要 JNA 之类的额外依赖</b>。
 *
 * <p>首次调用会打印几行 "restricted method" 警告 —— 无害，
 * 想彻底消除要在启动参数里加 {@code --enable-native-access=ALL-UNNAMED}。
 *
 * <p>非 Windows 系统上初始化会失败，模块只显示一条警告，不影响游戏。
 */
public class MemoryOptimizer extends Module {

    private static MemoryOptimizer INSTANCE;

    public static MemoryOptimizer get() {
        return INSTANCE;
    }

    public final SettingGroup sgMain;

    /** 自动优化间隔（秒），0 = 只手动 */
    public final Setting<Integer> intervalSec = new IntSetting.Builder()
        .name("自动优化间隔")
        .description("每隔多少秒自动清理一次工作集。0 = 关闭自动，只用手动按钮。\n"
            + "⚠ 清理后首次访问被换出的内存会有一次短暂卡顿，别设太短。")
        .defaultValue(300)
        .range(0, 3600)
        .sliderRange(0, 900)
        .build();

    /** 优化前先触发一次 GC */
    public final Setting<Boolean> gcBefore = new BoolSetting.Builder()
        .name("优化前先 GC")
        .description("先让 JVM 回收垃圾，再清工作集 —— 换出的量更实在。")
        .defaultValue(true)
        .build();

    /** 只读：当前工作集 */
    public final Setting<String> statusText = new StringSetting.Builder()
        .name("当前占用")
        .description("只读显示：本进程当前的工作集（任务管理器里看到的那个数）。")
        .defaultValue("未初始化")
        .build();

    /** 聊天栏提示（默认开） */
    public final Setting<Boolean> chatFeedback = new BoolSetting.Builder()
        .name("聊天栏提示")
        .description("每次优化后在聊天栏报告省下了多少内存。")
        .defaultValue(true)
        .build();

    /** 手动触发按钮 */
    public final Setting<Boolean> optimizeNowBtn = new ButtonSetting(
        "立即优化", "马上执行一次工作集清理。",
        "立即优化", this::optimizeNow);

    // ---------------------------------------------------------------- 原生调用

    private Arena arena;
    private MethodHandle hEmptyWorkingSet;
    private MethodHandle hGetProcessMemoryInfo;
    private long hProcess;
    private boolean nativeReady = false;
    private String nativeError = null;

    /** 上次优化的时间戳（自动调度的基准） */
    private long lastOptMs = 0L;
    /** 上次刷新显示的时间戳 */
    private long lastStatusMs = 0L;
    /** 上次优化前的工作集（用于对比显示） */
    private double lastBeforeMB = -1;

    public MemoryOptimizer() {
        super(Sanr.SANR, "内存优化",
            "定期清理进程工作集，降低任务管理器里显示的内存占用。同 PCL 的「内存优化」原理。");

        INSTANCE = this;

        sgMain = this.settings.getDefaultGroup();
        sgMain.add((Setting) intervalSec);
        sgMain.add((Setting) gcBefore);
        sgMain.add((Setting) statusText);
        sgMain.add((Setting) chatFeedback);
        sgMain.add((Setting) optimizeNowBtn);
    }

    @Override
    public void onActivate() {
        // 激活时重置计时，避免刚开就清理
        this.lastOptMs = System.currentTimeMillis();

        if (!this.nativeReady) {
            initNative();
        }
        refreshStatus(true);
    }

    private void initNative() {
        try {
            this.arena = Arena.ofAuto();
            Linker linker = Linker.nativeLinker();

            SymbolLookup kernel32 = SymbolLookup.libraryLookup("kernel32", this.arena);
            SymbolLookup psapi = SymbolLookup.libraryLookup("psapi", this.arena);

            MethodHandle getCurrentProcess = linker.downcallHandle(
                kernel32.find("GetCurrentProcess").orElseThrow(),
                FunctionDescriptor.of(ValueLayout.JAVA_LONG));
            this.hProcess = (long) getCurrentProcess.invoke();

            this.hEmptyWorkingSet = linker.downcallHandle(
                psapi.find("EmptyWorkingSet").orElseThrow(),
                FunctionDescriptor.of(ValueLayout.JAVA_INT, ValueLayout.JAVA_LONG));

            this.hGetProcessMemoryInfo = linker.downcallHandle(
                psapi.find("GetProcessMemoryInfo").orElseThrow(),
                FunctionDescriptor.of(ValueLayout.JAVA_INT,
                    ValueLayout.JAVA_LONG, ValueLayout.ADDRESS, ValueLayout.JAVA_INT));

            this.nativeReady = true;
            this.nativeError = null;
            System.out.println("[sanr 内存] 原生接口初始化成功（Windows）");
        }
        catch (Throwable t) {
            this.nativeReady = false;
            this.nativeError = String.valueOf(t);
            System.out.println("[sanr 内存] 原生接口初始化失败（非 Windows？）: " + t);
            warning("内存优化不可用（仅支持 Windows）：%s", String.valueOf(t));
        }
    }

    /** 执行一次清理。手动按钮和自动调度都走这里。 */
    public void optimizeNow() {
        if (!this.nativeReady) {
            if (this.nativeError == null) initNative();
            if (!this.nativeReady) {
                warning("内存优化不可用：%s", this.nativeError);
                return;
            }
        }

        try {
            double before = readWorkingSetMB();

            if (this.gcBefore.get()) {
                System.gc();
                try {
                    Thread.sleep(60L);       // 给 GC 一点时间收尾
                }
                catch (InterruptedException ignored) {
                }
            }

            int ok = (int) this.hEmptyWorkingSet.invoke(this.hProcess);
            this.lastOptMs = System.currentTimeMillis();
            this.lastBeforeMB = before;

            double after = readWorkingSetMB();
            if (ok == 0) {
                System.out.println("[sanr 内存] EmptyWorkingSet 返回失败");
            }
            else {
                System.out.println("[sanr 内存] 优化完成：" + fmt(before) + " → " + fmt(after));

                // ★ 聊天栏报数：让用户看得见「省了多少」
                if (this.chatFeedback.get() && before > 0 && after >= 0) {
                    double freed = before - after;
                    if (freed > 1.0) {
                        info("§7[内存] §f已优化：§e%s §7→ §a%s §8（释放 %s）",
                            fmt(before), fmt(after), fmt(freed));
                    }
                    else {
                        info("§7[内存] §f已优化：当前 %s §8（没什么可释放的）", fmt(after));
                    }
                }
            }
            refreshStatus(true);
        }
        catch (Throwable t) {
            System.out.println("[sanr 内存] 优化异常: " + t);
        }
    }

    /** 读工作集（MB）。PROCESS_MEMORY_COUNTERS.WorkingSetSize 在 64 位下偏移 16。 */
    private double readWorkingSetMB() {
        try {
            MemorySegment buf = this.arena.allocate(80);
            buf.fill((byte) 0);
            buf.set(ValueLayout.JAVA_INT, 0, 80);            // cb = sizeof(结构体)
            int ok = (int) this.hGetProcessMemoryInfo.invoke(this.hProcess, buf, 80);
            if (ok == 0) return -1;
            long ws = buf.get(ValueLayout.JAVA_LONG, 16);
            return ws / 1048576.0;
        }
        catch (Throwable t) {
            return -1;
        }
    }

    private void refreshStatus(boolean force) {
        long now = System.currentTimeMillis();
        if (!force && now - this.lastStatusMs < 2000L) return;
        this.lastStatusMs = now;

        if (!this.nativeReady) {
            this.statusText.set("不可用（仅 Windows）");
            return;
        }
        double mb = readWorkingSetMB();
        if (mb < 0) {
            this.statusText.set("读取失败");
            return;
        }
        String s = fmt(mb);
        if (this.lastBeforeMB > 0 && this.lastOptMs > 0
            && now - this.lastOptMs < 15000L) {
            s = s + "（上次优化前 " + fmt(this.lastBeforeMB) + "）";
        }
        this.statusText.set(s);
    }

    private static String fmt(double mb) {
        if (mb < 0) return "?";
        return String.format(java.util.Locale.ROOT, "%.0f MB", mb);
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        refreshStatus(false);

        int sec = this.intervalSec.get();
        if (sec <= 0) return;
        long now = System.currentTimeMillis();
        if (now - this.lastOptMs < sec * 1000L) return;
        optimizeNow();
    }
}