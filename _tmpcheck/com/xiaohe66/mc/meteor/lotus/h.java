/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import com.xiaohe66.mc.meteor.lotus.g;
import java.util.Objects;
import net.minecraft.world.item.ItemStack;

public class h {
    public final g a;
    public int b;

    public h(ItemStack class_17992) {
        this(new g(class_17992), class_17992.getCount());
    }

    public h(g g2) {
        this.a = g2;
    }

    public boolean equals(Object object) {
        if (object == null || this.getClass() != object.getClass()) {
            return false;
        }
        h h2 = (h)object;
        return this.b == h2.b && Objects.equals(this.a, h2.a);
    }

    public int hashCode() {
        int n2 = Objects.hashCode(this.a);
        n2 = 31 * n2 + this.b;
        return n2;
    }

    public h(g g2, int n2) {
        this.a = g2;
        this.b = n2;
    }

    public g a() {
        return this.a;
    }

    public int b() {
        return this.b;
    }

    public void a(int n2) {
        this.b = n2;
    }
}

