/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import com.xiaohe66.mc.meteor.lotus.bu;
import java.util.Iterator;
import net.minecraft.world.item.ItemStack;

class bv
implements Iterator<ItemStack> {
    final ItemStack[] a;
    int b;
    final /* synthetic */ bu c;

    bv(bu bu2) {
        this.c = bu2;
        this.a = this.c.b;
        this.b = 0;
    }

    @Override
    public boolean hasNext() {
        return this.b < this.a.length;
    }

    @Override
    public ItemStack next() {
        return this.a[this.b++].copy();
    }
}

