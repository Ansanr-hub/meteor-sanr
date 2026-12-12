/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import net.minecraft.world.item.ItemStack;

/*
 * Renamed from com.xiaohe66.mc.meteor.lotus.aK
 */
final class ak_0 {
    public final int a;
    public final int b;
    public final int c;
    public final int d;
    public final int e;
    public final int f;
    public final ItemStack g;

    public ak_0(int n2, int n3, int n4, int n5, int n6, int n7, ItemStack class_17992) {
        this.a = n2;
        this.b = n3;
        this.c = n4;
        this.d = n5;
        this.e = n6;
        this.f = n7;
        this.g = class_17992;
    }

    public final String a() {
        return "ak_0[" + "a=" + this.a + ", " + "b=" + this.b + ", " + "c=" + this.c + ", " + "d=" + this.d + ", " + "e=" + this.e + ", " + "f=" + this.f + ", " + "g=" + this.g + "]";
    }

    @Override
    public final int hashCode() {
        return java.util.Objects.hash(this.a, this.b, this.c, this.d, this.e, this.f, this.g);
    }

    @Override
    public final boolean equals(Object object) {
        if (this == object) { return true; }
        if (!(object instanceof ak_0)) { return false; }
        ak_0 other = (ak_0)object;
        return java.util.Objects.equals(this.a, other.a) && java.util.Objects.equals(this.b, other.b) && java.util.Objects.equals(this.c, other.c) && java.util.Objects.equals(this.d, other.d) && java.util.Objects.equals(this.e, other.e) && java.util.Objects.equals(this.f, other.f) && java.util.Objects.equals(this.g, other.g);
    }

    public int b() {
        return this.a;
    }

    public int c() {
        return this.b;
    }

    public int d() {
        return this.c;
    }

    public int e() {
        return this.d;
    }

    public int f() {
        return this.e;
    }

    public int g() {
        return this.f;
    }

    public ItemStack h() {
        return this.g;
    }
}

