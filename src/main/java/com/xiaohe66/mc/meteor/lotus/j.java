/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;


public final class j {
    public final int a;
    public final int b;
    public final int c;
    public final int d;
    public final int e;
    public final int f;

    public j(int n2, int n3, int n4, int n5, int n6, int n7) {
        this.a = n2;
        this.b = n3;
        this.c = n4;
        this.d = n5;
        this.e = n6;
        this.f = n7;
    }

    public final String a() {
        return "j[" + "a=" + this.a + ", " + "b=" + this.b + ", " + "c=" + this.c + ", " + "d=" + this.d + ", " + "e=" + this.e + ", " + "f=" + this.f + "]";
    }

    @Override
    public final int hashCode() {
        return java.util.Objects.hash(this.a, this.b, this.c, this.d, this.e, this.f);
    }

    @Override
    public final boolean equals(Object object) {
        if (this == object) { return true; }
        if (!(object instanceof j)) { return false; }
        j other = (j)object;
        return java.util.Objects.equals(this.a, other.a) && java.util.Objects.equals(this.b, other.b) && java.util.Objects.equals(this.c, other.c) && java.util.Objects.equals(this.d, other.d) && java.util.Objects.equals(this.e, other.e) && java.util.Objects.equals(this.f, other.f);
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
}

