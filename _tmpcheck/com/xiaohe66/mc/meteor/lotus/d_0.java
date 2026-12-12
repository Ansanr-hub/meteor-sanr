/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import meteordevelopment.meteorclient.events.Cancellable;

/*
 * Renamed from com.xiaohe66.mc.meteor.lotus.D
 */
public class d_0
extends Cancellable {
    private static final d_0 h = new d_0();
    public double a;
    public double b;
    public int c;
    public double d;
    public double e;
    public int f;
    public int g;

    public static d_0 a(double d2, double d3, int n2, double d4, double d5, int n3, int n4) {
        d_0.h.a = d2;
        d_0.h.b = d3;
        d_0.h.c = n2;
        d_0.h.d = d4;
        d_0.h.e = d5;
        d_0.h.f = n3;
        d_0.h.g = n4;
        h.setCancelled(false);
        return h;
    }
}

