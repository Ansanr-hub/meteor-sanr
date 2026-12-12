/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import com.xiaohe66.mc.meteor.lotus.aa_0;
import com.xiaohe66.mc.meteor.lotus.b_0;
import com.xiaohe66.mc.meteor.lotus.bm;
import com.xiaohe66.mc.meteor.lotus.bn;
import com.xiaohe66.mc.meteor.lotus.bq;
import com.xiaohe66.mc.meteor.lotus.g;
import com.xiaohe66.mc.meteor.lotus.m;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.utils.player.ChatUtils;
import net.minecraft.world.item.Item;
import net.minecraft.world.phys.Vec3;

public class by {
    public Set<Integer> a = Collections.emptySet();
    public Map<Item, aa_0> b;
    public Map<g, m> c;
    public final Map<g, m> d = new HashMap<g, m>();
    public final Map<Item, Item> e = new HashMap<Item, Item>();
    public final Map<g, m> f = new HashMap<g, m>();
    public final Map<Item, m> g = new HashMap<Item, m>();

    public void a(int n2, Map<Item, aa_0> map) {
        Object object;
        this.b = map;
        Map<g, m> map2 = bn.b(n2, 4);
        this.d.clear();
        for (Map.Entry<g, m> object2 : map2.entrySet()) {
            object = object2.getKey();
            if (!bm.a(((g)object).a())) continue;
            this.d.put((g)object, object2.getValue());
        }
        for (g g2 : this.d.keySet()) {
            map2.remove(g2);
        }
        this.g.clear();
        this.e.clear();
        for (aa_0 aa_02 : map.values()) {
            if (!aa_02.c() || (object = map2.get(com.xiaohe66.mc.meteor.lotus.g.a(aa_02.a()))) == null) continue;
            for (Item class_17922 : aa_02.b()) {
                this.g.put(class_17922, (m)object);
                this.e.put(class_17922, aa_02.a());
            }
        }
        this.f.clear();
        for (Map.Entry entry : map2.entrySet()) {
            object = (g)entry.getKey();
            if (map.containsKey(((g)object).a())) continue;
            this.f.put((g)object, (m)entry.getValue());
        }
        this.c = map2;
        this.a = bq.c();
    }

    public g a(Set<g> set) {
        Vec3 class_2432 = MeteorClient.mc.player.position();
        double d2 = Double.MAX_VALUE;
        g g2 = null;
        for (g g3 : set) {
            double d3;
            m m2 = this.f.get(g3);
            if (m2 == null || !((d3 = class_2432.distanceTo(Vec3.atCenterOf(m2.f()))) < d2)) continue;
            d2 = d3;
            g2 = g3;
        }
        return g2;
    }

    public g b(Set<g> set) {
        Vec3 class_2432 = MeteorClient.mc.player.position();
        double d2 = Double.MAX_VALUE;
        g g2 = null;
        for (g g3 : set) {
            double d3;
            m m2 = this.g.get(g3.a());
            if (m2 == null || !((d3 = class_2432.distanceTo(Vec3.atCenterOf(m2.f()))) < d2)) continue;
            d2 = d3;
            g2 = g3;
        }
        return g2;
    }

    public m a(g g2) {
        return this.f.get(g2);
    }

    public m b(g g2) {
        return this.g.get(g2.a());
    }

    public Set<Item> a(Item class_17922) {
        return this.b.get(this.e.get(class_17922)).b();
    }

    public boolean c(g g2) {
        return this.f.containsKey(g2) || this.g.containsKey(g2.a());
    }

    public boolean a(int n2) {
        return !this.a.contains(n2);
    }

    public boolean a() {
        return this.c != null && !this.c.isEmpty();
    }

    public void b() {
        String string = this.f.keySet().stream().map((g g2) -> g2.e()).collect(Collectors.joining(","));
        ChatUtils.info((String)b_0.a("\u6235\u52ba\u8be3\u520e\u5215\u76f7\u88e0\u724c\u54e4\u001f\u0005\u0000V", 37), (Object[])new Object[]{string});
    }

    public Set<Integer> c() {
        return this.a;
    }

    public Map<Item, aa_0> d() {
        return this.b;
    }

    public Map<g, m> e() {
        return this.c;
    }

    public Map<g, m> f() {
        return this.d;
    }

    public Map<Item, Item> g() {
        return this.e;
    }

    public Map<g, m> h() {
        return this.f;
    }

    public Map<Item, m> i() {
        return this.g;
    }

    public void j() {
        this.a.clear();
        this.b = null;
        this.c = null;
        this.d.clear();
        this.e.clear();
        this.f.clear();
        this.g.clear();
    }
}

