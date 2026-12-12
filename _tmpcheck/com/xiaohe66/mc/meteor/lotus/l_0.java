/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import com.xiaohe66.mc.meteor.lotus.v;
import com.xiaohe66.mc.meteor.lotus.w;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.phys.Vec3;
import com.mojang.blaze3d.vertex.PoseStack;

/*
 * Renamed from com.xiaohe66.mc.meteor.lotus.L
 */
public class l_0
extends v {
    private static final l_0 a = new l_0();
    public com.mojang.blaze3d.vertex.PoseStack b;
    public SubmitNodeCollector c;
    public Vec3 d;

    public l_0() {
        super(w.b);
    }

    public static l_0 a(com.mojang.blaze3d.vertex.PoseStack class_45872, SubmitNodeCollector class_116592, Vec3 class_2432) {
        l_0.a.b = class_45872;
        l_0.a.c = class_116592;
        l_0.a.d = class_2432;
        return a;
    }

    public com.mojang.blaze3d.vertex.PoseStack a() {
        return this.b;
    }

    public SubmitNodeCollector b() {
        return this.c;
    }

    public Vec3 c() {
        return this.d;
    }
}

