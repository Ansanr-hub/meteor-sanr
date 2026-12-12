/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import meteordevelopment.meteorclient.systems.modules.Module;

/*
 * Renamed from com.xiaohe66.mc.meteor.lotus.P
 */
final class p_0 {
    public final Module a;
    public final String b;
    public final String c;
    public final String d;
    public final String e;

    public p_0(Module module, String string, String string2, String string3, String string4) {
        this.a = module;
        this.b = string;
        this.c = string2;
        this.d = string3;
        this.e = string4;
    }

    public final String a() {
        return "p_0[" + "a=" + this.a + ", " + "b=" + this.b + ", " + "c=" + this.c + ", " + "d=" + this.d + ", " + "e=" + this.e + "]";
    }

    @Override
    public final int hashCode() {
        return java.util.Objects.hash(this.a, this.b, this.c, this.d, this.e);
    }

    @Override
    public final boolean equals(Object object) {
        if (this == object) { return true; }
        if (!(object instanceof p_0)) { return false; }
        p_0 other = (p_0)object;
        return java.util.Objects.equals(this.a, other.a) && java.util.Objects.equals(this.b, other.b) && java.util.Objects.equals(this.c, other.c) && java.util.Objects.equals(this.d, other.d) && java.util.Objects.equals(this.e, other.e);
    }

    public Module b() {
        return this.a;
    }

    public String c() {
        return this.b;
    }

    public String d() {
        return this.c;
    }

    public String e() {
        return this.d;
    }

    public String f() {
        return this.e;
    }
}

