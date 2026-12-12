/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import meteordevelopment.meteorclient.events.Cancellable;

/*
 * Renamed from com.xiaohe66.mc.meteor.lotus.C
 */
public class c_0
extends Cancellable {
    private static final c_0 g = new c_0();
    public double a;
    public double b;
    public int c;
    public boolean d;
    public int e;
    public int f;

    public static c_0 a(double d2, double d3, int n2, boolean bl2, int n3, int n4) {
        c_0.g.a = d2;
        c_0.g.b = d3;
        c_0.g.c = n2;
        c_0.g.d = bl2;
        c_0.g.e = n3;
        c_0.g.f = n4;
        g.setCancelled(false);
        return g;
    }
}

