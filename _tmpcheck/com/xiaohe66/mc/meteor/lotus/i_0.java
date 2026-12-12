/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import com.xiaohe66.mc.meteor.lotus.v;
import com.xiaohe66.mc.meteor.lotus.w;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/*
 * Renamed from com.xiaohe66.mc.meteor.lotus.I
 */
public class i_0
extends v {
    private static final i_0 a = new i_0();
    public GuiGraphicsExtractor b;
    public Font c;
    public int d;
    public int e;

    public i_0() {
        super(w.b);
    }

    public static i_0 a(GuiGraphicsExtractor gfx, Font class_3272, int n2, int n3) {
        i_0.a.b = gfx;
        i_0.a.c = class_3272;
        i_0.a.d = n2;
        i_0.a.e = n3;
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
}

