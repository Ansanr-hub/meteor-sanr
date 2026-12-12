/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import net.minecraft.core.BlockPos;

/*
 * Renamed from com.xiaohe66.mc.meteor.lotus.aI
 */
public class ai_0 {
    public final BlockPos a;
    public String b;
    public boolean c;

    public ai_0(BlockPos class_23382) {
        this.a = class_23382;
    }

    public ai_0(int n2, int n3, int n4) {
        this.a = new BlockPos(n2, n3, n4);
    }

    public BlockPos a() {
        return this.a;
    }

    public String b() {
        return this.b;
    }

    public void a(String string) {
        this.b = string;
    }

    public boolean c() {
        return this.c;
    }

    public void a(boolean bl2) {
        this.c = bl2;
    }
}

