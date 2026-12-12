/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import java.util.Objects;
import net.minecraft.world.item.Item;
import net.minecraft.core.component.DataComponentMap;

final class bw {
    public final Item a;
    public final DataComponentMap b;

    public bw(Item class_17922, DataComponentMap class_93232) {
        this.a = class_17922;
        this.b = class_93232;
    }

    /*
     * Enabled force condition propagation
     * Lifted jumps to return sites
     */
    @Override
    public boolean equals(Object object) {
        Item class_17922;
        Item class_17923;
        if (!(object instanceof bw)) return false;
        bw bw2 = (bw)object;
        try {
            class_17922 = class_17923 = bw2.b();
        }
        catch (Throwable throwable) {
            throw new MatchException(throwable.toString(), throwable);
        }
        DataComponentMap class_17924 = bw2.c();
        if (this.a != class_17922) return false;
        if (!Objects.equals(this.b, class_17924)) return false;
        return true;
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.a, this.b);
    }

    public final String a() {
        return "bw[" + "a=" + this.a + ", " + "b=" + this.b + "]";
    }

    public Item b() {
        return this.a;
    }

    public DataComponentMap c() {
        return this.b;
    }
}

