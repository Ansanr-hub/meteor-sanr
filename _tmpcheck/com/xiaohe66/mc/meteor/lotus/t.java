/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import com.xiaohe66.mc.meteor.lotus.u;
import com.xiaohe66.mc.meteor.lotus.v;
import com.xiaohe66.mc.meteor.lotus.w;

public class t
extends v {
    public final u a;
    public final String b;

    public t(u u2) {
        this(u2, null);
    }

    public t(u u2, String string) {
        super(w.b);
        this.a = u2;
        this.b = string;
    }

    public u a() {
        return this.a;
    }

    public String b() {
        return this.b;
    }

    public boolean c() {
        return this.a == u.a;
    }

    public boolean d() {
        return this.a == u.b;
    }
}

