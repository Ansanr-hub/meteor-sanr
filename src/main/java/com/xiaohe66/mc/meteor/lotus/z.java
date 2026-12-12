/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import com.xiaohe66.mc.meteor.lotus.v;
import com.xiaohe66.mc.meteor.lotus.w;
import net.minecraft.world.inventory.Slot;

public class z
extends v {
    private static final z a = new z();
    public Slot b;
    public double c;
    public double d;
    public boolean e;

    public z() {
        super(w.a);
    }

    public static z a(Slot class_17352, double d2, double d3) {
        a.a(false);
        z.a.b = class_17352;
        z.a.c = d2;
        z.a.d = d3;
        z.a.e = false;
        return a;
    }

    public Slot a() {
        return this.b;
    }

    public double b() {
        return this.c;
    }

    public double c() {
        return this.d;
    }

    public boolean d() {
        return this.e;
    }

    public void b(boolean bl2) {
        this.e = bl2;
    }
}

