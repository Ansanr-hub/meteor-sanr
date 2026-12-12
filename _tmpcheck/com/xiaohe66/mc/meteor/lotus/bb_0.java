/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import com.xiaohe66.mc.meteor.lotus.ba_0;
import com.xiaohe66.mc.meteor.lotus.bi;
import meteordevelopment.meteorclient.utils.misc.Names;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.resources.ResourceKey;

/*
 * Renamed from com.xiaohe66.mc.meteor.lotus.bB
 */
public class bb_0
implements ba_0 {
    public final ResourceKey<Enchantment> a;
    public final int b;

    public bb_0(ResourceKey<Enchantment> class_53212) {
        this.a = class_53212;
        this.b = bi.c(class_53212);
    }

    @Override
    public int a() {
        return 0;
    }

    @Override
    public int b() {
        return this.b;
    }

    @Override
    public int c() {
        return 0;
    }

    public ResourceKey<Enchantment> d() {
        return this.a;
    }

    public String e() {
        return Names.get(this.a);
    }
}

