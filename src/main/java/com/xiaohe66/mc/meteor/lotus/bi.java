/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import com.xiaohe66.mc.meteor.lotus.b_0;
import com.xiaohe66.mc.meteor.lotus.ba_0;
import com.xiaohe66.mc.meteor.lotus.bb_0;
import com.xiaohe66.mc.meteor.lotus.bc_0;
import com.xiaohe66.mc.meteor.lotus.bd_0;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceKey;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.core.component.DataComponents;

public class bi {
    public static final Minecraft a = Minecraft.getInstance();

    private bi() {
    }

    public static Set<ResourceKey<Enchantment>> a(ItemStack class_17992) {
        return bi.a(class_17992, false);
    }

    public static Set<ResourceKey<Enchantment>> a(ItemStack class_17992, boolean bl2) {
        ItemEnchantments class_93042 = EnchantmentHelper.getEnchantmentsForCrafting((ItemStack)class_17992);
        if (class_93042.isEmpty()) {
            return Collections.emptySet();
        }
        HashSet<ResourceKey<Enchantment>> hashSet = new HashSet<ResourceKey<Enchantment>>(class_93042.size());
        for (Object2IntMap.Entry entry : class_93042.entrySet()) {
            Holder class_68802 = (Holder)entry.getKey();
            Optional optional = class_68802.unwrapKey();
            if (!optional.isPresent() || bl2 && entry.getIntValue() < ((Enchantment)class_68802.value()).getMaxLevel()) continue;
            hashSet.add((ResourceKey<Enchantment>)((ResourceKey)optional.get()));
        }
        return hashSet;
    }

    public static ResourceKey<Enchantment> b(ItemStack class_17992) {
        ItemEnchantments class_93042 = EnchantmentHelper.getEnchantmentsForCrafting((ItemStack)class_17992);
        for (Object2IntMap.Entry entry : class_93042.entrySet()) {
            Holder class_68802 = (Holder)entry.getKey();
            Optional optional = class_68802.unwrapKey();
            if (!optional.isPresent()) continue;
            ResourceKey class_53212 = (ResourceKey)optional.get();
            Enchantment class_18872 = (Enchantment)class_68802.value();
            if (entry.getIntValue() != class_18872.getMaxLevel()) continue;
            return class_53212;
        }
        return null;
    }

    public static boolean a(List<ResourceKey<Enchantment>> list, ItemStack class_17992) {
        Set<ResourceKey<Enchantment>> set = bi.a(class_17992);
        return bi.a(list, set);
    }

    public static boolean a(List<ResourceKey<Enchantment>> list, Set<ResourceKey<Enchantment>> set) {
        for (ResourceKey<Enchantment> class_53212 : list) {
            if (set.contains(class_53212)) continue;
            return false;
        }
        return true;
    }

    public static bd_0 a(ItemStack class_17992, Set<ResourceKey<Enchantment>> set) {
        ba_0 ba_02 = bi.b(class_17992, set);
        while (ba_02 instanceof bd_0) {
            bd_0 bd_02 = (bd_0)ba_02;
            ba_0 ba_03 = bd_02.d();
            if (ba_03 instanceof bc_0) {
                bc_0 bc_02 = (bc_0)ba_03;
                return bd_02;
            }
            ba_02 = bd_02.d();
        }
        throw new IllegalStateException(b_0.a("\u4e08\u5e91\u8be0\u8fd5\u8849\u5235\u8fdc\u91c9", 5));
    }

    public static ba_0 b(ItemStack class_17992, Set<ResourceKey<Enchantment>> set) {
        bc_0 bc_02 = new bc_0(class_17992);
        Set<ba_0> set2 = set.stream().map(bb_0::new).collect(Collectors.toSet());
        return bi.a(bc_02, set2);
    }

    public static ba_0 a(ba_0 ba_02, Set<ba_0> set) {
        return bi.a(ba_02, set, false);
    }

    public static ba_0 a(ba_0 ba_02, Set<ba_0> set, boolean bl2) {
        Map.Entry entry2;
        if (set.isEmpty()) {
            return null;
        }
        LinkedList<ba_0> linkedList = new LinkedList<ba_0>(set);
        linkedList.sort(null);
        HashMap<Integer, List> hashMap = new HashMap<Integer, List>();
        hashMap.put(0, linkedList);
        int n3 = linkedList.size();
        ba_0 ba_03 = ba_02;
        while (n3 > 0) {
            List list = hashMap.computeIfAbsent(ba_03.a(), n2 -> new LinkedList());
            if (!list.isEmpty()) {
                ba_0 ba_04 = (ba_0)list.removeFirst();
                ba_03 = new bd_0(ba_03, ba_04);
                --n3;
                if (!bl2) continue;
                return ba_03;
            }
            int n4 = 0;
            for (int i2 = 0; i2 < ba_03.a(); ++i2) {
                LinkedList<ba_0> entry2l = (LinkedList<ba_0>)hashMap.computeIfAbsent(i2, n2 -> new LinkedList<ba_0>());
                List list2 = hashMap.computeIfAbsent(ba_03.a(), n2 -> new LinkedList());
                while (entry2l.size() >= 2) {
                    ba_0 ba_05 = entry2l.removeFirst();
                    ba_0 ba_06 = entry2l.removeLast();
                    bd_0 bd_02 = new bd_0(ba_05, ba_06);
                    ++n4;
                    list2.add(bd_02);
                }
                list2.sort(null);
            }
            if (n4 <= 0) break;
            n3 -= n4;
        }
        ba_0 ba_07 = null;
        for (int i3 = 0; n3 > 1 && i3 < 10; ++i3) {
            List list = (List)hashMap.get(i3);
            while (!list.isEmpty()) {
                if (ba_07 == null) {
                    ba_07 = (ba_0)list.removeLast();
                    continue;
                }
                ba_0 entry2b = (ba_0)list.removeFirst();
                ba_07 = new bd_0(entry2b, ba_07);
                --n3;
            }
        }
        if (n3 > 0) {
            if (ba_07 == null) {
                for (Map.Entry<?, ?> entry2m : hashMap.entrySet()) {
                    if (((List)entry2m.getValue()).isEmpty()) continue;
                    ba_07 = (ba_0)((List)entry2m.getValue()).removeFirst();
                    break;
                }
                if (ba_07 == null) {
                    throw new IllegalStateException(b_0.a("\u67ac\u7763\u7230\u6087", 134));
                }
            }
            ba_03 = new bd_0(ba_03, ba_07);
        }
        return ba_03;
    }

    public static int c(ItemStack class_17992) {
        return (Integer)class_17992.getOrDefault(DataComponents.REPAIR_COST, (Object)0);
    }

    public static int a(ResourceKey<Enchantment> class_53212) {
        return bi.d(class_53212).map(Enchantment::getAnvilCost).orElseThrow();
    }

    public static int b(ResourceKey<Enchantment> class_53212) {
        return bi.d(class_53212).map(Enchantment::getMaxLevel).orElseThrow();
    }

    public static int c(ResourceKey<Enchantment> class_53212) {
        Enchantment class_18872 = bi.d(class_53212).orElseThrow();
        return Math.max(1, class_18872.getAnvilCost() / 2) * class_18872.getMaxLevel();
    }

    public static int a(Set<ResourceKey<Enchantment>> set) {
        int n2 = 0;
        for (ResourceKey<Enchantment> class_53212 : set) {
            n2 += bi.c(class_53212);
        }
        return n2;
    }

    public static Optional<Enchantment> d(ResourceKey<Enchantment> class_53212) {
        return bi.a.level.registryAccess().lookup(Registries.ENCHANTMENT).map(class_23782 -> (Enchantment)class_23782.getValue(class_53212));
    }

    public static int a(int n2) {
        if (n2 <= 0) {
            return 0;
        }
        return 32 - Integer.numberOfLeadingZeros(n2);
    }

    public static int b(int n2) {
        if (n2 <= 0) {
            return 0;
        }
        return (1 << n2) - 1;
    }
}

