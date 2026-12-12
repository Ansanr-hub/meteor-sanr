/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import com.xiaohe66.mc.meteor.lotus.af;
import com.xiaohe66.mc.meteor.lotus.b_0;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import java.util.Set;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.EnchantmentListSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.utils.Utils;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.resources.ResourceKey;
import net.minecraft.core.Holder;

/*
 * Renamed from com.xiaohe66.mc.meteor.lotus.Y
 */
public class y_0
extends af {
    public final SettingGroup a;
    public final Setting<Integer> b;
    public final Setting<Integer> c;
    public final Setting<Boolean> d;
    public final Setting<Set<ResourceKey<Enchantment>>> e;
    public final Object2IntMap<Holder<Enchantment>> f;
    public long g;
    public boolean h;

    public y_0() {
        super(b_0.a("\f\u81aa\u52e8\u5974\u7694", 64), b_0.a("\u964d\u8fd8\u6700\u7323\u707c\u65ff\u81e3\u52a1\u636b\u4e03\u91d8\u593d\u76dd", 9), 20);
        this.a = this.settings.getDefaultGroup();
        this.b = this.a.add((Setting)((IntSetting.Builder)((IntSetting.Builder)((IntSetting.Builder)new IntSetting.Builder().name(b_0.a("\u68c6\u6d4d\u8ddb\u79bd", 6))).description(b_0.a("\u6871\u6dfa\u739b\u70c4\u7635\u8d6c\u790a\u30b3", 177))).defaultValue(10)).min(1).sliderMax(40).build());
        this.c = this.a.add((Setting)((IntSetting.Builder)((IntSetting.Builder)((IntSetting.Builder)new IntSetting.Builder().name(b_0.a("\u6885\u6d0e\u65b3\u95b1h1,&.", 69))).description(b_0.a("\u687f\u6df4\u63be\u7e52\u59a5\u5cae\u6549\u954b\u54b1\u5fbf\u5974\u52b8\u63dd\u598b\u766b", 191))).defaultValue(5)).min(1).sliderMax(64).build());
        this.d = this.a.add((Setting)((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)new BoolSetting.Builder().name(b_0.a("\u5ff6\u756e\u7a71", 11))).description(b_0.a("\u6c79\u67d1\u7aa7\u62ec\u59ec\u760c\u652e\u00f4\u00f8\u4ed5\u5082\u52df\u63ba", 216))).defaultValue(true)).build());
        this.e = this.a.add((Setting)((EnchantmentListSetting.Builder)((EnchantmentListSetting.Builder)new EnchantmentListSetting.Builder().name(b_0.a("\u90c6\u51f4\u763d\u96fd\u9bed", 185))).description("\u5e94\u8be5\u907f\u514d\u7684\u9644\u9b54.")).defaultValue(new ResourceKey[]{Enchantments.BINDING_CURSE, Enchantments.FROST_WALKER}).build());
        this.f = new Object2IntOpenHashMap();
    }

    public void onActivate() {
        this.h = false;
    }

    @EventHandler
    private void onPreTick(TickEvent.Pre pre) {
        if (!this.h()) {
            return;
        }
        if (!this.d()) {
            return;
        }
        ItemStack class_17993 = this.mc.player.getItemBySlot(EquipmentSlot.HEAD);
        Utils.getEnchantments((ItemStack)class_17993, this.f);
        if (this.f.containsKey((Object)Enchantments.BINDING_CURSE)) {
            return;
        }
        boolean bl2 = this.a();
        Item class_17922 = class_17993.getItem();
        if (bl2) {
            if (class_17922 == Items.GOLDEN_HELMET) {
                return;
            }
            if (!this.h) {
                this.h = true;
                this.g = this.i();
                return;
            }
            ItemStack class_17994 = this.a((ItemStack class_17992) -> class_17992.getItem() == Items.GOLDEN_HELMET && !this.b());
            if (class_17994.isEmpty()) {
                class_17994 = this.a((ItemStack class_17992) -> (class_17992.getItem() == Items.DIAMOND_HELMET || class_17992.getItem() == Items.NETHERITE_HELMET) && !this.b());
            }
            if (!class_17994.isEmpty() && class_17922 != class_17994.getItem() && this.g + (long)((Integer)this.c.get()).intValue() < this.i()) {
                if (((Boolean)this.d.get()).booleanValue() && class_17922 == Items.AIR) {
                    return;
                }
                this.a(this.t(), 3);
                this.l();
            }
        } else {
            this.h = false;
            if (class_17922 == Items.DIAMOND_HELMET || class_17922 == Items.NETHERITE_HELMET) {
                return;
            }
            ItemStack class_17995 = this.a((ItemStack class_17992) -> (class_17992.getItem() == Items.DIAMOND_HELMET || class_17992.getItem() == Items.NETHERITE_HELMET) && !this.b());
            if (!class_17995.isEmpty() && class_17922 != class_17995.getItem()) {
                if (((Boolean)this.d.get()).booleanValue() && class_17922 == Items.AIR) {
                    return;
                }
                this.a(this.t(), 3);
                this.l();
            }
        }
    }

    private boolean a() {
        boolean bl2 = false;
        for (Entity class_12972 : this.mc.level.entitiesForRendering()) {
            if (class_12972 == this.mc.player) continue;
            if (class_12972 instanceof Player) {
                if (!y_0.a(class_12972, (Entity)this.mc.player, ((Integer)this.b.get()).intValue())) continue;
                return false;
            }
            if (!(class_12972 instanceof Piglin) || !y_0.a(class_12972, (Entity)this.mc.player, ((Integer)this.b.get()).intValue())) continue;
            bl2 = true;
        }
        return bl2;
    }

    public static boolean a(Entity class_12972, Entity class_12973, double d2) {
        return class_12972.distanceToSqr(class_12973) <= d2 * d2;
    }

    private boolean b() {
        for (Holder class_68802 : this.f.keySet()) {
            if (!class_68802.is(((Set)this.e.get())::contains)) continue;
            return true;
        }
        return false;
    }

    private void a(int n2, int n3) {
        InvUtils.move().from(n2).toArmor(n3);
        this.info(b_0.a("\u52cd\u63a8\u761e\u75f8", 202), new Object[0]);
    }
}

