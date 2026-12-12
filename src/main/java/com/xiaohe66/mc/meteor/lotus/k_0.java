/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import com.xiaohe66.mc.meteor.lotus.v;
import com.xiaohe66.mc.meteor.lotus.w;
import net.minecraft.world.level.block.entity.BlockEntity;

/*
 * Renamed from com.xiaohe66.mc.meteor.lotus.K
 */
public class k_0
extends v {
    private static final k_0 a = new k_0();
    public BlockEntity b;

    private k_0() {
        super(w.b);
    }

    public static k_0 a(BlockEntity class_25862) {
        k_0.a.b = class_25862;
        a.a(false);
        return a;
    }

    public BlockEntity a() {
        return this.b;
    }
}

