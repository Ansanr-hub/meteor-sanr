/*
 * sanr：打开文件夹不抢焦点（游戏零闪烁）
 */
package com.xiaohe66.mc.meteor.lotus;

import java.io.File;
import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.SymbolLookup;
import java.lang.foreign.ValueLayout;
import java.lang.invoke.MethodHandle;
import java.nio.charset.StandardCharsets;

/**
 * 打开文件夹（自动切到资源管理器）。
 *
 * <h2>行为</h2>
 * {@code ShellExecuteW(..., SW_SHOWNORMAL)} —— 和双击文件夹一样：资源管理器自动到前台。
 * <b>窗口化/无边框全屏下游戏不会最小化</b>（只是失去焦点，切回来画面还在）；
 * 全屏独占模式下系统会最小化游戏 —— 这是 Windows 的行为，无法绕过。
 *
 * <p>全链路打日志（{@code [sanr 打开]}），失败自动回退 {@code Desktop.open}。
 */
public final class WinOpen {

    private WinOpen() {
    }

    private static MethodHandle shellExecuteW;

    public static void openFolder(File dir) {
        boolean opened = false;
        try {
            if (shellExecuteW == null) init();
            try (var arena = Arena.ofConfined()) {
                var op = arena.allocateFrom("open", StandardCharsets.UTF_16LE);
                var path = arena.allocateFrom(dir.getAbsolutePath(), StandardCharsets.UTF_16LE);
                // ★ downcallHandle 是【静态】句柄，invoke 的第一个参数就是 hwnd ——
                //   以前多写了一个 null（当成 receiver），参数整体错位 → 每次都抛
                //   WrongMethodTypeException，只是被 catch 吞了（打开文件夹靠 Desktop.open 兜底）。
                long r = (long) shellExecuteW.invoke(
                    MemorySegment.NULL,   // hwnd
                    op, path,
                    MemorySegment.NULL,   // parameters
                    MemorySegment.NULL,   // directory
                    1);                   // SW_SHOWNORMAL：自动切到资源管理器
                opened = r > 32;          // >32 = 成功
                System.out.println("[sanr 打开] ShellExecuteW(\"" + dir + "\") 返回 " + r);
            }
        }
        catch (Throwable t) {
            System.out.println("[sanr 打开] ShellExecuteW 失败，回退 Desktop.open: " + t);
        }

        if (opened) {
            return;   // 系统已经把资源管理器切到前台
        }

        try {
            java.awt.Desktop.getDesktop().open(dir);
        }
        catch (Throwable t) {
            System.out.println("[sanr 打开] Desktop.open 也失败: " + t);
        }
    }

    /**
     * 以管理员权限启动程序（UAC 提权）。返回 true = 新进程已启动（当前进程该退了）。
     *
     * <p>用于「以管理员重启游戏」——Windows 不支持进程内提权，只能重新拉起一个。
     */
    /** 用 ShellExecuteW("open") 打开文件/脚本（不走 ProcessBuilder，避免被安全策略拦） */
    public static boolean run(String file, String params, String workDir) {
        try {
            if (shellExecuteW == null) init();
            try (var arena = Arena.ofConfined()) {
                var op = arena.allocateFrom("open", StandardCharsets.UTF_16LE);
                var f = arena.allocateFrom(file, StandardCharsets.UTF_16LE);
                var p = (params == null || params.isEmpty())
                    ? MemorySegment.NULL
                    : arena.allocateFrom(params, StandardCharsets.UTF_16LE);
                var d = (workDir == null || workDir.isEmpty())
                    ? MemorySegment.NULL
                    : arena.allocateFrom(workDir, StandardCharsets.UTF_16LE);
                long r = (long) shellExecuteW.invoke(MemorySegment.NULL, op, f, p, d, 1);
                System.out.println("[sanr 启动] ShellExecuteW(open) 返回 " + r);
                return r > 32;
            }
        }
        catch (Throwable t) {
            System.out.println("[sanr 启动] ShellExecuteW(open) 失败: " + t);
            return false;
        }
    }

    public static boolean runAs(String file, String params, String workDir) {
        try {
            if (shellExecuteW == null) init();
            try (var arena = Arena.ofConfined()) {
                var op = arena.allocateFrom("runas", StandardCharsets.UTF_16LE);
                var f = arena.allocateFrom(file, StandardCharsets.UTF_16LE);
                var p = (params == null || params.isEmpty())
                    ? MemorySegment.NULL
                    : arena.allocateFrom(params, StandardCharsets.UTF_16LE);
                var d = (workDir == null || workDir.isEmpty())
                    ? MemorySegment.NULL
                    : arena.allocateFrom(workDir, StandardCharsets.UTF_16LE);
                long r = (long) shellExecuteW.invoke(
                    MemorySegment.NULL,   // hwnd（不能再多传一个 null！）
                    op, f, p, d,
                    1);                   // SW_SHOWNORMAL
                System.out.println("[sanr 提权] ShellExecuteW(runas) 返回 " + r);
                return r > 32;            // >32 = 成功
            }
        }
        catch (Throwable t) {
            System.out.println("[sanr 提权] 调用失败: " + t);
            return false;
        }
    }

    private static void init() throws Throwable {
        Linker linker = Linker.nativeLinker();
        SymbolLookup shell32 = SymbolLookup.libraryLookup("shell32", Arena.global());
        shellExecuteW = linker.downcallHandle(
            shell32.find("ShellExecuteW").orElseThrow(),
            FunctionDescriptor.of(ValueLayout.JAVA_LONG,
                ValueLayout.ADDRESS,   // hwnd
                ValueLayout.ADDRESS,   // operation
                ValueLayout.ADDRESS,   // file
                ValueLayout.ADDRESS,   // parameters
                ValueLayout.ADDRESS,   // directory
                ValueLayout.JAVA_INT)  // showCmd
        );
    }
}
