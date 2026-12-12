/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import net.minecraft.world.item.DyeColor;

import com.xiaohe66.mc.meteor.lotus.aa_0;
import com.xiaohe66.mc.meteor.lotus.ay;
import com.xiaohe66.mc.meteor.lotus.b_0;
import com.xiaohe66.mc.meteor.lotus.bb;
import com.xiaohe66.mc.meteor.lotus.bj;
import com.xiaohe66.mc.meteor.lotus.bl;
import com.xiaohe66.mc.meteor.lotus.bm;
import com.xiaohe66.mc.meteor.lotus.bn;
import com.xiaohe66.mc.meteor.lotus.bu;
import com.xiaohe66.mc.meteor.lotus.g;
import com.xiaohe66.mc.meteor.lotus.m;
import com.xiaohe66.mc.meteor.lotus.u_0;
import fi.dy.masa.litematica.data.DataManager;
import fi.dy.masa.litematica.materials.MaterialListEntry;
import fi.dy.masa.litematica.materials.MaterialListUtils;
import fi.dy.masa.litematica.schematic.placement.SchematicPlacement;
import fi.dy.masa.litematica.schematic.placement.SubRegionPlacement;
import fi.dy.masa.litematica.selection.Box;
import fi.dy.masa.litematica.world.SchematicWorldHandler;
import fi.dy.masa.litematica.world.WorldSchematic;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.ItemSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.utils.misc.Names;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.network.protocol.Packet;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.world.phys.BlockHitResult;

public class ae
extends ay {
    public final Setting<Integer> a;
    public final Setting<Integer> b;
    public final Setting<Integer> f;
    public final Setting<Item> g;
    public final Setting<Item> h;
    public final Setting<Boolean> i;
    public final Map<g, m> l;
    public final Map<Item, m> v;
    public m w;
    public m x;
    public final Map<g, Integer> y;
    public final Map<g, Integer> z;
    public final Set<g> A;
    public g B;
    public m C;
    public m D;
    public int E;
    public int F;
    public int G;

    public ae() {
        super(b_0.a("\u00f0\u8149\u520b\u59a4\u8d84", 163), b_0.a("\u68d4\u6383\u5fbe\u52a0\u6f2d\u6dd6\u7669\u6278\u5f9c\u533b\u5117\u62ad\u67e4\u97ed\u896c\u7669\u67bd\u6574\u00c1\u00cd\u97ed\u896c\u57c5\u00d1\u7b6d\u66fe\u4e3e\u5e7e\u00d3\u4ec0\u4f92\u75c5\u30ef\u7fd7\u5cfc\u7669\u7284\u542c\u4ff7\u8d1e\u8f2a\u00c1\u00cd\u4e23\u97ed\u6caf\u9122\u67ed\u5cfc\u7669\u7284\u542c\u5fed\u5926\u59ea\u8dca\u30ef", 237));
        this.a = this.j.add((Setting)((IntSetting.Builder)((IntSetting.Builder)((IntSetting.Builder)new IntSetting.Builder().name(b_0.a("\u6281\u6325\u83e9\u561e", 234))).description(b_0.a("\u6826\u6dad\u5cb3\u79dc\u68a0\u546a\u7b57\u5bb6\u7662\u83e5\u5612", 230))).defaultValue(50)).min(1).sliderMax(100).build());
        this.b = this.j.add((Setting)((IntSetting.Builder)((IntSetting.Builder)((IntSetting.Builder)new IntSetting.Builder().name(b_0.a("\u6436\u4fa7\u658b", 251))).description(b_0.a("\u6b50\u6bbe\u6452\u4fc3\u761b\u72f6\u545e\u65ef\u9150", 159))).min(1).sliderMax(18).defaultValue(9)).build());
        this.f = this.j.add((Setting)((IntSetting.Builder)((IntSetting.Builder)((IntSetting.Builder)new IntSetting.Builder().name(b_0.a("\u6550\u76f6\u962c\u5018\f\u7ee0\r", 36))).description(b_0.a("\u5f06\u4e58\u6eb4\u4e55\u7687\u90bd\u5253\u8dd0\u8f92\u594f\u5c44\u7e91\u65a3yu\u5952\u8d72\u76a1\u63f0\u62aa\u6521\u7687\u723c\u5494", 85))).defaultValue(9)).min(1).sliderMax(27).build());
        this.g = this.j.add((Setting)((ItemSetting.Builder)((ItemSetting.Builder)((ItemSetting.Builder)new ItemSetting.Builder().name(b_0.a("\u7af6\u765e\u688b\u8b4a", 140))).description(b_0.a("\u7aac\u7604\u7b67\u5b86\u5c83\u79ec\u6890\u4edc\u7652\u72bf\u5417", 214))).defaultValue(Items.SHULKER_BOX)).build());
        this.h = this.j.add((Setting)((ItemSetting.Builder)((ItemSetting.Builder)((ItemSetting.Builder)new ItemSetting.Builder().name(b_0.a("\u5951\u8d71\u6851\u8b90", 86))).description(b_0.a("\u5973\u8d53\u7bc5\u5b24\u5c21\u794e\u6832\u4e7e\u76f0\u721d\u54b5XT\u53a2\u518e\u76f0\u721d\u54b5\u4f6e\u5b2c\u654a\u5244\u8fad\u91b8", 116))).defaultValue(Items.DYED_SHULKER_BOX.pick(DyeColor.GREEN))).build());
        this.i = this.j.add((Setting)((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)new BoolSetting.Builder().name(b_0.a("\u52fa\u592c\u53f1", 231))).description(b_0.a("\u4fe9\u75be\u52db\u9796\u8917\u51de\u528b\u595d\u5380\uff9a\u62fd\u6359\u62d6\u679f\u7b27\u5bc6\u4fdb\u7ff8\u5ee0\u7e49\u8b37\u5fc5\u52db\u6f56\u6dad\u6203\u5fe7\u7612\u67c6\u650f", 150))).defaultValue(false)).onChanged(this::a)).build());
        this.l = new HashMap<g, m>();
        this.v = new HashMap<Item, m>();
        this.y = new LinkedHashMap<g, Integer>();
        this.z = new HashMap<g, Integer>();
        this.A = new HashSet<g>();
        this.a(bb.h, this::x);
        this.a(bb.d, this::w);
        this.a(bb.w, this::C);
        this.a(bb.n, this::D);
        this.a(bb.t, this::G);
        this.a(bb.m, this::E);
        this.a(bb.p, this::F);
        this.a(bb.q, this::L);
        this.a(bb.C, this::K);
        this.a(bb.A, this::J);
    }

    @Override
    protected boolean a() {
        return true;
    }

    @Override
    protected boolean b() {
        return this.m != bb.g;
    }

    private void a(Boolean bl2) {
        Object object;
        Object object2;
        if (!Boolean.TRUE.equals(bl2)) {
            return;
        }
        this.i.set(false);
        if (this.mc.player == null || this.mc.level == null) {
            this.warning(b_0.a("\u7318\u5b07\u62a7\u4ea7\u75fd\u679b\u5211\u8fcc", 177), new Object[0]);
            return;
        }
        this.P();
        this.F = 0;
        Map<g, m> map = bn.a((Integer)this.a.get(), 4);
        this.v.clear();
        u_0 u_02 = (u_0)Modules.get().get(u_0.class);
        Map<Item, aa_0> map2 = u_02.c();
        for (Map.Entry<Item, aa_0> object32 : map2.entrySet()) {
            object2 = object32.getValue();
            object = map.get(com.xiaohe66.mc.meteor.lotus.g.a(((aa_0)object2).a()));
            if (object == null) continue;
            for (Object object3 : ((aa_0)object2).b()) {
                this.v.put((Item)object3, (m)object);
            }
        }
        this.w = map.remove(com.xiaohe66.mc.meteor.lotus.g.a((Item)this.g.get()));
        this.x = map.remove(com.xiaohe66.mc.meteor.lotus.g.a((Item)this.h.get()));
        if (this.w == null) {
            this.warning("\u672a\u68c0\u6d4b\u5230<\u7a7a\u76d2>\u4f4d\u7f6e, \u8bf7\u5728\u4efb\u610f\u5c55\u793a\u6846\u653e\u7f6e" + ((Item)this.h.get()).getDefaultInstance().getHoverName().getString(), new Object[0]);
            return;
        }
        if (this.x == null) {
            this.warning("\u672a\u68c0\u6d4b\u5230<\u5907\u8d27>\u4f4d\u7f6e, \u8bf7\u5728\u4efb\u610f\u5c55\u793a\u6846\u653e\u7f6e" + ((Item)this.h.get()).getDefaultInstance().getHoverName().getString(), new Object[0]);
            return;
        }
        this.l.clear();
        for (Map.Entry<g, m> entry2 : map.entrySet()) {
            object2 = (g)entry2.getKey();
            if (map2.containsKey(((g)object2).a())) continue;
            this.l.put((g)object2, (m)entry2.getValue());
        }
        if (this.l.isEmpty()) {
            this.warning(b_0.a("\u673f\u68d5\u6d5e\u5225)\u727c\u54d4+\u4f58\u7f7b", 21), new Object[0]);
            return;
        }
        SchematicPlacement iterator = DataManager.getSchematicPlacementManager().getSelectedSchematicPlacement();
        if (iterator == null || !iterator.isEnabled()) {
            this.warning(b_0.a("\u6c0c\u67a4\u6f6d\u6d96\u7629\u6238\u5fdc\u0081\u008d\u8b5a\u51e5\u5785\u6238\u5fdc\u4e80\u90a4\u4e80\u4ead\u4e87\u6238\u5fdc\u6593\u7fc3", 173), new Object[0]);
            return;
        }
        List<MaterialListEntry> list = this.a((SchematicPlacement)iterator);
        if (list == null) {
            this.warning(b_0.a("\u6202\u5fe6\u4e81\u75db\u67bd\u5237\u8fea", 151), new Object[0]);
            return;
        }
        Map<g, Integer> object2m = new HashMap<g, Integer>();
        for (MaterialListEntry materialListEntry : list) {
            Object object3;
            object3 = new g(materialListEntry.getStack());
            object2m.merge((g)object3, materialListEntry.getCountTotal(), Integer::sum);
        }
        if (object2m.isEmpty()) {
            this.warning("\u6295\u5f71<" + iterator.getName() + ">\u6ca1\u6709\u9700\u8981\u7684\u6750\u6599", new Object[0]);
            return;
        }
        this.y.clear();
        object2m.entrySet().stream().sorted(Comparator.comparingInt((Map.Entry<g, Integer> e) -> e.getValue())).forEach((Map.Entry<g, Integer> entry) -> this.y.put(entry.getKey(), entry.getValue()));
        object = this.y.keySet().stream().map(g2 -> this.l.containsKey(g2) || this.v.containsKey(g2.a()) ? g2.e() : g2.e() + "(\u7f3a\u4f4d\u7f6e)").collect(Collectors.joining(","));
        this.info("\u6295\u5f71\u6750\u6599: " + (String)object, new Object[0]);
        this.info(b_0.a("\u5248\u599e\u5343\u5bd9\u6b80\uff54", 85), new Object[0]);
    }

    private List<MaterialListEntry> a(SchematicPlacement schematicPlacement) {
        WorldSchematic worldSchematic = SchematicWorldHandler.getSchematicWorld();
        if (worldSchematic == null) {
            return null;
        }
        Object2IntOpenHashMap object2IntOpenHashMap = new Object2IntOpenHashMap();
        BlockPos.MutableBlockPos class_23392 = new BlockPos.MutableBlockPos();
        for (Box box : schematicPlacement.getSubRegionBoxes(SubRegionPlacement.RequiredEnabled.PLACEMENT_ENABLED).values()) {
            BlockPos class_23382 = box.getPos1();
            BlockPos class_23383 = box.getPos2();
            int n2 = Math.min(class_23382.getX(), class_23383.getX());
            int n3 = Math.min(class_23382.getY(), class_23383.getY());
            int n4 = Math.min(class_23382.getZ(), class_23383.getZ());
            int n5 = Math.max(class_23382.getX(), class_23383.getX());
            int n6 = Math.max(class_23382.getY(), class_23383.getY());
            int n7 = Math.max(class_23382.getZ(), class_23383.getZ());
            for (int i2 = n3; i2 <= n6; ++i2) {
                for (int i3 = n4; i3 <= n7; ++i3) {
                    for (int i4 = n2; i4 <= n5; ++i4) {
                        class_23392.set(i4, i2, i3);
                        BlockState class_26802 = worldSchematic.getBlockState((BlockPos)class_23392);
                        if (class_26802.isAir()) continue;
                        object2IntOpenHashMap.addTo((Object)class_26802, 1);
                    }
                }
            }
        }
        return MaterialListUtils.getMaterialList((Object2IntOpenHashMap)object2IntOpenHashMap, (Object2IntOpenHashMap)object2IntOpenHashMap.clone(), (Object2IntOpenHashMap)new Object2IntOpenHashMap(), (Player)this.mc.player);
    }

    @Override
    public void onActivate() {
        super.onActivate();
        if (this.x == null || this.y.isEmpty()) {
            this.warning(b_0.a("\u5412\u5295\u5270\u6c9c\u6734\u5220\u59f6\u532b\u0011\u001d\u81d7\u5295\u5220\u59f6\u532b", 61), new Object[0]);
            this.a(true);
            if (this.x == null || this.y.isEmpty()) {
                this.warning(b_0.a("\u8164\u5226\u5293\u5945\u5398\u59bf\u8dab", 142), new Object[0]);
                this.toggle();
                return;
            }
        }
        this.B = null;
        this.C = null;
        this.D = null;
        this.E = 0;
        this.G = 0;
        if (this.F >= 2) {
            this.x();
        } else {
            this.z.clear();
            this.a(this.x.f(), 0, bb.d, b_0.a("\u687a\u675f\u5d48\u59bd\u59c7\u763e\u72d3\u547b", 186));
        }
    }

    private void w() {
        BlockPos class_23382;
        if (this.F >= 2) {
            this.a(bb.h);
            return;
        }
        if (this.a(this.x)) {
            this.a(this.x, b_0.a("n\u6892\u67b7\u5955\u8d75l\u8d8f\u79e9\u4e5f\u594d~r\u5c4f\u8b87\u79a9\u52fa", 82), bb.d);
            return;
        }
        if (this.F == 0) {
            class_23382 = this.x.d();
        } else {
            class_23382 = this.x.e();
            BlockState class_26802 = this.mc.level.getBlockState(class_23382);
            if (!bm.a(class_26802.getBlock().asItem())) {
                this.a(bb.h);
                return;
            }
        }
        this.a(class_23382, (AbstractContainerMenu class_17032) -> {
            HashMap<g, Integer> hashMap = new HashMap<g, Integer>();
            int n2 = this.o();
            for (int i2 = 0; i2 < n2; ++i2) {
                ItemStack class_17992 = class_17032.getSlot(i2).getItem();
                if (class_17992.isEmpty()) continue;
                if (bm.a(class_17992.getItem())) {
                    bu bu2 = new bu(class_17992);
                    for (Map.Entry<g, Integer> entry2 : bu2.i().entrySet()) {
                        hashMap.merge(entry2.getKey(), entry2.getValue(), Integer::sum);
                    }
                    continue;
                }
                hashMap.merge(new g(class_17992), class_17992.getCount(), Integer::sum);
            }
            if (!hashMap.isEmpty()) {
                this.y.entrySet().removeIf(entry -> {
                    Integer n2w = (Integer)hashMap.get(entry.getKey());
                    if (n2w == null) {
                        return false;
                    }
                    int n3 = (Integer)entry.getValue() - n2w;
                    if (n3 <= 0) {
                        this.info("\u5df2\u5907\u597d: " + ((g)entry.getKey()).e(), new Object[0]);
                        return true;
                    }
                    entry.setValue(n3);
                    this.info("\u5df2\u5907\u597d\u90e8\u5206: " + ((g)entry.getKey()).e() + ", \u8fd8\u5dee x" + n3, new Object[0]);
                    return false;
                });
            }
            ++this.F;
            this.b(bb.d);
        });
    }

    private void x() {
        List<ItemEntity> list = this.mc.level.getEntitiesOfClass(ItemEntity.class, this.mc.player.getBoundingBox().inflate(5.0), class_15422 -> bm.a(class_15422.getItem().getItem()));
        if (!list.isEmpty()) {
            BlockPos class_23382;
            BlockPos class_23383;
            BlockPos class_23384 = ((ItemEntity)list.getFirst()).blockPosition();
            if (class_23384.getY() != this.mc.player.getBlockY() && (class_23383 = bj.a(class_23382 = new BlockPos(class_23384.getX(), this.mc.player.getBlockY(), class_23384.getZ()), 1)) != null) {
                class_23384 = class_23383;
            }
            this.y();
            this.a(class_23384, 0, bb.n, b_0.a("\u63af\u00a5\u00a7\u00ba", 206));
            return;
        }
        if (this.E >= (Integer)this.b.get()) {
            this.E = 0;
            ItemStack class_17993 = this.a((ItemStack class_17992) -> !bm.a(class_17992.getItem()) && this.y.containsKey(new g((ItemStack)class_17992)));
            if (!class_17993.isEmpty()) {
                this.a(bb.w);
                return;
            }
            bu object = this.M();
            if (object != null) {
                this.a(bb.n);
                return;
            }
        }
        if (this.y.isEmpty() || this.A.containsAll(this.y.keySet())) {
            if (this.E > 0) {
                this.E = (Integer)this.b.get();
                return;
            }
            this.warning(b_0.a("\u5937\u8d17\u5bbc\u6be5", 48), new Object[0]);
            this.toggle();
            return;
        }
        for (Map.Entry entry : this.y.entrySet()) {
            this.B = (g)entry.getKey();
            if (this.A.contains(this.B)) continue;
            int n2 = this.N();
            if (n2 <= 0) {
                this.A.add(this.B);
                continue;
            }
            m m2 = this.l.get(this.B);
            if (m2 == null && (m2 = this.v.get(this.B.a())) == null) {
                this.warning("\u672a\u627e\u5230<" + this.B.e() + ">\u7684\u5b58\u50a8\u4f4d\u7f6e, \u8df3\u8fc7", new Object[0]);
                this.A.add(this.B);
                continue;
            }
            this.G = 0;
            if (m2 == this.C) {
                this.m = bb.t;
            } else {
                this.C = m2;
                this.y();
                this.a(m2.f(), 0, bb.t, "\u53d6\u8d27: " + this.B.e() + " x" + String.valueOf(entry.getValue()));
            }
            return;
        }
    }

    private void C() {
        BlockState class_26802 = this.mc.level.getBlockState(this.x.e());
        if (class_26802.isAir()) {
            this.a(bb.C);
            return;
        }
        if (!(class_26802.getBlock() instanceof ShulkerBoxBlock)) {
            this.y();
            this.a(b_0.a("\u0014\u6238\u54e9\u4f65\u7f46\u0016\u8883\u5348\u7500", 40));
            return;
        }
        if (this.a(this.x)) {
            this.a(this.x, b_0.a("\u0000\u5b64\u6502\u593b\u8d1b\u7255\u54fd\u0002\u8de1\u7987\u4e31\u5923\u0010\u001c\u5c21\u8be9\u79c7\u5294", 60), bb.w);
            return;
        }
        ItemStack class_17993 = this.a((ItemStack class_17992) -> !bm.a(class_17992.getItem()) && this.y.containsKey(new g((ItemStack)class_17992)));
        if (!class_17993.isEmpty()) {
            this.a(this.x.e(), (AbstractContainerMenu class_17032) -> {
                if (this.q()) {
                    this.D = this.x;
                    this.b(bb.q);
                } else {
                    InvUtils.shiftClick().slot(this.t());
                    this.l();
                }
            });
            return;
        }
        this.a(bb.n);
    }

    private void D() {
        bu bu3 = this.c((bu bu2) -> {
            if (bu2.a()) {
                return false;
            }
            Map<g, Integer> map = bu2.i();
            for (g g2 : map.keySet()) {
                if (!this.y.containsKey(g2)) continue;
                return true;
            }
            return false;
        });
        if (bu3 != null) {
            if (this.a(this.x)) {
                this.y();
                this.a(this.x, b_0.a("\u00d1\u5bb5\u65d3\u59ea\u8dca\u00d3\u8d30\u7956\u4ee0\u59f2\u00c1\u00cd\u5cf0\u8b38\u7916\u5245", 237), bb.n);
                return;
            }
            this.a(this.x.c(), (AbstractContainerMenu class_17032) -> {
                InvUtils.shiftClick().slot(this.t());
                for (Map.Entry<g, Integer> entry : bu3.i().entrySet()) {
                    this.a(entry.getKey(), (int)entry.getValue());
                }
                this.l();
            });
            return;
        }
        bu bu4 = this.c(bu::a);
        if (bu4 == null) {
            this.a(bb.h);
            return;
        }
        if (this.a(this.w)) {
            this.a(this.w, b_0.a("%\u5b41\u6527\u7a63\u76cb'\u8dc4\u79a2\u4e14\u590659\u5c04\u8bcc\u79e2\u52b1", 25), bb.n);
            return;
        }
        this.a(this.w.c(), (AbstractContainerMenu class_17032) -> {
            InvUtils.shiftClick().slot(this.t());
            this.l();
        });
    }

    private void E() {
        int n2 = this.N();
        if (n2 <= 0) {
            this.a(bb.h);
            return;
        }
        if (this.E >= (Integer)this.b.get()) {
            this.a(bb.w);
            return;
        }
        if (n2 < (Integer)this.f.get()) {
            BlockState class_26802 = this.mc.level.getBlockState(this.C.e());
            if (!class_26802.isAir()) {
                this.a(bb.t);
                return;
            }
            if (this.G >= 2) {
                this.a(bb.p);
                return;
            }
            if (this.G == 0) {
                this.G = 1;
            }
        }
        if (this.a(this.C)) {
            this.a(this.C, b_0.a("O\u53a5\u8d54M\u8dae\u79c8\u4e7e\u596c_S\u5c6e\u8ba6\u7988\u52db", 115), bb.m);
            return;
        }
        this.a(this.C.d(), (AbstractContainerMenu class_17032) -> {
            bu bu3 = this.e((bu bu2) -> this.B.equals(bu2.b()));
            if (bu3 == null) {
                this.warning(b_0.a("\u7f18\u5c33\u0018\u0002\u0007Q", 34), new Object[]{this.B.e()});
                this.A.add(this.B);
                this.b(bb.h);
            } else {
                InvUtils.shiftClick().slotId(this.v());
                Map.Entry<g, Integer> entry = bu3.i().entrySet().iterator().next();
                if (this.G == 0) {
                    this.z.merge(this.B, entry.getValue(), Integer::sum);
                    ++this.E;
                } else if (this.G == 1) {
                    this.G = 2;
                }
                this.l();
            }
        });
    }

    private void F() {
        BlockState class_26802 = this.mc.level.getBlockState(this.C.e());
        if (!class_26802.isAir()) {
            if (class_26802.getBlock() instanceof ShulkerBoxBlock) {
                this.m = bb.t;
            } else {
                this.a(b_0.a("\u0000\u53ea\u8d1b\u4f71\u7f52\u0002\u8897\u535c\u7514", 60));
            }
            return;
        }
        bu bu3 = this.c((bu bu2) -> {
            for (Map.Entry<g, Integer> entry : bu2.i().entrySet()) {
                if (!this.B.equals(entry.getKey())) continue;
                return true;
            }
            return false;
        });
        if (bu3 == null) {
            this.m = bb.m;
            return;
        }
        if (this.a(this.C)) {
            this.a(this.C, b_0.a("Y\u655b\u7f0b\u76b7\u5b35[\u8db8\u79de\u4e68\u597aIE\u5c78\u8bb0\u799e\u52cd", 101), bb.p);
            return;
        }
        this.info("\u653e\u7f6e\u76d2\u5b50: " + this.B.e(), new Object[0]);
        bl.a(this.t(), () -> bj.d(this.C.e()));
        this.c(bb.t);
    }

    private void G() {
        int n2 = this.N();
        if (n2 <= 0) {
            this.x();
            return;
        }
        if (this.E >= (Integer)this.b.get()) {
            this.a(bb.w);
            return;
        }
        if (this.l.containsKey(this.B)) {
            if (n2 >= (Integer)this.f.get()) {
                this.a(bb.m);
                return;
            }
            this.I();
        } else {
            this.H();
        }
    }

    private void H() {
        if (this.a(this.C)) {
            this.a(this.C, b_0.a("p\u539a\u7225\u548dr\u8d91\u79f7\u4e41\u5953`l\u5c51\u8b99\u79b7\u52e4", 76), bb.t);
            return;
        }
        this.a(this.C.d(), (AbstractContainerMenu class_17032) -> {
            ItemStack class_17992 = this.d(this.B::a);
            if (class_17992.isEmpty()) {
                this.warning(b_0.a("\u7f9f\u5cb4\u009f\u0085\u0080\u00d6", 165), new Object[]{this.B.e()});
                this.A.add(this.B);
                this.x();
                return;
            }
            InvUtils.shiftClick().slotId(this.v());
            this.z.merge(this.B, class_17992.getCount(), Integer::sum);
            ++this.E;
            this.l();
        });
    }

    private void I() {
        BlockState class_26802 = this.mc.level.getBlockState(this.C.e());
        if (!(class_26802.getBlock() instanceof ShulkerBoxBlock)) {
            this.a(bb.p);
            return;
        }
        if (this.a(this.C)) {
            this.a(this.C, b_0.a("\u008f\u5365\u72da\u5472\u008d\u8d6e\u7908\u4ebe\u59ac\u009f\u0093\u5cae\u8b66\u7948\u521b", 179), bb.t);
            return;
        }
        this.a(this.C.e(), (AbstractContainerMenu class_17032) -> {
            ItemStack class_17992 = this.d(this.B::a);
            if (class_17992.isEmpty()) {
                this.info(b_0.a("\u7613\u5b91\u5d33\u7abb", 193), new Object[0]);
                this.D = this.C;
                this.b(bb.q);
                return;
            }
            InvUtils.shiftClick().slotId(this.v());
            this.z.merge(this.B, class_17992.getCount(), Integer::sum);
            ++this.E;
            this.l();
        });
    }

    private void J() {
        if (this.a(this.w)) {
            this.a(this.w, b_0.a("\u008b\u6248\u7acd\u7665\u0089\u8d6a\u790c\u4eba\u59a8\u009b\u0097\u5caa\u8b62\u794c\u521f", 183), bb.A);
            return;
        }
        this.a(this.w.d(), (AbstractContainerMenu class_17032) -> {
            ItemStack class_17993 = this.d((ItemStack class_17992) -> {
                if (bm.a(class_17992.getItem())) {
                    bu bu2 = new bu((ItemStack)class_17992);
                    return bu2.a();
                }
                return false;
            });
            if (!class_17993.isEmpty()) {
                InvUtils.shiftClick().slotId(this.v());
                this.b(bb.C);
                return;
            }
            this.a(b_0.a("Q\u7a17\u76bf\u7bdcS\u7f57\u5c7c\u76bf\u5b3d", 109));
        });
    }

    private void K() {
        BlockState class_26802 = this.mc.level.getBlockState(this.x.e());
        if (class_26802.getBlock() instanceof ShulkerBoxBlock) {
            this.m = bb.w;
            return;
        }
        if (!class_26802.isAir()) {
            this.a("<\u4f4d\u7f6e>\u88ab\u5360\u7528: " + Names.get((Item)this.x.a().a()));
            return;
        }
        ItemStack class_17993 = this.a((ItemStack class_17992) -> {
            if (bm.a(class_17992.getItem())) {
                bu bu2 = new bu((ItemStack)class_17992);
                return bu2.a();
            }
            return false;
        });
        if (class_17993.isEmpty()) {
            this.m = bb.A;
            return;
        }
        if (this.a(this.x)) {
            this.a(this.x.f(), 0, bb.C);
            return;
        }
        this.info(b_0.a("\u65df\u7f8f\u7a9b\u7633", 225), new Object[0]);
        bl.a(this.t(), () -> bj.d(this.x.e()));
        this.c(bb.w);
    }

    private void L() {
        if (this.a(this.D)) {
            this.a(this.D, b_0.a(":\u6310\u76d4\u5b568\u8ddb\u79bd\u4e0b\u5919*&\u5c1b\u8bd3\u79fd\u52ae", 6), bb.q);
            return;
        }
        Vec3 class_2432 = Vec3.atCenterOf((Vec3i)this.D.f()).add(0.0, -0.5, 0.0);
        BlockHitResult class_39652 = new BlockHitResult(class_2432, Direction.UP, this.D.f(), false);
        ServerboundUseItemOnPacket class_28852 = new ServerboundUseItemOnPacket(InteractionHand.MAIN_HAND, class_39652, 0);
        this.mc.getConnection().send((Packet)class_28852);
        this.m = bb.h;
        this.c(40);
    }

    private bu M() {
        return this.c((bu bu2) -> {
            for (Map.Entry<g, Integer> entry : bu2.i().entrySet()) {
                if (!this.y.containsKey(entry.getKey())) continue;
                return true;
            }
            return false;
        });
    }

    private int N() {
        int n2 = this.O();
        if (n2 <= 0) {
            return 0;
        }
        return (n2 - 1) / this.B.a().getDefaultMaxStackSize() + 1;
    }

    private int O() {
        int n2 = this.y.get(this.B);
        int n3 = this.z.getOrDefault(this.B, 0);
        return n2 - n3;
    }

    private void a(g g2, int n2) {
        Integer n3 = this.y.get(g2);
        if (n3 == null) {
            return;
        }
        if (n3 <= n2) {
            this.y.remove(g2);
        } else {
            this.y.put(g2, n3 - n2);
        }
    }

    private void P() {
        this.l.clear();
        this.y.clear();
        this.z.clear();
        this.A.clear();
        this.x = null;
        this.B = null;
        this.C = null;
    }

    @Override
    public void onDeactivate() {
        super.onDeactivate();
        this.B = null;
        this.C = null;
        bl.a();
    }
}

