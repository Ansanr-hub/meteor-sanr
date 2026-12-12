/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import com.xiaohe66.mc.meteor.lotus.af;
import com.xiaohe66.mc.meteor.lotus.as_0;
import com.xiaohe66.mc.meteor.lotus.at_0;
import com.xiaohe66.mc.meteor.lotus.aw_0;
import com.xiaohe66.mc.meteor.lotus.b_0;
import com.xiaohe66.mc.meteor.lotus.bj;
import com.xiaohe66.mc.meteor.lotus.bl;
import com.xiaohe66.mc.meteor.lotus.bn;
import com.xiaohe66.mc.meteor.lotus.bp;
import fi.dy.masa.litematica.data.DataManager;
import fi.dy.masa.litematica.world.SchematicWorldHandler;
import fi.dy.masa.litematica.world.WorldSchematic;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.renderer.ShapeMode;
import meteordevelopment.meteorclient.settings.BlockListSetting;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.ColorSetting;
import meteordevelopment.meteorclient.settings.DoubleSetting;
import meteordevelopment.meteorclient.settings.EnumSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.meteorclient.utils.world.BlockUtils;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.block.state.properties.SlabType;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class aq
extends af {
    private static final Logger a = LoggerFactory.getLogger(aq.class);
    public final SettingGroup b;
    public final SettingGroup c;
    public final SettingGroup d;
    public final SettingGroup e;
    public final Setting<Double> f;
    public final Setting<Integer> g;
    public final Setting<List<Block>> h;
    public final Setting<Integer> i;
    public final Setting<Integer> l;
    public final Setting<at_0> m;
    public final Setting<as_0> n;
    public final Setting<List<Block>> o;
    public final Setting<Boolean> p;
    public final Setting<List<Block>> q;
    public final Setting<Boolean> r;
    public final Setting<Integer> s;
    public final Setting<SettingColor> t;
    public final List<Tuple<Integer, BlockPos>> u;
    public final Map<BlockPos, Integer> v;
    public final List<aw_0> w;
    public int x;
    public WorldSchematic y;
    public Supplier<List<BlockPos>> z;

    public aq() {
        super(b_0.a("9\u622b\u5308\u6742", 120), "3c\u4e13\u7528\u3002\u6295\u5f71\u6253\u5370\u3001\u5e73\u53f0\u6253\u5370\u3001\u9632\u5237\u602a\u3002\u4f7f\u7528\u524d\u8bf7\u4f7f\u7528Via\u8de8\u7248\u672c\u52301.20.6\u4ee5\u4e0b", 0);
        this.b = this.settings.getDefaultGroup();
        this.c = this.settings.createGroup(b_0.a("\u5e86\u5305\u62a6\u5385", 245));
        this.d = this.settings.createGroup(b_0.a("\u9666\u5263\u607e", 84));
        this.e = this.settings.createGroup(b_0.a("\u6edc\u673d", 238));
        this.f = this.b.add((Setting)((DoubleSetting.Builder)((DoubleSetting.Builder)new DoubleSetting.Builder().name(b_0.a("\u6573\u7f23\u834e\u56b9e\u6871d", 77))).description(b_0.a("\u65ed\u7fbd\u83d0\u5627\u00fb\u68ef\u00fa", 211))).defaultValue(4.1).min(1.0).sliderMin(1.0).max(6.0).sliderMax(6.0).build());
        this.g = this.b.add((Setting)((IntSetting.Builder)((IntSetting.Builder)((IntSetting.Builder)new IntSetting.Builder().name(b_0.a("\u62f2\u53d1\u65d1\u916e\u0089\u6b6e\u00d5\u00c8\u00c2\u00ca\u0088", 161))).description(b_0.a("\u62f1\u53d2\u65d2\u916d\u008a\u6b6d\u00d6\u00cb\u00c1\u00c9\u008b", 162))).defaultValue(1)).min(1).sliderMax(16).build());
        this.h = this.b.add((Setting)((BlockListSetting.Builder)((BlockListSetting.Builder)new BlockListSetting.Builder().name(b_0.a("\u9ece\u5412\u534a", 31))).description(b_0.a("\u4e33\u517f\u8b86\u6500\u7f50\u76ba\u6587\u5769", 62))).build());
        this.i = this.b.add((Setting)((IntSetting.Builder)((IntSetting.Builder)((IntSetting.Builder)new IntSetting.Builder().name(b_0.a("\u6512\u7f42\u8da9\u65da", 44))).description(b_0.a("\u54fc\u4ef0\u4fbd\u7f9e\u59c1\u8dd5\u54fe\u5147\u5384\u00d0\u0084\u0099\u0093\u009b", 240))).defaultValue(20)).min(0).sliderMax(100).build());
        this.l = this.b.add((Setting)((IntSetting.Builder)((IntSetting.Builder)((IntSetting.Builder)new IntSetting.Builder().name(b_0.a("\u971a\u6859\u9af4\u4e72\u9628P\u6bb7\f\u0011\u001b\u0013Q", 120))).description(b_0.a("\u6bb5\u000e\u0013\u0019\u0011\u8fa1\u8836\u5c7e\u7ec5\u9718\u685b\u9af6\u76fe\u677a\u595d\u6b5b\u650a\u3078\u5c7e\u7ec5\u685b\u9af6\u5f7a\u957a\u595dVZ\u962a\u524c\u5474\u5395\u9648\u6b18\u6211\u63b5\u595d\u91b5\u4e77\u5395\u8fc4\u4f37\u7f14\u658c\u63f3\u5e5dAZ\u8c79\u4f34\u5395\u51b5\u5c6b\u531b\u9805VZ\u4f3c\u6229\u530a\u54b7\u5eee\u4f60\u53a2\u6118", 122))).defaultValue(16)).min(1).sliderMax(64).build());
        this.m = this.b.add((Setting)((EnumSetting.Builder)((EnumSetting.Builder)((EnumSetting.Builder)new EnumSetting.Builder().name(b_0.a("\u4f8e\u51de\u62c5\u53e6", 150))).description(b_0.a("\u62df\u53fc\u7608\u4f94\u51c4\u7e2b", 140))).defaultValue(at_0.b)).build());
        this.n = this.b.add((Setting)((EnumSetting.Builder)((EnumSetting.Builder)((EnumSetting.Builder)new EnumSetting.Builder().name(b_0.a("\u624c\u536f\u6a3e\u5f10", 31))).description(b_0.a("\u62d9\u53fa\u6aab\u5f85", 138))).defaultValue(as_0.a)).build());
        this.o = this.c.add((Setting)((BlockListSetting.Builder)((BlockListSetting.Builder)((BlockListSetting.Builder)new BlockListSetting.Builder().name(b_0.a("\u5e1e\u539d\u65d4\u573a", 109))).description(b_0.a("\u64ba\u5e6d\u5ee4\u5367\u6561\u4fe8\u75bf\u7613\u652e\u57c0", 151))).defaultValue(new Block[]{Blocks.STONE_BRICKS, Blocks.STONE_BRICK_SLAB, Blocks.SMOOTH_STONE, Blocks.SMOOTH_STONE_SLAB}).visible(() -> this.n.get() == as_0.b)).build());
        this.p = this.c.add((Setting)((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)new BoolSetting.Builder().name(b_0.a("\u6624\u542d\u4e01\u5341\u781d", 11))).description(b_0.a("\u5706\u627d\u535e\u5364\u7838\u65d8\u0002\u000e\u627d\u535e\u4e24\u5364\u7838\u8ff6\u6601\u4e25\u5364\u7838", 46))).defaultValue(true)).visible(() -> this.n.get() == as_0.b)).build());
        this.q = this.d.add((Setting)((BlockListSetting.Builder)((BlockListSetting.Builder)((BlockListSetting.Builder)new BlockListSetting.Builder().name(b_0.a("\u968c\u5289\u6094\u6507\u57e9", 190))).description(b_0.a("\u57ae\u50dc\u96b4\u52b1\u60ac\u6570\u4ff9\u75ae\u7602\u653f\u57d1", 134))).defaultValue(new Block[]{Blocks.ACTIVATOR_RAIL, Blocks.COBBLESTONE_SLAB, Blocks.DETECTOR_RAIL, Blocks.POWERED_RAIL, Blocks.RAIL, Blocks.STONE_BRICK_SLAB, Blocks.SMOOTH_STONE_SLAB}).visible(() -> this.n.get() == as_0.c)).build());
        this.r = this.d.add((Setting)((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)new BoolSetting.Builder().name(b_0.a("\u9672\u77ae\u5c4f\u755f\u7229", 64))).description("\u5bf9\u4ec5\u67091\u683c\u51c0\u7a7a\u7684\u4f4d\u7f6e(\u8718\u86db/\u6d1e\u7a74\u8718\u86db/\u8839\u866b/\u672b\u5f71\u87a8)\u4e5f\u653e\u7f6e\u9632\u5237\u602a\u65b9\u5757")).defaultValue(false)).visible(() -> this.n.get() == as_0.c)).build());
        this.s = this.e.add((Setting)((IntSetting.Builder)((IntSetting.Builder)((IntSetting.Builder)new IntSetting.Builder().name(b_0.a("\u6e96\u6777\u6d45\u515e\u6552\u9550\u008c\u00d0\u00cd\u00c7\u00cf\u008d", 164))).description(b_0.a("\u6e6c\u678d\u6dbf\u51a4\u65a8\u95aa", 94))).defaultValue(5)).sliderRange(1, 20).build());
        this.t = this.e.add((Setting)((ColorSetting.Builder)((ColorSetting.Builder)new ColorSetting.Builder().name(b_0.a("\u6e6c\u678d\u98c2\u822c", 94))).description(b_0.a("\u6e07\u67e6\u98a9\u8247", 53))).defaultValue(new SettingColor(95, 190, 255)).build());
        this.u = new ArrayList<Tuple<Integer, BlockPos>>();
        this.v = new HashMap<BlockPos, Integer>();
        this.w = new ArrayList<aw_0>();
        this.x = 0;
    }

    public void onActivate() {
        if (this.n.get() == as_0.a) {
            this.y = SchematicWorldHandler.getSchematicWorld();
            if (this.y == null) {
                this.warning(b_0.a("\u672f\u52a5\u8f78\u6290\u5f74", 5), new Object[0]);
                this.toggle();
            }
        }
    }

    @EventHandler
    private void onTickPost(TickEvent.Post post) {
        if (!this.h()) {
            this.toggle();
            return;
        }
        this.u.forEach(class_35452 -> class_35452.setA((Integer)class_35452.getA() - 1));
        this.u.removeIf(class_35452 -> (Integer)class_35452.getA() <= 0);
        this.v.replaceAll((class_23382, n2) -> n2 - 1);
        this.v.entrySet().removeIf(entry -> (Integer)entry.getValue() <= 0);
        if (!this.d()) {
            return;
        }
        try {
            List<aw_0> list;
            if (this.n.get() == as_0.a) {
                list = this.z();
            } else if (this.n.get() == as_0.b) {
                if (((List)this.o.get()).isEmpty()) {
                    this.warning(b_0.a("\u5eae\u532d\u6564\u578a\u812e\u5ccc\u90d4\u6234\u00ec\u4ef7", 221), new Object[0]);
                    this.toggle();
                    return;
                }
                list = this.x();
            } else if (this.n.get() == as_0.c) {
                if (((List)this.q.get()).isEmpty()) {
                    this.warning(b_0.a("\u969c\u5299\u6084\u6517\u57f9\u815d\u5cbf\u90a7\u6247\u009f\u4e84", 174), new Object[0]);
                    this.toggle();
                    return;
                }
                list = this.w();
            } else {
                return;
            }
            this.a(list);
            this.c();
            this.l();
        }
        catch (Exception exception) {
            a.error(b_0.a("\u00bc\u00bd\u0087\u00ba\u00b0\u00b8\u0083\u00bc\u00a0\u00a7\u00f3\u00b6\u00a1\u00a1\u00bc\u00a1", 211), (Throwable)exception);
            this.error("onTickPost error:" + exception.getMessage(), new Object[0]);
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private void c() {
        bl.c();
        try {
            for (aw_0 aw_02 : this.w) {
                BlockPos class_23382 = aw_02.a();
                BlockState class_26802 = null;
                Block class_22482 = null;
                int n2 = -1;
                for (BlockState class_26803 : aw_02.c()) {
                    class_22482 = class_26803.getBlock();
                    Item class_17922 = class_22482.asItem();
                    n2 = bl.a(class_17922);
                    if (n2 == -1) continue;
                    class_26802 = class_26803;
                    break;
                }
                if (class_26802 == null) {
                    return;
                }
                bl.a(n2);
                Collection<Property<?>> collection = class_26802.getProperties();
                if (class_22482 instanceof SlabBlock) {
                    bj.a(class_23382, class_26802);
                } else if (class_22482 instanceof StairBlock) {
                    bj.b(class_23382, class_26802);
                } else if (aw_02.e()) {
                    aq.a(aw_02, class_23382);
                } else if (bj.a(class_22482)) {
                    bj.c(class_23382, class_26802);
                } else if (collection.contains(BlockStateProperties.FACING)) {
                    aq.a(class_26802, class_22482, class_23382, (EnumProperty<Direction>)BlockStateProperties.FACING, aw_02.f());
                } else if (collection.contains(BlockStateProperties.FACING_HOPPER)) {
                    bj.d(class_23382, class_26802);
                } else if (collection.contains(BlockStateProperties.HORIZONTAL_FACING)) {
                    aq.a(class_26802, class_22482, class_23382, (EnumProperty<Direction>)BlockStateProperties.HORIZONTAL_FACING, aw_02.f());
                } else {
                    aq.a(aw_02, class_23382);
                }
                this.u.add((Tuple<Integer, BlockPos>)new Tuple((Object)((Integer)this.s.get()), (Object)class_23382));
                this.v.put(class_23382, (Integer)this.i.get());
                bl.a(n2);
                bl.e();
            }
        }
        finally {
            bl.d();
        }
        this.w.clear();
    }

    private static void a(aw_0 aw_02, BlockPos class_23382) {
        Direction class_23502 = aw_02.f();
        if (class_23502 != null) {
            bj.c(class_23382, class_23502);
        } else {
            bj.d(class_23382);
        }
    }

    private static void a(BlockState class_26802, Block class_22482, BlockPos class_23382, EnumProperty<Direction> class_27542, Direction class_23502) {
        Direction class_23503;
        Direction class_23504 = (Direction)class_26802.getValue(class_27542);
        Direction class_23505 = class_23503 = bj.d(class_22482) ? class_23504 : class_23504.getOpposite();
        if (class_23502 != null) {
            bj.a(class_23382, class_23503, class_23502);
        } else {
            bj.e(class_23382, class_23503);
        }
    }

    private void a(List<aw_0> list) {
        if (!this.w.isEmpty() || list.isEmpty()) {
            return;
        }
        int n2 = (Integer)this.l.get();
        int n3 = list.size();
        int n4 = 0;
        for (int i2 = 0; i2 < n3 && n2 > 0; ++i2) {
            aw_0 aw_02 = list.get((this.x + i2) % n3);
            ++n4;
            BlockPos class_23382 = aw_02.a();
            if (class_23382.getY() > Integer.MAX_VALUE) continue;
            BlockState class_26802 = aw_02.d();
            if (this.n.get() == as_0.c) {
                boolean bl2 = class_26802.getBlock() instanceof VegetationBlock;
                if (!class_26802.isAir() && !bl2 || ((List)this.q.get()).contains(class_26802.getBlock())) {
                    continue;
                }
            } else if (bj.b(class_26802)) continue;
            if ((Integer)this.i.get() != 0 && this.v.containsKey(class_23382) || !class_26802.canBeReplaced()) continue;
            for (BlockState class_26803 : aw_02.c()) {
                Item class_17922;
                if (class_26803 == null || class_26803.isAir()) continue;
                Block class_22482 = class_26803.getBlock();
                if (((List)this.h.get()).contains(class_22482) || !((class_17922 = class_22482.asItem()) instanceof BlockItem)) continue;
                BlockItem class_17472 = (BlockItem)class_17922;
                if (!bl.b(class_17922) || bn.a(class_23382, class_26803)) continue;
                --n2;
                Direction class_23502 = bj.a(class_23382, (Double)this.f.get(), 0.0);
                if (class_23502 == null) break;
                aw_02.a(class_23502);
                this.w.add(aw_02);
                break;
            }
            if (this.w.size() >= (Integer)this.g.get()) break;
        }
        this.x = (this.x + n4) % n3;
    }

    private List<aw_0> w() {
        List<Block> list = (List)this.q.get();
        List<BlockState> list2 = list.stream().map(Block::defaultBlockState).map(class_26802 -> class_26802.getBlock() instanceof SlabBlock ? (BlockState)class_26802.setValue((Property)SlabBlock.TYPE, (Comparable)SlabType.BOTTOM) : class_26802).toList();
        int n2 = (int)Math.ceil((Double)this.f.get());
        double d2 = (Double)this.f.get() * (Double)this.f.get();
        ArrayList<aw_0> arrayList = new ArrayList<aw_0>();
        BlockPos class_23382 = this.mc.player.blockPosition();
        for (int i2 = -n2; i2 <= n2; ++i2) {
            for (int i3 = -n2; i3 <= n2; ++i3) {
                Object object;
                int n3 = Integer.MAX_VALUE;
                for (int i4 = 1; i4 >= -n2; --i4) {
                    BlockPos class_23383 = class_23382.offset(i2, i4, i3);
                    BlockState class_26803 = this.mc.level.getBlockState(class_23383);
                    if (!bj.a(class_26803, class_23383) || !bj.b((BlockState)(object = this.mc.level.getBlockState(class_23383.below()))) || !BlockUtils.isValidSpawnBlock((BlockState)object) || !bj.e(class_23383) && !((Boolean)this.r.get()).booleanValue()) continue;
                    n3 = i4;
                    break;
                }
                if (n3 == Integer.MAX_VALUE) continue;
                BlockPos class_23384 = class_23382.offset(i2, n3, i3);
                double d3 = this.mc.player.getEyePosition().distanceToSqr(Vec3.atCenterOf((Vec3i)class_23384));
                if (d3 > d2) continue;
                object = new aw_0(class_23384, d3);
                ((aw_0)object).a(list2);
                ((aw_0)object).a(this.mc.level.getBlockState(class_23384));
                ((aw_0)object).a(true);
                arrayList.add((aw_0)object);
            }
        }
        ((at_0)((Object)this.m.get())).a(arrayList);
        return arrayList;
    }

    private List<aw_0> x() {
        ArrayList<aw_0> arrayList = new ArrayList<aw_0>();
        BlockPos class_23382 = this.y();
        Vec3 class_2432 = this.mc.player.getEyePosition();
        double d2 = (Double)this.f.get() * (Double)this.f.get();
        List<Block> list = (List<Block>)this.o.get();
        SlabType class_27712 = (Boolean)this.p.get() != false ? SlabType.TOP : SlabType.BOTTOM;
        List<BlockState> list2 = list.stream().map(Block::defaultBlockState).map(class_26802 -> class_26802.getBlock() instanceof SlabBlock ? (BlockState)class_26802.setValue((Property)SlabBlock.TYPE, (Comparable)class_27712) : class_26802).toList();
        int n2 = ((Double)this.f.get()).intValue();
        int n3 = class_23382.getX() + n2;
        for (int i2 = class_23382.getX() - n2; i2 <= n3; ++i2) {
            int n4 = class_23382.getZ() + n2;
            for (int i3 = class_23382.getZ() - n2; i3 <= n4; ++i3) {
                BlockPos class_23383 = new BlockPos(i2, class_23382.getY(), i3);
                double d3 = class_2432.distanceToSqr(Vec3.atCenterOf(class_23383));
                if (d3 > d2) continue;
                aw_0 aw_02 = new aw_0(class_23383, d3);
                BlockState class_26803 = this.mc.level.getBlockState(class_23383);
                aw_02.a(list2);
                aw_02.a(class_26803);
                aw_02.a(true);
                arrayList.add(aw_02);
            }
        }
        ((at_0)((Object)this.m.get())).a(arrayList);
        return arrayList;
    }

    private BlockPos y() {
        Vec3 class_2432 = this.mc.player.position();
        BlockPos class_23382 = this.mc.player.blockPosition();
        if (class_2432.y() - (double)class_23382.getY() >= 0.5) {
            class_23382 = class_23382.above();
        }
        for (int i2 = 0; i2 < 3; ++i2) {
            class_23382 = class_23382.below();
            Vec3 class_2433 = Vec3.atCenterOf(class_23382);
            boolean bl2 = class_2432.x() < class_2433.x();
            boolean bl3 = class_2432.z() < class_2433.z();
            ArrayList<BlockPos> arrayList = new ArrayList<BlockPos>(4);
            arrayList.add(class_23382);
            if (bl2 && bl3) {
                arrayList.add(class_23382.west());
                arrayList.add(class_23382.north().west());
                arrayList.add(class_23382.north());
            } else if (!bl2 && bl3) {
                arrayList.add(class_23382.east());
                arrayList.add(class_23382.north().east());
                arrayList.add(class_23382.north());
            } else if (bl2) {
                arrayList.add(class_23382.west());
                arrayList.add(class_23382.south().west());
                arrayList.add(class_23382.south());
            } else {
                arrayList.add(class_23382.east());
                arrayList.add(class_23382.south().east());
                arrayList.add(class_23382.south());
            }
            for (BlockPos class_23383 : arrayList) {
                BlockState class_26802 = this.mc.level.getBlockState(class_23383);
                if (!bj.b(class_26802)) continue;
                return class_23382;
            }
        }
        return this.mc.player.blockPosition().below();
    }

    private List<aw_0> z() {
        List<BlockPos> list;
        int n2 = (int)Math.ceil((Double)this.f.get());
        double d2 = (Double)this.f.get() * (Double)this.f.get();
        ArrayList<aw_0> arrayList = new ArrayList<aw_0>();
        if (this.z != null) {
            list = this.z.get();
        } else {
            int n3 = n2 * 2 + 1;
            BlockPos class_23382 = this.mc.player.blockPosition();
            list = new ArrayList<BlockPos>(n3 * n3 * n3);
            for (int i2 = -n2; i2 < n2; ++i2) {
                for (int i3 = -n2; i3 <= n2; ++i3) {
                    for (int i4 = -n2; i4 <= n2; ++i4) {
                        list.add(class_23382.offset(i3, i2, i4));
                    }
                }
            }
        }
        for (BlockPos class_23382 : list) {
            double d3;
            if (!DataManager.getRenderLayerRange().isPositionWithinRange(class_23382) || (d3 = this.mc.player.getEyePosition().distanceToSqr(Vec3.atCenterOf((Vec3i)class_23382))) > d2) continue;
            aw_0 aw_02 = new aw_0(class_23382, d3);
            BlockState class_26802 = this.y.getBlockState(class_23382);
            BlockState class_26803 = this.mc.level.getBlockState(class_23382);
            aw_02.a(Collections.singletonList(class_26802));
            aw_02.a(class_26803);
            arrayList.add(aw_02);
        }
        if (this.z == null) {
            ((at_0)((Object)this.m.get())).a(arrayList);
        }
        return arrayList;
    }

    @EventHandler
    private void onRender(Render3DEvent render3DEvent) {
        this.u.forEach(class_35452 -> {
            Color color = new Color(((SettingColor)this.t.get()).r, ((SettingColor)this.t.get()).g, ((SettingColor)this.t.get()).b, (int)((float)((Integer)class_35452.getA()).intValue() / (float)((Integer)this.s.get()).intValue() * (float)((SettingColor)this.t.get()).a));
            render3DEvent.renderer.box((BlockPos)class_35452.getB(), color, null, ShapeMode.Sides, 0);
        });
    }

    public void a() {
        if (this.n.get() != as_0.a) {
            this.n.set(as_0.a);
        }
        if (!this.isActive()) {
            this.toggle();
        }
    }

    public void a(Supplier<List<BlockPos>> supplier) {
        this.z = supplier;
    }

    public void b() {
        this.u.clear();
        this.v.clear();
        this.x = 0;
    }

    public void onDeactivate() {
        this.b();
        bp.b();
        this.z = null;
    }
}

