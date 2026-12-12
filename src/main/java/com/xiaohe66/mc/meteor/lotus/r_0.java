/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import net.minecraft.world.entity.EntityTypes;

import com.xiaohe66.mc.meteor.lotus.ai;
import com.xiaohe66.mc.meteor.lotus.b_0;
import com.xiaohe66.mc.meteor.lotus.bh;
import com.xiaohe66.mc.meteor.lotus.bq;
import com.xiaohe66.mc.meteor.lotus.c;
import com.xiaohe66.mc.meteor.lotus.j;
import com.xiaohe66.mc.meteor.lotus.p;
import com.xiaohe66.mc.meteor.lotus.s_0;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.attribute.FileAttribute;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import meteordevelopment.meteorclient.events.game.GameLeftEvent;
import meteordevelopment.meteorclient.events.game.OpenScreenEvent;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.gui.GuiTheme;
import meteordevelopment.meteorclient.gui.widgets.WWidget;
import meteordevelopment.meteorclient.gui.widgets.containers.WTable;
import meteordevelopment.meteorclient.gui.widgets.containers.WVerticalList;
import meteordevelopment.meteorclient.gui.widgets.pressable.WButton;
import meteordevelopment.meteorclient.gui.widgets.pressable.WMinus;
import meteordevelopment.meteorclient.pathing.PathManagers;
import meteordevelopment.meteorclient.renderer.ShapeMode;
import meteordevelopment.meteorclient.settings.BlockListSetting;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.ColorSetting;
import meteordevelopment.meteorclient.settings.EnumSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.render.RenderUtils;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.meteorclient.utils.world.ChunkIterator;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.vehicle.minecart.MinecartChest;
import net.minecraft.world.level.BaseSpawner;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.SpawnData;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Block;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.core.Vec3i;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.Palette;
import net.minecraft.resources.Identifier;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.core.DefaultedRegistry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.TrialSpawnerBlockEntity;
import net.minecraft.world.level.block.entity.trialspawner.TrialSpawnerState;

/*
 * Renamed from com.xiaohe66.mc.meteor.lotus.R
 */
public class r_0
extends Module {
    public final SettingGroup d;
    public final SettingGroup e;
    public final SettingGroup f;
    public final SettingGroup g;
    public final Setting<Boolean> h;
    public final Setting<Boolean> i;
    public final Setting<Boolean> j;
    public final Setting<Boolean> k;
    public final Setting<Boolean> l;
    public final Setting<Boolean> m;
    public final Setting<Boolean> n;
    public final Setting<Boolean> o;
    public final Setting<Boolean> p;
    public final Setting<Boolean> q;
    public final Setting<Boolean> r;
    public final Setting<Boolean> s;
    public final Setting<Boolean> t;
    public final Setting<Boolean> u;
    public final Setting<List<Block>> v;
    public final Setting<Boolean> w;
    public final Setting<Integer> a;
    public final Setting<Boolean> x;
    public final Setting<Integer> b;
    public final Setting<Boolean> y;
    public final Setting<Boolean> z;
    public final Setting<Boolean> A;
    public final Setting<ShapeMode> B;
    public final Setting<SettingColor> C;
    public final Setting<SettingColor> D;
    public final Setting<SettingColor> E;
    public final Setting<SettingColor> F;
    public final Setting<SettingColor> G;
    public final Setting<SettingColor> H;
    public final Setting<Boolean> I;
    public final Setting<SettingColor> J;
    public final Setting<SettingColor> K;
    public final Setting<SettingColor> L;
    public final Setting<SettingColor> M;
    public final Setting<Boolean> N;
    private static final Color O = new Color(0, 0, 0, 0);
    private static final Set<Block> P = Set.of(Blocks.AMETHYST_BLOCK, Blocks.BUDDING_AMETHYST, Blocks.CALCITE, Blocks.SMOOTH_BASALT, Blocks.AMETHYST_CLUSTER, Blocks.LARGE_AMETHYST_BUD, Blocks.MEDIUM_AMETHYST_BUD, Blocks.SMALL_AMETHYST_BUD);
    private static final Set<Block> Q = Set.of(Blocks.TORCH, Blocks.SOUL_TORCH, Blocks.REDSTONE_TORCH, Blocks.JACK_O_LANTERN, Blocks.GLOWSTONE, Blocks.SHROOMLIGHT, Blocks.OCHRE_FROGLIGHT, Blocks.PEARLESCENT_FROGLIGHT, Blocks.SEA_LANTERN, Blocks.LANTERN, Blocks.SOUL_LANTERN, Blocks.CAMPFIRE, Blocks.SOUL_CAMPFIRE);
    public final Set<BlockPos> R;
    public final Set<BlockPos> S;
    public final Set<BlockPos> T;
    public final Set<BlockPos> U;
    public final Set<BlockPos> V;
    public BlockPos W;
    public final List<c> X;
    public final Set<BlockPos> Y;
    private static final Map<EntityType<?>, p> Z = new HashMap();

    public r_0() {
        super(bh.d, b_0.a("\u00ca\u52b5\u60a8\u7bbe\u6f42\u6db9\u6842\u6dc9", 130), b_0.a("\u68f3\u6d78\u66cd\u8898\u739a\u5b85\u6396\u8fe2\u8ff4\u76b7\u5204\u6019\u7b0f\uff3f\u53dc\u751b\u4ebd\u5bc8\u624d\u5703\u7251\u3032\u5eac\u5f30\u77cc\u4ea6\u7b7a\u5703\u658a\u76b7\u739a\u5b85\u85fc\u530c\u708a\u3031", 51));
        this.d = this.settings.getDefaultGroup();
        this.e = this.settings.createGroup(b_0.a("\u6e65\u6784", 87));
        this.f = this.settings.createGroup(b_0.a("\u7e05\u6752\u5fd6\u51a5", 214));
        this.g = this.settings.createGroup(b_0.a("\u4fc2\u7fe1\u8b3f\u5fda", 143));
        this.h = this.f.add((Setting)((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)new BoolSetting.Builder().name(b_0.a("\u8bd6\u70bf\u5234\u6029\u7b3f\u68c3\u6d48", 3))).description(b_0.a("\u688e\u6d05\u5dbc\u6f8e\u6d75\u76ca\u8b9b\u70f2\u5279\u6064\u7b72", 78))).defaultValue(true)).build());
        this.i = this.f.add((Setting)((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)new BoolSetting.Builder().name(b_0.a("\u667b\u797f\u66b1\u595f\u7e96\u67c1\u5f45\u5136", 69))).description(b_0.a("\u5c0c\u5f59\u624f\u656f\u8d2e\u66ad\u5943\u7e8a\u67dd\u5f59\u512a", 89))).defaultValue(false)).build());
        this.j = this.f.add((Setting)((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)new BoolSetting.Builder().name(b_0.a("\u5773\u7221", 67))).description(b_0.a("\u5424\u7523\u5bf2\u573b\u7269\u768f\u68cb\u6d40", 11))).defaultValue(true)).visible(() -> this.i.get())).build());
        this.k = this.f.add((Setting)((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)new BoolSetting.Builder().name(b_0.a("\u5eb9\u5f25\u77d9\u4eb3", 38))).description(b_0.a("\u548d\u758a\u5b5b\u5e3d\u5fa1\u775d\u4e37\u7626\u6862\u6de9", 162))).defaultValue(true)).visible(() -> this.i.get())).build());
        this.l = this.f.add((Setting)((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)new BoolSetting.Builder().name(b_0.a("\u5802\u57b1\u9074\u8fda", 35))).description(b_0.a("\u548d\u758a\u5b5b\u5883\u5730\u90f5\u8f5b\u7626\u6862\u6de9", 162))).defaultValue(true)).visible(() -> this.i.get())).build());
        this.m = this.f.add((Setting)((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)new BoolSetting.Builder().name(b_0.a("\u6787\u5720\u5e8c\u90a8", 16))).description(b_0.a("\u5403\u7504\u5bd5\u67bb\u571c\u5eb0\u9094\u76a8\u68ec\u6d67", 44))).defaultValue(true)).visible(() -> this.i.get())).build());
        this.n = this.f.add((Setting)((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)new BoolSetting.Builder().name(b_0.a("\u4e2e\u7569\u89a4\u587b", 37))).description(b_0.a("\u54b4\u75b3\u5b62\u4e90\u75d7\u891a\u58c5\u761f\u685b\u6dd0", 155))).defaultValue(true)).visible(() -> this.i.get())).build());
        this.o = this.f.add((Setting)((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)new BoolSetting.Builder().name(b_0.a("\u89f0\u582f", 113))).description(b_0.a("\u54b3\u75b4\u5b65\u891d\u58c2\u7618\u685c\u6dd7", 156))).defaultValue(true)).visible(() -> this.i.get())).build());
        this.p = this.d.add((Setting)((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)new BoolSetting.Builder().name(b_0.a("\u8083\u59e0\u5304\u9941", 201))).description(b_0.a("\u5775\u8017\u5974\u6852\u6663\u7967\u526a\u6077\u7b61\u4fbc\u6032", 93))).defaultValue(true)).build());
        this.q = this.d.add((Setting)((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)new BoolSetting.Builder().name(b_0.a("\u66f0\u79f4\u579e\u68c9", 206))).description(b_0.a("\u57d3\u80b1\u59d2\u68f4\u66c5\u79c1\u6f3b\u6dc0\u52cc\u60d1\u7bc7\u767f\u57ab\u68fc", 251))).defaultValue(true)).build());
        this.r = this.d.add((Setting)((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)new BoolSetting.Builder().name(b_0.a("\u8533\u53c3\u7045\u632c\u79c6", 252))).description(b_0.a("\u5fdb\u54f4\u630b\u9149\u4fbb\u969f\u8f0a\u5334\u8026\u67d2\u8514\u53e4\u72b2\u541a\u765f\u630b\u79e1\u6d53\u60b4", 219))).defaultValue(true)).build());
        this.s = this.d.add((Setting)((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)new BoolSetting.Builder().name(b_0.a("\u5193\u5c4d\u8593\u5363\u70e5\u526b\u5c13", 92))).description(b_0.a("\u52dc\u60c1\u7bd7\u00da\u00dd\u68d7\u516e\u6c4a\u67e2\u5043\u7282\u6552\u57bc\u651d\uffe7\u4ee6\u66d5\u79d1\u8524\u53d4\u7052\u633b\u79d1", 235))).defaultValue(true)).visible(() -> this.r.get())).build());
        this.t = this.d.add((Setting)((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)new BoolSetting.Builder().name(b_0.a("\u7a43\u6c2d\u6249\u5291\u68f9\u6d72", 57))).description(b_0.a("\u5f8c\u52e8\u60f5\u7be3\u54b7\u562b\u7aa5\u6ccb\u67d6\u62af\u5277\u6529\u4e80\u52fb\u5b45\u4ee5\u5d2d\u6f1f\u6de4\uffd7\u4f54\u595d\u70b4\u6255\u8874\u65e1\u7fb1\u54d1\u7924\u96bb\uffd6\u30dd\u5330\u8022\u5b87\u57f7\u8b30\u627a\uffde", 223))).defaultValue(false)).build());
        this.u = this.d.add((Setting)((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)new BoolSetting.Builder().name(b_0.a("\u5fd3\u754b\u7d05\u6658\u6d30", 46))).description(b_0.a("\u5239\u6024\u7b32\u964a\u8fdf\u6707\u7d25\u6678\u6d10\u65b7\u5759\u65f8\u8dfd\u8fc9\u7a74\u6c1a\u68ce\u6d45\uff02\u4eeb\u51c1\u5c1f\u8be1\u62ab", 14))).defaultValue(true)).visible(() -> this.t.get())).build());
        this.v = this.d.add((Setting)((BlockListSetting.Builder)((BlockListSetting.Builder)new BlockListSetting.Builder().name(b_0.a("\u506b\u72aa\u657a\u5794", 195))).description(b_0.a("\u5248\u65c1\u6643\u544a\u5744\u8026\u5945\u63bc\u7956\u54e0\u6e5e\u67bf\u659a\u68ac\u6789\u76e8\u50c4\u7205\u65d5\u573b", 108))).defaultValue(new Block[]{Blocks.CHEST, Blocks.BARREL, Blocks.HOPPER, Blocks.DISPENSER}).build());
        this.w = this.d.add((Setting)((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)new BoolSetting.Builder().name(b_0.a("\u507a\u750e\u5211\u600c\u7b1a\u68e6\u6d6d", 38))).description(b_0.a("\u68fb\u6d70\u8890\u63e9\u4e31\u7050\u62b1\u7b72\u53ea\u5172\u6582\u576c\u76bf\u520c\u6011\u7b07", 59))).defaultValue(true)).build());
        this.a = this.d.add((Setting)((IntSetting.Builder)((IntSetting.Builder)((IntSetting.Builder)((IntSetting.Builder)new IntSetting.Builder().name(b_0.a("\u705a\u62bb\u625a\u63fe\u8dec\u798a", 49))).description(b_0.a("\u4e67\u52b5\u60a8\u7bbe\u4eb8\u4eaf\u5f41\u62e9\u634d\u5353\u51cb\u653b\u57d5\u7606\u8d5f\u7939", 130))).defaultValue(1)).min(1).sliderRange(1, 10).visible(() -> this.w.get())).build());
        this.x = this.e.add((Setting)((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)new BoolSetting.Builder().name(b_0.a("\u5117\u5cc9\u6eea\u670b\u52ef\u5c97", 216))).description(b_0.a("\u5283\u609e\u7b88\u83b7\u5640\u5131\u6c15\u67bd\u501c\u72dd\u650d\u57e3\u6542\uffb8\u4eb9\u6e86\u6767\u5993\u68f2", 180))).defaultValue(true)).build());
        this.b = this.e.add((Setting)((IntSetting.Builder)((IntSetting.Builder)((IntSetting.Builder)new IntSetting.Builder().name(b_0.a("\u6e17\u67f6\u8df8\u799e\r\u531f\u5772\f", 37))).description(b_0.a("\u6e00\u67e1\u68f2\u6d79\u5202\u76b6\u5205\u6018\u7b0e\u65c4\uff3e\u8def\u7989\u739b\u5b84\u76b6\u5308\u5765\u6542", 50))).defaultValue(32)).min(6).sliderRange(6, 1024).build());
        this.y = this.e.add((Setting)((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)new BoolSetting.Builder().name(b_0.a("\u794f\u96d0\u8d31\u514e\u6e86\u6767\u8d69\u790f\u7630\u7fa7\u5bec", 180))).description(b_0.a("\u7f83\u5bc8\u7614\u6529\u57c7\u57c0\u6897\u8d15\u516a\u6ea2\u6743\u8d4d\u792b\u6566\u5c96\u51e6\u796b\u96f4", 144))).defaultValue(true)).build());
        this.z = this.e.add((Setting)((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)new BoolSetting.Builder().name(b_0.a("\u8fae\u8e79\u7eec", 83))).description(b_0.a("\u66de\u79da\u63e7\u54f1\u52d7\u60ca\u7bdc\u7664\u8f1d\u8eca\u7e5f", 224))).defaultValue(true)).build());
        this.A = this.e.add((Setting)((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)new BoolSetting.Builder().name(b_0.a("\u4ee3\u6726\u8ff7\u5211\u600c\u7b1a\u8fdb\u8e0c\u7e99", 38))).description(b_0.a("\u5302\u66d6\u79d2\u4ee8\u6789\u63ef\u54f9\u67e8\u8f39\u52df\u60c2\u7bd4\u766c\u8f15\u8ec2\u7e57", 232))).defaultValue(false)).build());
        this.B = this.e.add((Setting)((EnumSetting.Builder)((EnumSetting.Builder)((EnumSetting.Builder)new EnumSetting.Builder().name(b_0.a("\u5f59\u728d\u6a1a\u5f34", 59))).description(b_0.a("\u5f12\u72c6\u76f4\u6e42\u67a3\u65c9\u5f7f", 112))).defaultValue(ShapeMode.Both)).build());
        this.C = this.e.add((Setting)((ColorSetting.Builder)((ColorSetting.Builder)((ColorSetting.Builder)new ColorSetting.Builder().name(b_0.a("\u52c0\u60dd\u7bcb\u4f50\u9795\u986b\u8285", 247))).description(b_0.a("\u6f00\u6dfb\u52f7\u60ea\u7bfc\u7644\u985c\u82b2", 192))).defaultValue(new SettingColor(251, 5, 5, 70)).visible(() -> this.B.get() == ShapeMode.Sides || this.B.get() == ShapeMode.Both)).build());
        this.D = this.e.add((Setting)((ColorSetting.Builder)((ColorSetting.Builder)((ColorSetting.Builder)new ColorSetting.Builder().name(b_0.a("\u5222\u603f\u7b29\u7eaa\u6774\u9889\u8267", 21))).description(b_0.a("\u6f60\u6d9b\u5297\u608a\u7b9c\u7624\u983c\u82d2", 160))).defaultValue(new SettingColor(251, 5, 5, 235)).visible(() -> this.B.get() == ShapeMode.Lines || this.B.get() == ShapeMode.Both || (Boolean)this.z.get() != false)).build());
        this.E = this.e.add((Setting)((ColorSetting.Builder)((ColorSetting.Builder)((ColorSetting.Builder)new ColorSetting.Builder().name(b_0.a("\u8b6e\u7007\u528c\u6091\u7b87\u4f1c\u97d9\u9827\u82c9", 187))).description(b_0.a("\u6f38\u6dc3\u8b2d\u7044\u52cf\u60d2\u7bc4\u767c\u9864\u828a", 248))).defaultValue(new SettingColor(255, 100, 0, 70)).visible(() -> (Boolean)this.h.get() != false && (this.B.get() == ShapeMode.Sides || this.B.get() == ShapeMode.Both))).build());
        this.F = this.e.add((Setting)((ColorSetting.Builder)((ColorSetting.Builder)((ColorSetting.Builder)new ColorSetting.Builder().name(b_0.a("\u8b1e\u7077\u52fc\u60e1\u7bf7\u7e74\u67aa\u9857\u82b9", 203))).description(b_0.a("\u6f16\u6ded\u8b03\u706a\u52e1\u60fc\u7bea\u7652\u984a\u82a4", 214))).defaultValue(new SettingColor(255, 100, 0, 235)).visible(() -> (Boolean)this.h.get() != false && (this.B.get() == ShapeMode.Lines || this.B.get() == ShapeMode.Both || (Boolean)this.z.get() != false))).build());
        this.G = this.e.add((Setting)((ColorSetting.Builder)((ColorSetting.Builder)((ColorSetting.Builder)new ColorSetting.Builder().name(b_0.a("\u5030\u7544\u525b\u6046\u7b50\u4fcb\u970e\u98f0\u821e", 108))).description(b_0.a("\u8816\u636f\u4eb7\u70d6\u6237\u7639\u528a\u6097\u7b81\u7639\u9821\u82cf", 189))).defaultValue(new SettingColor(251, 5, 251, 70)).visible(() -> (Boolean)this.w.get() != false && (this.B.get() == ShapeMode.Sides || this.B.get() == ShapeMode.Both))).build());
        this.H = this.e.add((Setting)((ColorSetting.Builder)((ColorSetting.Builder)((ColorSetting.Builder)new ColorSetting.Builder().name(b_0.a("\u507f\u750b\u5214\u6009\u7b1f\u7e9c\u6742\u98bf\u8251", 35))).description(b_0.a("\u88ed\u6394\u4e4c\u702d\u62cc\u76c2\u5271\u606c\u7b7a\u76c2\u98da\u8234", 70))).defaultValue(new SettingColor(251, 5, 251, 235)).visible(() -> (Boolean)this.w.get() != false && (this.B.get() == ShapeMode.Lines || this.B.get() == ShapeMode.Both))).build());
        this.I = this.e.add((Setting)((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)new BoolSetting.Builder().name(b_0.a("\u5257\u604a\u7b5c\u8363\u5694\u6e52\u67b3", 96))).description(b_0.a("\u6eb8\u6759\u52bd\u60a0\u7bb6\u760e\u59ad\u817e\u6f4a\u6db1\u8389\u567e", 138))).defaultValue(true)).build());
        this.J = this.e.add((Setting)((ColorSetting.Builder)((ColorSetting.Builder)((ColorSetting.Builder)new ColorSetting.Builder().name(b_0.a("\u52f7\u60ea\u7bfc\u83c3\u5634\u4f67\u97a2\u985c\u82b2", 192))).description(b_0.a("\u5247\u605a\u7b4c\u6fb0\u6d4b\u8373\u5684\u76f4\u98ec\u8202", 112))).defaultValue(new SettingColor(5, 178, 251, 30)).visible(() -> (Boolean)this.I.get() != false && (this.B.get() == ShapeMode.Sides || this.B.get() == ShapeMode.Both))).build());
        this.K = this.e.add((Setting)((ColorSetting.Builder)((ColorSetting.Builder)((ColorSetting.Builder)new ColorSetting.Builder().name(b_0.a("\u52c2\u60df\u7bc9\u83f6\u5601\u7e4a\u6794\u9869\u8287", 245))).description(b_0.a("\u52aa\u60b7\u7ba1\u6f5d\u6da6\u839e\u5669\u7619\u9801\u82ef", 157))).defaultValue(new SettingColor(5, 178, 251, 155)).visible(() -> (Boolean)this.I.get() != false && (this.B.get() == ShapeMode.Lines || this.B.get() == ShapeMode.Both))).build());
        this.L = this.e.add((Setting)((ColorSetting.Builder)((ColorSetting.Builder)((ColorSetting.Builder)new ColorSetting.Builder().name(b_0.a("\u8bec\u7085\u520e\u6013\u7b05\u833a\u56cd\u4f9e\u975b\u98a5\u824b", 57))).description(b_0.a("\u8b9a\u70f3\u5278\u6065\u7b73\u6f8f\u6d74\u834c\u56bb\u76cb\u98d3\u823d", 79))).defaultValue(new SettingColor(150, 178, 251, 30)).visible(() -> (Boolean)this.h.get() != false && (Boolean)this.I.get() != false && (this.B.get() == ShapeMode.Sides || this.B.get() == ShapeMode.Both))).build());
        this.M = this.e.add((Setting)((ColorSetting.Builder)((ColorSetting.Builder)((ColorSetting.Builder)new ColorSetting.Builder().name(b_0.a("\u8b29\u7040\u52cb\u60d6\u7bc0\u83ff\u5608\u7e43\u679d\u9860\u828e", 252))).description(b_0.a("\u8b4a\u7023\u52a8\u60b5\u7ba3\u6f5f\u6da4\u839c\u566b\u761b\u9803\u82ed", 159))).defaultValue(new SettingColor(150, 178, 251, 155)).visible(() -> (Boolean)this.h.get() != false && (Boolean)this.I.get() != false && (this.B.get() == ShapeMode.Lines || this.B.get() == ShapeMode.Both))).build());
        this.N = this.g.add((Setting)((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)new BoolSetting.Builder().name(b_0.a("\u54cd\u75ca\u4faf\u7f8c\u8b52\u5fb7", 226))).description(b_0.a("\u5ce4\u6822\u6da9\u52d2\u7666\u52d5\u60c8\u7bde\u4faf\u7f8c\u8b52\u5fb7\u52d2\u00c2\u0081\u0091\u0094\u00c2\u6565\u4e14\u4e07\u5328\u67ce\u8b5c\u7f8c\u833e\u53b7\u7666\u888a\u68de\u4ecf", 226))).defaultValue(false)).build());
        this.R = Collections.synchronizedSet(new HashSet());
        this.S = Collections.synchronizedSet(new HashSet());
        this.T = Collections.synchronizedSet(new HashSet());
        this.U = Collections.synchronizedSet(new HashSet());
        this.V = Collections.synchronizedSet(new HashSet());
        this.W = null;
        this.X = new ArrayList<c>();
        this.Y = new HashSet<BlockPos>();
    }

    public void onActivate() {
        this.g();
        this.c();
    }

    @EventHandler
    private void onPreTick(TickEvent.Pre pre) {
        if (this.mc.level == null || this.mc.player == null) {
            return;
        }
        Set<LevelChunk> set = this.a();
        for (LevelChunk class_28182 : set) {
            for (BlockEntity class_25862 : new ArrayList<BlockEntity>(class_28182.getBlockEntities().values())) {
                if (class_25862 instanceof SpawnerBlockEntity) {
                    SpawnerBlockEntity class_26362 = (SpawnerBlockEntity)class_25862;
                    this.a(class_28182, class_26362);
                    continue;
                }
                if (!(class_25862 instanceof TrialSpawnerBlockEntity)) continue;
                TrialSpawnerBlockEntity class_89612 = (TrialSpawnerBlockEntity)class_25862;
                this.a(class_89612);
            }
        }
        if (((Boolean)this.A.get()).booleanValue()) {
            this.W = this.b();
        }
        if (((Boolean)this.y.get()).booleanValue()) {
            this.a(set);
        }
    }

    private EntityType<?> a(BaseSpawner class_19172) {
        Tag class_25202;
        SpawnData class_19522 = class_19172.nextSpawnData;
        if (class_19522 == null) {
            return null;
        }
        CompoundTag class_24872 = class_19522.getEntityToSpawn();
        Tag class_25203 = class_25202 = class_24872 == null ? null : class_24872.get(b_0.a("\u009f\u0092", 246));
        if (class_25202 == null) {
            return null;
        }
        return class_25202.asString()
                .map(Identifier::tryParse)
                .map(BuiltInRegistries.ENTITY_TYPE::getValue)
                .orElse(null);
    }

    private String a(p p2, EntityType<?> class_12992, BlockPos class_23382) {
        return switch (p2) {
            default -> throw new MatchException(null, null);
            case com.xiaohe66.mc.meteor.lotus.p.a -> {
                if (class_12992 == EntityTypes.SPIDER && this.mc.level.getBlockState(class_23382.below()).is(Blocks.BIRCH_PLANKS) && ((Boolean)this.m.get()).booleanValue()) {
                    yield b_0.a("\u67cc\u576b\u5ec7\u90e3", 91);
                }
                if (((Boolean)this.j.get()).booleanValue()) {
                    yield p2.a();
                }
                yield null;
            }
            case com.xiaohe66.mc.meteor.lotus.p.b -> {
                if (((Boolean)this.k.get()).booleanValue()) {
                    yield p2.a();
                }
                yield "";
            }
            case com.xiaohe66.mc.meteor.lotus.p.c -> {
                if (((Boolean)this.o.get()).booleanValue()) {
                    yield p2.a();
                }
                yield "";
            }
            case com.xiaohe66.mc.meteor.lotus.p.d -> {
                if (((Boolean)this.n.get()).booleanValue()) {
                    yield p2.a();
                }
                yield "";
            }
            case com.xiaohe66.mc.meteor.lotus.p.e -> {
                if (((Boolean)this.l.get()).booleanValue()) {
                    yield p2.a();
                }
                yield "";
            }
            case com.xiaohe66.mc.meteor.lotus.p.f -> "";
        };
    }

    private Set<LevelChunk> a() {
        HashSet<LevelChunk> hashSet = new HashSet<LevelChunk>();
        ChunkIterator chunkIterator = new ChunkIterator(false);
        while (chunkIterator.hasNext()) {
            ChunkAccess class_27912 = chunkIterator.next();
            if (!(class_27912 instanceof LevelChunk)) continue;
            LevelChunk class_28182 = (LevelChunk)class_27912;
            hashSet.add(class_28182);
        }
        return hashSet;
    }

    private boolean a(BlockPos class_23382) {
        return this.S.contains(class_23382) || this.T.contains(class_23382) || this.U.contains(class_23382) || this.V.contains(class_23382);
    }

    private void a(LevelChunk class_28182, SpawnerBlockEntity class_26362) {
        BlockPos class_23382 = class_26362.getBlockPos();
        if (this.a(class_23382)) {
            return;
        }
        BaseSpawner class_19172 = class_26362.getSpawner();
        EntityType<?> class_12992 = this.a(class_19172);
        p p2 = class_12992 == null ? null : Z.getOrDefault(class_12992, com.xiaohe66.mc.meteor.lotus.p.f);
        boolean bl2 = false;
        if (((Boolean)this.t.get()).booleanValue() && (class_19172.spawnDelay == 20 || class_19172.spawnDelay == 0)) {
            if (p2 != null && p2.b() != null && !this.R.contains(class_23382) && !this.a(class_28182, class_23382) && this.a(class_23382, p2.b())) {
                bl2 = this.b(p2, class_12992, class_23382);
            }
            this.R.add(class_23382);
        } else if (class_19172.spawnDelay != 20) {
            if (this.mc.level.dimension() == Level.NETHER && class_19172.spawnDelay == 0) {
                return;
            }
            bl2 = this.b(p2 == null ? com.xiaohe66.mc.meteor.lotus.p.f : p2, class_12992, class_23382);
        }
        if (bl2) {
            this.b(class_23382);
        }
    }

    private void a(TrialSpawnerBlockEntity class_89612) {
        if (!((Boolean)this.h.get()).booleanValue()) {
            return;
        }
        BlockPos class_23382 = class_89612.getBlockPos();
        if (this.a(class_23382)) {
            return;
        }
        if (class_89612.getState() == TrialSpawnerState.WAITING_FOR_PLAYERS) {
            return;
        }
        if (((Boolean)this.p.get()).booleanValue()) {
            if (((Boolean)this.q.get()).booleanValue()) {
                this.info("\u00a7cASD\u00a7r | \u68c0\u6d4b\u5230\u6fc0\u6d3b\u7684\u00a7c\u8bd5\u70bc\u00a7r\u5237\u602a\u7b3c\uff01\u5750\u6807: " + class_23382.toShortString(), new Object[0]);
            } else {
                this.info(b_0.a("\u00bcxZH_\u00bci;g;\u68db\u6d50\u522b\u6fdb\u6d20\u769f\u00bcx\u8bce\u70a7\u00bci\u522c\u6031\u7b27\uff1a", 27), new Object[0]);
            }
        }
        this.T.add(class_23382);
        boolean bl2 = this.a(class_23382, 14);
        if (!bl2 && ((Boolean)this.x.get()).booleanValue()) {
            this.V.add(class_23382);
        }
        this.a(bl2);
        if (((Boolean)this.N.get()).booleanValue()) {
            this.e(class_23382);
        }
    }

    private boolean b(p p2, EntityType<?> class_12992, BlockPos class_23382) {
        if (!((Boolean)this.p.get()).booleanValue()) {
            return false;
        }
        String string = this.a(p2, class_12992, class_23382);
        boolean bl2 = false;
        if (string != null) {
            Object object;
            this.S.add(class_23382);
            Object object2 = object = string.isEmpty() ? b_0.a("\u52f7\u60ea\u7bfc", 192) : "\u00a7c" + string + "\u00a7r\u5237\u602a\u7b3c";
            if (((Boolean)this.q.get()).booleanValue()) {
                this.info("\u00a7cASD\u00a7r | \u68c0\u6d4b\u5230\u6fc0\u6d3b\u7684" + (String)object + "\uff01\u5750\u6807: " + class_23382.toShortString(), new Object[0]);
            } else {
                this.info("\u00a7cASD\u00a7r | \u68c0\u6d4b\u5230\u6fc0\u6d3b\u7684" + (String)object + "\uff01", new Object[0]);
            }
            bl2 = true;
        }
        if (((Boolean)this.N.get()).booleanValue()) {
            this.e(class_23382);
        }
        return bl2;
    }

    private void b(BlockPos class_23382) {
        boolean bl2;
        if (((Boolean)this.w.get()).booleanValue()) {
            this.c(class_23382);
        }
        if (!(bl2 = this.a(class_23382, 16)) && ((Boolean)this.x.get()).booleanValue()) {
            this.V.add(class_23382);
        }
        this.a(bl2);
    }

    private void a(boolean bl2) {
        if (((Boolean)this.p.get()).booleanValue() && ((Boolean)this.r.get()).booleanValue() && (bl2 || !((Boolean)this.s.get()).booleanValue())) {
            this.error(b_0.a("\u5294\u6089\u7b9f\u96e7\u8f72\u7627\u500b\u72ca\u5b1a\u56cb\u4e8e\u534c\u805e\u856c\u67aa\u72ca\u5462\uffa2", 163), new Object[0]);
        }
    }

    private void c(BlockPos class_23382) {
        int n2 = (Integer)this.a.get();
        for (BlockPos class_23383 : BlockPos.betweenClosed((BlockPos)class_23382.offset(-n2, -n2, -n2), (BlockPos)class_23382.offset(n2, n2, n2))) {
            if (!Q.contains(this.mc.level.getBlockState(class_23383).getBlock())) continue;
            this.U.add(class_23382);
            if (((Boolean)this.p.get()).booleanValue()) {
                this.warning(b_0.a("\u8bec\u523e\u6023\u7b35\u964d\u8fd8\u6700\u7062\u6283\u621f\u517f\u4edf\u53d8\u5140\u65b0\u575e\uff08", 9), new Object[0]);
            }
            return;
        }
    }

    private boolean a(BlockPos class_23382, j j2) {
        boolean bl2 = false;
        boolean bl3 = false;
        BlockPos class_23383 = class_23382.offset(j2.b(), j2.c(), j2.d());
        BlockPos class_23384 = class_23382.offset(j2.e(), j2.f(), j2.g());
        for (BlockPos class_23385 : BlockPos.betweenClosed((BlockPos)class_23383, (BlockPos)class_23384)) {
            Block class_22482 = this.mc.level.getBlockState(class_23385).getBlock();
            if (class_22482 == Blocks.AIR) {
                bl2 = true;
            } else if (class_22482 == Blocks.CAVE_AIR) {
                bl3 = true;
            }
            if (!bl2 || !bl3) continue;
            return true;
        }
        return false;
    }

    private boolean a(LevelChunk class_28182, BlockPos class_23382) {
        if (!((Boolean)this.u.get()).booleanValue()) {
            return false;
        }
        if (!this.a(class_28182, Math.min(class_28182.getSections().length, 20))) {
            return false;
        }
        for (BlockPos class_23383 : BlockPos.betweenClosed((BlockPos)class_23382.offset(-5, -5, -5), (BlockPos)class_23382.offset(5, 5, 5))) {
            if (!P.contains(this.mc.level.getBlockState(class_23383).getBlock())) continue;
            return true;
        }
        return false;
    }

    private boolean a(LevelChunk class_28182, int n2) {
        LevelChunkSection[] class_2826Array = class_28182.getSections();
        for (int i2 = 0; i2 < n2; ++i2) {
            LevelChunkSection class_28262 = class_2826Array[i2];
            if (class_28262.hasOnlyAir()) continue;
            Palette class_28372p = null;
            try {
                java.lang.reflect.Field fD = class_28262.getStates()
                        .getClass().getDeclaredField("data");
                fD.setAccessible(true);
                Object dat = fD.get(class_28262.getStates());
                java.lang.reflect.Field fP = dat.getClass()
                        .getDeclaredField("palette");
                fP.setAccessible(true);
                class_28372p = (Palette)fP.get(dat);
            } catch (Exception ignored) {
            }
            if (class_28372p == null) continue;
            for (int i3 = 0; i3 < class_28372p.getSize(); ++i3) {
                if (!P.contains(((BlockState)class_28372p.valueFor(i3)).getBlock())) continue;
                return true;
            }
        }
        return false;
    }

    private boolean a(BlockPos class_23382, int n2) {
        for (BlockPos class_23383 : BlockPos.betweenClosed((BlockPos)class_23382.offset(-n2, -n2, -n2), (BlockPos)class_23382.offset(n2, n2, n2))) {
            if (((List)this.v.get()).contains(this.mc.level.getBlockState(class_23383).getBlock())) {
                return true;
            }
            AABB class_2383 = new AABB(class_23383);
            List<MinecartChest> list = this.mc.level.getEntitiesOfClass(MinecartChest.class, class_2383, class_16942 -> true);
            if (list.isEmpty()) continue;
            return true;
        }
        return false;
    }

    private BlockPos b() {
        try {
            HashSet<BlockPos> hashSet = new HashSet<BlockPos>();
            hashSet.addAll(this.S);
            hashSet.addAll(this.U);
            hashSet.addAll(this.T);
            BlockPos class_23382 = null;
            double d2 = Double.MAX_VALUE;
            for (BlockPos class_23383 : hashSet) {
                double d3;
                double d4 = class_23383.getX() - this.mc.player.getBlockX();
                double d5 = d4 * d4 + (d3 = (double)(class_23383.getZ() - this.mc.player.getBlockZ())) * d3;
                if (!(d5 < d2)) continue;
                d2 = d5;
                class_23382 = class_23383;
            }
            return class_23382;
        }
        catch (Exception exception) {
            return null;
        }
    }

    @EventHandler
    private void onRender(Render3DEvent render3DEvent) {
        if (this.mc.player == null) {
            return;
        }
        if (((SettingColor)this.C.get()).a <= 5 && ((SettingColor)this.D.get()).a <= 5 && ((SettingColor)this.J.get()).a <= 5 && ((SettingColor)this.K.get()).a <= 5) {
            return;
        }
        this.a(render3DEvent, this.S, 16, true, (SettingColor)this.C.get(), (SettingColor)this.D.get(), (SettingColor)this.J.get(), (SettingColor)this.K.get());
        this.a(render3DEvent, this.T, 14, (Boolean)this.h.get(), (SettingColor)this.E.get(), (SettingColor)this.F.get(), (SettingColor)this.L.get(), (SettingColor)this.M.get());
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private void a(Render3DEvent render3DEvent, Set<BlockPos> set, int n2, boolean bl2, SettingColor settingColor, SettingColor settingColor2, SettingColor settingColor3, SettingColor settingColor4) {
        Set<BlockPos> set2 = set;
        synchronized (set2) {
            for (BlockPos class_23382 : set) {
                boolean bl3;
                boolean bl4;
                if (!this.d(class_23382)) continue;
                boolean bl5 = bl4 = (Boolean)this.I.get() != false && bl2 && ((Boolean)this.x.get() == false || !this.V.contains(class_23382));
                if (bl4) {
                    AABB class_2383 = new AABB((double)(class_23382.getX() - n2), (double)(class_23382.getY() - n2), (double)(class_23382.getZ() - n2), (double)(class_23382.getX() + n2 + 1), (double)(class_23382.getY() + n2 + 1), (double)(class_23382.getZ() + n2 + 1));
                    render3DEvent.renderer.box(class_2383.minX, class_2383.minY, class_2383.minZ, class_2383.maxX, class_2383.maxY, class_2383.maxZ, (Color)settingColor3, (Color)settingColor4, (ShapeMode)this.B.get(), 0);
                }
                SettingColor settingColor5 = (bl3 = this.U.contains(class_23382)) ? (SettingColor)(Color)this.G.get() : settingColor;
                SettingColor settingColor6 = bl3 ? (SettingColor)(Color)this.H.get() : settingColor2;
                this.a(render3DEvent, new AABB(class_23382), (Color)settingColor5, (Color)settingColor6);
            }
        }
        if (((Boolean)this.A.get()).booleanValue() && this.W != null) {
            this.a(render3DEvent, (Color)settingColor, (Color)settingColor2);
        }
    }

    private void a(Render3DEvent render3DEvent, AABB class_2383, Color color, Color color2) {
        if (((Boolean)this.z.get()).booleanValue() && !((Boolean)this.A.get()).booleanValue()) {
            this.a(render3DEvent, class_2383, color2);
        }
        render3DEvent.renderer.box(class_2383.minX, class_2383.minY, class_2383.minZ, class_2383.maxX, class_2383.maxY, class_2383.maxZ, color, O, (ShapeMode)this.B.get(), 0);
    }

    private void a(Render3DEvent render3DEvent, Color color, Color color2) {
        AABB class_2383 = new AABB((double)this.W.getX(), (double)this.W.getY(), (double)this.W.getZ(), (double)this.W.getX(), (double)this.W.getY(), (double)this.W.getZ());
        if (((Boolean)this.z.get()).booleanValue()) {
            this.a(render3DEvent, class_2383, color2);
        }
        render3DEvent.renderer.box(class_2383.minX, class_2383.minY, class_2383.minZ, class_2383.maxX, class_2383.maxY, class_2383.maxZ, color, O, ShapeMode.Sides, 0);
    }

    private void a(Render3DEvent render3DEvent, AABB class_2383, Color color) {
        render3DEvent.renderer.line(RenderUtils.center.x, RenderUtils.center.y, RenderUtils.center.z, class_2383.minX + 0.5, (class_2383.minY + class_2383.maxY) / 2.0, class_2383.minZ + 0.5, color);
    }

    private void a(Set<LevelChunk> set) {
        this.R.removeIf(class_23382 -> this.a((BlockPos)class_23382, set));
        this.S.removeIf(class_23382 -> this.a((BlockPos)class_23382, set));
        this.U.removeIf(class_23382 -> this.a((BlockPos)class_23382, set));
        this.T.removeIf(class_23382 -> this.a((BlockPos)class_23382, set));
        this.V.removeIf(class_23382 -> this.a((BlockPos)class_23382, set));
    }

    private boolean a(BlockPos class_23382, Set<LevelChunk> set) {
        assert (this.mc.level != null);
        return !set.contains(this.mc.level.getChunk(class_23382));
    }

    private boolean d(BlockPos class_23382) {
        BlockPos class_23383 = new BlockPos(this.mc.player.getBlockX(), class_23382.getY(), this.mc.player.getBlockZ());
        return class_23383.closerThan((Vec3i)class_23382, (double)((Integer)this.b.get() * 16));
    }

    public WWidget getWidget(GuiTheme guiTheme) {
        this.X.sort(Comparator.comparingInt(c2 -> c2.b));
        WVerticalList wVerticalList = guiTheme.verticalList();
        WButton wButton = (WButton)wVerticalList.add((WWidget)guiTheme.button(b_0.a("\u6e00\u9661\u5df7\u8bb5\u5f50\u7681\u5755\u6802", 5))).widget();
        WTable wTable = new WTable();
        if (!this.X.isEmpty()) {
            wVerticalList.add((WWidget)wTable);
        }
        wButton.action = () -> {
            this.X.clear();
            this.Y.clear();
            wTable.clear();
            this.e();
            this.d();
        };
        this.a(guiTheme, wTable);
        return wVerticalList;
    }

    private void a(GuiTheme guiTheme, WTable wTable) {
        ArrayList<c> arrayList = new ArrayList<c>();
        for (c c2 : this.X) {
            if (arrayList.contains(c2)) continue;
            arrayList.add(c2);
            wTable.add((WWidget)guiTheme.label("\u5750\u6807: " + c2.a + ", " + c2.b + ", " + c2.c));
            WButton wButton = (WButton)wTable.add((WWidget)guiTheme.button(b_0.a("\u527f\u5fb2", 50))).widget();
            wButton.action = () -> PathManagers.get().moveTo(new BlockPos(c2.a, c2.b, c2.c), true);
            WMinus wMinus = (WMinus)wTable.add((WWidget)guiTheme.minus()).widget();
            wMinus.action = () -> {
                this.X.remove(c2);
                this.Y.remove(new BlockPos(c2.a, c2.b, c2.c));
                wTable.clear();
                this.a(guiTheme, wTable);
                this.e();
                this.d();
            };
            wTable.row();
        }
    }

    private void c() {
        c c2;
        String[] stringArray;
        Object object;
        BufferedReader bufferedReader;
        Path path = this.f().resolve("spawners.json");
        boolean bl2 = false;
        if (Files.exists(path, new LinkOption[0])) {
            try {
                bufferedReader = Files.newBufferedReader(path, StandardCharsets.UTF_8);
                try {
                    object = (List)ai.a.fromJson((Reader)bufferedReader, new s_0(this).getType());
                    if (object != null) {
                        this.X.addAll((Collection<c>)object);
                        Iterator<c> stringArrayc = ((List<c>)object).iterator();
                        while (stringArrayc.hasNext()) {
                            c2 = stringArrayc.next();
                            this.Y.add(new BlockPos(c2.a, c2.b, c2.c));
                        }
                        bl2 = true;
                    }
                }
                finally {
                    if (bufferedReader != null) {
                        bufferedReader.close();
                    }
                }
            }
            catch (Exception exception) {
                // empty catch block
            }
        }
        if (!bl2 && Files.exists(path = this.f().resolve("spawners.csv"), new LinkOption[0])) {
            try {
                bufferedReader = Files.newBufferedReader(path, StandardCharsets.UTF_8);
                try {
                    bufferedReader.readLine();
                    while ((object = bufferedReader.readLine()) != null) {
                        stringArray = ((String)object).split(",");
                        c2 = new c(Integer.parseInt(stringArray[0]), Integer.parseInt(stringArray[1]), Integer.parseInt(stringArray[2]));
                        this.X.add(c2);
                        this.Y.add(new BlockPos(c2.a, c2.b, c2.c));
                    }
                }
                finally {
                    if (bufferedReader != null) {
                        bufferedReader.close();
                    }
                }
            }
            catch (Exception exception) {
                // empty catch block
            }
        }
    }

    private void e(BlockPos class_23382) {
        if (!this.Y.contains(class_23382)) {
            this.Y.add(class_23382);
            this.X.add(new c(class_23382.getX(), class_23382.getY(), class_23382.getZ()));
            this.e();
            this.d();
        }
    }

    private void d() {
        try {
            Path path = this.f().resolve("spawners.csv");
            Files.createDirectories(path.getParent(), new FileAttribute[0]);
            try (BufferedWriter bufferedWriter = Files.newBufferedWriter(path, StandardCharsets.UTF_8, new OpenOption[0]);){
                bufferedWriter.write(b_0.a("\u0010d\u0011d\u0012B", 72));
                for (c c2 : this.X) {
                    c2.a(bufferedWriter);
                }
            }
        }
        catch (Exception exception) {
            // empty catch block
        }
    }

    private void e() {
        try {
            Path path = this.f().resolve("spawners.json");
            Files.createDirectories(path.getParent(), new FileAttribute[0]);
            try (BufferedWriter bufferedWriter = Files.newBufferedWriter(path, StandardCharsets.UTF_8, new OpenOption[0]);){
                ai.a.toJson(this.X, (Appendable)bufferedWriter);
            }
        }
        catch (Exception exception) {
            // empty catch block
        }
    }

    private Path f() {
        return bh.e.resolve(b_0.a("\u009f\u009c\u008d\u009b\u0082\u0089\u009e", 236)).resolve(r_0.a(bq.b())).resolve(r_0.a(bq.a()));
    }

    private static String a(String string) {
        return string.replaceAll("[\\\\/:*?\"<>|]", "_");
    }

    public void onDeactivate() {
        this.g();
    }

    @EventHandler
    private void onScreenOpen(OpenScreenEvent openScreenEvent) {
        if (openScreenEvent.screen instanceof DisconnectedScreen || openScreenEvent.screen instanceof LevelLoadingScreen) {
            this.g();
        }
    }

    @EventHandler
    private void onGameLeft(GameLeftEvent gameLeftEvent) {
        this.g();
    }

    private void g() {
        this.R.clear();
        this.S.clear();
        this.U.clear();
        this.V.clear();
        this.T.clear();
        this.W = null;
    }

    static {
        for (p p2 : com.xiaohe66.mc.meteor.lotus.p.values()) {
            for (EntityType<?> class_12992 : p2.c()) {
                Z.put(class_12992, p2);
            }
        }
    }
}

