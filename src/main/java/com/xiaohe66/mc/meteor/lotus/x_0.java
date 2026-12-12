/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import com.xiaohe66.mc.meteor.lotus.ab_0;
import com.xiaohe66.mc.meteor.lotus.ac_0;
import com.xiaohe66.mc.meteor.lotus.au;
import com.xiaohe66.mc.meteor.lotus.b_0;
import com.xiaohe66.mc.meteor.lotus.ba_0;
import com.xiaohe66.mc.meteor.lotus.bb;
import com.xiaohe66.mc.meteor.lotus.bb_0;
import com.xiaohe66.mc.meteor.lotus.bc_0;
import com.xiaohe66.mc.meteor.lotus.bd_0;
import com.xiaohe66.mc.meteor.lotus.bi;
import com.xiaohe66.mc.meteor.lotus.bj;
import com.xiaohe66.mc.meteor.lotus.bl;
import com.xiaohe66.mc.meteor.lotus.bm;
import com.xiaohe66.mc.meteor.lotus.bn;
import com.xiaohe66.mc.meteor.lotus.bq;
import com.xiaohe66.mc.meteor.lotus.g;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.EnchantmentListSetting;
import meteordevelopment.meteorclient.settings.EnumSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.ItemSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.StringSetting;
import meteordevelopment.meteorclient.utils.Utils;
import meteordevelopment.meteorclient.utils.misc.Names;
import meteordevelopment.meteorclient.utils.player.FindItemResult;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import meteordevelopment.meteorclient.utils.player.Rotations;
import meteordevelopment.meteorclient.utils.world.BlockUtils;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Block;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.network.protocol.game.ServerboundRenameItemPacket;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.client.gui.screens.inventory.AnvilScreen;
import net.minecraft.resources.ResourceKey;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.util.Iterator;

/*
 * Renamed from com.xiaohe66.mc.meteor.lotus.X
 */
public class x_0
extends au {
    private static final Logger l = LoggerFactory.getLogger(x_0.class);
    private static final int v = -2;
    private static final int w = -3;
    private static final Set<Item> x = Set.of(Items.DIAMOND_PICKAXE, Items.DIAMOND_AXE, Items.DIAMOND_SHOVEL, Items.DIAMOND_HOE, Items.SHEARS, Items.FLINT_AND_STEEL, Items.DIAMOND_SWORD, Items.DIAMOND_SPEAR, Items.BOW, Items.CROSSBOW, Items.TRIDENT, Items.MACE, Items.DIAMOND_HELMET, Items.TURTLE_HELMET, Items.DIAMOND_CHESTPLATE, Items.ELYTRA, Items.DIAMOND_LEGGINGS, Items.DIAMOND_BOOTS, Items.FISHING_ROD, Items.BOOK, Items.ENCHANTED_BOOK);
    public final SettingGroup y;
    public final Setting<ac_0> a;
    public final Setting<Integer> b;
    public final Setting<Boolean> c;
    public final Setting<String> d;
    public final Setting<Boolean> e;
    public final Setting<Item> f;
    public final Setting<ab_0> g;
    public final Setting<Set<ResourceKey<Enchantment>>> h;
    public final Setting<Integer> i;
    public AnvilMenu z;
    public final Map<ResourceKey<Enchantment>, BlockPos> A;
    public BlockPos B;
    public BlockPos C;
    public BlockPos D;
    public BlockPos E;
    public final LinkedList<ResourceKey<Enchantment>> F;
    public int G;
    public int H;
    public int I;
    public ItemStack J;
    public Item K;
    public long L;

    public x_0() {
        super(b_0.a("\u0015\u81be\u52fc\u9610\u9b00", 84), b_0.a("\u8153\u5211\u96fd\u9bed\u0091\u79e2\u9bed\u0090\u5435\u6580\u54b4\u0095\u0099\u96fd\u9bed\u97b9\u8938\u6494\u91f4\u96fd\u9bed\u5eca\u5349\u4fc6\u7591\uffb1\u4fff\u4e7c\u6580\u54b4\u654f\u5356\u4e5c\u9636\u59bd\u4fc6\u7591\uffb0\u30bb\u5f52\u63ce\u68b6\u97b9\u8938\u6246\u4eb9\u4e22\u9478\u789e\u30bb", 185));
        this.y = this.settings.getDefaultGroup();
        this.a = this.y.add((Setting)((EnumSetting.Builder)((EnumSetting.Builder)((EnumSetting.Builder)new EnumSetting.Builder().name(b_0.a("\u7eb0\u9af3\u671a\u6eef", 127))).description(b_0.a("\u7f46\u5c6d\u7eb3\u9af0\u658a\u7eb3\u9af0\u76f8\u6719\u6eec\u7c07\u57f7", 124))).defaultValue(ac_0.a)).build());
        this.b = this.y.add((Setting)((IntSetting.Builder)((IntSetting.Builder)((IntSetting.Builder)((IntSetting.Builder)new IntSetting.Builder().name(b_0.a("\u4e68\u7e85\u9ac6\u5ebc\u8f95", 74))).description(b_0.a("\u6689\u5480\u7e7f\u96e2\u9bf2\u54a8\u7622\u72cf\u5467\u659f\u54ab", 166))).sliderRange(0, 100).defaultValue(5)).visible(() -> this.a.get() == ac_0.b)).build());
        this.c = this.y.add((Setting)((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)new BoolSetting.Builder().name(b_0.a("\u653e\u540a", 7))).description(b_0.a("\u6608\u5401\u7efe\u9663\u9b73\u5429\u76a3\u724e\u54e6\u651e\u542a", 39))).defaultValue(true)).build());
        this.d = this.y.add((Setting)((StringSetting.Builder)((StringSetting.Builder)((StringSetting.Builder)new StringSetting.Builder().name(b_0.a("\u65ca\u5477\u798a", 122))).description(b_0.a("\u7e5d\u96c0\u9bd0\u548a\u7600\u72ed\u5445\u8b3a\u7fea\u7600\u6534\u5489\u7974", 132))).defaultValue(b_0.a("30+*,\u620c\u907f\u76db\u7901\u512a", 95))).build());
        this.e = this.y.add((Setting)((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)new BoolSetting.Builder().name(b_0.a("\u4ea4\u96ed\u9bfd\u4e6c\u6590\u54a4", 169))).description(b_0.a("\u4e4e\u5019\u9607\u9b17\u4e86\u5019\u657a\u544e", 67))).defaultValue(false)).onChanged(bl2 -> {
            if (bl2.booleanValue()) {
                this.c.set(true);
            }
        })).build());
        this.f = this.y.add((Setting)((ItemSetting.Builder)((ItemSetting.Builder)((ItemSetting.Builder)((ItemSetting.Builder)new ItemSetting.Builder().name(b_0.a("\u72ae\u5406", 199))).description(b_0.a("\u89b2\u9677\u9b67\u76b7\u725a\u54f2", 51))).defaultValue(Items.DIAMOND_PICKAXE)).filter(x::contains).visible(() -> (Boolean)this.e.get() == false)).build());
        this.g = this.y.add((Setting)((EnumSetting.Builder)((EnumSetting.Builder)((EnumSetting.Builder)((EnumSetting.Builder)((EnumSetting.Builder)new EnumSetting.Builder().name(b_0.a("\u9830\u8b0a", 180))).description(b_0.a("\u9022\u62c2\u98af\u8b95\u9166\u7f45\uff27\u9022\u62c2\u5425\u4f31\u81c1\u5283\u66df\u659b\u7242\u54ea\u54a7\u966f\u9b7f\u9022\u9852", 43))).defaultValue(ab_0.a)).onChanged((java.util.function.Consumer<ab_0>)(v -> this.a(v)))).visible(() -> (Boolean)this.e.get() == false)).build());
        this.h = this.y.add((Setting)((EnchantmentListSetting.Builder)((EnchantmentListSetting.Builder)((EnchantmentListSetting.Builder)new EnchantmentListSetting.Builder().name(b_0.a("\u9621\u9b31", 101))).description(b_0.a("\u90e0\u6200\u8968\u96ad\u9bbd\u766d\u96ad\u9bbd\u7c92\u5762\uffe5\u90e0\u6200\u986d\u8b57\u651f\u4ff3\u8103\u5241\u661d\u6559", 233))).visible(() -> (Boolean)this.e.get() == false)).build());
        this.i = this.y.add((Setting)((IntSetting.Builder)((IntSetting.Builder)((IntSetting.Builder)new IntSetting.Builder().name(b_0.a("\u6676\u50a8\u6502\u9500", 244))).sliderRange(0, 100).defaultValue(20)).visible(() -> (Boolean)this.e.get() == false)).build());
        this.A = new HashMap<ResourceKey<Enchantment>, BlockPos>();
        this.F = new LinkedList();
        this.K = Items.AIR;
        this.a(bb.h, this::I);
        this.a(bb.t, this::G);
        this.a(bb.H, this::F);
        this.a(bb.G, this::H);
        this.a(bb.l, this::D);
        this.a(bb.I, this::E);
        this.a(bb.J, this::C);
        this.a(bb.w, this::w);
    }

    @Override
    protected boolean a() {
        return true;
    }

    public void onActivate() {
        if (!this.h()) {
            return;
        }
        this.z = new AnvilMenu(-1, this.mc.player.getInventory());
        if (((Boolean)this.c.get()).booleanValue() && StringUtils.isBlank((CharSequence)((CharSequence)this.d.get()))) {
            this.warning(b_0.a("\u65e2\u54d6\u652d\u00e7\u656b\u54d6\u792b\u00e5\u4ed6\u8026\u4ee1\u7aa1", 219), new Object[0]);
            this.toggle();
            return;
        }
        if (((Boolean)this.e.get()).booleanValue()) {
            if (!((Boolean)this.c.get()).booleanValue()) {
                this.warning(b_0.a("\u00ec\u4e15\u65e9\u54dd\u00ee\u6526\u97d0\u8951\u522e\u90d9\u00ec\u65e9\u54dd\u00ee", 208), new Object[0]);
                this.toggle();
                return;
            }
            ItemStack class_17992 = this.a(this.g());
            if (class_17992.isEmpty()) {
                this.warning(b_0.a("\u4e95\u62e5\u97ae\u892f\u6251\u77ee\u6597\u54a3\u762a\u72c7\u546f", 174), new Object[0]);
                this.toggle();
                return;
            }
            List<BlockPos> list = bj.a(4, 2, this.mc.player.blockPosition());
            for (BlockPos class_23383 : list) {
                BlockState class_26802 = this.mc.level.getBlockState(class_23383);
                Block class_22482 = class_26802.getBlock();
                if (class_22482 != Blocks.ANVIL && class_22482 != Blocks.CHIPPED_ANVIL && class_22482 != Blocks.DAMAGED_ANVIL) continue;
                this.D = class_23383;
                this.K = class_17992.getItem();
                this.info("\u5f00\u59cb\u6539\u540d:" + Names.get((Item)this.K), new Object[0]);
                this.a_();
                return;
            }
            this.warning(b_0.a("\u8e24\u8f36\u6c2e\u6786\u944e\u78a8", 143), new Object[0]);
            this.toggle();
        } else {
            this.A.clear();
            this.F.clear();
            this.B = null;
            this.C = null;
            this.D = null;
            this.E = null;
            List<ItemFrame> list = this.mc.level.getEntitiesOfClass(ItemFrame.class, this.mc.player.getBoundingBox().inflate(6.0), class_15332 -> {
                Item class_17922 = class_15332.getItem().getItem();
                return class_17922 == Items.REDSTONE || class_17922 == Items.REDSTONE_BLOCK;
            });
            for (ItemFrame object222f : list) {
                ItemStack objecti = object222f.getItem();
                if (objecti.isEmpty()) continue;
                if (objecti.getItem() == Items.REDSTONE) {
                    this.a(object222f).ifPresent(class_23382 -> {
                        this.B = class_23382;
                    });
                    continue;
                }
                if (objecti.getItem() != Items.REDSTONE_BLOCK) continue;
                this.a(object222f).ifPresent(class_23382 -> {
                    this.E = class_23382;
                });
            }
            List<BlockPos> list2 = bj.a(5, 3, this.mc.player.blockPosition());
            Iterator<BlockPos> object222it = list2.iterator();
            while (object222it.hasNext()) {
                BlockPos objectp = object222it.next();
                BlockState object3 = this.mc.level.getBlockState(objectp);
                Block class_22483 = object3.getBlock();
                if (class_22483 == Blocks.ANVIL || class_22483 == Blocks.CHIPPED_ANVIL || class_22483 == Blocks.DAMAGED_ANVIL) {
                    this.D = objectp;
                    continue;
                }
                if (class_22483 != Blocks.GRINDSTONE) continue;
                this.C = objectp;
            }
            if (this.B == null) {
                this.warning(b_0.a("\u675a\u8bb6\u525b\u5240\u8fe3\u5115\u4f3d\u7f1e", 112), new Object[0]);
                this.toggle();
                return;
            }
            if (this.E == null) {
                this.warning(b_0.a("\u67b5\u8b59\u52b4\u52af\u8f0c\u5165\u4fd2\u7ff1", 159), new Object[0]);
                this.toggle();
                return;
            }
            if (this.D == null) {
                this.warning(b_0.a("\u6706\u8bea\u5207\u521c\u94ed\u780b", 44), new Object[0]);
                this.toggle();
                return;
            }
            if (this.C == null) {
                this.warning(b_0.a("\u67c7\u8b2b\u52c6\u52dd\u78ef\u8f83", 237), new Object[0]);
                this.toggle();
                return;
            }
            Map<g, BlockPos> object222m = bn.a(6);
            if (object222m.isEmpty()) {
                this.warning(b_0.a("\u67c7\u8b2b\u52c6\u52dd\u96a9\u9bb9\u4e8b", 237), new Object[0]);
                this.toggle();
                return;
            }
            for (Map.Entry<g, BlockPos> entry : object222m.entrySet()) {
                this.A.put(entry.getKey().b(), entry.getValue());
            }
            this.a_();
        }
    }

    private Optional<BlockPos> a(ItemFrame class_15332) {
        Optional<BlockPos> optional = bn.a(class_15332);
        if (optional.isPresent()) {
            return optional;
        }
        BlockPos class_23382 = class_15332.blockPosition().offset(0, -2, 0);
        BlockState class_26802 = this.mc.level.getBlockState(class_23382);
        if (Utils.isShulker((Item)class_26802.getBlock().asItem())) {
            return Optional.of(class_23382);
        }
        return Optional.empty();
    }

    private void a(ab_0 ab_02) {
        if (!ab_02.a().equals(this.h.get())) {
            this.h.set(ab_02.a());
        }
    }

    private void w() {
        this.a(this.E, (AbstractContainerMenu class_17032) -> {
            ItemStack class_17992 = this.x();
            if (!class_17992.isEmpty()) {
                this.info(b_0.a("\u5305\u8d5a", 125), new Object[0]);
                InvUtils.shiftClick().slot(this.t());
                this.l();
                return;
            }
            this.b(bb.h);
            this.e((Integer)this.i.get());
        });
    }

    private ItemStack x() {
        Item class_17922 = (Item)this.f.get();
        return this.b((ItemStack class_17992) -> {
            if (class_17992.getItem() == class_17922) {
                Set<ResourceKey<Enchantment>> set = bi.a(class_17992);
                return set.equals(this.h.get());
            }
            return false;
        });
    }

    private void C() {
        if (this.a.get() == ac_0.b) {
            if (this.G <= this.mc.player.experienceLevel) {
                this.c(bb.h);
                return;
            }
            FindItemResult findItemResult = InvUtils.findInHotbar((Item[])new Item[]{Items.EXPERIENCE_BOTTLE});
            if (findItemResult.found()) {
                if (findItemResult.getHand() == null) {
                    InvUtils.swap((int)findItemResult.slot(), (boolean)false);
                } else {
                    Rotations.rotate((double)this.mc.player.getYRot(), (double)90.0, () -> this.mc.gameMode.useItem((Player)this.mc.player, findItemResult.getHand()));
                }
                this.c((Integer)this.b.get());
            } else {
                FindItemResult findItemResult2 = InvUtils.find(class_17992 -> class_17992.getItem() == Items.EXPERIENCE_BOTTLE, (int)0, (int)36);
                if (findItemResult2.found()) {
                    bl.a(findItemResult2.slot());
                    this.l();
                } else {
                    this.warning(b_0.a("\u7fc7\u5cec\u00a5\u00ad", 253), new Object[0]);
                    this.toggle();
                }
            }
            return;
        }
        if (this.G > this.mc.player.experienceLevel) {
            bq.d();
            this.l();
        } else {
            bq.e();
            this.c(bb.h);
        }
    }

    private void D() {
        FindItemResult findItemResult = InvUtils.find((Item[])new Item[]{Items.ANVIL});
        if (!findItemResult.found()) {
            this.warning(b_0.a("\u7ffc\u5cd7\u9407\u78e1", 198), new Object[0]);
            this.toggle();
            return;
        }
        if (!BlockUtils.canPlace((BlockPos)this.D, (boolean)true)) {
            this.warning(b_0.a("\u657f\u6c4a\u65a1\u7ff1\u945e\u78b8", 159), new Object[0]);
            this.toggle();
            return;
        }
        bq.e();
        if (InvUtils.testInMainHand((Item[])new Item[]{Items.ANVIL})) {
            this.info(b_0.a("\u65b6\u7fe6\u9449\u78af", 136), new Object[0]);
            bj.a(this.D, findItemResult.slot(), true, Direction.DOWN);
            this.c(bb.I);
        } else {
            bl.a(findItemResult.slot());
            this.l();
        }
    }

    private void E() {
        int n2;
        ItemStack class_17992 = this.a(this.H);
        ItemStack class_17993 = ItemStack.EMPTY;
        if (!((Boolean)this.e.get()).booleanValue()) {
            class_17993 = this.a(this.I);
        }
        String string = null;
        if (((Boolean)this.c.get()).booleanValue()) {
            string = (String)this.d.get();
        }
        if ((n2 = this.a(class_17992, class_17993, string)) > this.mc.player.experienceLevel) {
            this.G = n2;
            this.b(bb.J);
            return;
        }
        AbstractContainerMenu class_17032 = this.mc.player.containerMenu;
        if (!(class_17032 instanceof AnvilMenu)) {
            if (this.mc.level.getBlockState(this.D).isAir()) {
                this.info(b_0.a("\u88b9\u65e2\u941d\u78fb", 220), new Object[0]);
                this.c(bb.l);
                return;
            }
            this.b(this.D);
            this.l();
            return;
        }
        AnvilMenu class_17062 = (AnvilMenu)class_17032;
        if (class_17062.getSlot(0).getItem() == ItemStack.EMPTY) {
            if (this.a(this.H).getItem() != this.J.getItem()) {
                this.b(bb.h);
                return;
            }
            InvUtils.shiftClick().slot(this.H);
            this.l();
        } else if (!((Boolean)this.e.get()).booleanValue() && class_17062.getSlot(1).getItem() == ItemStack.EMPTY) {
            if (this.a(this.I).getItem() != class_17993.getItem()) {
                this.b(bb.h);
                return;
            }
            InvUtils.shiftClick().slot(this.I);
            this.l();
        } else {
            Component class_25612;
            ItemStack class_17032s = null;
            if (((Boolean)this.c.get()).booleanValue() && (class_17032s = class_17062.getSlot(2).getItem()).getItem() != Items.ENCHANTED_BOOK && ((class_25612 = class_17032s.getCustomName()) == null || !Objects.equals(string, class_25612.getString()))) {
                long l2 = System.currentTimeMillis();
                if (l2 - this.L < 1000L) {
                    this.warning("\u6539\u540d\u8d85\u65f6...", new Object[0]);
                    this.l();
                    return;
                }
                this.L = l2;
                this.info(b_0.a("\u65ec\u54d8", 213), new Object[0]);
                class_17062.setItemName(string);
                EditBox StrongholdPieces$ChestCorridor = ((AnvilScreen)this.mc.gui.screen()).name;
                StrongholdPieces$ChestCorridor.setValue(string);
                StrongholdPieces$ChestCorridor.moveCursorToEnd(false);
                this.mc.player.connection.send((Packet)new ServerboundRenameItemPacket(string));
                this.l();
                return;
            }
            if (class_17062.getCost() > this.mc.player.experienceLevel) {
                this.G = class_17062.getCost();
                this.b(bb.J);
            } else {
                InvUtils.shiftClick().slotId(2);
                this.L = 0L;
                if (((Boolean)this.e.get()).booleanValue()) {
                    this.c(bb.h);
                } else {
                    this.b(bb.h);
                }
            }
        }
    }

    private void F() {
        AbstractContainerMenu class_17032 = this.mc.player.containerMenu;
        if (!(class_17032 instanceof GrindstoneMenu)) {
            if (this.mc.level.getBlockState(this.C).getBlock() != Blocks.GRINDSTONE) {
                this.a(b_0.a("\u78a7\u8fcb\u4fe8\u7fcb\u95bc\u8b4a", 165));
                return;
            }
            this.b(this.C);
            this.l();
            return;
        }
        GrindstoneMenu class_38032 = (GrindstoneMenu)class_17032;
        if (class_38032.getSlot(0).getItem() == ItemStack.EMPTY) {
            if (this.a(this.H).getItem() != this.J.getItem()) {
                this.b(bb.h);
                return;
            }
            InvUtils.shiftClick().slot(this.H);
            this.l();
        } else {
            this.info(b_0.a("\u7924\u9b2b\uff7e", 127), new Object[0]);
            InvUtils.shiftClick().slotId(2);
            this.b(bb.h);
        }
    }

    private void G() {
        Item class_17922 = (Item)this.f.get();
        this.a(this.B, (AbstractContainerMenu class_17032) -> {
            ItemStack class_17993 = this.d((ItemStack class_17992) -> class_17992.getItem() == class_17922);
            if (class_17993.isEmpty()) {
                this.warning("\u65e0\u6cd5\u8865\u7ed9<" + Names.get((Item)class_17922) + ">", new Object[0]);
                this.l();
                return;
            }
            int n2 = this.v();
            InvUtils.shiftClick().slotId(n2);
            this.info(b_0.a("\u6250\u5379\u886a\u59a8", 175), new Object[0]);
            this.b(bb.h);
        });
    }

    private void H() {
        if (this.F.isEmpty()) {
            this.b(bb.h);
            return;
        }
        ResourceKey<Enchantment> class_53212 = this.F.getFirst();
        BlockPos class_23382 = this.A.get(class_53212);
        if (this.mc.player.containerMenu instanceof InventoryMenu) {
            if (class_23382 == null) {
                this.warning("\u627e\u4e0d\u5230<" + Names.get(class_53212) + ">\u5bb9\u5668", new Object[0]);
                this.toggle();
                return;
            }
            if (!bm.a(this.mc.level.getBlockState(class_23382).getBlock().asItem())) {
                this.warning("\u627e\u4e0d\u5230<" + Names.get(class_53212) + ">\u5bb9\u5668", new Object[0]);
                this.l();
                return;
            }
        }
        this.a(class_23382, (AbstractContainerMenu class_17032) -> {
            ItemStack class_17992 = this.a(class_53212);
            if (class_17992.isEmpty()) {
                this.warning("\u65e0\u6cd5\u62ff\u53d6<" + Names.get((ResourceKey)class_53212) + ">", new Object[0]);
                this.l();
                return;
            }
            this.info("\u62ff\u53d6<" + Names.get((ResourceKey)class_53212) + ">", new Object[0]);
            int n2 = this.v();
            InvUtils.shiftClick().slotId(n2);
            this.F.poll();
            if (this.F.isEmpty()) {
                this.b(bb.h);
            } else {
                this.b(bb.G);
            }
        });
    }

    private ItemStack a(ResourceKey<Enchantment> class_53212) {
        return this.d((ItemStack class_17992) -> {
            if (class_17992.getItem() == Items.ENCHANTED_BOOK) {
                Set<ResourceKey<Enchantment>> set = bi.a(class_17992);
                return set.contains(class_53212);
            }
            return false;
        });
    }

    private void I() {
        Set<ResourceKey<Enchantment>> set;
        if (((Boolean)this.e.get()).booleanValue()) {
            ItemStack class_17993 = this.a((ItemStack class_17992) -> {
                if (class_17992.getItem() == this.K) {
                    Component class_25612 = class_17992.getCustomName();
                    boolean bl2 = class_25612 != null && ((String)this.d.get()).equals(class_25612.getString());
                    return !bl2;
                }
                return false;
            });
            if (class_17993.isEmpty()) {
                this.a(b_0.a("\u6568\u545c\u5bdd\u6b84", 81));
                this.y();
                this.toggle();
            } else {
                this.f(this.t());
                this.c(bb.I);
            }
            return;
        }
        ItemStack class_17994 = this.b((ItemStack class_17992) -> class_17992.getItem() == this.f.get());
        if (class_17994.isEmpty()) {
            this.c(bb.t);
            return;
        }
        Set set2 = (Set)this.h.get();
        if (!set2.containsAll(set = bi.a(class_17994))) {
            this.f(this.t());
            this.c(bb.H);
            return;
        }
        Set<ResourceKey<Enchantment>> set3 = bi.a(class_17994, true);
        if (set3.containsAll(set2)) {
            this.c(bb.w);
            return;
        }
        HashSet<ResourceKey<Enchantment>> hashSet = new HashSet<ResourceKey<Enchantment>>(set2);
        hashSet.removeAll(set3);
        bd_0 bd_02 = bi.a(class_17994, hashSet);
        this.a(bd_02);
    }

    private int a(ba_0 ba_02) {
        if (ba_02 instanceof bd_0) {
            bd_0 bd_02 = (bd_0)ba_02;
            if (bd_02.d() instanceof bc_0) {
                int n2 = this.a(bd_02.e());
                if (n2 >= 0) {
                    int n3 = this.t();
                    this.f(n3);
                    this.g(n2);
                    this.m = bb.I;
                    return -2;
                }
                if (n2 == -3) {
                    this.m = bb.G;
                    return -3;
                }
                if (n2 == -2) {
                    return -2;
                }
                this.error("\u610f\u5916\u7684\u72b6\u6001(equip), right :" + n2, new Object[0]);
                return n2;
            }
            int n4 = bl.a(bd_02.f());
            if (n4 >= 0) {
                return n4;
            }
            int n5 = this.a(bd_02.d());
            if (n5 == -2) {
                return -2;
            }
            int n6 = this.a(bd_02.e());
            if (n6 == -2) {
                return -2;
            }
            if (n5 == -3 || n6 == -3) {
                this.m = bb.G;
                return -3;
            }
            if (n5 < 0) {
                this.error("\u610f\u5916\u7684\u72b6\u6001(book), left :" + n5, new Object[0]);
                return n5;
            }
            if (n6 < 0) {
                this.error("\u610f\u5916\u7684\u72b6\u6001(book), right :" + n6, new Object[0]);
                return n6;
            }
            this.f(n5);
            this.g(n6);
            this.m = bb.I;
            return -2;
        }
        if (ba_02 instanceof bb_0) {
            bb_0 bb_02 = (bb_0)ba_02;
            int n7 = bl.a(bb_02.d());
            if (n7 >= 0) {
                return n7;
            }
            this.F.add(bb_02.d());
            return -3;
        }
        throw new IllegalStateException(b_0.a("\u4e08\u53ea\u80f8\u7681\u60c0\u51b0", 5));
    }

    private void f(int n2) {
        this.H = n2;
        this.J = this.a(n2);
    }

    private void g(int n2) {
        this.I = n2;
    }

    private int a(ItemStack class_17992, ItemStack class_17993, String string) {
        this.z.getSlot(0).setByPlayer(class_17992);
        if (!class_17993.isEmpty()) {
            this.z.getSlot(1).setByPlayer(class_17993);
        }
        if (string != null) {
            this.z.setItemName(string);
        }
        this.z.createResult();
        return this.z.getCost();
    }

    @Override
    public void onDeactivate() {
        super.onDeactivate();
        bq.e();
    }
}

