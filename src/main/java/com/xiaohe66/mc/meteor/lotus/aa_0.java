/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import com.xiaohe66.mc.meteor.lotus.b_0;
import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import meteordevelopment.meteorclient.utils.misc.ISerializable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.Identifier;
import net.minecraft.core.registries.BuiltInRegistries;

/*
 * Renamed from com.xiaohe66.mc.meteor.lotus.aA
 */
public class aa_0
implements ISerializable<aa_0> {
    public Item a;
    public Set<Item> b;
    public boolean c;

    public aa_0(Item class_17922, Collection<Item> collection, boolean bl2) {
        this.a = class_17922;
        this.b = new HashSet<Item>(collection);
        this.c = bl2;
    }

    public aa_0() {
        this(Items.AIR, new HashSet<Item>(), true);
    }

    public Item a() {
        return this.a;
    }

    public void a(Item class_17922) {
        this.a = class_17922;
    }

    public Set<Item> b() {
        return this.b;
    }

    public void a(Collection<Item> collection) {
        this.b = new HashSet<Item>(collection);
    }

    public boolean c() {
        return this.c;
    }

    public void a(boolean bl2) {
        this.c = bl2;
    }

    @Override
    public aa_0 fromTag(net.minecraft.nbt.CompoundTag tag) {
        return this.a(tag);
    }

    public CompoundTag toTag() {
        CompoundTag class_24872 = new CompoundTag();
        class_24872.putString(b_0.a("1$7\" 1\f1 (", 69), BuiltInRegistries.ITEM.getKey(this.a).toString());
        ListTag class_24992 = new ListTag();
        for (Item class_17922 : this.b) {
            CompoundTag class_24873 = new CompoundTag();
            class_24873.putString(b_0.a("\u008a\u0087", 227), BuiltInRegistries.ITEM.getKey(class_17922).toString());
            class_24992.add(class_24873);
        }
        class_24872.put(b_0.a("\u0088\u009f\u0096\u009b\u008e\u009f\u009e\u00b3\u008e\u009f\u0097\u0089", 250), (Tag)class_24992);
        class_24872.putBoolean(b_0.a("fmbaofg", 3), this.c);
        return class_24872;
    }

    public aa_0 a(CompoundTag class_24872) {
        Identifier class_29602 = Identifier.tryParse((String)class_24872.getStringOr(b_0.a("\u00ca\u00df\u00cc\u00d9\u00db\u00ca\u00f7\u00ca\u00db\u00d3", 190), ""));
        this.a = class_29602 != null ? (Item)BuiltInRegistries.ITEM.getValue(class_29602) : Items.AIR;
        this.b = new HashSet<Item>();
        ListTag class_24992 = class_24872.getListOrEmpty(b_0.a("\"5<1$54\u0019$5=#", 80));
        for (Tag class_25202 : class_24992) {
            CompoundTag class_24873;
            Identifier class_29603;
            if (class_25202.getId() != 10 || (class_29603 = Identifier.tryParse((String)(class_24873 = (CompoundTag)class_25202).getStringOr(b_0.a("v{", 31), ""))) == null) continue;
            this.b.add((Item)BuiltInRegistries.ITEM.getValue(class_29603));
        }
        this.c = class_24872.getBooleanOr(b_0.a("\u0006\r\u0002\u0001\u000f\u0006\u0007", 99), true);
        return this;
    }

    public /* synthetic */ Object b(CompoundTag class_24872) {
        return this.a(class_24872);
    }
}

