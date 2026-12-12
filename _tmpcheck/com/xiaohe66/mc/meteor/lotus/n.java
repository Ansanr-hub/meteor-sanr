/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import com.xiaohe66.mc.meteor.lotus.bm;
import com.xiaohe66.mc.meteor.lotus.bu;
import com.xiaohe66.mc.meteor.lotus.g;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public class n {
    public final ItemStack[] a;
    public final bu[] b;
    public final Set<g> c = new HashSet<g>();
    public Map<g, Integer> d;
    public Map<Item, Map<g, ItemStack>> e;
    public g f;
    public ItemStack g;

    public n(ItemStack[] class_1799Array) {
        this.a = class_1799Array;
        this.b = new bu[class_1799Array.length];
    }

    public ItemStack a(int n2) {
        return this.a[n2];
    }

    public int a() {
        return this.a.length;
    }

    public ItemStack b() {
        if (this.g != null) {
            return this.g;
        }
        g g2 = this.c();
        ItemStack class_17992 = ItemStack.EMPTY;
        Item class_17922 = g2.a();
        if (bm.a(class_17922)) {
            this.d();
            Map<g, ItemStack> map = this.e.get(class_17922);
            double d2 = 0.0;
            Map.Entry<g, ItemStack> entry = null;
            for (Map.Entry<g, ItemStack> entry2 : map.entrySet()) {
                double d3 = (double)entry2.getValue().getCount() * 1.0 / (double)entry2.getKey().a().getDefaultMaxStackSize();
                if (!(d3 > d2)) continue;
                d2 = d3;
                entry = entry2;
            }
            if (entry != null) {
                class_17992 = (ItemStack)entry.getValue();
            }
        } else {
            for (ItemStack class_17993 : this.a) {
                g g3;
                if (class_17993.isEmpty() || !g2.equals(g3 = new g(class_17993))) continue;
                if (class_17992.isEmpty()) {
                    class_17992 = class_17993.copy();
                    continue;
                }
                class_17992.setCount(class_17992.getCount() + class_17993.getCount());
            }
        }
        this.g = class_17992;
        return this.g;
    }

    public boolean a(g g2) {
        this.e();
        this.d();
        return this.c.contains(g2);
    }

    public g c() {
        if (this.f == null) {
            this.e();
            if (this.d.isEmpty()) {
                return null;
            }
            double d2 = 0.0;
            Map.Entry<g, Integer> entry = null;
            for (Map.Entry<g, Integer> entry2 : this.d.entrySet()) {
                double d3 = entry2.getValue().doubleValue() / (double)entry2.getKey().a().getDefaultMaxStackSize();
                if (!(d3 > d2)) continue;
                d2 = d3;
                entry = entry2;
            }
            this.f = entry == null ? null : (g)entry.getKey();
        }
        return this.f;
    }

    private void d() {
        if (this.e != null) {
            return;
        }
        this.e = new HashMap<Item, Map<g, ItemStack>>();
        for (int i2 = 0; i2 < this.a.length; ++i2) {
            ItemStack class_17992 = this.a[i2];
            Item class_17923 = class_17992.getItem();
            if (!bm.a(class_17923)) continue;
            Map map = this.e.computeIfAbsent(class_17923, class_17922 -> new HashMap());
            if (this.b[i2] == null) {
                this.b[i2] = new bu(class_17992);
            }
            bu bu2 = this.b[i2];
            for (ItemStack class_17993 : bu2.h()) {
                g g2 = new g(class_17993);
                if (map.containsKey(g2)) {
                    ItemStack class_17994 = (ItemStack)map.get(g2);
                    class_17994.setCount(class_17994.getCount() + class_17993.getCount());
                    continue;
                }
                map.put(g2, class_17993.copy());
                this.c.add(g2);
            }
        }
    }

    private void e() {
        if (this.d != null) {
            return;
        }
        this.d = new LinkedHashMap<g, Integer>();
        for (ItemStack class_17992 : this.a) {
            if (class_17992.isEmpty()) continue;
            g g2 = new g(class_17992);
            this.d.merge(g2, class_17992.getCount(), Integer::sum);
            this.c.add(g2);
        }
    }
}

