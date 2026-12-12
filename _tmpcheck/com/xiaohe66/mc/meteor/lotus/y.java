/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import com.xiaohe66.mc.meteor.lotus.v;
import com.xiaohe66.mc.meteor.lotus.w;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.level.block.entity.SignText;

public class y
extends v {
    private static final y b = new y();
    public Screen a;
    public SignText c;

    public y() {
        super(w.b);
    }

    public SignText a() {
        return this.c;
    }

    public void a(SignText class_82422) {
        this.c = class_82422;
    }

    public static y a(Screen class_4372) {
        y.b.c = null;
        b.a(false);
        y.b.a = class_4372;
        return b;
    }
}

