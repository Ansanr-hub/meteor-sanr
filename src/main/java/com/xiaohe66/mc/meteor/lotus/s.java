/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import com.xiaohe66.mc.meteor.lotus.v;
import com.xiaohe66.mc.meteor.lotus.w;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public class s
extends v {
    private static final s a = new s();
    public GuiGraphicsExtractor b;
    public int c;
    public int d;

    public s() {
        super(w.a);
    }

    public static s a(GuiGraphicsExtractor gfx, int n2, int n3) {
        a.a(false);
        s.a.b = gfx;
        s.a.c = n2;
        s.a.d = n3;
        return a;
    }

    public GuiGraphicsExtractor a() {
        return this.b;
    }

    public int b() {
        return this.c;
    }

    public int c() {
        return this.d;
    }
}

