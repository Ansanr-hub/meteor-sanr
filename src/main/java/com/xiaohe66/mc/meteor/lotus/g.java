/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import com.xiaohe66.mc.meteor.lotus.bi;
import java.util.Objects;
import meteordevelopment.meteorclient.utils.misc.Names;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.core.component.DataComponents;

public class g {
    public static final g a = new g(Items.AIR);
    public final Item b;
    public final String c;
    public final ResourceKey<Enchantment> d;
    public final PotionContents e;
    public final Integer f;

    public g(ItemStack class_17992) {
        this(class_17992, false);
    }

    public g(ItemStack class_17992, boolean bl2) {
        this.b = class_17992.getItem();
        this.c = bl2 && class_17992.getCustomName() != null ? class_17992.getCustomName().getString() : null;
        this.d = class_17992.getItem() == Items.ENCHANTED_BOOK ? bi.b(class_17992) : null;
        PotionContents class_18442 = (PotionContents)class_17992.get(DataComponents.POTION_CONTENTS);
        this.e = class_18442 != null && !class_18442.equals((Object)PotionContents.EMPTY) ? class_18442 : null;
        MapId class_92092 = (MapId)class_17992.get(DataComponents.MAP_ID);
        this.f = class_92092 != null ? Integer.valueOf(class_92092.id()) : null;
    }

    @Deprecated
    public g(Item class_17922) {
        this.b = class_17922;
        this.c = null;
        this.d = null;
        this.e = null;
        this.f = null;
    }

    public g(Item class_17922, ResourceKey<Enchantment> class_53212) {
        this.b = class_17922;
        this.c = null;
        this.d = class_53212;
        this.e = null;
        this.f = null;
    }

    public Item a() {
        return this.b;
    }

    public ResourceKey<Enchantment> b() {
        return this.d;
    }

    public PotionContents c() {
        return this.e;
    }

    public Integer d() {
        return this.f;
    }

    public String e() {
        return this.b == Items.ENCHANTED_BOOK ? Names.get(this.d) : Names.get((Item)this.b);
    }

    public boolean a(ItemStack class_17992) {
        PotionContents class_18442;
        if (class_17992 == null || class_17992.isEmpty()) {
            return false;
        }
        Item class_17922 = class_17992.getItem();
        if (!Objects.equals(this.b, class_17922)) {
            return false;
        }
        if (class_17922 == Items.ENCHANTED_BOOK) {
            ResourceKey<Enchantment> class_53212 = bi.b(class_17992);
            return Objects.equals(this.d, class_53212);
        }
        PotionContents class_18443 = (PotionContents)class_17992.get(DataComponents.POTION_CONTENTS);
        PotionContents class_18444 = class_18442 = class_18443 != null && !class_18443.equals((Object)PotionContents.EMPTY) ? class_18443 : null;
        if (!Objects.equals(this.e, class_18442)) {
            return false;
        }
        MapId class_92092 = (MapId)class_17992.get(DataComponents.MAP_ID);
        Integer n2 = class_92092 != null ? Integer.valueOf(class_92092.id()) : null;
        return Objects.equals(this.f, n2);
    }

    public int f() {
        return this.b.getDefaultMaxStackSize() * 27;
    }

    public static g a(Item class_17922) {
        return new g(class_17922);
    }

    public boolean equals(Object object) {
        if (object == null || this.getClass() != object.getClass()) {
            return false;
        }
        g g2 = (g)object;
        return Objects.equals(this.b, g2.b) && Objects.equals(this.c, g2.c) && Objects.equals(this.d, g2.d) && Objects.equals(this.e, g2.e) && Objects.equals(this.f, g2.f);
    }

    public int hashCode() {
        int n2 = Objects.hashCode(this.b);
        n2 = 31 * n2 + Objects.hashCode(this.c);
        n2 = 31 * n2 + Objects.hashCode(this.d);
        n2 = 31 * n2 + Objects.hashCode(this.e);
        n2 = 31 * n2 + Objects.hashCode(this.f);
        return n2;
    }
}

