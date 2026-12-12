/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

public class bx {
    private static final ScheduledExecutorService a = Executors.newScheduledThreadPool(1);

    public static ScheduledFuture<?> a(Runnable runnable, long l2, TimeUnit timeUnit) {
        return a.schedule(runnable, l2, timeUnit);
    }
}

