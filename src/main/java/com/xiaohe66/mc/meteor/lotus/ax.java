/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import net.minecraft.world.level.block.entity.BlockEntityTypes;

import net.minecraft.world.entity.EntityTypes;

import baritone.api.event.listener.AbstractGameEventListener;
import com.xiaohe66.mc.meteor.lotus.ay;
import com.xiaohe66.mc.meteor.lotus.b_0;
import com.xiaohe66.mc.meteor.lotus.bb;
import com.xiaohe66.mc.meteor.lotus.bc;
import com.xiaohe66.mc.meteor.lotus.be;
import com.xiaohe66.mc.meteor.lotus.bf;
import com.xiaohe66.mc.meteor.lotus.bi;
import com.xiaohe66.mc.meteor.lotus.bl;
import com.xiaohe66.mc.meteor.lotus.bn;
import com.xiaohe66.mc.meteor.lotus.bp;
import com.xiaohe66.mc.meteor.lotus.g;
import java.util.ArrayList;
import net.minecraft.world.level.block.entity.BlockEntity;
import java.util.Iterator;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.utils.Utils;
import meteordevelopment.meteorclient.utils.misc.Names;
import meteordevelopment.meteorclient.utils.player.ChatUtils;
import meteordevelopment.meteorclient.utils.player.FindItemResult;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.GameType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Position;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.network.protocol.Packet;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.network.protocol.game.ServerboundSelectTradePacket;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.resources.ResourceKey;
import net.minecraft.core.Holder;
import net.minecraft.world.item.trading.ItemCost;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ax
extends ay
implements AbstractGameEventListener {
    private static final Logger f = LoggerFactory.getLogger(ax.class);
    public final SettingGroup g;
    public final Setting<Boolean> h;
    public final Setting<Integer> a;
    public final Setting<Integer> b;
    public final be i;
    public final be l;
    public final be v;
    public final be w;
    public final be x;
    public final be y;
    public final be z;
    public final Setting<Boolean> A;
    private static final int B = 2000;
    private static final int C = 9000;
    public final Map<bf, be> D;
    public List<bc> E;
    public Map<g, BlockPos> F;
    public BlockPos G;
    public BlockPos H;
    public be I;
    public BlockPos J;
    public g K;
    public BlockPos L;
    public Item M;
    public List<g> N;
    public bc O;
    public long P;
    public int Q;

    public ax() {
        super(b_0.a("\u00f3\u8158\u521a\u67e3\u6ca3\u4e16\u66a1", 178), b_0.a("\u816e\u522c\u5408\u67d5\u6c95\u4e20\u6697\u3086\u5cd1\u79be\u68c2\u4e8f\u00b6\u68b8\u7600\u7656\u5bd4\u53fc\u8da3\u3085\u6784\u8f55\u7600\u67ac\u68f2\u88e1\u7e7b\u5b19\u7777\u00a8\u00a4\u5cd1\u79be\u68c2\u65ba\u4ee2\u7600\u7b35\u5bd4\u88e1\u7e5d\u4ee2", 132));
        this.g = this.settings.getDefaultGroup();
        this.h = this.g.add((Setting)((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)new BoolSetting.Builder().name(b_0.a("\u8c94\u8b42\u6ab6\u5f98", 151))).description(b_0.a("\u8cbf\u8b69\u6a9d\u5fb3\u4fa6\u5cba\u4ebc\u4e27\u4f5d\u60d3\u8f2f\u5146\u528c\u00d0\u00d3\u00db\u4e91", 188))).defaultValue(false)).build());
        this.a = this.g.add((Setting)((IntSetting.Builder)((IntSetting.Builder)((IntSetting.Builder)new IntSetting.Builder().name(b_0.a("\u64b8\u7d86\u5b1d\u56cc\u83a7\u5650", 164))).description(b_0.a("\u5f1b\u5434\u5284\u80e6\u65ed7;\u6407\u7d39\u5ba2\u5673\u769f\u8318\u56ef", 27))).min(6).sliderMax(100).defaultValue(32)).build());
        this.b = this.g.add((Setting)((IntSetting.Builder)((IntSetting.Builder)((IntSetting.Builder)new IntSetting.Builder().name(b_0.a("\u6443\u4fd2\u838d\u567a", 142))).description(b_0.a("\u88a7\u7e1b\u30c3\u53ba\u8de5\u7646\u8d1f\u7979", 194))).min(2).sliderMax(3).defaultValue(2)).build());
        this.i = new be(this.settings, this.g, b_0.a("\u72f7\u5e98", 144), bf.d, 24);
        this.l = new be(this.settings, this.g, b_0.a("\u51c7\u6c4a", 91), bf.e, 8);
        this.v = new be(this.settings, this.g, b_0.a("\u56f0\u4e68\u7baf\u7408\u5456", 14), bf.f, 1);
        this.w = new be(this.settings, this.g, b_0.a("\u76ed\u750b\u5319", 57), bf.a, 1);
        this.x = new be(this.settings, this.g, b_0.a("\u6b2e\u5620\u5368", 72), bf.j, 1);
        this.y = new be(this.settings, this.g, b_0.a("\u5dbe\u512c\u537b", 91), bf.i, 1);
        this.z = new be(this.settings, this.g, b_0.a("\u51b7\u4e17", 193), bf.g, 6);
        this.A = this.g.add((Setting)((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)new BoolSetting.Builder().name(b_0.a("\u527b\u59ad\u5370", 102))).description(b_0.a("\u4fac\u75fb\u529e\u97d3\u8952\u519b\u52ce\u5918\u53c5\u00ff\u00f3\u54f5\u52ca\u6533\u6c06\u4fac\u75fb", 211))).defaultValue(false)).onChanged(this::a)).build());
        this.E = Collections.emptyList();
        this.F = Collections.emptyMap();
        this.N = Collections.emptyList();
        this.Q = 0;
        this.a(bb.v, this::L);
        this.a(bb.w, this::K);
        this.a(bb.s, this::I);
        this.a(bb.t, this::H);
        this.a(bb.h, this::F);
        this.a(bb.g, this::z);
        this.a(bb.E, this::E);
        this.a(bb.F, this::D);
        this.a(bb.f, this::x);
        this.D = new LinkedHashMap<bf, be>();
        this.D.put(bf.d, this.i);
        this.D.put(bf.e, this.l);
        this.D.put(bf.f, this.v);
        this.D.put(bf.a, this.w);
        this.D.put(bf.j, this.x);
        this.D.put(bf.i, this.y);
    }

    @Override
    protected boolean a() {
        return true;
    }

    @Override
    protected boolean b() {
        return this.m != bb.g && this.m != bb.f;
    }

    @Override
    public void onActivate() {
        if (!this.h()) {
            this.toggle();
            return;
        }
        GameType class_19342 = this.mc.gameMode.getPlayerMode();
        if (class_19342 != GameType.CREATIVE && class_19342 != GameType.SURVIVAL) {
            return;
        }
        super.onActivate();
        if (this.E.isEmpty()) {
            this.warning(b_0.a("\u5458\u52df\u523a\u6cd6\u677e\u526a\u59bc\u5361[W\u819d\u52df\u526a\u59bc\u5361", 119), new Object[0]);
            this.a(false);
            if (this.E.isEmpty()) {
                this.warning(b_0.a("\u81d9\u529b\u522e\u59f8\u5325\u5902\u8d16", 51), new Object[0]);
                this.toggle();
                return;
            }
        }
        this.a_();
    }

    private void a(Boolean bl2) {
        BlockPos class_23382;
        if (!Boolean.TRUE.equals(bl2)) {
            return;
        }
        this.A.set(false);
        this.E.clear();
        List<bc> list = this.M();
        if (list.isEmpty()) {
            this.warning(b_0.a("\u962a\u8fbf\u6ccf\u6767\u5466\u906c\u673f\u6c7f", 110), new Object[0]);
            return;
        }
        Map<g, BlockPos> map = bn.a((Integer)this.a.get());
        if (map.isEmpty()) {
            this.warning(b_0.a("\u62a6\u4ed5\u52e8\u00e4\u53a0\u8dff\u5b61\u56b0\u00e6", 216), new Object[0]);
            return;
        }
        if (this.v.a() || this.z.a()) {
            class_23382 = this.w();
            if (class_23382 == null) {
                this.warning(b_0.a("\u6210\u4e63\u525eR\u4e08P\u880b\u7eb7\u4f23\u7f00", 110), new Object[0]);
                return;
            }
            this.H = class_23382;
        }
        class_23382 = null;
        double d2 = Double.MAX_VALUE;
        for (BlockEntity object22 : Utils.blockEntities()) {
            double d3;
            if (!BlockEntityTypes.BARREL.equals(object22.getType()) || !((d3 = this.mc.player.position().distanceTo(Vec3.atCenterOf(object22.getBlockPos()))) < (double)((Integer)this.a.get()).intValue()) || !(d3 < d2)) continue;
            class_23382 = object22.getBlockPos();
            d2 = d3;
        }
        if (class_23382 == null) {
            this.warning(b_0.a("\u622d\u4e5e\u5263o\u7eac\u5bce\u77a0m\u8836\u7e8a\u4f1e\u7f3d", 83), new Object[0]);
            return;
        }
        ArrayList arrayList = new ArrayList();
        this.a(arrayList, this.i);
        this.a(arrayList, this.l);
        this.a(arrayList, this.v);
        this.a(arrayList, this.w);
        this.a(arrayList, this.x);
        this.a(arrayList, this.y);
        this.a(arrayList, this.z);
        if (arrayList.isEmpty()) {
            this.warning(b_0.a("\u6707\u9160\u7f43\u0011\u8d00\u4e5d\u7244\u0013", 45), new Object[0]);
            return;
        }
        Iterator<g> object22it = arrayList.iterator();
        while (object22it.hasNext()) {
            g objectg = object22it.next();
            if (map.containsKey(objectg)) continue;
            this.warning("\u7f3a\u5c11\u5378\u8d27\u5bb9\u5668:" + objectg.e(), new Object[0]);
            return;
        }
        this.E = list;
        this.F = map;
        this.G = class_23382;
        this.N = arrayList;
        this.P = -1L;
        this.Q = 0;
        this.I = this.i;
        this.info(b_0.a("\u52c4\u5912\u53cf\u5b55\u6b0c", 217), new Object[0]);
    }

    private BlockPos w() {
        List<ItemFrame> list = this.mc.level.getEntitiesOfClass(ItemFrame.class, this.mc.player.getBoundingBox().inflate((double)((Integer)this.a.get()).intValue()), class_15332 -> class_15332.getItem().getItem() == Items.BOOK);
        for (ItemFrame class_15333 : list) {
            Optional<BlockPos> optional = bn.a(class_15333);
            if (!optional.isPresent()) continue;
            return optional.get();
        }
        return null;
    }

    private void a(List<g> list, be be2) {
        if (be2.b()) {
            for (Item class_17922 : be2.d()) {
                list.add(new g(class_17922));
            }
            if (be2.c() == bf.f) {
                for (ResourceKey class_53212 : be2.g()) {
                    list.add(new g(Items.ENCHANTED_BOOK, (ResourceKey<Enchantment>)class_53212));
                }
            }
        }
    }

    private void x() {
        long l2 = this.P / 24000L;
        long l3 = this.P % 24000L;
        long l4 = this.i();
        long l5 = l4 / 24000L;
        long l6 = l4 % 24000L;
        boolean bl2 = false;
        if (l3 > 9000L) {
            if (l5 > l2 && l6 > 2020L) {
                bl2 = true;
            }
        } else if (l3 > 2000L) {
            if (l5 > l2 || l6 > 9000L) {
                bl2 = true;
            }
        } else if (l5 > l2 || l6 > 2020L) {
            bl2 = true;
        }
        if (bl2) {
            this.info(b_0.a("\u5f22\u59e9\u4e86\u6631", 34), new Object[0]);
            this.P = -1L;
            this.m = bb.v;
        } else {
            this.a(b_0.a("\r\u001b\u0013\u000e.\b\u001b\u001e\u001fVZ\r\u001b\u0013\u000e)\u000e\u001b\b\u000e>\u001b\u0003Z@Z\u0001\u0007VZ\u001e\u001b\u0003Z@Z\u0001\u0007VZ\r\u001b\u0013\u000e)\u000e\u001b\b\u000e.\u0013\u0017\u001f5\u001c>\u001b\u0003Z@Z\u0001\u0007VZ\u000e\u0013\u0017\u001f5\u001c>\u001b\u0003Z@Z\u0001\u0007", 122), l2, l5, l3, l6);
            this.l();
        }
    }

    private boolean C() {
        boolean bl2;
        FindItemResult findItemResult = InvUtils.find((Item[])new Item[]{Items.EMERALD});
        int n2 = findItemResult.found() ? findItemResult.count() : 0;
        AbstractContainerMenu class_17032 = this.mc.player.containerMenu;
        if (class_17032 instanceof MerchantMenu) {
            MerchantMenu class_17282 = (MerchantMenu)class_17032;
            ItemStack class_17032s = class_17282.getSlot(0).getItem();
            this.a("needClear itemStack : " + String.valueOf(class_17032s), new Object[0]);
            if (class_17032s.getItem() == Items.EMERALD) {
                n2 += class_17032s.getCount();
            }
        }
        if (bl2 = this.I.a()) {
            int n3;
            int n4 = Math.min(this.I.f() * 12, 64);
            if (n2 < n4) {
                return true;
            }
            FindItemResult findItemResult2 = InvUtils.find((Item[])new Item[]{Items.BOOK});
            int n5 = n3 = findItemResult2.found() ? findItemResult2.count() : 0;
            if (n3 < 12) {
                return true;
            }
            Inventory class_16612 = this.mc.player.getInventory();
            int n6 = 0;
            for (int i2 = 0; i2 < 36; ++i2) {
                ItemStack class_17992 = class_16612.getItem(i2);
                if (!class_17992.isEmpty()) continue;
                ++n6;
            }
            return n6 < 12;
        }
        int n7 = Math.min(this.I.f() * 12, 64);
        if (n2 < n7) {
            return true;
        }
        Inventory class_16613 = this.mc.player.getInventory();
        for (int i3 = 0; i3 < 36; ++i3) {
            ItemStack class_17993 = class_16613.getItem(i3);
            if (!class_17993.isEmpty()) continue;
            return false;
        }
        return true;
    }

    private void D() {
        if (!(this.mc.player.containerMenu instanceof MerchantMenu)) {
            this.l();
            this.m = bb.E;
            return;
        }
        MerchantMenu class_17282 = (MerchantMenu)this.mc.player.containerMenu;
        MerchantOffers class_19162 = class_17282.getOffers();
        while (this.Q < class_19162.size()) {
            MerchantOffer class_19142 = (MerchantOffer)class_19162.get(this.Q);
            ItemStack class_17992 = class_19142.getResult();
            Item class_17922 = class_17992.getItem();
            ItemCost class_93062 = class_19142.getItemCostA();
            if (class_19142.getMaxUses() > class_19142.getUses()) {
                ItemStack class_17993 = class_93062.itemStack();
                Item class_17923 = class_17993.getItem();
                boolean bl2 = false;
                if (class_17923 == Items.EMERALD) {
                    if (this.I.d().contains(class_17922)) {
                        bl2 = true;
                    } else if (this.I.c() == bf.f && class_17922 == Items.ENCHANTED_BOOK) {
                        ResourceKey<Enchantment> class_53212 = bi.b(class_17992);
                        bl2 = this.I.g().contains(class_53212);
                    }
                }
                if (bl2) {
                    int n2 = class_19142.getBaseCostA().getCount();
                    int n3 = n2 + class_19142.getSpecialPriceDiff();
                    if (class_19142.getDemand() > 0) {
                        n3 = (int)((float)n3 + (float)n2 * class_19142.getPriceMultiplier() * (float)class_19142.getDemand());
                    }
                    this.a("priceMultiplier : " + class_19142.getPriceMultiplier(), new Object[0]);
                    this.a("demandBonus : " + class_19142.getDemand(), new Object[0]);
                    this.a("firstBuyItemCount : " + class_93062.count(), new Object[0]);
                    this.a("originCount : " + n2, new Object[0]);
                    this.a("specialPrice : " + class_19142.getSpecialPriceDiff(), new Object[0]);
                    this.a("sellCount : " + n3, new Object[0]);
                    if (n3 > this.I.f()) {
                        this.warning(b_0.a("\u4eef\u6824\u8d9d\u8fdf\u8ba6\u5b82\u4e12\u964848\u4e15\u4ebc\u660b", 24), new Object[0]);
                    } else {
                        if (this.C()) {
                            this.b(bb.v);
                            return;
                        }
                        class_17282.setSelectionHint(this.Q);
                        class_17282.tryMoveItems(this.Q);
                        Minecraft.getInstance().getConnection().send((Packet)new ServerboundSelectTradePacket(this.Q));
                        InvUtils.shiftClick().slotId(2);
                        this.l();
                        return;
                    }
                }
            }
            ++this.Q;
        }
        this.O.a(this.i());
        this.Q = 0;
        this.b(bb.h);
    }

    private void E() {
        Vec3 class_2432;
        Villager class_16462 = this.O.b();
        if (class_16462 == null) {
            this.O.a(this.i());
            this.F();
            return;
        }
        Vec3 class_2433 = class_16462.position();
        double d2 = class_2433.distanceTo(class_2432 = this.mc.player.position());
        if (d2 > (double)((Integer)this.b.get()).intValue() + 0.5) {
            this.a(b_0.a("\u00c5\u00c8\u00d2\u00d5\u00c0\u00cf\u00c2\u00c4\u0081\u00c7\u00c0\u00cd\u00d2\u00c4", 161), new Object[0]);
            this.O.b(this.i());
            this.F();
            return;
        }
        if (!class_16462.isAlive()) {
            this.info(b_0.a("\u670c\u6c4c\u635f\u4edbb", 93), new Object[0]);
            this.O.a(this.i());
            this.F();
            return;
        }
        this.a(b_0.a("\u00d7\u00c8\u00dd\u00d6\u00ec\u00ca\u00d9\u00dc\u00dd", 184), new Object[0]);
        EntityHitResult class_39662 = ProjectileUtil.getEntityHitResult((Entity)this.mc.player, (Vec3)class_2432, (Vec3)class_2433, (AABB)class_16462.getBoundingBox(), Entity::isPickable, (double)class_2432.distanceToSqr(class_2433));
        if (class_39662 == null) {
            if (((Boolean)this.h.get()).booleanValue()) {
                this.info(b_0.a("\u5cf4\u7e4f\u6830\u6dbb\u4efd\u90ea\u8f37", 240), new Object[0]);
            }
            bp.a(class_16462.getEyePosition(), () -> {
                this.mc.gameMode.interact((Player)this.mc.player, (Entity)class_16462, null, InteractionHand.MAIN_HAND);
                this.m = bb.F;
            });
        } else {
            if (((Boolean)this.h.get()).booleanValue()) {
                this.info(b_0.a("\u5caa\u7e11\u686e\u6de5\u90b4\u8f69", 174), new Object[0]);
            }
            bp.a(class_39662.getLocation(), () -> {
                InteractionResult class_12692 = this.mc.gameMode.interact((Player)this.mc.player, (Entity)class_16462, class_39662, InteractionHand.MAIN_HAND);
                if (!class_12692.consumesAction()) {
                    this.mc.gameMode.interact((Player)this.mc.player, (Entity)class_16462, null, InteractionHand.MAIN_HAND);
                    this.m = bb.F;
                } else {
                    ChatUtils.error((String)"\u65e0\u6cd5\u6253\u5f00\u4ea4\u6613\u754c\u9762\uff0c\u91cd\u8bd5\u4e2d...", (Object[])new Object[0]);
                }
            });
        }
        this.c((Integer)this.k.get() * 2);
    }

    private void F() {
        boolean bl2;
        if (this.C() && (bl2 = this.J())) {
            return;
        }
        long l2 = this.i();
        long l3 = l2 % 24000L;
        long l4 = l2 / 24000L;
        this.a("day : " + l4, new Object[0]);
        this.a("timeOfDay : " + l3, new Object[0]);
        List<bc> list = l3 > 9000L ? this.E.stream().filter(bc2 -> bc2.i() < l4 || bc2.h() < 8900L).filter(bc2 -> bc2.g() < l2 - 100L).collect(Collectors.toList()) : (l3 > 2020L ? this.E.stream().filter(bc2 -> bc2.i() < l4 || bc2.h() < 2000L).filter(bc2 -> bc2.g() < l2 - 100L).collect(Collectors.toList()) : this.E.stream().filter(bc2 -> bc2.i() < l4 && bc2.h() < 8900L).filter(bc2 -> bc2.g() < l2 - 100L).collect(Collectors.toList()));
        Map<bf, List<bc>> map = list.stream().collect(Collectors.groupingBy(bc::c));
        be be2 = null;
        for (Map.Entry<bf, be> class_24322 : this.D.entrySet()) {
            if (!map.containsKey((Object)class_24322.getKey())) continue;
            list = map.get(class_24322.getKey());
            be2 = class_24322.getValue();
            break;
        }
        if (be2 != null) {
            this.I = be2;
        } else {
            list = map.getOrDefault(this.z.c(), Collections.emptyList());
            if (!list.isEmpty()) {
                this.I = this.z;
            }
        }
        bc object = null;
        Vec3 class_2432 = this.mc.player.position();
        double d2 = Double.MAX_VALUE;
        for (bc bc3 : list) {
            this.a(b_0.a("\u00e1\u00f7\u00e4\u00e6\u00d2\u00f7\u00ef\u00b6\u00ac\u00b6\u00ed\u00eb\u00ba\u00b6\u00e2\u00ff\u00fb\u00f3\u00d9\u00f0\u00d2\u00f7\u00ef\u00b6\u00ac\u00b6\u00ed\u00eb", 150), bc3.i(), bc3.h());
            double d3 = bc3.e().distanceTo(class_2432);
            if (!(d3 < d2)) continue;
            object = bc3;
            d2 = d3;
        }
        if (object == null) {
            this.info(b_0.a("\u51af\u596e\u5fec\u6753", 105), new Object[0]);
            this.P = this.i();
            this.m = bb.v;
            return;
        }
        this.a(b_0.a("BMJ@\u0004JA\\P\u0004\u001e\u0004_Y", 36), object.e());
        this.O = object;
        BlockPos class_23382 = this.O.d();
        if (!class_23382.closerToCenterThan((Position)this.mc.player.position(), 300.0)) {
            this.warning(b_0.a("\u5bf2\u8de6\u8dd4\u79b2\u8fce\u8fd5", 9), new Object[0]);
            this.toggle();
            return;
        }
        this.a(class_23382, 0, bb.E, null);
    }

    private void G() {
        this.m = this.P > 0L ? bb.f : bb.h;
    }

    private void H() {
        this.a(this.L, (AbstractContainerMenu class_17032) -> {
            int n2;
            FindItemResult findItemResult = InvUtils.find((Item[])new Item[]{this.M});
            int n3 = n2 = this.M == Items.BOOK ? 1 : this.I.e();
            if (findItemResult.found() && findItemResult.count() >= 64 * n2) {
                bl.a();
                if (this.M == Items.EMERALD) {
                    this.I();
                } else {
                    this.G();
                }
                return;
            }
            ItemStack class_17993 = this.d((ItemStack class_17992) -> class_17992.getItem() == this.M);
            if (class_17993.isEmpty()) {
                this.warning(b_0.a("\u65f0\u6cc5\u8875\u7ec9", 16), new Object[0]);
                this.B();
                this.a_();
            } else {
                this.info("\u62ff\u53d6:" + Names.get((Item)this.M), new Object[0]);
                InvUtils.shiftClick().slotId(this.v());
                this.l();
            }
        });
    }

    private void I() {
        FindItemResult findItemResult;
        FindItemResult findItemResult2 = InvUtils.find((Item[])new Item[]{Items.EMERALD});
        if (!findItemResult2.found() || findItemResult2.count() < 64 * this.I.e()) {
            this.L = this.G;
            this.M = Items.EMERALD;
            this.a(this.G, (Integer)this.b.get(), bb.t, b_0.a("\u8876\u7eca\u7eec\u5b8e\u77e0", 19));
            return;
        }
        boolean bl2 = this.I.a();
        if (bl2 && (!(findItemResult = InvUtils.find((Item[])new Item[]{Items.BOOK})).found() || findItemResult.count() < 64)) {
            this.L = this.H;
            this.M = Items.BOOK;
            this.a(this.H, (Integer)this.b.get(), bb.t, b_0.a("\u8831\u7e8d\u4e32", 84));
            return;
        }
        this.G();
    }

    private boolean J() {
        Vec3 class_2432 = this.mc.player.position();
        g g2 = null;
        double d2 = Double.MAX_VALUE;
        for (g g3 : this.N) {
            BlockPos class_23382;
            double d3;
            ItemStack class_17992 = new ItemStack(g3.a());
            if (class_17992.isEmpty() || !((d3 = Vec3.atCenterOf((class_23382 = this.F.get(g3))).distanceTo(class_2432)) < d2)) continue;
            g2 = g3;
            d2 = d3;
        }
        if (g2 != null) {
            this.J = this.F.get(g2);
            this.K = g2;
            this.a(this.J, (Integer)this.b.get() + 1, bb.w, b_0.a("\u5249\u5f84\u537c\u8d23", 4));
            return true;
        }
        return false;
    }

    private void K() {
        this.a(this.J, (AbstractContainerMenu class_17032) -> {
            ItemStack class_17993 = this.a((ItemStack class_17992) -> this.K.a((ItemStack)class_17992));
            if (class_17993.isEmpty()) {
                FindItemResult findItemResult = InvUtils.findEmpty();
                if (findItemResult.found()) {
                    bl.a();
                    this.L();
                } else {
                    bl.a();
                    this.warning(b_0.a("\u6559\u6c6c\u6ebc\u7ac3\u8075\u53bc", 185), new Object[0]);
                    this.B();
                    this.a_();
                }
            } else {
                InvUtils.shiftClick().slot(this.t());
                this.l();
            }
        });
    }

    private void L() {
        boolean bl2 = this.J();
        if (!bl2) {
            this.I();
        }
    }

    private List<bc> M() {
        ArrayList<bc> arrayList = new ArrayList<bc>();
        for (Entity class_12972 : this.mc.level.entitiesForRendering()) {
            be be2;
            Villager class_16462;
            bf bf2;
            double d2;
            if (!EntityTypes.VILLAGER.equals(class_12972.getType()) || !((d2 = class_12972.position().y() - this.mc.player.getY()) >= -2.0) || !(d2 <= 2.0) || (bf2 = bf.a((Holder<VillagerProfession>)(class_16462 = (Villager)class_12972).getVillagerData().profession())) == null || !(be2 = this.D.getOrDefault(bf2, this.z)).b() || bf2 != be2.c()) continue;
            BlockPos class_23382 = this.a(class_16462, bf2, Direction.EAST);
            if (class_23382 == null) {
                class_23382 = this.a(class_16462, bf2, Direction.SOUTH);
            }
            if (class_23382 == null) {
                class_23382 = this.a(class_16462, bf2, Direction.WEST);
            }
            if (class_23382 == null) {
                class_23382 = this.a(class_16462, bf2, Direction.NORTH);
            }
            if (class_23382 == null) continue;
            arrayList.add(new bc(bf2, class_16462.getUUID(), class_23382));
        }
        return arrayList;
    }

    private BlockPos a(Villager class_16462, bf bf2, Direction class_23502) {
        BlockPos class_23382;
        BlockPos class_23383;
        BlockPos class_23384 = class_16462.blockPosition().relative(class_23502);
        BlockState class_26802 = this.mc.level.getBlockState(class_23384);
        if (class_26802.getBlock().asItem() == bf2.a() && this.mc.level.getBlockState(class_23383 = (class_23382 = class_23384.relative(class_23502)).offset(0, 1, 0)).isAir()) {
            return class_23382;
        }
        return null;
    }

    private void a(String string, Object object) {
        if (((Boolean)this.h.get()).booleanValue()) {
            f.info(string, object);
        }
    }

    private void a(String string, Object ... objectArray) {
        if (((Boolean)this.h.get()).booleanValue()) {
            f.info(string, objectArray);
        }
    }
}

