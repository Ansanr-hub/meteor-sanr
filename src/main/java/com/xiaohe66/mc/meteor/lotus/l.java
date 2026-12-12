/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import com.xiaohe66.mc.meteor.lotus.g;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

public class l {
    private static final Map<g, l> a = new HashMap<g, l>();
    private static final Map<Set<g>, l> b = new HashMap<Set<g>, l>();
    public final Set<g> c;

    private l(Set<g> set) {
        this.c = Set.copyOf(set);
    }

    public Item a() {
        return this.c.stream().findFirst().map(g::a).orElse(Items.AIR);
    }

    public Set<g> b() {
        return this.c;
    }

    public static l a(g g2) {
        return a.computeIfAbsent(g2, g3 -> new l(Collections.singleton(g2)));
    }

    public static l a(Item class_17922) {
        return l.a(new g(class_17922));
    }

    public static l a(Item ... class_1792Array) {
        Set set = Arrays.stream(class_1792Array).map(g::new).collect(Collectors.toSet());
        if (set.size() == 1) {
            return l.a((g)set.iterator().next());
        }
        return b.computeIfAbsent(set, set2 -> new l(set));
    }

    public static l a(g ... gArray) {
        Set<g> set = Set.of(gArray);
        if (set.size() == 1) {
            return l.a(set.iterator().next());
        }
        return b.computeIfAbsent(set, set2 -> new l(set));
    }

    public boolean equals(Object object) {
        if (object == null || this.getClass() != object.getClass()) {
            return false;
        }
        l l2 = (l)object;
        return this.c.equals(l2.c);
    }

    public int hashCode() {
        return this.c.hashCode();
    }
}

