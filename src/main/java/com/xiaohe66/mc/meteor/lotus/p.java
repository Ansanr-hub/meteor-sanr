/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import net.minecraft.world.entity.EntityTypes;

import com.xiaohe66.mc.meteor.lotus.b_0;
import com.xiaohe66.mc.meteor.lotus.j;
import java.util.Set;
import net.minecraft.world.entity.EntityType;

public enum p {
    a(b_0.a("\u572a\u7278", 26), new j(-2, -1, -2, 1, 2, 1), EntityTypes.ZOMBIE, EntityTypes.ZOMBIE_VILLAGER, EntityTypes.ZOMBIFIED_PIGLIN, EntityTypes.ZOMBIE_HORSE, EntityTypes.ZOMBIE_NAUTILUS, EntityTypes.SKELETON, EntityTypes.WITHER_SKELETON, EntityTypes.SKELETON_HORSE, EntityTypes.SPIDER),
    b(b_0.a("\u5ea3\u5f3f\u77c3\u4ea9", 60), new j(-1, 0, -1, 1, 1, 1), EntityTypes.CAVE_SPIDER),
    c(b_0.a("\u8990\u584f", 17), new j(-3, -2, -3, 3, 3, 3), EntityTypes.SILVERFISH),
    d(b_0.a("\u4e31\u7576\u89bb\u5864", 58), null, EntityTypes.BLAZE),
    e(b_0.a("\u5895\u5726\u90e3\u8f4d", 180), null, EntityTypes.MAGMA_CUBE),
    f(b_0.a("\u52ee\u60f3\u7be5", 217), null, new EntityType[0]);

    public final String g;
    public final j h;
    public final Set<EntityType<?>> i;
    private p(String string2, j j2, EntityType<?> ... class_1299Array) {
        this.g = string2;
        this.h = j2;
        this.i = Set.of(class_1299Array);
    }

    public String a() {
        return this.g;
    }

    public j b() {
        return this.h;
    }

    public Set<EntityType<?>> c() {
        return this.i;
    }
}
