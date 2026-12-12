/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import org.jetbrains.annotations.NotNull;

/*
 * Renamed from com.xiaohe66.mc.meteor.lotus.bA
 */
public interface ba_0
extends Comparable<ba_0> {
    public int a();

    public int b();

    public int c();

    @Override
    default public int compareTo(@NotNull ba_0 ba_02) {
        return Integer.compare(ba_02.b(), this.b());
    }
}

