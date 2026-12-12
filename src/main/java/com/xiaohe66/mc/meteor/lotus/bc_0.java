/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import com.xiaohe66.mc.meteor.lotus.ba_0;
import meteordevelopment.meteorclient.utils.misc.Names;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.component.DataComponents;

/*
 * Renamed from com.xiaohe66.mc.meteor.lotus.bC
 */
public class bc_0
implements ba_0 {
    public final ItemStack a;

    public bc_0(ItemStack class_17992) {
        this.a = class_17992;
    }

    @Override
    public int a() {
        return (Integer)this.a.getOrDefault(DataComponents.REPAIR_COST, (Object)0);
    }

    @Override
    public int b() {
        return 0;
    }

    @Override
    public int c() {
        return 0;
    }

    public String d() {
        return Names.get((ItemStack)this.a) + "(" + this.a() + ")";
    }
}

