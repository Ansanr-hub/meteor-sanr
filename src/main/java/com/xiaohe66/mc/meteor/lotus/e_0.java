/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import meteordevelopment.meteorclient.events.Cancellable;

/*
 * Renamed from com.xiaohe66.mc.meteor.lotus.E
 */
public class e_0
extends Cancellable {
    private static final e_0 f = new e_0();
    public double a;
    public double b;
    public int c;
    public int d;
    public int e;

    public static e_0 a(double d2, double d3, int n2, int n3, int n4) {
        e_0.f.a = d2;
        e_0.f.b = d3;
        e_0.f.c = n2;
        e_0.f.d = n3;
        e_0.f.e = n4;
        f.setCancelled(false);
        return f;
    }
}

