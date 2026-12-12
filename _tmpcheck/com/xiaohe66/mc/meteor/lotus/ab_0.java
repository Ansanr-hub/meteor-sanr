/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import java.util.Arrays;
import java.util.Collections;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.resources.ResourceKey;

/*
 * Renamed from com.xiaohe66.mc.meteor.lotus.aB
 */
public enum ab_0 {
    a(new ResourceKey[0]),
    b(Enchantments.EFFICIENCY, Enchantments.UNBREAKING, Enchantments.MENDING, Enchantments.SILK_TOUCH),
    c(Enchantments.FORTUNE, Enchantments.UNBREAKING, Enchantments.MENDING, Enchantments.EFFICIENCY),
    d(Enchantments.SWEEPING_EDGE, Enchantments.LOOTING, Enchantments.UNBREAKING, Enchantments.SHARPNESS, Enchantments.MENDING),
    e(Enchantments.SWEEPING_EDGE, Enchantments.LOOTING, Enchantments.SHARPNESS, Enchantments.FIRE_ASPECT, Enchantments.UNBREAKING, Enchantments.KNOCKBACK, Enchantments.MENDING),
    f(Enchantments.RESPIRATION, Enchantments.PROTECTION, Enchantments.AQUA_AFFINITY, Enchantments.UNBREAKING, Enchantments.MENDING),
    g(Enchantments.PROTECTION, Enchantments.UNBREAKING, Enchantments.MENDING),
    h(Enchantments.THORNS, Enchantments.UNBREAKING, Enchantments.MENDING, Enchantments.PROTECTION),
    i(Enchantments.PROTECTION, Enchantments.UNBREAKING, Enchantments.MENDING),
    j(Enchantments.BLAST_PROTECTION, Enchantments.UNBREAKING, Enchantments.MENDING),
    k(Enchantments.DEPTH_STRIDER, Enchantments.PROTECTION, Enchantments.UNBREAKING, Enchantments.FEATHER_FALLING, Enchantments.MENDING),
    l(Enchantments.BLAST_PROTECTION, Enchantments.DEPTH_STRIDER, Enchantments.UNBREAKING, Enchantments.FEATHER_FALLING, Enchantments.MENDING),
    m(Enchantments.UNBREAKING, Enchantments.MENDING),
    n(Enchantments.IMPALING, Enchantments.CHANNELING, Enchantments.LOYALTY, Enchantments.UNBREAKING, Enchantments.MENDING),
    o(Enchantments.POWER, Enchantments.INFINITY, Enchantments.UNBREAKING),
    p(Enchantments.LUNGE, Enchantments.LOOTING, Enchantments.SHARPNESS, Enchantments.FIRE_ASPECT, Enchantments.UNBREAKING, Enchantments.KNOCKBACK, Enchantments.MENDING);

    public final Set<ResourceKey<Enchantment>> q;
    @SafeVarargs
    private ab_0(ResourceKey<Enchantment> ... class_5321Array) {
        this.q = class_5321Array != null && class_5321Array.length > 0 ? Arrays.stream(class_5321Array).filter(Objects::nonNull).collect(Collectors.toSet()) : Collections.emptySet();
    }

    public Set<ResourceKey<Enchantment>> a() {
        return this.q;
    }
}
