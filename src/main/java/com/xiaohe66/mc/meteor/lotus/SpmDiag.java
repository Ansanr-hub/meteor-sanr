/*
 * sanr：SPM 诊断/兼容辅助（不能放在 mixin 类里 —— mixin 不允许非 private 静态字段）
 */
package com.xiaohe66.mc.meteor.lotus;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;

public final class SpmDiag {

    /** AnimatableEntity.reset() 被调用的累计次数 */
    public static int resetCount = 0;

    /** 被我们拦下的 CloudPlayerModelSync.clearRemote 次数 */
    public static int skippedClears = 0;

    private static int logged = 0;

    // ---- 云端状态探测 ----
    private static java.lang.reflect.Method mCloudState = null;
    private static boolean cloudProbed = false;
    private static long lastCloudCheckMs = 0L;
    private static boolean cloudIsOff = false;

    private SpmDiag() {
    }

    /** 前 5 次返回 true（用于限制调用栈打印，避免刷屏） */
    public static boolean firstFew() {
        return ++logged <= 5;
    }

    public static int loggedCount() {
        return logged;
    }

    /**
     * 是否要拦下 SPM 的 clearRemote。
     * 两个条件都满足才拦：模块启用中 + 云端没连接。
     * 模块一关就必须放行 —— 否则假人的模型永远清不掉（关了还在渲染）。
     */
    public static boolean shouldSkipClear() {
        return FakePlayerModel.ACTIVE && cloudOff();
    }

    /**
     * SPM 云端是否「没连接」（CloudClientRuntime.state() == null）。
     * 每秒最多反射一次，其余时间用缓存 —— clearRemote 每 tick 会被调很多次。
     */
    public static boolean cloudOff() {
        if (!cloudProbed) {
            cloudProbed = true;
            try {
                Class<?> c = Class.forName("com.micaftic.morpher.cloud.client.CloudClientRuntime");
                mCloudState = c.getMethod("state");
            } catch (Throwable ignored) {
                mCloudState = null;
            }
        }
        if (mCloudState == null) return false;

        long now = System.currentTimeMillis();
        if (now - lastCloudCheckMs < 1000L) return cloudIsOff;
        lastCloudCheckMs = now;
        try {
            cloudIsOff = mCloudState.invoke(null) == null;
        } catch (Throwable ignored) {
            cloudIsOff = false;
        }
        return cloudIsOff;
    }

    /**
     * 把当前调用栈写到 gameDir 下的 sanr-spm-reset.log。
     * 不能靠 System.out：PCL 启动器下它不进 latest.log。
     */
    public static void logStack(String tag) {
        try {
            StringBuilder sb = new StringBuilder();
            sb.append("==== ").append(tag).append('\n');
            for (StackTraceElement e : new Throwable().getStackTrace()) {
                sb.append("    at ").append(e).append('\n');
            }
            sb.append('\n');
            Path p = Paths.get("sanr-spm-reset.log");
            Files.write(p, sb.toString().getBytes(StandardCharsets.UTF_8),
                StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (Throwable ignored) {
        }
    }
}
