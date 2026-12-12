/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import com.xiaohe66.mc.meteor.lotus.v;
import com.xiaohe66.mc.meteor.lotus.w;
import net.minecraft.world.inventory.Slot;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public class x
extends v {
    private static final x a = new x();
    public GuiGraphicsExtractor b;
    public Font c;
    public int d;
    public int e;
    public Slot f;

    public x() {
        super(w.b);
    }

    public static x a(GuiGraphicsExtractor gfx, Font class_3272, int n2, int n3, Slot class_17352) {
        x.a.b = gfx;
        x.a.c = class_3272;
        x.a.d = n2;
        x.a.e = n3;
        x.a.f = class_17352;
        return a;
    }

    public GuiGraphicsExtractor a() {
        return this.b;
    }

    public Font b() {
        return this.c;
    }

    public int c() {
        return this.d;
    }

    public int d() {
        return this.e;
    }

    public Slot k() {
        return this.f;
    }
}

