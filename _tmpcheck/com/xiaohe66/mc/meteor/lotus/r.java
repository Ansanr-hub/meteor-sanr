/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import com.xiaohe66.mc.meteor.lotus.v;
import com.xiaohe66.mc.meteor.lotus.w;
import net.minecraft.world.item.ItemStack;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public class r
extends v {
    private static final r a = new r();
    public GuiGraphicsExtractor b;
    public ItemStack c;
    public int d;
    public int e;

    public static r a(GuiGraphicsExtractor gfx, ItemStack class_17992, int n2, int n3) {
        r.a.b = gfx;
        r.a.c = class_17992;
        r.a.d = n2;
        r.a.e = n3;
        return a;
    }

    public r() {
        super(w.b);
    }

    public GuiGraphicsExtractor a() {
        return this.b;
    }

    public ItemStack b() {
        return this.c;
    }

    public int c() {
        return this.d;
    }

    public int d() {
        return this.e;
    }
}

