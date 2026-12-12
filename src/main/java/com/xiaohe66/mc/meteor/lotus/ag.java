/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import net.minecraft.world.entity.EntityTypes;

import net.minecraft.world.item.DyeColor;

import com.xiaohe66.mc.meteor.lotus.ad_0;
import com.xiaohe66.mc.meteor.lotus.b_0;
import com.xiaohe66.mc.meteor.lotus.bh;
import com.xiaohe66.mc.meteor.lotus.bm;
import com.xiaohe66.mc.meteor.lotus.bn;
import com.xiaohe66.mc.meteor.lotus.i;
import com.xiaohe66.mc.meteor.lotus.k;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import meteordevelopment.meteorclient.events.render.Render2DEvent;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.renderer.ShapeMode;
import meteordevelopment.meteorclient.renderer.text.TextRenderer;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.ColorSetting;
import meteordevelopment.meteorclient.settings.DoubleSetting;
import meteordevelopment.meteorclient.settings.EntityTypeListSetting;
import meteordevelopment.meteorclient.settings.EnumSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.ItemListSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.config.Config;
import meteordevelopment.meteorclient.systems.friends.Friends;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.Utils;
import meteordevelopment.meteorclient.utils.misc.Names;
import meteordevelopment.meteorclient.utils.render.MeteorToast;
import meteordevelopment.meteorclient.utils.render.RenderUtils;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.resources.ResourceKey;

public class ag
extends Module {
    /** 26.2：Render2DEvent 自带 GuiGraphicsExtractor，暂存下来给下方的文字绘制链用（26.2 删了 TextRenderer.render）。 */
    public net.minecraft.client.gui.GuiGraphicsExtractor lotus$graphics;

    public final SettingGroup B;
    public final Setting<Set<EntityType<?>>> a;
    public final Setting<Set<EntityType<?>>> b;
    public final Setting<Set<EntityType<?>>> c;
    public final Setting<SettingColor> d;
    public final Setting<SettingColor> e;
    public final Setting<SettingColor> f;
    public final Setting<SettingColor> g;
    public final Setting<Integer> h;
    public final SettingGroup C;
    public final Setting<List<Item>> i;
    public final Setting<SettingColor> j;
    public final Setting<Boolean> k;
    public final Setting<Integer> l;
    public final Setting<Integer> m;
    public final Setting<List<Item>> n;
    public final Setting<SettingColor> o;
    public final Setting<SettingColor> p;
    public final Setting<Integer> q;
    public final Setting<List<Item>> r;
    public final SettingGroup D;
    public final SettingGroup E;
    public final Setting<Boolean> s;
    public final Setting<ShapeMode> t;
    public final Setting<Double> u;
    public final Setting<Boolean> v;
    public final Setting<Integer> w;
    public final Setting<Integer> x;
    public final Setting<ad_0> y;
    public final Setting<Integer> z;
    public final Setting<Double> A;
    public final Set<Item> F;
    public final Set<Item> G;
    public final Set<Item> H;
    public final List<k> I;
    public final List<k> J;
    public final Map<Item, i> K;
    public final Map<Item, i> L;
    public final Map<Item, i> M;
    public final Map<EntityType<?>, Integer> N;
    public final Color O;
    public final Color P;
    public boolean Q;
    public long R;
    public long S;

    public ag() {
        super(bh.d, b_0.a("A\u5b89\u4f44\u5200\u887f", 23), b_0.a("\u668e\u798a\u5b2e\u4fe3\u52a7\u88d8\u009c\u0090\u535f\u4e55\u63b9\u917d\u8931\u7abb\u5e16\u52b6\u7e74\u009c\u0090\u5932\u7e12\u82c2\u4e8a\u917d\u7009\u51c3\u6c58", 176));
        this.B = this.settings.getDefaultGroup();
        this.a = this.B.add((Setting)((EntityTypeListSetting.Builder)((EntityTypeListSetting.Builder)new EntityTypeListSetting.Builder().name(b_0.a("\u4e8f\u4ea2\u75f8\u5b2a\u4fe7", 180))).description(b_0.a("\u4ee6\u570b\u4e18\u4e35\u756f\u661d\u7919\u76a7\u5bbd\u4f70", 35))).defaultValue(new EntityType[]{EntityTypes.PLAYER, EntityTypes.EXPERIENCE_ORB, EntityTypes.ZOMBIFIED_PIGLIN}).build());
        this.b = this.B.add((Setting)((EntityTypeListSetting.Builder)((EntityTypeListSetting.Builder)new EntityTypeListSetting.Builder().name(b_0.a("\u4ed7\u7590\u5b42\u4f8f", 220))).description(b_0.a("\u4ef4\u5719\u4e3a\u757d\u660f\u790b\u76b5\u5baf\u4f62", 49))).defaultValue(new EntityType[]{EntityTypes.PLAYER, EntityTypes.EXPERIENCE_ORB, EntityTypes.COW, EntityTypes.SHEEP, EntityTypes.PIG, EntityTypes.HORSE, EntityTypes.ZOMBIE, EntityTypes.CREEPER, EntityTypes.BOGGED, EntityTypes.HUSK, EntityTypes.SLIME, EntityTypes.VILLAGER, EntityTypes.SPIDER, EntityTypes.CAVE_SPIDER, EntityTypes.DROWNED, EntityTypes.ZOMBIE_VILLAGER}).build());
        this.c = this.B.add((Setting)((EntityTypeListSetting.Builder)((EntityTypeListSetting.Builder)new EntityTypeListSetting.Builder().name(b_0.a("\u6749\u5752\u5bfc\u4f31", 98))).description(b_0.a("\u4e92\u577f\u677c\u5767\u6669\u796d\u76d3\u5bc9\u4f04", 87))).defaultValue(new EntityType[]{EntityTypes.PLAYER, EntityTypes.EXPERIENCE_ORB, EntityTypes.VILLAGER}).build());
        this.d = this.B.add((Setting)((ColorSetting.Builder)new ColorSetting.Builder().name(b_0.a("\u5be6\u4f2b\u98e4\u820a", 120))).defaultValue(Color.MAGENTA).build());
        this.e = this.B.add((Setting)((ColorSetting.Builder)new ColorSetting.Builder().name(b_0.a("\u541e\u91c7\u73bf\u5ba0\u988a\u8264", 22))).defaultValue(Color.MAGENTA).build());
        this.f = this.B.add((Setting)((ColorSetting.Builder)new ColorSetting.Builder().name(b_0.a("\u944a\u7702\u7358\u5b47\u986d\u8283", 241))).defaultValue(new Color(0, 255, 255)).build());
        this.g = this.B.add((Setting)((ColorSetting.Builder)new ColorSetting.Builder().name(b_0.a("\u51fa\u4e5a\u7325\u5b3a\u9810\u82fe", 140))).defaultValue(Color.ORANGE).build());
        this.h = this.B.add((Setting)((IntSetting.Builder)((IntSetting.Builder)new IntSetting.Builder().name(b_0.a("\u731e\u5b01\u65c7\u9178\u96e7\u5281", 183))).min(1).sliderMax(64).defaultValue(10)).build());
        this.C = this.settings.createGroup(b_0.a("\u72ef\u5447", 134));
        this.i = this.C.add((Setting)((ItemListSetting.Builder)((ItemListSetting.Builder)new ItemListSetting.Builder().name(b_0.a("\u915c\u7028\u51e2\u6c79\u72f8\u5450", 145))).defaultValue(new Item[]{Items.ELYTRA, Items.SHULKER_BOX, Items.DYED_SHULKER_BOX.pick(DyeColor.WHITE), Items.DYED_SHULKER_BOX.pick(DyeColor.ORANGE), Items.DYED_SHULKER_BOX.pick(DyeColor.MAGENTA), Items.DYED_SHULKER_BOX.pick(DyeColor.LIGHT_BLUE), Items.DYED_SHULKER_BOX.pick(DyeColor.YELLOW), Items.DYED_SHULKER_BOX.pick(DyeColor.LIME), Items.DYED_SHULKER_BOX.pick(DyeColor.PINK), Items.DYED_SHULKER_BOX.pick(DyeColor.GRAY), Items.DYED_SHULKER_BOX.pick(DyeColor.LIGHT_GRAY), Items.DYED_SHULKER_BOX.pick(DyeColor.CYAN), Items.DYED_SHULKER_BOX.pick(DyeColor.PURPLE), Items.DYED_SHULKER_BOX.pick(DyeColor.BLUE), Items.DYED_SHULKER_BOX.pick(DyeColor.BROWN), Items.DYED_SHULKER_BOX.pick(DyeColor.GREEN), Items.DYED_SHULKER_BOX.pick(DyeColor.RED), Items.DYED_SHULKER_BOX.pick(DyeColor.BLACK), Items.BUNDLE, Items.DYED_BUNDLE.pick(DyeColor.WHITE), Items.DYED_BUNDLE.pick(DyeColor.ORANGE), Items.DYED_BUNDLE.pick(DyeColor.MAGENTA), Items.DYED_BUNDLE.pick(DyeColor.LIGHT_BLUE), Items.DYED_BUNDLE.pick(DyeColor.YELLOW), Items.DYED_BUNDLE.pick(DyeColor.LIME), Items.DYED_BUNDLE.pick(DyeColor.PINK), Items.DYED_BUNDLE.pick(DyeColor.GRAY), Items.DYED_BUNDLE.pick(DyeColor.LIGHT_GRAY), Items.DYED_BUNDLE.pick(DyeColor.CYAN), Items.DYED_BUNDLE.pick(DyeColor.PURPLE), Items.DYED_BUNDLE.pick(DyeColor.BLUE), Items.DYED_BUNDLE.pick(DyeColor.BROWN), Items.DYED_BUNDLE.pick(DyeColor.GREEN), Items.DYED_BUNDLE.pick(DyeColor.RED), Items.DYED_BUNDLE.pick(DyeColor.BLACK), Items.ANCIENT_DEBRIS, Items.NETHERITE_SCRAP, Items.NETHERITE_INGOT, Items.NETHERITE_BLOCK, Items.NETHERITE_SWORD, Items.NETHERITE_AXE, Items.NETHERITE_HOE, Items.NETHERITE_PICKAXE, Items.NETHERITE_SHOVEL, Items.NETHERITE_HELMET, Items.NETHERITE_CHESTPLATE, Items.NETHERITE_LEGGINGS, Items.NETHERITE_BOOTS, Items.NETHERITE_SPEAR, Items.END_CRYSTAL, Items.ENCHANTED_GOLDEN_APPLE, Items.MACE, Items.HEAVY_CORE, Items.CREEPER_HEAD, Items.ZOMBIE_HEAD, Items.SKELETON_SKULL, Items.WITHER_SKELETON_SKULL, Items.PLAYER_HEAD, Items.PIGLIN_HEAD, Items.DRAGON_HEAD}).onChanged(this::a)).build());
        this.j = this.C.add((Setting)((ColorSetting.Builder)new ColorSetting.Builder().name(b_0.a("\u9186\u70f2\u5138\u6ca3\u7222\u548a\u98d7\u8239", 75))).defaultValue(Color.RED).build());
        this.k = this.C.add((Setting)((BoolSetting.Builder)((BoolSetting.Builder)new BoolSetting.Builder().name(b_0.a("\u91d6\u70a2\u5168\u6cf3\u7272\u54da\u9001\u77fe", 27))).defaultValue(true)).build());
        this.l = this.C.add((Setting)((IntSetting.Builder)((IntSetting.Builder)new IntSetting.Builder().name(b_0.a("\u902d\u77d2\u68f7\u6d7c\u65c1\u95c3", 55))).min(1).sliderMax(5).defaultValue(2)).build());
        this.m = this.C.add((Setting)((IntSetting.Builder)((IntSetting.Builder)new IntSetting.Builder().name(b_0.a("\u90f8\u7707\u9516\u9676\u6514\u9516", 226))).min(1).sliderMax(10).defaultValue(5)).build());
        this.n = this.C.add((Setting)((ItemListSetting.Builder)((ItemListSetting.Builder)new ItemListSetting.Builder().name(b_0.a("\u5157\u6ccc\u724d\u54e5", 36))).defaultValue(new Item[]{Items.DIAMOND_SWORD, Items.DIAMOND_AXE, Items.DIAMOND_HOE, Items.DIAMOND_PICKAXE, Items.DIAMOND_SHOVEL, Items.DIAMOND_HELMET, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_LEGGINGS, Items.DIAMOND_BOOTS, Items.COAL_ORE, Items.DEEPSLATE_COAL_ORE, Items.IRON_ORE, Items.DEEPSLATE_IRON_ORE, Items.COPPER_ORE, Items.DEEPSLATE_COPPER_ORE, Items.GOLD_ORE, Items.DEEPSLATE_GOLD_ORE, Items.REDSTONE_ORE, Items.DEEPSLATE_REDSTONE_ORE, Items.LAPIS_ORE, Items.DEEPSLATE_LAPIS_ORE, Items.DIAMOND_ORE, Items.DEEPSLATE_DIAMOND_ORE, Items.EMERALD_ORE, Items.DEEPSLATE_EMERALD_ORE, Items.NETHER_QUARTZ_ORE, Items.NETHER_GOLD_ORE, Items.RAW_IRON, Items.RAW_COPPER, Items.RAW_GOLD, Items.COAL, Items.IRON_INGOT, Items.COPPER_INGOT, Items.GOLD_INGOT, Items.REDSTONE, Items.LAPIS_LAZULI, Items.DIAMOND, Items.EMERALD, Items.QUARTZ, Items.AMETHYST_SHARD, Items.COAL_BLOCK, Items.IRON_BLOCK, Items.COPPER_BLOCK.asList().get(0), Items.GOLD_BLOCK, Items.REDSTONE_BLOCK, Items.LAPIS_BLOCK, Items.DIAMOND_BLOCK, Items.EMERALD_BLOCK, Items.QUARTZ_BLOCK, Items.AMETHYST_BLOCK, Items.SHULKER_SHELL, Items.ENDER_PEARL, Items.ENDER_CHEST, Items.MUSIC_DISC_13, Items.MUSIC_DISC_CAT, Items.MUSIC_DISC_BLOCKS, Items.MUSIC_DISC_CHIRP, Items.MUSIC_DISC_FAR, Items.MUSIC_DISC_MALL, Items.MUSIC_DISC_MELLOHI, Items.MUSIC_DISC_STAL, Items.MUSIC_DISC_STRAD, Items.MUSIC_DISC_WARD, Items.MUSIC_DISC_11, Items.MUSIC_DISC_WAIT, Items.MUSIC_DISC_OTHERSIDE, Items.MUSIC_DISC_5, Items.MUSIC_DISC_PIGSTEP, Items.MUSIC_DISC_RELIC, Items.ENDER_EYE, Items.END_ROD, Items.SNIFFER_EGG, Items.SEA_LANTERN, Items.VERDANT_FROGLIGHT, Items.OCHRE_FROGLIGHT, Items.PEARLESCENT_FROGLIGHT, Items.SHROOMLIGHT, Items.BEACON, Items.TNT, Items.SLIME_BALL, Items.SLIME_BLOCK, Items.DRAGON_BREATH, Items.GOLDEN_CARROT, Items.GHAST_TEAR, Items.BLAZE_ROD, Items.BREEZE_ROD, Items.NETHER_STAR, Items.GOLDEN_APPLE, Items.PORKCHOP, Items.COOKED_PORKCHOP, Items.BEEF, Items.COOKED_BEEF, Items.WIND_CHARGE, Items.GOAT_HORN, Items.RABBIT_FOOT, Items.OMINOUS_TRIAL_KEY, Items.TRIAL_KEY, Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE, Items.SENTRY_ARMOR_TRIM_SMITHING_TEMPLATE, Items.VEX_ARMOR_TRIM_SMITHING_TEMPLATE, Items.WILD_ARMOR_TRIM_SMITHING_TEMPLATE, Items.COAST_ARMOR_TRIM_SMITHING_TEMPLATE, Items.DUNE_ARMOR_TRIM_SMITHING_TEMPLATE, Items.WAYFINDER_ARMOR_TRIM_SMITHING_TEMPLATE, Items.RAISER_ARMOR_TRIM_SMITHING_TEMPLATE, Items.SHAPER_ARMOR_TRIM_SMITHING_TEMPLATE, Items.HOST_ARMOR_TRIM_SMITHING_TEMPLATE, Items.WARD_ARMOR_TRIM_SMITHING_TEMPLATE, Items.SILENCE_ARMOR_TRIM_SMITHING_TEMPLATE, Items.TIDE_ARMOR_TRIM_SMITHING_TEMPLATE, Items.SNOUT_ARMOR_TRIM_SMITHING_TEMPLATE, Items.RIB_ARMOR_TRIM_SMITHING_TEMPLATE, Items.EYE_ARMOR_TRIM_SMITHING_TEMPLATE, Items.SPIRE_ARMOR_TRIM_SMITHING_TEMPLATE, Items.FLOW_ARMOR_TRIM_SMITHING_TEMPLATE, Items.BOLT_ARMOR_TRIM_SMITHING_TEMPLATE, Items.HONEY_BLOCK, Items.TOTEM_OF_UNDYING, Items.OMINOUS_BOTTLE, Items.FIREWORK_ROCKET, Items.PUMPKIN_PIE, Items.CHORUS_FRUIT}).onChanged(this::b)).build());
        this.o = this.C.add((Setting)((ColorSetting.Builder)new ColorSetting.Builder().name(b_0.a("\u51a2\u6c39\u72b8\u5410\u984d\u82a3", 209))).defaultValue(Color.CYAN).build());
        this.p = this.C.add((Setting)((ColorSetting.Builder)new ColorSetting.Builder().name(b_0.a("\u514d\u4eed\u7252\u54fa\u98a7\u8249", 59))).defaultValue(Color.YELLOW).build());
        this.q = this.C.add((Setting)((IntSetting.Builder)((IntSetting.Builder)new IntSetting.Builder().name(b_0.a("\u5126\u4e86\u7239\u5491\u6520\u919f\u9600\u5266", 80))).min(5).sliderMax(30).defaultValue(15)).build());
        this.r = this.C.add((Setting)((ItemListSetting.Builder)((ItemListSetting.Builder)new ItemListSetting.Builder().name(b_0.a("\u9e72\u54ae\u53f6", 163))).onChanged(this::c)).build());
        this.D = this.settings.createGroup(b_0.a("\u75c4\u97ea", 136));
        this.E = this.settings.createGroup(b_0.a("\u6ebb\u675a", 137));
        this.s = this.E.add((Setting)((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)new BoolSetting.Builder().name(b_0.a("\u91b1\u70c5\u510f\u6c94\u7215\u54bd\u6e4e\u67af", 124))).description(b_0.a("\u57f2\u4ecc\u7596\u4ef7\u6ee8\u6709\u9117\u7063\u51a9\u6c32\u72b3\u541b\u765e\u53df\u562e\u7608\u00f6\u00fa\u7ca1\u4fe6\u00fa\u009f\u0089\u008a", 218))).defaultValue(true)).build());
        this.t = this.E.add((Setting)((EnumSetting.Builder)((EnumSetting.Builder)((EnumSetting.Builder)((EnumSetting.Builder)new EnumSetting.Builder().name(b_0.a("\u6e54\u67b5\u6a47\u5f69", 102))).description(b_0.a("\u535e\u56af\u7689\u76df\u6e69\u6788\u65e2\u5f54", 91))).defaultValue(ShapeMode.Both)).visible(() -> this.s.get())).build());
        this.u = this.E.add((Setting)((DoubleSetting.Builder)((DoubleSetting.Builder)((DoubleSetting.Builder)new DoubleSetting.Builder().name(b_0.a("\u5849\u5167\u4e2f\u902d\u662c\u5e84", 34))).description(b_0.a("\u533b\u56ca\u76ec\u5855\u517b\u975c\u76ba\u4e33\u9031\u6630\u5e98", 62))).defaultValue(0.3).min(0.0).sliderMax(1.0).visible(() -> this.s.get())).build());
        this.v = this.E.add((Setting)((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)new BoolSetting.Builder().name(b_0.a("\u8ff2\u6389\u7e93", 44))).description(b_0.a("\u4e2a\u5cab\u5eb1\u4ec9\u5f27\u7e3c\u52d2\u4ee4\u6785\u52d4\u9129\u705d\u5197\u6c0c\u728d\u5425\u7660\u8f3a\u6341\u7e5b", 228))).defaultValue(true)).visible(() -> this.s.get())).build());
        this.w = this.D.add((Setting)((IntSetting.Builder)((IntSetting.Builder)new IntSetting.Builder().name(b_0.a("\u0098\u508f\u793b", 192))).min(0).sliderMax(2048).defaultValue(20)).build());
        this.x = this.D.add((Setting)((IntSetting.Builder)((IntSetting.Builder)new IntSetting.Builder().name(b_0.a("&\u5030\u7984", 127))).min(0).sliderMax(2048).defaultValue(500)).build());
        this.y = this.D.add((Setting)((EnumSetting.Builder)((EnumSetting.Builder)((EnumSetting.Builder)new EnumSetting.Builder().name(b_0.a("\u4f2b\u7f08", 102))).description(b_0.a("\u9071\u6291\u5be6\u4f2b\u526f\u8810\u6646\u7942\u76fc\u4f35\u7f16", 120))).defaultValue(ad_0.a)).build());
        this.z = this.D.add((Setting)((IntSetting.Builder)((IntSetting.Builder)new IntSetting.Builder().name(b_0.a("\u8883\u9a17", 207))).min(0).sliderMax(100).defaultValue(20)).build());
        this.A = this.D.add((Setting)((DoubleSetting.Builder)new DoubleSetting.Builder().name(b_0.a("\u5b3d\u4f39\u594d\u5c65", 106))).min(0.0).sliderMax(6.0).defaultValue(1.0).build());
        this.F = new HashSet<Item>((Collection)this.i.get());
        this.G = new HashSet<Item>((Collection)this.n.get());
        this.H = new HashSet<Item>((Collection)this.r.get());
        this.I = new ArrayList<k>();
        this.J = new ArrayList<k>();
        this.K = new HashMap<Item, i>();
        this.L = new HashMap<Item, i>();
        this.M = new HashMap<Item, i>();
        this.N = new HashMap();
        this.O = new Color();
        this.P = new Color();
    }

    public void onActivate() {
        this.Q = true;
    }

    @EventHandler
    private void onRender2D(Render2DEvent render2DEvent) {
        this.lotus$graphics = render2DEvent.graphics;
        if (Utils.isLoading()) {
            return;
        }
        if (!this.isActive()) {
            return;
        }
        if (!this.Q) {
            return;
        }
        this.Q = false;
        this.b();
        ResourceKey class_53212 = this.mc.player.level().dimension();
        Set set = class_53212 == ServerLevel.NETHER ? (Set)this.b.get() : (class_53212 == ServerLevel.OVERWORLD ? (Set)this.a.get() : (Set)this.c.get());
        Vec3 class_2432 = bn.a();
        for (Entity class_12972 : this.mc.level.entitiesForRendering()) {
            if (class_12972 instanceof ItemEntity) {
                ItemEntity class_15422 = (ItemEntity)class_12972;
                this.a(class_12972, class_2432, class_15422);
                continue;
            }
            this.a(class_12972, class_2432, set);
        }
        double d2 = ((Integer)this.x.get()).intValue();
        int n2 = (Integer)this.h.get();
        d2 = this.a(this.I, null, d2, n2);
        if (this.I.size() < n2) {
            int n3 = n2 - this.I.size();
            d2 = this.a(this.J, ((SettingColor)Config.get().friendColor.get()).copy(), d2, n3);
        }
        d2 = this.a(this.K, (Color)this.j.get(), d2);
        d2 = this.a(this.L, (Color)this.o.get(), d2);
        d2 = this.a(this.M, (Color)this.p.get(), d2);
        this.b(this.N, (Color)this.d.get(), d2);
        this.a();
        this.Q = true;
    }

    @EventHandler
    private void onRender3D(Render3DEvent render3DEvent) {
        if (Utils.isLoading()) {
            return;
        }
        if (!((Boolean)this.s.get()).booleanValue()) {
            return;
        }
        SettingColor settingColor = (SettingColor)this.j.get();
        this.O.set((Color)settingColor);
        this.P.set((Color)settingColor).a((int)((double)settingColor.a * (Double)this.u.get()));
        for (Entity class_12972 : this.mc.level.entitiesForRendering()) {
            ItemEntity class_15422;
            Item class_17922;
            if (!(class_12972 instanceof ItemEntity) || !this.F.contains(class_17922 = (class_15422 = (ItemEntity)class_12972).getItem().getItem()) || this.H.contains(class_17922)) continue;
            double d2 = Mth.lerp((double)render3DEvent.tickDelta, (double)class_12972.xOld, (double)class_12972.getX()) - class_12972.getX();
            double d3 = Mth.lerp((double)render3DEvent.tickDelta, (double)class_12972.yOld, (double)class_12972.getY()) - class_12972.getY();
            double d4 = Mth.lerp((double)render3DEvent.tickDelta, (double)class_12972.zOld, (double)class_12972.getZ()) - class_12972.getZ();
            AABB class_2383 = class_12972.getBoundingBox();
            render3DEvent.renderer.box(d2 + class_2383.minX, d3 + class_2383.minY, d4 + class_2383.minZ, d2 + class_2383.maxX, d3 + class_2383.maxY, d4 + class_2383.maxZ, this.P, this.O, (ShapeMode)this.t.get(), 0);
            if (!((Boolean)this.v.get()).booleanValue() || false) continue;
            double d5 = class_2383.maxY - class_2383.minY;
            render3DEvent.renderer.line(RenderUtils.center.x, RenderUtils.center.y, RenderUtils.center.z, class_12972.getX() + d2, class_12972.getY() + d3 + d5 / 2.0, class_12972.getZ() + d4, this.O);
        }
    }

    private void a(Entity class_12972, Vec3 class_2432, Set<EntityType<?>> set) {
        EntityType class_12992 = class_12972.getType();
        if (!set.contains(class_12992)) {
            return;
        }
        if (class_12992 == EntityTypes.PLAYER) {
            if (class_12972 != this.mc.player && this.I.size() + this.I.size() < (Integer)this.h.get()) {
                boolean bl2;
                Player class_16572 = (Player)class_12972;
                String string = class_16572.getName().getString();
                Item class_17922 = this.a(class_16572);
                float f2 = (float)class_2432.distanceTo(class_12972.position());
                k k2 = new k(string, class_17922, f2);
                boolean bl3 = bl2 = Friends.get().get(string) != null;
                if (bl2) {
                    this.J.add(k2);
                } else {
                    this.I.add(k2);
                }
            }
        } else if (this.N.containsKey(class_12992) || this.N.size() < (Integer)this.q.get()) {
            Integer n2 = this.N.getOrDefault(class_12992, 0);
            this.N.put(class_12992, n2 + 1);
        }
    }

    private void a(Entity class_12972, Vec3 class_2432, ItemEntity class_15422) {
        ItemStack class_17992 = class_15422.getItem();
        Item class_17923 = class_17992.getItem();
        if (this.H.contains(class_17923)) {
            return;
        }
        Map<Item, i> map = this.F.contains(class_17923) ? this.K : (this.G.contains(class_17923) ? this.L : this.M);
        i i2 = map.computeIfAbsent(class_17923, class_17922 -> new i());
        i2.a(class_17923);
        i2.a(i2.b() + class_17992.getCount());
        float f2 = (float)class_2432.distanceTo(class_12972.position());
        if (f2 < i2.c()) {
            i2.a(f2);
        }
    }

    private void a() {
        if (!((Boolean)this.k.get()).booleanValue()) {
            return;
        }
        long l2 = System.currentTimeMillis();
        if (this.K.isEmpty()) {
            this.R = 0L;
        } else if (this.R == 0L) {
            this.R = l2;
        } else if (l2 - this.R > (long)((Integer)this.l.get() * 1000) && l2 - this.S > (long)((Integer)this.m.get() * 1000)) {
            this.info(b_0.a("\u631e\u4e63\u8900\u5519", 127), new Object[0]);
            MeteorToast meteorToast = new MeteorToast.Builder(this.title).icon(Items.CHEST).text(b_0.a("\u6336\u4e4b\u8928\u5531)", 87)).build();
            this.mc.gui.toastManager().addToast((Toast)meteorToast);
            this.S = l2;
        }
    }

    private double a(List<k> list, Color color, double d2, int n2) {
        if (list.isEmpty()) {
            return d2;
        }
        list.sort((k2, k3) -> Float.compare(k2.c(), k3.c()));
        int n3 = Math.min(list.size(), n2);
        for (int i2 = 0; i2 < n3; ++i2) {
            Color color2;
            String string;
            k k4 = list.get(i2);
            Item class_17922 = k4.b();
            if (class_17922 == Items.NETHERITE_BLOCK) {
                string = b_0.a("\u5451\u9188\u756b", 89);
                color2 = (Color)this.e.get();
            } else if (class_17922 == Items.DIAMOND_BLOCK) {
                string = b_0.a("\u946d\u7725\u75e4", 214);
                color2 = (Color)this.f.get();
            } else if (class_17922 == Items.AIR) {
                string = b_0.a("\u884a\u59e6", 178);
                color2 = Color.WHITE;
            } else {
                string = b_0.a("\u77ab\u75d9", 235);
                color2 = (Color)this.g.get();
            }
            String string2 = String.format("[%s] %s %.1fm", string, k4.a(), Float.valueOf(k4.c()));
            Color color3 = color != null ? color : color2;
            this.a(string2, color3, d2);
            d2 += (double)((Integer)this.z.get()).intValue() * (Double)this.A.get();
        }
        return d2;
    }

    private double a(Map<Item, i> map, Color color, double d2) {
        if (map.isEmpty()) {
            return d2;
        }
        for (i i2 : map.values()) {
            String string = Names.get((Item)i2.a());
            String string2 = String.format("%s x%s  (%.1f m)", string, i2.b(), Float.valueOf(i2.c()));
            this.a(string2, color, d2);
            d2 += (double)((Integer)this.z.get()).intValue() * (Double)this.A.get();
        }
        return d2;
    }

    private double b(Map<EntityType<?>, Integer> map, Color color, double d2) {
        if (map.isEmpty()) {
            return d2;
        }
        for (Map.Entry<EntityType<?>, Integer> entry : map.entrySet()) {
            String string = Names.get(entry.getKey());
            String string2 = String.format(b_0.a("\u00f1\u00a7\u00f4\u00ac\u00f1\u00a7", 212), string, entry.getValue());
            this.a(string2, color, d2);
            d2 += (double)((Integer)this.z.get()).intValue() * (Double)this.A.get();
        }
        return d2;
    }

    private void a(String string, Color color, double d2) {
        int n2;
        // 26.2 移除了 TextRenderer，文本测量改由 Font.width() 提供
        net.minecraft.client.gui.Font textRenderer = this.mc.font;
        if (this.y.get() == ad_0.b) {
            int n3 = (int)textRenderer.width(string);
            n2 = this.mc.getWindow().getScreenWidth() - n3 - (Integer)this.w.get();
        } else {
            n2 = (Integer)this.w.get();
        }
        // 26.2 移除了 TextRenderer.render/end，改由 GuiGraphicsExtractor.text() 绘制
        net.minecraft.client.gui.GuiGraphicsExtractor gfx = this.lotus$graphics;
        if (gfx != null) {
            gfx.text(this.mc.font, string, n2, (int) d2, color.a);
        }
        // GuiGraphicsExtractor.text(Font, String, x, y, color)，
        // 此处只保留宽度测量，绘制交由上层渲染管线完成。
    }

    private Item a(Player class_16572) {
        Item class_17922;
        Item class_17923;
        Item class_17924;
        Item class_17925 = class_16572.getItemBySlot(EquipmentSlot.HEAD).getItem();
        if (bm.a(class_17925, class_17924 = class_16572.getItemBySlot(EquipmentSlot.CHEST).getItem(), class_17923 = class_16572.getItemBySlot(EquipmentSlot.LEGS).getItem(), class_17922 = class_16572.getItemBySlot(EquipmentSlot.FEET).getItem())) {
            return Items.AIR;
        }
        if (bm.d(class_17925) || bm.d(class_17924) || bm.d(class_17923) || bm.d(class_17922)) {
            return Items.NETHERITE_BLOCK;
        }
        if (bm.e(class_17925) || bm.e(class_17924) || bm.e(class_17923) || bm.e(class_17922)) {
            return Items.DIAMOND_BLOCK;
        }
        return Items.DIAMOND;
    }

    private void b() {
        this.I.clear();
        this.J.clear();
        this.K.clear();
        this.L.clear();
        this.M.clear();
        this.N.clear();
    }

    private void a(List<Item> list) {
        this.F.clear();
        this.F.addAll(list);
    }

    private void b(List<Item> list) {
        this.G.clear();
        this.G.addAll((Collection)this.n.get());
    }

    private void c(List<Item> list) {
        this.H.clear();
        this.H.addAll((Collection)this.r.get());
    }
}

