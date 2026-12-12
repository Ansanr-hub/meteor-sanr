/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import meteordevelopment.meteorclient.settings.Setting;

/*
 * Renamed from com.xiaohe66.mc.meteor.lotus.Q
 */
final class q_0 {
    public final Setting<?> a;
    public final String b;
    public final String c;
    public final String d;
    public final String e;

    public q_0(Setting<?> setting, String string, String string2, String string3, String string4) {
        this.a = setting;
        this.b = string;
        this.c = string2;
        this.d = string3;
        this.e = string4;
    }

    public final String a() {
        return "q_0[" + "b=" + this.b + ", " + "c=" + this.c + ", " + "d=" + this.d + ", " + "e=" + this.e + "]";
    }

    @Override
    public final int hashCode() {
        return java.util.Objects.hash(this.b, this.c, this.d, this.e);
    }

    @Override
    public final boolean equals(Object object) {
        if (this == object) { return true; }
        if (!(object instanceof q_0)) { return false; }
        q_0 other = (q_0)object;
        return java.util.Objects.equals(this.b, other.b) && java.util.Objects.equals(this.c, other.c) && java.util.Objects.equals(this.d, other.d) && java.util.Objects.equals(this.e, other.e);
    }

    public Setting<?> b() {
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

