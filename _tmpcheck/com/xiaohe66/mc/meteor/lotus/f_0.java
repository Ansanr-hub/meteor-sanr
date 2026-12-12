/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import meteordevelopment.meteorclient.events.Cancellable;

/*
 * Renamed from com.xiaohe66.mc.meteor.lotus.F
 */
public class f_0
extends Cancellable {
    private static final f_0 a = new f_0();
    public double b;
    public double c;
    public double d;
    public int e;
    public int f;

    public static f_0 a(double d2, double d3, double d4, int n2, int n3) {
        f_0.a.c = d2;
        f_0.a.d = d3;
        f_0.a.b = d4;
        f_0.a.e = n2;
        f_0.a.f = n3;
        a.setCancelled(false);
        return a;
    }

    public double a() {
        return this.b;
    }

    public double b() {
        return this.c;
    }

    public double c() {
        return this.d;
    }

    public int d() {
        return this.e;
    }

    public int e() {
        return this.f;
    }
}

