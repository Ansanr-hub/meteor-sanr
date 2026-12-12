/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import com.xiaohe66.mc.meteor.lotus.ay;
import com.xiaohe66.mc.meteor.lotus.b_0;
import com.xiaohe66.mc.meteor.lotus.bb;
import com.xiaohe66.mc.meteor.lotus.bc;
import com.xiaohe66.mc.meteor.lotus.bf;
import com.xiaohe66.mc.meteor.lotus.bj;
import com.xiaohe66.mc.meteor.lotus.bl;
import com.xiaohe66.mc.meteor.lotus.bp;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.EnchantmentListSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.utils.misc.Names;
import meteordevelopment.meteorclient.utils.player.FindItemResult;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import meteordevelopment.meteorclient.utils.world.BlockUtils;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.network.protocol.Packet;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.network.protocol.game.ServerboundSelectTradePacket;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.resources.ResourceKey;
import net.minecraft.core.Holder;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.core.component.DataComponents;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import net.minecraft.world.item.trading.MerchantOffers;

public class aw
extends ay {
    private static final Logger b = LoggerFactory.getLogger(aw.class);
    public final SettingGroup f;
    public final Setting<Set<ResourceKey<Enchantment>>> g;
    public final Setting<Integer> h;
    public final Setting<Integer> i;
    public final Setting<Integer> l;
    public final Setting<Boolean> v;
    public final Setting<Boolean> w;
    public final Setting<Boolean> x;
    public static final Set<Item> a = Set.of(Items.NETHERITE_AXE, Items.DIAMOND_AXE, Items.IRON_AXE, Items.GOLDEN_AXE, Items.STONE_AXE, Items.WOODEN_AXE);
    public bc y;
    public long z;
    public long A;
    public int B;

    public aw() {
        super(b_0.a("\u00c9\u52bf\u96cc\u9bdc\u4eee", 136), "\u81ea\u52a8\u5bfb\u627e\u5931\u4e1a\u6751\u6c11\uff0c\u653e\u7f6e\u8bb2\u53f0\u5237\u53d6\u6307\u5b9a\u9644\u9b54\u4e66. (\u6751\u6c11\u65c1\u8fb9\u662f\u5ca9\u6d46\u5757\u4e14\u4e0a\u65b9\u672a\u653e\u7f6e\u5de5\u4f5c\u65b9\u5757)");
        this.f = this.settings.getDefaultGroup();
        this.g = this.f.add((Setting)((EnchantmentListSetting.Builder)((EnchantmentListSetting.Builder)new EnchantmentListSetting.Builder().name(b_0.a("\u7617\u68fe\u96bd\u9bad", 249))).description(b_0.a("\u6037\u8945\u52f3\u5312\u7640\u9680\u9b90\u4ea2\u7cbf\u574f\uffcc\u7b8d\u7e63\u812e\u526c\u4fbb\u75ec\u67c4\u9a1c\u7b8d\u7e63\uffcd\uffc8\u9e1c\u8b60\u6356\u96a0\u6d4c\u59f5\u8b01\u5456\u30c5\u7e15\u5b5e\u8b01\u5456\u30c5\u5174\u97d8\u8888\u80c1", 196))).defaultValue(new ResourceKey[]{Enchantments.PROTECTION, Enchantments.FEATHER_FALLING, Enchantments.BLAST_PROTECTION, Enchantments.RESPIRATION, Enchantments.AQUA_AFFINITY, Enchantments.DEPTH_STRIDER, Enchantments.THORNS, Enchantments.SHARPNESS, Enchantments.KNOCKBACK, Enchantments.FIRE_ASPECT, Enchantments.LOOTING, Enchantments.SWEEPING_EDGE, Enchantments.EFFICIENCY, Enchantments.SILK_TOUCH, Enchantments.FORTUNE, Enchantments.MENDING, Enchantments.UNBREAKING}).build());
        this.h = this.f.add((Setting)((IntSetting.Builder)((IntSetting.Builder)((IntSetting.Builder)new IntSetting.Builder().name(b_0.a("\u4ed7\u681c\u4e2a\u9670", 32))).description(b_0.a("\u532c\u6366\u5314\u7647\u67c3\u9a1b\u4e34\u68ff\uffcb\u7e3c\u5b5e\u7730\u65b3\u910c\uffca", 195))).range(1, 64).sliderRange(1, 64).defaultValue(26)).build());
        this.i = this.f.add((Setting)((IntSetting.Builder)((IntSetting.Builder)((IntSetting.Builder)new IntSetting.Builder().name(b_0.a("\u649a\u7da4\u8385\u5672", 134))).description(b_0.a("\u64ee\u7dd0\u67a3\u6ce3\u547e\u5c5b\u6db4\u57a5\u7676\u83f1\u5606", 242))).range(8, 64).sliderRange(8, 64).defaultValue(32)).build());
        this.l = this.f.add((Setting)((IntSetting.Builder)((IntSetting.Builder)((IntSetting.Builder)new IntSetting.Builder().name(b_0.a("\u80d8\u4e8e\u8323\u5342\u8d11\u6562", 148))).description(b_0.a("\u7b90\u5f5c\u6788\u6cc8\u836e\u5f4e\u8095\u4ec3\u765d\u6b32\u790b\u65a9", 217))).range(1000, 10000).sliderRange(1000, 10000).defaultValue(5000)).build());
        this.v = this.f.add((Setting)((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)new BoolSetting.Builder().name(b_0.a("\u623d\u5273\u544d\u79b8\u9627", 67))).description(b_0.a("\u627c\u5232\u76ec\u6805\u9646\u9b56\u4e64\u540c\u4ecc\u5215\u886a\u4e2f\u79f9\u9666\uff0e\u7ee5\u7eef\u5235\u5174\u4ed4\u9646\u9b56", 2))).defaultValue(false)).build());
        this.w = this.f.add((Setting)((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)new BoolSetting.Builder().name(b_0.a("\u64ff\u656c\u6382\u7968\u97a1", 82))).description(b_0.a("\u624d\u5203\u76dd\u6834\u9677\u9b67\u4e55\u65c5\u649e\u650d\u63e3\u7909\u97c0", 51))).defaultValue(true)).build());
        this.x = this.f.add((Setting)((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)new BoolSetting.Builder().name(b_0.a("\u8c27\u8bf1\u6a05\u5f2b", 36))).description(b_0.a("\u8ff1\u5198\u8c61\u8bb7\u4f83\u600d\u5252\u6587\u5fb5", 98))).defaultValue(false)).build());
        this.a(bb.T, this::w);
        this.a(bb.U, this::x);
        this.a(bb.V, this::C);
        this.a(bb.W, this::D);
        this.a(bb.E, this::E);
        this.a(bb.X, this::F);
        this.a(bb.F, this::G);
        this.a(bb.Y, this::H);
        this.a(bb.Z, this::I);
    }

    @Override
    protected boolean a() {
        return true;
    }

    @Override
    protected boolean b() {
        return this.m != bb.g;
    }

    @Override
    public void onActivate() {
        super.onActivate();
        if (((Set)this.g.get()).isEmpty()) {
            this.warning(b_0.a("\u67ba\u8b2e\u7ffe\u767e\u6897\u96d4\u9bc4", 144), new Object[0]);
            this.toggle();
            return;
        }
        this.m = bb.T;
        this.info(b_0.a("\u5fa3\u5968\u5294\u96e7\u9bf7\u4ec5", 163), new Object[0]);
    }

    private void w() {
        if (((Set)this.g.get()).isEmpty()) {
            this.info(b_0.a("5\u00f3\u62d2\u679b\u767c\u6895\u96d6\u9bc6\u4ef4\u5d60\u62ec\u52a2\uff93", 146), new Object[0]);
            this.toggle();
            return;
        }
        this.y = this.J();
        if (this.y == null) {
            this.warning(b_0.a("\u96f2\u8f67\u6c17\u67bf\u7b90\u54be\u67d7\u4e40\u7632\u5987\u4eac\u67e7\u6ca7", 182), new Object[0]);
            this.toggle();
            return;
        }
        this.b("\u627e\u5230\u76ee\u6807\u6751\u6c11: " + String.valueOf(this.y.a()) + " \u671d\u5411: " + String.valueOf(this.y.j()));
        this.c(bb.U);
    }

    private void x() {
        if (this.y == null) {
            this.m = bb.T;
            return;
        }
        double d2 = this.mc.player.position().distanceTo(Vec3.atCenterOf(this.y.d()));
        if (d2 <= 1.5) {
            this.c(bb.V);
            return;
        }
        this.a(this.y.d(), 0, bb.V, b_0.a("\u5244\u5f89\u76e7\u680e\u6758\u6c18", 9));
    }

    private void C() {
        if (this.y == null || this.y.k() == null) {
            this.m = bb.T;
            return;
        }
        BlockState class_26802 = this.mc.level.getBlockState(this.y.k());
        if (!class_26802.isAir()) {
            if (class_26802.getBlock() instanceof LecternBlock) {
                this.m = bb.W;
            } else {
                this.a(b_0.a("e\u8beb\u53a9\u4f14\u7f37g\u88f2\u5339\u7571", 89));
            }
            return;
        }
        bl.c(Items.LECTERN);
        boolean bl2 = bj.d(this.y.k());
        if (bl2) {
            this.b(b_0.a("\u6581\u7fd1\u8b0d\u534f\u62af\u5220", 191));
            this.z = System.currentTimeMillis();
            this.m = bb.W;
        } else {
            this.warning("\u653e\u7f6e\u8bb2\u53f0\u5931\u8d25\uff0c\u91cd\u8bd5\u4e2d...", new Object[0]);
        }
        this.l();
    }

    private void D() {
        if (this.y == null) {
            this.m = bb.T;
            return;
        }
        Villager class_16462 = this.y.b();
        if (class_16462 == null) {
            this.m = bb.T;
            return;
        }
        if (System.currentTimeMillis() - this.z > (long)((Integer)this.l.get()).intValue()) {
            this.warning(b_0.a("\u7b48\u5f84\u6750\u6c10\u83b6\u5f96\u804d\u4e1b\u8d84\u65f7\uff0d\u6317\u6388\u8bb3\u53f1\u91cc\u8bd4", 1), new Object[0]);
            this.c(bb.Y);
            return;
        }
        Optional optional = class_16462.getVillagerData().profession().unwrapKey();
        if (optional.isPresent() && optional.get() == VillagerProfession.LIBRARIAN) {
            this.b(b_0.a("\u6733\u6c73\u5d90\u6272\u4e58\u569c\u4e04\u7bc3\u7464\u543a", 98));
            this.c(bb.E);
            return;
        }
        this.l();
    }

    private void E() {
        Vec3 class_2432;
        if (this.y == null) {
            this.m = bb.T;
            return;
        }
        Villager class_16462 = this.y.b();
        if (class_16462 == null) {
            this.m = bb.T;
            return;
        }
        if (!class_16462.isAlive()) {
            this.warning(b_0.a("\u6775\u6c35\u5dd6\u6b5f\u4e85", 36), new Object[0]);
            this.b(bb.T);
            return;
        }
        Vec3 class_2433 = this.mc.player.getEyePosition();
        EntityHitResult class_39662 = ProjectileUtil.getEntityHitResult((Entity)this.mc.player, (Vec3)class_2433, (Vec3)(class_2432 = class_16462.getEyePosition()), (AABB)class_16462.getBoundingBox(), Entity::isPickable, (double)class_2433.distanceToSqr(class_2432));
        if (class_39662 == null) {
            bp.a(class_16462.getEyePosition(), () -> {
                this.mc.gameMode.interact((Player)this.mc.player, (Entity)class_16462, null, InteractionHand.MAIN_HAND);
                this.m = bb.X;
            });
        } else {
            bp.a(class_39662.getLocation(), () -> {
                InteractionResult class_12692 = this.mc.gameMode.interact((Player)this.mc.player, (Entity)class_16462, class_39662, InteractionHand.MAIN_HAND);
                if (!class_12692.consumesAction()) {
                    this.mc.gameMode.interact((Player)this.mc.player, (Entity)class_16462, null, InteractionHand.MAIN_HAND);
                }
                this.m = bb.X;
            });
        }
    }

    private void F() {
        AbstractContainerMenu class_17032 = this.mc.player.containerMenu;
        if (!(class_17032 instanceof MerchantMenu)) {
            this.c(bb.E);
            return;
        }
        MerchantMenu class_17282 = (MerchantMenu)class_17032;
        MerchantOffers class_17032m = class_17282.getOffers();
        Set set = (Set)this.g.get();
        for (int i2 = 0; i2 < class_17032m.size(); ++i2) {
            ItemEnchantments class_93042;
            MerchantOffer class_19142 = class_17032m.get(i2);
            ItemStack class_17992 = class_19142.getResult();
            if (!class_17992.is(Items.ENCHANTED_BOOK) || class_19142.getUses() >= class_19142.getMaxUses() || (class_93042 = (ItemEnchantments)class_17992.get(DataComponents.STORED_ENCHANTMENTS)) == null) continue;
            for (Object2IntMap.Entry entry : class_93042.entrySet()) {
                ResourceKey class_53212;
                Holder class_68802 = (Holder)entry.getKey();
                int n2 = entry.getIntValue();
                Optional optional = class_68802.unwrapKey();
                if (optional.isEmpty() || !set.contains(class_53212 = (ResourceKey)optional.get())) continue;
                int n3 = ((Enchantment)class_68802.value()).getMaxLevel();
                if (n2 < n3) {
                    this.b("\u627e\u5230\u9644\u9b54\u4f46\u7b49\u7ea7\u4e0d\u8db3: " + String.valueOf(class_53212.identifier()) + " " + n2 + "/" + n3);
                    continue;
                }
                int n4 = class_19142.getBaseCostA().getCount();
                if (n4 > (Integer)this.h.get()) {
                    this.b("\u627e\u5230\u9644\u9b54\u4f46\u4ef7\u683c\u8fc7\u9ad8: " + n4 + " > " + String.valueOf(this.h.get()));
                    continue;
                }
                String string = Names.get((ResourceKey)class_53212);
                this.info("\u00a7a\u627e\u5230\u76ee\u6807\u9644\u9b54\u4e66: \u00a7f" + string + " \u00a7a\u4ef7\u683c: \u00a7f" + n4, new Object[0]);
                if (((Boolean)this.w.get()).booleanValue()) {
                    this.mc.getSoundManager().play((SoundInstance)SimpleSoundInstance.forUI((SoundEvent)SoundEvents.AMETHYST_CLUSTER_BREAK, (float)1.0f, (float)1.0f));
                }
                if (((Boolean)this.v.get()).booleanValue()) {
                    set.remove(class_53212);
                    this.b("\u5df2\u4ece\u76ee\u6807\u5217\u8868\u4e2d\u79fb\u9664: " + string);
                }
                this.B = i2;
                this.c(bb.F);
                return;
            }
        }
        this.b(b_0.a("\u6719\u624d\u5203\u76dd\u6834\u9677\u9b67\u4e55\uff3f\u6325\u63ba\u8b81\u53c3\u91fe\u8be6", 51));
        this.b(bb.Y);
    }

    private void G() {
        FindItemResult findItemResult;
        ItemStack class_17992;
        AbstractContainerMenu class_17032 = this.mc.player.containerMenu;
        if (!(class_17032 instanceof MerchantMenu)) {
            this.c(bb.E);
            return;
        }
        MerchantMenu class_17282 = (MerchantMenu)class_17032;
        MerchantOffers class_17032n = class_17282.getOffers();
        if (this.B >= class_17032n.size()) {
            this.b(bb.Y);
            return;
        }
        MerchantOffer class_19142 = class_17032n.get(this.B);
        FindItemResult findItemResult2 = InvUtils.find((Item[])new Item[]{Items.EMERALD});
        int n2 = class_19142.getBaseCostA().getCount();
        int n3 = findItemResult2.found() ? findItemResult2.count() : 0;
        ItemStack class_17993 = class_17282.getSlot(0).getItem();
        if (class_17993.is(Items.EMERALD)) {
            n3 += class_17993.getCount();
        }
        if (n3 < n2) {
            this.warning("\u7eff\u5b9d\u77f3\u4e0d\u8db3\uff0c\u9700\u8981 " + n2 + " \u4e2a", new Object[0]);
            this.toggle();
            return;
        }
        if (class_19142.getItemCostB().isPresent() && (class_17992 = ((ItemCost)class_19142.getItemCostB().get()).itemStack()).is(Items.BOOK) && !(findItemResult = InvUtils.find((Item[])new Item[]{Items.BOOK})).found()) {
            this.warning(b_0.a("\u9723\u89a2\u4e45\u4f7f\u4e19\u4e87\u6630\u6773\u65ba\uff2f\u4f65\u80ef\u5326\u4e0e\u6c82\u672a", 35), new Object[0]);
            this.toggle();
            return;
        }
        class_17282.setSelectionHint(this.B);
        class_17282.tryMoveItems(this.B);
        this.mc.getConnection().send((Packet)new ServerboundSelectTradePacket(this.B));
        FindItemResult class_17992f = InvUtils.findEmpty();
        if (!class_17992f.found()) {
            this.warning(b_0.a("\u800c\u53c5\u6c61\u67c9\u68fc\u5b90\u4e46", 192), new Object[0]);
            this.toggle();
            return;
        }
        InvUtils.move().fromId(2).to(class_17992f.slot());
        this.info(b_0.a("#\u00e5\u5d76\u9585\u5b1e\u4e20\u6697\uff85", 132), new Object[0]);
        this.b(bb.T);
    }

    private void H() {
        if (this.y == null || this.y.k() == null) {
            this.b(bb.T);
            return;
        }
        BlockPos class_23382 = this.y.k();
        BlockState class_26802 = this.mc.level.getBlockState(class_23382);
        if (!class_26802.is(Blocks.LECTERN)) {
            this.A = System.currentTimeMillis();
            this.c(bb.Z);
            return;
        }
        boolean bl2 = this.a((ItemStack class_17992) -> a.contains(class_17992.getItem()), b_0.a("\u67e5\u62b1\u52ff\u00f3\u6568\u59fb\u00f1", 207));
        if (!bl2) {
            return;
        }
        bp.a(class_23382, () -> BlockUtils.breakBlock((BlockPos)class_23382, (boolean)true));
    }

    private void I() {
        if (this.y == null) {
            this.b(bb.T);
            return;
        }
        Villager class_16462 = this.y.b();
        if (class_16462 == null) {
            this.b(bb.T);
            return;
        }
        if (System.currentTimeMillis() - this.A > (long)((Integer)this.l.get()).intValue()) {
            this.b(b_0.a("\u7bee\u5f22\u5996\u4ebd\u8d22\u6551\uffab\u7e40\u7e4a\u4eac\u4ea7\u6bc2", 167));
            this.b(bb.T);
            return;
        }
        Optional optional = class_16462.getVillagerData().profession().unwrapKey();
        if (optional.isPresent() && optional.get() == VillagerProfession.NONE) {
            this.b(b_0.a("\u679f\u6cdf\u5d3c\u59ff\u4ed4\uffc2\u7e29\u7e23\u52f9\u5318", 206));
            this.c(bb.V);
            return;
        }
        this.l();
    }

    private bc J() {
        bc bc2 = null;
        double d2 = Double.MAX_VALUE;
        List<Villager> list = this.mc.level.getEntitiesOfClass(Villager.class, this.mc.player.getBoundingBox().inflate((double)((Integer)this.i.get()).intValue()), class_16462 -> true);
        for (Villager class_16463 : list) {
            double d3;
            BlockPos class_23382;
            Optional optional = class_16463.getVillagerData().profession().unwrapKey();
            if (optional.isEmpty() || optional.get() != VillagerProfession.NONE) continue;
            BlockPos class_23383 = class_16463.blockPosition();
            Direction class_23502 = null;
            BlockPos class_23384 = null;
            for (Direction class_23503 : Direction.Plane.HORIZONTAL) {
                BlockPos class_23385;
                BlockState class_26802;
                BlockState class_26803;
                class_23382 = class_23383.relative(class_23503);
                BlockPos class_23386 = class_23382.below();
                BlockState class_26804 = this.mc.level.getBlockState(class_23386);
                if (!class_26804.is(Blocks.MAGMA_BLOCK) || !(class_26803 = this.mc.level.getBlockState(class_23382)).isAir() || !(class_26802 = this.mc.level.getBlockState((class_23385 = class_23382.relative(class_23503)).above())).isAir()) continue;
                class_23502 = class_23503;
                class_23384 = class_23382;
                break;
            }
            if (class_23502 == null || !((d3 = this.mc.player.position().distanceTo(Vec3.atCenterOf(class_23383))) < d2)) continue;
            d2 = d3;
            class_23382 = class_23384.relative(class_23502);
            bc2 = new bc(bf.f, class_16463.getUUID(), class_23382, class_23502, class_23384);
        }
        return bc2;
    }

    private boolean K() {
        FindItemResult findItemResult = InvUtils.find((Item[])new Item[]{Items.LECTERN});
        if (!findItemResult.found()) {
            this.error(b_0.a("\u7f55\u5c7eS\u8bdd\u539fQ", 111), new Object[0]);
            this.toggle();
            return false;
        }
        if (!findItemResult.isMainHand()) {
            bl.a(findItemResult.slot(), this.g());
            return false;
        }
        return true;
    }

    private boolean L() {
        FindItemResult findItemResult;
        List<Item> list = List.of(Items.NETHERITE_AXE, Items.DIAMOND_AXE, Items.IRON_AXE, Items.GOLDEN_AXE, Items.STONE_AXE, Items.WOODEN_AXE);
        for (Item class_17922 : list) {
            findItemResult = InvUtils.findInHotbar((Item[])new Item[]{class_17922});
            if (!findItemResult.found()) continue;
            InvUtils.swap((int)findItemResult.slot(), (boolean)false);
            return false;
        }
        for (Item class_17922 : list) {
            findItemResult = InvUtils.find((Item[])new Item[]{class_17922});
            if (!findItemResult.found()) continue;
            InvUtils.move().from(findItemResult.slot()).to(bl.g());
            return false;
        }
        return true;
    }

    private void b(String string) {
        if (((Boolean)this.x.get()).booleanValue()) {
            b.info(string);
        }
    }

    @Override
    public void onDeactivate() {
        super.onDeactivate();
        this.y = null;
    }

    public String getInfoString() {
        if (this.y != null) {
            return b_0.a("\u529f\u537e\u4e85", 168);
        }
        return b_0.a("\u644c\u7d72\u4e7d", 80);
    }
}

