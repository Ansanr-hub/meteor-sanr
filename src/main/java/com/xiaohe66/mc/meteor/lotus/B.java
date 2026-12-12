/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import com.xiaohe66.mc.meteor.lotus.v;
import com.xiaohe66.mc.meteor.lotus.w;
import java.util.Objects;
import net.minecraft.world.level.Level;
import net.minecraft.core.Vec3i;
import net.minecraft.resources.ResourceKey;

public class B
extends v {
    public String a;
    public ResourceKey<Level> b;
    public Vec3i c;
    public String d;
    public String e;
    public transient String f;

    public B() {
        super(w.b);
    }

    public String a() {
        if (this.f == null) {
            this.f = this.a + "_" + this.b.identifier().getPath() + "_" + this.d + "_";
        }
        return this.f;
    }

    public String b() {
        return this.a;
    }

    public void a(String string) {
        this.a = string;
    }

    public ResourceKey<Level> c() {
        return this.b;
    }

    public void a(ResourceKey<Level> class_53212) {
        this.b = class_53212;
    }

    public Vec3i d() {
        return this.c;
    }

    public void a(Vec3i class_23822) {
        this.c = class_23822;
    }

    public String k() {
        return this.d;
    }

    public void b(String string) {
        this.d = string;
    }

    public String l() {
        return this.e;
    }

    public void c(String string) {
        this.e = string;
    }

    public boolean equals(Object object) {
        if (this == object) {
            return true;
        }
        if (object == null || this.getClass() != object.getClass()) {
            return false;
        }
        B b = (B)object;
        if (!Objects.equals(this.a, b.a)) {
            return false;
        }
        if (!Objects.equals(this.c, b.c)) {
            return false;
        }
        return Objects.equals(this.e, b.e);
    }

    public int hashCode() {
        int n2 = this.a != null ? this.a.hashCode() : 0;
        n2 = 31 * n2 + (this.c != null ? this.c.hashCode() : 0);
        n2 = 31 * n2 + (this.e != null ? this.e.hashCode() : 0);
        return n2;
    }
}

