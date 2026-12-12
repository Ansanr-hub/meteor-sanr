/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import com.xiaohe66.mc.meteor.lotus.b_0;
import com.xiaohe66.mc.meteor.lotus.bf;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.EnchantmentListSetting;
import meteordevelopment.meteorclient.settings.EnumSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.ItemListSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.Settings;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.resources.ResourceKey;

public class be {
    public final Setting<Boolean> a;
    public final SettingGroup b;
    public final Setting<bf> c;
    public final Setting<List<Item>> d;
    public final Setting<Integer> e;
    public final Setting<Integer> f;
    public final Setting<Set<ResourceKey<Enchantment>>> g;

    public be(Settings settings, SettingGroup settingGroup, String string, bf bf2, int n2) {
        this.a = settingGroup.add((Setting)((BoolSetting.Builder)((BoolSetting.Builder)new BoolSetting.Builder().name("\u4ea4\u6613_" + string)).defaultValue(false)).build());
        this.b = settings.createGroup("\u4ea4\u6613_" + string);
        this.c = this.b.add((Setting)((EnumSetting.Builder)((EnumSetting.Builder)((EnumSetting.Builder)new EnumSetting.Builder().name(string + "_\u6751\u6c11\u7c7b\u578b")).defaultValue(bf2)).visible(() -> (Boolean)this.a.get() != false && bf2 == bf.g)).build());
        this.d = this.b.add((Setting)((ItemListSetting.Builder)((ItemListSetting.Builder)new ItemListSetting.Builder().name(string + "_\u4ea4\u6613")).filter(class_17922 -> ((bf)((Object)((Object)this.c.get()))).c().contains(class_17922)).defaultValue(bf2.d().toArray(new Item[0])).visible(() -> this.a.get())).build());
        this.g = this.b.add((Setting)((EnchantmentListSetting.Builder)((EnchantmentListSetting.Builder)new EnchantmentListSetting.Builder().name(string + "_\u9644\u9b54\u4e66")).visible(() -> (Boolean)this.a.get() != false && this.c.get() == bf.f)).build());
        this.e = this.b.add((Setting)((IntSetting.Builder)((IntSetting.Builder)((IntSetting.Builder)((IntSetting.Builder)new IntSetting.Builder().name(string + "_\u8865\u7ed9\u6570\u91cf(\u7ec4)")).description(b_0.a("\u6bc9\u6b27\u8863\u7edf\u7682\u6576\u91c9", 6))).range(1, 27).sliderMax(27).defaultValue(n2)).visible(() -> this.a.get())).build());
        this.f = this.b.add((Setting)((IntSetting.Builder)((IntSetting.Builder)((IntSetting.Builder)new IntSetting.Builder().name(string + "_\u4ef7\u683c\u4e0a\u9650")).range(1, 64).sliderRange(1, 64).defaultValue(1)).visible(() -> this.a.get())).build());
    }

    public be(SettingGroup settingGroup, Setting<Boolean> setting, Setting<bf> setting2, Setting<List<Item>> setting3, Setting<Integer> setting4, Setting<Integer> setting5, Setting<Set<ResourceKey<Enchantment>>> setting6) {
        this.b = settingGroup;
        this.a = setting;
        this.c = setting2;
        this.d = setting3;
        this.e = setting4;
        this.f = setting5;
        this.g = setting6;
    }

    public boolean a() {
        return this.b() && !this.g().isEmpty();
    }

    public boolean b() {
        return (Boolean)this.a.get();
    }

    public bf c() {
        return (bf)((Object)this.c.get());
    }

    public List<Item> d() {
        return (List)this.d.get();
    }

    public int e() {
        return (Integer)this.e.get();
    }

    public int f() {
        return (Integer)this.f.get();
    }

    public Set<ResourceKey<Enchantment>> g() {
        if (this.c() == bf.f) {
            return (Set)this.g.get();
        }
        return Collections.emptySet();
    }
}

