/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import net.minecraft.world.item.DyeColor;

import com.xiaohe66.mc.meteor.lotus.b_0;
import com.xiaohe66.mc.meteor.lotus.bm;
import com.xiaohe66.mc.meteor.lotus.bv;
import com.xiaohe66.mc.meteor.lotus.bw;
import com.xiaohe66.mc.meteor.lotus.g;
import com.xiaohe66.mc.meteor.lotus.h;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.level.storage.loot.ContainerComponentManipulators;

public class bu
implements Iterable<ItemStack> {
    public final ItemStack a;
    public ItemStack[] b;
    public boolean c = true;
    public g d;
    public Map<g, Integer> e;
    public ItemStack f;
    public List<ItemStack> g;

    public bu(ItemStack class_17992) {
        if (class_17992 == null || !bm.a(class_17992.getItem())) {
            throw new IllegalArgumentException(b_0.a("\u00af\u0092\u0083\u008b\u00b5\u0092\u0087\u0085\u008d\u00c6\u008f\u0095\u00c6\u0088\u0089\u0092\u00c6\u0087\u00c6\u00b5\u008e\u0093\u008a\u008d\u0083\u0094\u00a4\u0089\u009e", 230));
        }
        this.a = class_17992;
    }

    public boolean a() {
        this.n();
        return this.c;
    }

    public boolean a(g g2) {
        for (ItemStack class_17992 : this.n()) {
            if (!new g(class_17992).equals(g2)) continue;
            return true;
        }
        return false;
    }

    public boolean b(g g2) {
        for (ItemStack class_17992 : this.n()) {
            if (!new g(class_17992, true).equals(g2)) continue;
            return true;
        }
        return false;
    }

    public g b() {
        if (this.d != null) {
            return this.d;
        }
        this.d = com.xiaohe66.mc.meteor.lotus.g.a;
        for (ItemStack class_17992 : this.n()) {
            if (class_17992.isEmpty()) continue;
            this.d = new g(class_17992);
        }
        return this.d;
    }

    @Deprecated
    public Item c() {
        for (ItemStack class_17992 : this.n()) {
            if (class_17992.isEmpty()) continue;
            return class_17992.getItem();
        }
        return Items.AIR;
    }

    public boolean d() {
        if (this.a()) {
            return false;
        }
        Map<g, Integer> map = this.i();
        return map.size() == 1;
    }

    public Set<g> e() {
        return Arrays.stream(this.n()).map(g::new).collect(Collectors.toSet());
    }

    @Deprecated
    public Set<Item> f() {
        return Arrays.stream(this.n()).map(ItemStack::getItem).collect(Collectors.toSet());
    }

    public ItemStack g() {
        if (this.f != null) {
            return this.f;
        }
        Map<g, Integer> map = this.i();
        double d2 = 0.0;
        Map.Entry<g, Integer> class_1799Array = null;
        for (Map.Entry<g, Integer> class_1799Array2 : map.entrySet()) {
            g g2 = class_1799Array2.getKey();
            double d3 = class_1799Array2.getValue().doubleValue() / (double)g2.a().getDefaultMaxStackSize();
            if (!(d3 > d2)) continue;
            d2 = d3;
            class_1799Array = class_1799Array2;
        }
        this.f = Items.AIR.getDefaultInstance();
        if (class_1799Array != null) {
            g g3 = (g)class_1799Array.getKey();
            for (ItemStack class_17992 : this.n()) {
                if (class_17992.isEmpty() || !new g(class_17992).equals(g3)) continue;
                ItemStack class_17993 = class_17992.copy();
                class_17993.setCount(class_1799Array.getValue().intValue());
                this.f = class_17993;
            }
        }
        return this.f;
    }

    public List<ItemStack> h() {
        if (this.g == null) {
            ItemStack[] class_1799Array = this.n();
            LinkedHashMap<bw, ItemStack> linkedHashMap = new LinkedHashMap<bw, ItemStack>();
            for (ItemStack class_17992 : class_1799Array) {
                if (class_17992.isEmpty()) continue;
                bw bw3 = new bw(class_17992.getItem(), class_17992.getComponents());
                ItemStack class_17993 = linkedHashMap.computeIfAbsent(bw3, bw2 -> class_17992.copyAndClear());
                int n2 = class_17993.getCount() + class_17992.getCount();
                class_17993.setCount(n2);
            }
            this.g = new ArrayList(linkedHashMap.values());
        }
        return this.g;
    }

    public Map<g, Integer> i() {
        if (this.e != null) {
            return this.e;
        }
        ItemStack[] class_1799Array = this.n();
        this.e = new LinkedHashMap<g, Integer>();
        for (ItemStack class_17992 : class_1799Array) {
            if (class_17992.isEmpty()) continue;
            g g2 = new g(class_17992);
            this.e.merge(g2, class_17992.getCount(), Integer::sum);
        }
        return this.e;
    }

    private ItemStack[] n() {
        if (this.b == null) {
            Object[] objectArray = new ItemStack[27];
            Arrays.fill(objectArray, Items.AIR.getDefaultInstance());
            DataComponentMap class_93232 = this.a.getComponents();
            if (class_93232.has(DataComponents.CONTAINER)) {
                java.util.List<ItemStack> class_23712 = ContainerComponentManipulators.CONTAINER
                .getContents(this.a.get(DataComponents.CONTAINER)).toList();
                for (int i2 = 0; i2 < class_23712.size(); ++i2) {
                    objectArray[i2] = class_23712.get(i2).copy();
                    this.c = false;
                }
            }
            this.b = (ItemStack[])objectArray;
        }
        return this.b;
    }

    public int j() {
        return this.a.getCount();
    }

    public List<ItemStack> k() {
        return Arrays.asList(this.n());
    }

    public int l() {
        Item class_17922 = this.a.getItem();
        if (class_17922 == Items.DYED_SHULKER_BOX.pick(DyeColor.WHITE)) {
            return -393218;
        }
        if (class_17922 == Items.DYED_SHULKER_BOX.pick(DyeColor.ORANGE)) {
            return -425955;
        }
        if (class_17922 == Items.DYED_SHULKER_BOX.pick(DyeColor.MAGENTA)) {
            return -3715395;
        }
        if (class_17922 == Items.DYED_SHULKER_BOX.pick(DyeColor.LIGHT_BLUE)) {
            return -12930086;
        }
        if (class_17922 == Items.DYED_SHULKER_BOX.pick(DyeColor.YELLOW)) {
            return -75715;
        }
        if (class_17922 == Items.DYED_SHULKER_BOX.pick(DyeColor.LIME)) {
            return -8337633;
        }
        if (class_17922 == Items.DYED_SHULKER_BOX.pick(DyeColor.PINK)) {
            return -816214;
        }
        if (class_17922 == Items.DYED_SHULKER_BOX.pick(DyeColor.GRAY)) {
            return -12103854;
        }
        if (class_17922 == Items.DYED_SHULKER_BOX.pick(DyeColor.LIGHT_GRAY)) {
            return -6447721;
        }
        if (class_17922 == Items.DYED_SHULKER_BOX.pick(DyeColor.CYAN)) {
            return -15295332;
        }
        if (class_17922 == Items.DYED_SHULKER_BOX.pick(DyeColor.PURPLE)) {
            return -7785800;
        }
        if (class_17922 == Items.DYED_SHULKER_BOX.pick(DyeColor.BLUE)) {
            return -12827478;
        }
        if (class_17922 == Items.DYED_SHULKER_BOX.pick(DyeColor.BROWN)) {
            return -8170446;
        }
        if (class_17922 == Items.DYED_SHULKER_BOX.pick(DyeColor.GREEN)) {
            return -10585066;
        }
        if (class_17922 == Items.DYED_SHULKER_BOX.pick(DyeColor.RED)) {
            return -5231066;
        }
        if (class_17922 == Items.DYED_SHULKER_BOX.pick(DyeColor.BLACK)) {
            return -14869215;
        }
        return -6728784;
    }

    public boolean a(List<h> list) {
        ItemStack[] class_1799Array = this.n();
        if (class_1799Array.length != list.size()) {
            return false;
        }
        for (int i2 = 0; i2 < class_1799Array.length; ++i2) {
            h h2 = new h(class_1799Array[i2]);
            h h3 = list.get(i2);
            if (Objects.equals(h2, h3)) continue;
            return false;
        }
        return true;
    }

    public Iterator<ItemStack> m() {
        this.n();
        return new bv(this);
    }

    @Override
    public java.util.Iterator<ItemStack> iterator() {
        return java.util.Arrays.<ItemStack>asList(this.n()).iterator();
    }

}

