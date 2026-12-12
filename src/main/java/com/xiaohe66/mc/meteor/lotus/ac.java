/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import com.xiaohe66.mc.meteor.lotus.af;
import com.xiaohe66.mc.meteor.lotus.al;
import com.xiaohe66.mc.meteor.lotus.aq;
import com.xiaohe66.mc.meteor.lotus.ay;
import com.xiaohe66.mc.meteor.lotus.b_0;
import com.xiaohe66.mc.meteor.lotus.ba;
import com.xiaohe66.mc.meteor.lotus.bb;
import com.xiaohe66.mc.meteor.lotus.bj;
import com.xiaohe66.mc.meteor.lotus.bl;
import com.xiaohe66.mc.meteor.lotus.bm;
import com.xiaohe66.mc.meteor.lotus.bp;
import com.xiaohe66.mc.meteor.lotus.bq;
import com.xiaohe66.mc.meteor.lotus.bz;
import fi.dy.masa.litematica.data.DataManager;
import fi.dy.masa.litematica.data.SchematicHolder;
import fi.dy.masa.litematica.schematic.LitematicaSchematic;
import fi.dy.masa.litematica.schematic.placement.SchematicPlacement;
import fi.dy.masa.litematica.schematic.placement.SchematicPlacementManager;
import fi.dy.masa.litematica.world.SchematicWorldHandler;
import fi.dy.masa.litematica.world.WorldSchematic;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileAttribute;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import meteordevelopment.meteorclient.gui.GuiTheme;
import meteordevelopment.meteorclient.gui.widgets.WWidget;
import meteordevelopment.meteorclient.gui.widgets.containers.WTable;
import meteordevelopment.meteorclient.gui.widgets.containers.WVerticalList;
import meteordevelopment.meteorclient.gui.widgets.pressable.WButton;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.StringSetting;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.utils.misc.Names;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import meteordevelopment.meteorclient.utils.player.Rotations;
import meteordevelopment.meteorclient.utils.player.SlotUtils;
import meteordevelopment.meteorclient.utils.world.BlockUtils;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AnvilBlock;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Block;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.network.protocol.game.ServerboundRenameItemPacket;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.world.inventory.CartographyTableMenu;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AnvilScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import org.apache.commons.io.FileUtils;
import org.apache.commons.lang3.StringUtils;

public class ac
extends ay {
    public final Setting<Integer> a;
    public final Setting<Boolean> b;
    public final Setting<Integer> f;
    public final Setting<String> g;
    public final Setting<String> h;
    public final Setting<Boolean> i;
    private static final SchematicPlacementManager l = DataManager.getSchematicPlacementManager();
    private static final int v = 128;
    private static final int w = 2;
    public BlockPos x;
    public BlockPos y;
    public BlockPos z;
    public BlockPos A;
    public BlockPos B;
    public BlockPos C;
    public String D;
    public final Map<Item, List<BlockPos>> E;
    public final List<List<BlockPos>> F;
    public final Map<Item, Integer> G;
    public final Map<Item, Integer> H;
    public Item I;
    public int J;
    public BlockPos K;
    public final List<BlockPos> L;
    public BlockPos M;
    public boolean N;
    public WorldSchematic O;
    public int P;
    public int Q;
    public BlockPos R;

    public ac() {
        super(b_0.a("G\u523c\u56f4\u5e02", 10), b_0.a("\u81ae\u52ec\u6217\u5334\u5774\u56ba\u757fl\u4e81\u5774\u6babmhd\u9744\u89c5\u6469\u9109x\b+017i\u5272\u56ba\u5e37\u53b4z\u4f3b\u756chd\u62d1\u5f35\u53db\u70fd\u5f81\u983f\u666b\u5da2\u4e4e\u8996\u3046\u8821\u7e9d\u7bf5\u9744\u6394\u4fdf\u7a3e\u5774\u56ba\u3045\u73ff\u74c7\u673b\u3045\u9485\u7863\u54c8\u7e8b\u9ac8\u74b2\u3046\u7575xu*|z\u538f\u6081\u530b\u52ed\u5f44\u5395\u3046", 68));
        this.a = this.j.add((Setting)((IntSetting.Builder)((IntSetting.Builder)((IntSetting.Builder)new IntSetting.Builder().name(b_0.a("\u989b\u5910\u8863\u8d21\u91c9", 6))).description(b_0.a("\u88a6\u8de4\u6535\u00ef\u00e3\u8130\u5cd2\u59d9\u88a6\u7647\u65b3\u910c", 195))).min(0).sliderMax(64).defaultValue(32)).build());
        this.b = this.j.add((Setting)((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)new BoolSetting.Builder().name(b_0.a("\u81cb\u5289\u545c\u542c", 33))).description(b_0.a("\u8144\u5206\u5ca8\u62be\u546f\u579e\u5650\u7595\u63a7\u623b\u5fdf\u54a3\u795e\u54d3\u54a3", 174))).defaultValue(true)).build());
        this.f = this.j.add((Setting)((IntSetting.Builder)((IntSetting.Builder)((IntSetting.Builder)new IntSetting.Builder().name(b_0.a("\u66b1\u506f\u65c5\u95c7\u001bGZPX\u001a", 51))).description(b_0.a("\u75bd\u5b0a\u4e86\u5fa6\u5488\u7602\u6604\u50da\u6570\u9572", 134))).min(0).sliderMax(2000).defaultValue(200)).build());
        this.g = this.j.add((Setting)((StringSetting.Builder)((StringSetting.Builder)((StringSetting.Builder)((StringSetting.Builder)new StringSetting.Builder().name(b_0.a("\u62f4\u5f10\u8d8e\u5fe5I\u7699\u5b98H", 97))).description(b_0.a("\u622d\u5fc9\u653f\u4e4e\u7640\u5b41\u00cb\u00db\u00d0\u00dd\u00d5\u00d9\u00cc\u00d1\u00db\u00cb\u653f\u4e4e\u5981\u763c\u8d57\u5f3c\u0094\u0098\u4f56\u6581\u54b6\u4fa2\u8152\u5210\u830f\u536e\u7656\u5fed\u4eb3\u763c\u622d\u5fc9", 184))).defaultValue("lotus/map")).onChanged(this::b)).build());
        this.h = this.j.add((Setting)((StringSetting.Builder)((StringSetting.Builder)new StringSetting.Builder().name(b_0.a("\u622c\u5fc8\u54b4\u7949", 185))).description(b_0.a("\u979f\u891e\u62cc\u53ef\u620a\u5fee\u761b\u6518\u4e69\u5492\u796f\u00b3\u00bf\u4e92\u891e\u5eb9\u62f6\u5cca\u5492\u00b3\u00bf\u5985\u4eb5\u4fe0\u75b7\u826e\u6518\u9088\u5368\u5299\u5f9f", 159))).build());
        this.i = this.j.add((Setting)((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)new BoolSetting.Builder().name(b_0.a("\u52b3\u5965\u53b8", 174))).description(b_0.a("\u4fb6\u75e1\u5284\u97c9\u8948\u5181\u52d4\u5902\u53df", 201))).defaultValue(false)).onChanged(this::a)).build());
        this.E = new HashMap<Item, List<BlockPos>>();
        this.F = new LinkedList<List<BlockPos>>();
        this.G = new HashMap<Item, Integer>();
        this.H = new HashMap<Item, Integer>();
        this.L = new ArrayList<BlockPos>();
        this.a(bb.aa, this::M);
        this.a(bb.ab, this::J);
        this.a(bb.t, this::I);
        this.a(bb.e, this::w);
        this.a(bb.h, this::x);
        this.a(bb.b, this::H);
        this.a(bb.ac, this::P);
        this.a(bb.k, this::G);
        this.a(bb.ad, this::F);
        this.a(bb.I, this::E);
        this.a(bb.ae, this::D);
        this.a(bb.af, this::C);
        this.a(bb.ag, this::O);
    }

    @Override
    protected boolean a() {
        return true;
    }

    @Override
    protected boolean b() {
        return this.m != bb.g && this.m != bb.h;
    }

    @Override
    public void onActivate() {
        if (this.F.isEmpty()) {
            this.warning(b_0.a("\u544f\u52c8\u522d\u6cc1\u6769\u527d\u59ab\u5376L@\u818a\u52c8\u527d\u59ab\u5376", 96), new Object[0]);
            this.a(true);
            if (this.F.isEmpty()) {
                this.warning(b_0.a("\u81c6\u5284\u5231\u59e7\u533a\u591d\u8d09", 44), new Object[0]);
                this.toggle();
                return;
            }
        }
        super.onActivate();
        bq.f();
        this.warning("\u5ef6\u8fdf\u542f\u52a8...", new Object[0]);
        this.d(bb.aa);
    }

    private void w() {
        this.T();
        this.P = 0;
        this.Q = 0;
        this.O = SchematicWorldHandler.getSchematicWorld();
        this.Q();
        this.K();
    }

    private void x() {
        Item class_17922;
        BlockState class_26802;
        Object object2;
        ArrayList<BlockPos> arrayList;
        AABB class_2383;
        List<BlockPos> class_2383L;
        block14: {
            do {
                class_2383L = this.F.get(this.P);
                this.R = class_2383L.get(this.Q);
                List<BlockPos> list = this.a(this.R);
                arrayList = new ArrayList<BlockPos>(list.size());
                for (BlockPos object2a : list) {
                    BlockState class_26803 = this.O.getBlockState(object2a);
                    if (class_26803.isAir()) continue;
                    class_26802 = this.mc.level.getBlockState(object2a);
                    class_17922 = class_26803.getBlock().asItem();
                    if (class_17922 == class_26802.getBlock().asItem()) continue;
                    if (!class_26802.isAir() && class_26802.getBlock() != Blocks.WATER) {
                        this.L.add(object2a);
                        continue;
                    }
                    arrayList.add(object2a);
                }
                if (!this.L.isEmpty()) {
                    this.m = bb.b;
                    return;
                }
                if (!arrayList.isEmpty()) break block14;
                ++this.Q;
            } while (this.Q < class_2383L.size());
            this.K();
            return;
        }
        class_2383 = this.mc.player.getBoundingBox();
        if (!class_2383.intersects(new AABB(this.R))) {
            this.a(this.R, 0, bb.h);
            return;
        }
        boolean bl2 = true;
        BlockPos class_26804 = null;
        Iterator<BlockPos> object2it = arrayList.iterator();
        while (object2it.hasNext()) {
            BlockPos class_23382 = object2it.next();
            class_26802 = this.O.getBlockState(class_23382);
            final Item class_17922f = class_26802.getBlock().asItem();
            class_17922 = class_17922f;
            ItemStack class_17993 = this.a((ItemStack class_17992) ->
                    class_17992.getItem() == class_17922f);
            if (class_17993.isEmpty()) {
                this.info(b_0.a("\u7f12\u5c39\u7241\u54e9\u0004\b\u91e5\u6598\u68e8\u67cd\u7241\u54e9\u91e7", 40), new Object[0]);
                this.K();
                return;
            }
            if (class_2383.intersects(new AABB(class_23382))) continue;
            bl2 = false;
            if (this.P % 2 == 0) {
                if (class_23382.getX() >= this.R.getX() - 2) continue;
                class_26804 = class_23382;
                continue;
            }
            if (class_23382.getX() <= this.R.getX() + 2) continue;
            class_26804 = class_23382;
        }
        if (bl2) {
            int[] nArray;
            this.info(b_0.a("\u53aa\u80b8\u6364\u4f0a\u815f\u4e4e\u4ec3ie\u5c58\u8b90\u79be\u52ed", 69), new Object[0]);
            if (this.P % 2 == 0) {
                int[] nArray2 = new int[4];
                nArray2[0] = -1;
                nArray2[1] = -2;
                nArray2[2] = 1;
                nArray = nArray2;
                nArray2[3] = 2;
            } else {
                int[] nArray3 = new int[3];
                nArray3[0] = 1;
                nArray3[1] = 1;
                nArray = nArray3;
                nArray3[2] = -2;
            }
            for (int class_23383 : nArray) {
                BlockState class_26803;
                BlockPos class_23384 = this.R.offset(class_23383, 0, 0);
                BlockState class_26805 = this.O.getBlockState(class_23384);
                if (!class_26805.isAir() && !bm.b((class_26803 = this.mc.level.getBlockState(class_23384)).getBlock().asItem())) continue;
                this.a(class_23384, 0, bb.h);
                return;
            }
            this.warning("\u627e\u4e0d\u5230\u53ef\u4ee5\u79fb\u52a8\u7684\u4f4d\u7f6e...", new Object[0]);
        } else if (class_26804 != null) {
            this.info(b_0.a("\u68e4\u6d6f\u5214\u5269\u9746\u51de\u7394\u953d\u8bcb\b\u0004\u56fa\u539f\u4fca\u5929", 36), new Object[0]);
            --this.Q;
        }
    }

    private void C() {
        Component class_25612;
        ItemStack class_17993 = this.a((ItemStack class_17992) -> class_17992.getItem() == Items.FILLED_MAP);
        if (class_17993.isEmpty()) {
            this.y();
            this.N();
            this.m = bb.aa;
            this.info("\u6682\u505c\u4e00\u4f1a, \u7b49\u5f85\u6c34\u6536\u56de...", new Object[0]);
            this.c((Integer)this.f.get());
            return;
        }
        MapItemSavedData class_222 = MapItem.getSavedData((ItemStack)class_17993, (Level)this.mc.level);
        if (!class_222.locked) {
            this.m = bb.ae;
            return;
        }
        if (((Boolean)this.b.get()).booleanValue() && ((class_25612 = class_17993.getCustomName()) == null || !this.D.equals(class_25612.getString()))) {
            this.m = bb.I;
            return;
        }
        BlockPos class_25612b = this.d(this.A);
        if (this.a(class_25612b, 1.0)) {
            this.info(b_0.a("\u5204\u5fc9\u6577\u512c\u6259\u5488", 73), new Object[0]);
            this.a(class_25612b, 0, bb.af);
            return;
        }
        this.a(this.A, (AbstractContainerMenu class_17032) -> {
            this.info(b_0.a("\u650d\u5156\u6223\u54f2\u5703\u56cd", 51), new Object[0]);
            InvUtils.shiftClick().slot(this.t());
            this.l();
        });
    }

    private void D() {
        if (this.mc.level.getBlockState(this.B).getBlock() != Blocks.CARTOGRAPHY_TABLE) {
            this.warning(b_0.a("\u524f\u5687\u5389\u4f34\u7f17\u9560\u8b96UY\u7a74\u5477\u91b4\u5456", 121), new Object[0]);
            this.e(bb.ae);
            return;
        }
        BlockPos class_23382 = this.d(this.B);
        if (this.a(class_23382, 1.0)) {
            this.info(b_0.a("\u5220\u5fed\u525b\u5693\u539d", 109), new Object[0]);
            this.a(class_23382, 0, bb.ae);
            return;
        }
        if (this.mc.player.containerMenu instanceof InventoryMenu) {
            if (class_23382 != this.B) {
                bj.b(this.B, Direction.UP);
            } else {
                bj.c(this.B);
            }
            this.l();
        } else {
            AbstractContainerMenu class_17032 = this.mc.player.containerMenu;
            if (class_17032 instanceof CartographyTableMenu) {
                CartographyTableMenu class_39102 = (CartographyTableMenu)class_17032;
                ItemStack class_17032i = null;
                if (class_39102.getSlot(0).getItem().isEmpty()) {
                    class_17032i = this.a((ItemStack class_17992) -> class_17992.getItem() == Items.FILLED_MAP);
                    if (class_17032i.isEmpty()) {
                        this.warning(b_0.a("\u8e7e\u4edf\u6c74\u67dc\u5d27\u7e0d\u52e3\u7651\u57e5\u562b\u00f9\u00f5\u9118\u6565\u7e0d\u52e3", 213), new Object[0]);
                        this.a(bb.k);
                        return;
                    }
                    MapItemSavedData class_222 = MapItem.getSavedData((ItemStack)class_17032i, (Level)this.mc.level);
                    if (class_222.locked) {
                        this.info(b_0.a("\u5d2d\u95de\u5b45\u00f3\u00ff\u4ed2\u97df\u895e\u95de\u5b45", 223), new Object[0]);
                        this.a(bb.I);
                        return;
                    }
                    InvUtils.shiftClick().slot(this.t());
                } else if (class_39102.getSlot(1).getItem().isEmpty()) {
                    class_17032i = this.a((ItemStack class_17992) -> class_17992.getItem() == Items.GLASS_PANE);
                    if (class_17032i.isEmpty()) {
                        this.warning(b_0.a("\u8e14\u4eb5\u6c1e\u67b6\u7304\u743c\u67c0\u0093\u009f\u5304\u88da\u7e66", 191), new Object[0]);
                        this.a(bb.k);
                        return;
                    }
                    InvUtils.shiftClick().slot(this.t());
                } else if (!class_39102.getSlot(2).getItem().isEmpty()) {
                    this.info(b_0.a("\u95c4\u5b5f\u57f5\u563b", 197), new Object[0]);
                    InvUtils.shiftClick().slotId(2);
                    this.a((Boolean)this.b.get() != false ? bb.I : bb.af);
                }
                this.l();
            }
        }
    }

    private void E() {
        if (!((Boolean)this.b.get()).booleanValue()) {
            this.C();
            return;
        }
        AbstractContainerMenu class_17032 = this.mc.player.containerMenu;
        if (class_17032 instanceof AnvilMenu) {
            AnvilMenu class_17062 = (AnvilMenu)class_17032;
                ItemStack class_17032j = null;
            if (class_17062.getSlot(0).getItem().isEmpty()) {
                class_17032j = this.a((java.util.function.Predicate<ItemStack>)this::a);
                if (class_17032j.isEmpty()) {
                    this.a(bb.af);
                    return;
                }
                InvUtils.shiftClick().slot(this.t());
            } else {
                class_17032j = class_17062.getSlot(2).getItem();
                Component class_25612 = class_17032j.getCustomName();
                if (class_25612 == null || !this.D.equals(class_25612.getString())) {
                    this.info(b_0.a("\u54e5\u5495\u57a8\u5666\u00a2\u00b8\u00bd\u00eb", 152), new Object[]{this.D});
                    class_17062.setItemName(this.D);
                    EditBox StrongholdPieces$ChestCorridor = ((AnvilScreen)this.mc.gui.screen()).name;
                    StrongholdPieces$ChestCorridor.setValue(this.D);
                    StrongholdPieces$ChestCorridor.moveCursorToEnd(false);
                    this.mc.player.connection.send((Packet)new ServerboundRenameItemPacket(this.D));
                } else {
                    this.info(b_0.a("\u545a\u542a\u5bab\u6237\u001d\u0007\u0002T", 39), new Object[]{this.D});
                    InvUtils.shiftClick().slotId(2);
                    this.a(bb.af);
                    return;
                }
            }
            this.l();
            return;
        }
        if (this.mc.player.experienceLevel < 1) {
            ItemStack class_17993 = this.a((ItemStack class_17992) -> class_17992.getItem() == Items.EXPERIENCE_BOTTLE);
            if (class_17993.isEmpty()) {
                this.info(b_0.a("\u7f9e\u5cb5\u00fc\u00f4\u0088\u0084\u52e9\u5f24\u88c1\u7e7d", 164), new Object[0]);
                this.m = bb.k;
            } else {
                bl.a(this.t());
                Rotations.rotate((double)this.mc.player.getYRot(), (double)90.0, () -> this.mc.gameMode.useItem((Player)this.mc.player, InteractionHand.MAIN_HAND));
                this.c(20);
            }
            return;
        }
        BlockPos class_23382 = this.d(this.C);
        if (this.a(class_23382, 1.0)) {
            this.info(b_0.a("\u5284\u5f49\u9408\u78ee", 201), new Object[0]);
            this.a(class_23382, 0, bb.I);
            return;
        }
        if (!(this.mc.level.getBlockState(this.C).getBlock() instanceof AnvilBlock)) {
            ItemStack class_17032k = this.a((ItemStack class_17992) -> class_17992.getItem() == Items.ANVIL);
            if (class_17032k.isEmpty()) {
                this.info(b_0.a("\u94e4\u7802\u637a\u576a\u4e31\u80e9\u5320\u6c84\u672c\u94e4\u7802\t\u0005\u5268\u5fa5\u8840\u7efc", 37), new Object[0]);
                this.m = bb.k;
                return;
            }
            this.info(b_0.a("\u8867\u653c\u94c3\u7825", 2), new Object[0]);
            bl.a(this.t());
            bj.d(this.C);
            this.l();
            return;
        }
        if (this.mc.player.containerMenu instanceof InventoryMenu) {
            if (class_23382 != this.C) {
                bj.b(this.C, Direction.UP);
            } else {
                bj.c(this.C);
            }
            this.l();
        }
    }

    private boolean a(ItemStack class_17992) {
        if (class_17992.getItem() != Items.FILLED_MAP) {
            return false;
        }
        Component class_25612 = class_17992.getCustomName();
        return class_25612 == null || !this.D.equals(class_25612.getString());
    }

    private void F() {
        ItemStack class_17993 = this.a((ItemStack class_17992) -> class_17992.getItem() == Items.FILLED_MAP);
        if (!class_17993.isEmpty()) {
            this.warning(b_0.a("\u57dd\u5613\u7e35\u52db\u5b61\u62fd", 237), new Object[0]);
            this.m = bb.ae;
            return;
        }
        if (!(this.mc.player.containerMenu instanceof InventoryMenu)) {
            this.a(bb.ad);
            return;
        }
        ItemStack class_17994 = this.a((ItemStack class_17992) -> class_17992.getItem() == Items.MAP);
        if (class_17994.isEmpty()) {
            this.m = bb.k;
            return;
        }
        if (this.a(this.y, 2.0)) {
            this.warning(b_0.a("\u52f1\u5f3c\u578c\u5642\u4e91\u5f7f", 188), new Object[0]);
            this.a(this.y, 1, bb.ad);
            return;
        }
        int n2 = this.t();
        if (n2 != this.mc.player.getInventory().getSelectedSlot()) {
            bl.a(n2);
            this.l();
            return;
        }
        this.warning("\u7ed8\u5236\u5730\u56fe, \u5e76\u7b49\u5f85\u52a0\u8f7d...", new Object[0]);
        this.mc.gameMode.useItem((Player)this.mc.player, InteractionHand.MAIN_HAND);
        this.c((Integer)this.f.get());
    }

    private void G() {
        boolean bl2;
        boolean bl3;
        int i5;
        Inventory class_16612 = this.mc.player.getInventory();
        boolean bl4 = false;
        boolean bl5 = false;
        boolean bl6 = false;
        boolean bl7 = false;
        for (i5 = 0; i5 < 36; ++i5) {
            Item class_17922 = class_16612.getItem(i5).getItem();
            if (class_17922 == Items.GLASS_PANE) {
                bl5 = true;
                continue;
            }
            if (class_17922 == Items.MAP) {
                bl4 = true;
                continue;
            }
            if (class_17922 == Items.ANVIL) {
                bl6 = true;
                continue;
            }
            if (class_17922 != Items.EXPERIENCE_BOTTLE) continue;
            bl7 = true;
        }
        bl3 = !bl6 && !(this.mc.level.getBlockState(this.C).getBlock() instanceof AnvilBlock);
        boolean bl8 = bl2 = !bl7 && this.mc.player.experienceLevel < 1;
        if (bl4 && bl5 && !bl3 && !bl2) {
            this.a(bb.ad);
            return;
        }
        BlockPos class_23382 = this.d(this.z);
        if (this.a(class_23382, 1.0)) {
            this.info(b_0.a("\u5256\u5f9b\u887e\u7ec2", 27), new Object[0]);
            this.a(class_23382, 0, bb.k);
            return;
        }
        boolean bl9 = !bl4;
        boolean bl10 = !bl5;
        Direction class_23502 = class_23382 != this.z ? Direction.UP : null;
        this.a(this.z, class_23502, (AbstractContainerMenu class_17032) -> {
            ItemStack class_17993 = this.d((ItemStack class_17992) -> {
                Item class_17922 = class_17992.getItem();
                return bl9 && class_17922 == Items.MAP || bl10 && class_17922 == Items.GLASS_PANE || bl3 && class_17922 == Items.ANVIL || bl2 && class_17922 == Items.EXPERIENCE_BOTTLE;
            });
            if (class_17993.isEmpty()) {
                this.warning(b_0.a("\u655f\u6c6a\u88da\u7e66\u0093\u009f\u7ab2\u54b1\u9172\u5490", 191), new Object[0]);
                this.e(bb.k);
                return;
            }
            int n2 = this.p();
            if (n2 != -1) {
                this.info(b_0.a("\u8834\u7e88kqt\"", 81), new Object[]{Names.get((ItemStack)class_17993)});
                if (class_17993.getItem() == Items.EXPERIENCE_BOTTLE) {
                    InvUtils.shiftClick().slotId(this.v());
                } else {
                    int n3 = SlotUtils.indexToId((int)n2);
                    bl.d(this.v(), n3);
                }
                this.l();
            } else {
                ItemStack class_17994 = this.a((ItemStack class_17992) -> bm.b(class_17992.getItem()));
                if (!class_17994.isEmpty()) {
                    this.info(b_0.a("\u807b\u53b2\u6c16\u67be\u7acd\u4ffa\u009b\u0097\u4e95\u5fb4\u5787\u6b58\u008d\u0097\u0092\u00c4", 183), new Object[]{Names.get((ItemStack)class_17994)});
                    InvUtils.drop().slot(this.t());
                    this.l();
                    return;
                }
                this.warning(b_0.a("\u8e7b\u4eda\u6c71\u67d9\u7aaa\u4f9d\u00fc\u00f0\u4ec4\u6c71\u67d9\u533f\u4ef2\u5fd3\u7654\u57e0\u6b3f\u00fc\u00f0\u7add\u54de\u911d\u54ff", 208), new Object[0]);
                this.e(bb.k);
            }
        });
    }

    private void H() {
        BlockState class_26802;
        while (true) {
            if (this.M == null) {
                if (this.L.isEmpty()) {
                    this.m = bb.ac;
                    return;
                }
                this.M = this.L.removeFirst();
            }
            class_26802 = this.O.getBlockState(this.M);
            BlockState class_26803 = this.mc.level.getBlockState(this.M);
            Item class_17922 = class_26802.getBlock().asItem();
            if (class_17922 != class_26803.getBlock().asItem() && !class_26803.isAir()) break;
            this.M = null;
        }
        if (this.b(this.M, 4.1)) {
            BlockPos class_26802p = new BlockPos(this.M.getX(), this.R.getY(), this.R.getZ());
            this.a(class_26802p, 1, bb.b);
            return;
        }
        bq.i();
        bp.a(this.M, () -> BlockUtils.breakBlock((BlockPos)this.M, (boolean)true));
    }

    private void I() {
        List<BlockPos> object;
        if (this.I == null) {
            if (this.H.isEmpty()) {
                this.J();
                return;
            }
            object = this.F.get(this.P);
            int n2 = Math.clamp((long)this.Q, 0, object.size() - 1);
            Vec3 class_2432 = Vec3.atCenterOf(((BlockPos)object.get(n2)));
            Vec3 class_2433 = this.mc.player.position();
            double d2 = Double.MAX_VALUE;
            BlockPos class_23382 = null;
            Item class_17922 = null;
            for (Item class_17923 : this.H.keySet()) {
                List<BlockPos> list = this.E.get(class_17923);
                for (BlockPos class_23383 : list) {
                    double d3;
                    Vec3 class_2434 = Vec3.atCenterOf(class_23383);
                    double d4 = class_2432.distanceTo(class_2434);
                    double d5 = Math.min(d4, d3 = class_2433.distanceTo(class_2434));
                    if (!(d5 < d2)) continue;
                    d2 = d5;
                    class_23382 = class_23383;
                    class_17922 = class_17923;
                }
            }
            if (class_23382 == null) {
                String string = this.H.keySet().stream().map(Names::get).collect(Collectors.joining(","));
                this.a("\u65e0\u6cd5\u8865\u8d27, \u7f3a\u5c11\u8865\u7ed9\u70b9: " + (String)string);
                return;
            }
            this.K = class_23382;
            this.I = class_17922;
            this.J = this.H.remove(class_17922) + (Integer)this.a.get();
        }
        if (this.a(this.K, 3.0)) {
            this.info(b_0.a("\u523d\u5ff0\u8815\u8d57JPU\u0003PMPU\u0003", 112), new Object[]{Names.get((Item)this.I), this.J});
            this.a(this.K, 2, bb.t);
            return;
        }
        al objecta = (al)Modules.get().get(al.class);
        if (objecta.b() || ((af)objecta).m() > 0) {
            return;
        }
        this.a(this.K, (AbstractContainerMenu class_17032) -> {
            if (this.r()) {
                ItemStack class_17993;
                this.info(b_0.a("\u803f\u53f6\u6e12\u4e75\u00df\u00d3\u5cee\u8b26\u6ef6\u74f5", 243), new Object[0]);
                Map<Item, Integer> map = this.L();
                Item class_17922 = this.a(map);
                if (class_17922 != Items.AIR && !(class_17993 = this.a((ItemStack class_17992) -> class_17992.getItem() == class_17922)).isEmpty()) {
                    this.info(b_0.a("\u4ed4\u5ff5\u6516\u75de\u57c6\u6b19\u00cc\u00d6\u00d3\u0085", 246), new Object[]{Names.get((Item)class_17922)});
                    InvUtils.drop().slot(this.t());
                    this.l();
                    return;
                }
                this.warning(b_0.a("\u6502\u6c37\u6ee7\u74e4\u802e\u53e7\u00ce\u00c2\u5cff\u8b37\u6596\u74e4", 226), new Object[0]);
                this.b(bb.ag);
                return;
            }
            ItemStack class_17994 = this.d((ItemStack class_17992) -> class_17992.getItem() == this.I);
            if (class_17994.isEmpty()) {
                this.warning(b_0.a("\u65bc\u6c89\u8839\u8d7bf|y/p|\u7a51\u5452\u9191\u5473", 92), new Object[]{Names.get((Item)this.I)});
                this.e(bb.ab);
                return;
            }
            int n2 = class_17994.getCount();
            InvUtils.shiftClick().slotId(this.v());
            if (this.J <= n2) {
                this.I = null;
                this.a(bb.t);
            } else {
                this.J -= n2;
            }
            this.l();
        });
    }

    private Item a(Map<Item, Integer> map) {
        for (Map.Entry<Item, Integer> entry : map.entrySet()) {
            Item class_17922 = entry.getKey();
            if (this.G.containsKey(class_17922)) {
                if (entry.getValue() <= this.G.get(class_17922) + 64) continue;
                return class_17922;
            }
            return class_17922;
        }
        return Items.AIR;
    }

    private void J() {
        Map<Item, Integer> map = this.L();
        this.H.clear();
        for (Map.Entry<Item, Integer> entry : this.G.entrySet()) {
            Item class_17922 = entry.getKey();
            int n2 = entry.getValue();
            Integer n3 = map.get(class_17922);
            if (n3 == null) {
                this.H.put(class_17922, n2);
                continue;
            }
            if (n3 >= n2) continue;
            this.H.put(class_17922, n2 - n3);
        }
        if (this.H.isEmpty()) {
            this.m = bb.h;
        } else {
            this.I = null;
            this.m = bb.t;
        }
    }

    private void K() {
        block7: {
            int n2 = 5;
            int n3 = this.P;
            do {
                if (this.P >= this.F.size()) {
                    this.S();
                    return;
                }
                this.G.clear();
                int n4 = n2 * this.P;
                int n5 = n4 + n2 - 1;
                n5 = Math.min(n5, 127);
                for (int i2 = n4 = Math.clamp((long)n4, 0, n5 - 2); i2 <= n5; ++i2) {
                    for (int i3 = 0; i3 < 128; ++i3) {
                        BlockPos class_23382 = this.x.offset(i3, 0, i2);
                        BlockState class_26802 = this.O.getBlockState(class_23382);
                        if (class_26802.isAir()) continue;
                        BlockState class_26803 = this.mc.level.getBlockState(class_23382);
                        Item class_17922 = class_26802.getBlock().asItem();
                        if (class_17922 == class_26803.getBlock().asItem()) continue;
                        if (class_26803.getBlock() == Blocks.VOID_AIR) {
                            this.warning(b_0.a("\u53a3\u57ce\u67b3\u5239\u8fe4\u00b5\u00b9\u7a94\u5497\u9154\u54b6", 153), new Object[0]);
                            this.e(bb.h);
                            return;
                        }
                        this.G.merge(class_17922, 1, Integer::sum);
                    }
                }
                if (!this.G.isEmpty()) break block7;
                ++this.P;
            } while (this.P < this.F.size());
            if (n3 == 0) {
                this.S();
            } else {
                this.P = 0;
                this.Q = 0;
            }
            return;
        }
        this.info(b_0.a("\u5ff9\u5932\u62aa\u5389\u7bd5\u00a2\u00dc\u008a\u00a4\u88b5\u00d5\u00d9\u5188\u00a2\u00dc\u008a\u00a4\u88b5", 249), new Object[]{this.P + 1, this.F.size()});
        this.Q = 0;
        this.J();
    }

    private Map<Item, Integer> L() {
        Inventory class_16612 = this.mc.player.getInventory();
        HashMap<Item, Integer> hashMap = new HashMap<Item, Integer>();
        for (int i2 = 0; i2 < 36; ++i2) {
            ItemStack class_17992 = class_16612.getItem(i2);
            Item class_17922 = class_17992.getItem();
            if (!bm.b(class_17922)) continue;
            hashMap.merge(class_17922, class_17992.getCount(), Integer::sum);
        }
        return hashMap;
    }

    private void M() {
        Object object;
        String string = (String)this.h.get();
        if (StringUtils.isBlank((CharSequence)string)) {
            this.warning(b_0.a("\u62fd\u67b4\u6228\u5fcc\u9040\u62ee\u53cd\u5b31\u6b68\u0091\u009d\u7e6e\u67e2", 189), new Object[0]);
            this.toggle();
            return;
        }
        String[] stringArray = string.split(",");
        SchematicPlacement schematicPlacement = l.getSelectedSchematicPlacement();
        if (schematicPlacement != null && schematicPlacement.isEnabled()) {
            object = schematicPlacement.getSchematicFile();
            if (object != null) {
                for (String string2 : stringArray) {
                    if (!string2.equals(schematicPlacement.getName())) continue;
                    this.info(b_0.a("\u7e81\u7e8b\u6235\u5316", 102), new Object[0]);
                    this.D = string2;
                    this.w();
                    return;
                }
            }
            schematicPlacement.setEnabled(false);
        }
        object = (String)this.g.get() + File.separator + stringArray[0] + ".litematic";
        Path path = DataManager.getSchematicsBaseDirectory().resolve((String)object);
        LitematicaSchematic litematicaSchematic = SchematicHolder.getInstance().getOrLoad(path);
        if (litematicaSchematic == null) {
            this.warning(b_0.a("\u621c\u5ff8\u650e\u4e7f\u5229\u8ff4\u59b8\u8dac\u00b3\u00a9\u00ac\u00fa", 137), new Object[]{path});
            return;
        }
        SchematicPlacement schematicPlacement2 = SchematicPlacement.createFor((LitematicaSchematic)litematicaSchematic, (BlockPos)this.x, (String)stringArray[0], (boolean)true, (boolean)true);
        l.addSchematicPlacement(schematicPlacement2, false);
        l.setSelectedSchematicPlacement(schematicPlacement2);
        this.D = stringArray[0];
        this.warning(b_0.a("\u52bf\u8f62\u628a\u5f6e%?:l", 31), new Object[]{path.getFileName()});
        this.c(bb.e);
    }

    private void N() {
        SchematicPlacement schematicPlacement = l.getSelectedSchematicPlacement();
        if (schematicPlacement != null && schematicPlacement.isEnabled()) {
            this.warning(b_0.a("\u7920\u96bf\u624e\u5faa\u00fb\u00e1\u00fb\u00fe\u00a8", 219), new Object[]{schematicPlacement.getName()});
            schematicPlacement.setEnabled(false);
            String string2 = Stream.of(((String)this.h.get()).split(",")).filter(string -> !string.equals(schematicPlacement.getName())).collect(Collectors.joining(","));
            this.h.set(string2);
            l.removeSchematicPlacement(schematicPlacement);
        }
    }

    private void a(Boolean bl2) {
        block19: {
            Object arrayList;
            Object object;
            if (!Boolean.TRUE.equals(bl2)) {
                return;
            }
            this.i.set(false);
            if (this.mc.player == null || this.mc.level == null) {
                this.warning(b_0.a("\u736b\u5b74\u62d4\u4ed4\u758e\u67e8\u5262\u8fbf", 194), new Object[0]);
                return;
            }
            this.T();
            BlockPos class_23382 = this.mc.player.blockPosition();
            int n2 = Math.floorDiv(class_23382.getX() + 64, 128) * 128 - 64;
            int n3 = Math.floorDiv(class_23382.getZ() + 64, 128) * 128 - 64;
            this.x = new BlockPos(n2, class_23382.getY(), n3);
            BlockPos class_23383 = this.mc.player.blockPosition();
            int n4 = 128;
            AABB class_2383 = new AABB((double)(class_23383.getX() - n4), (double)(class_23383.getY() - 2), (double)(class_23383.getZ() - n4), (double)(class_23383.getX() + n4), (double)(class_23383.getY() + 4), (double)(class_23383.getZ() + n4));
            List<ItemFrame> list = this.mc.level.getEntitiesOfClass(ItemFrame.class, class_2383, class_15332 -> !class_15332.getItem().isEmpty());
            this.E.clear();
            for (ItemFrame object3 : list) {
                BlockPos class_23384;
                BlockState class_26802;
                BlockPos class_23385 = object3.getPos();
                if (class_23385 == null || (object = (class_26802 = this.mc.level.getBlockState(class_23384 = class_23385.relative(object3.getNearestViewDirection().getOpposite()))).getBlock()) != Blocks.CHEST && object != Blocks.TRAPPED_CHEST) continue;
                ItemStack arrayListi = object3.getItem();
                Item i4 = arrayListi.getItem();
                if (i4 == Items.REDSTONE) {
                    this.z = class_23384;
                    continue;
                }
                if (i4 == Items.REDSTONE_BLOCK) {
                    this.A = class_23384;
                    continue;
                }
                if (!bm.b(i4)) continue;
                List list2 = this.E.computeIfAbsent(i4, class_17922 -> new ArrayList());
                list2.add(class_23384);
            }
            if (this.z == null) {
                this.warning(b_0.a("\u67b2\u8b5e\u52b3\u52a8\u00a4\u88fd\u7e41\u00a6\u5b21\u56f0", 152), new Object[0]);
                return;
            }
            if (this.A == null) {
                this.warning(b_0.a("\u67a5\u8b49\u52a4\u52bf\u00b3\u8f1c\u5175\u00b1\u5b36\u56e7", 143), new Object[0]);
                return;
            }
            this.y = this.x.offset(64, 0, 64);
            this.B = this.g(class_22482 -> class_22482 == Blocks.CARTOGRAPHY_TABLE);
            if (this.B == null) {
                this.warning(b_0.a("\u679b\u8b77\u529a\u5281\u008d\u5287\u564f\u5341\u008f", 177), new Object[0]);
                return;
            }
            this.C = this.g(class_22482 -> class_22482 instanceof AnvilBlock);
            if (this.C == null) {
                this.warning(b_0.a("\u67b1\u8b5d\u52b0\u52ab\u00a7\u945a\u78bc\u00a5", 155), new Object[0]);
                return;
            }
            if (this.E.size() < bm.a.size()) {
                Object object3;
                ArrayList<Item> arrayList2 = new ArrayList<Item>(bm.a);
                for (Item class_17923 : this.E.keySet()) {
                    arrayList2.remove(class_17923);
                }
                object3 = arrayList2.stream().map(Names::get).collect(Collectors.joining(","));
                this.warning(b_0.a("\u7fd1\u5cfa\u57db\u6b04\u5b52\u5683\u00d1\u00cb\u00ce\u0098", 235), new Object[]{object3});
                return;
            }
            this.F.clear();
            int n5 = 2;
            int n6 = 5;
            int n7 = 2;
            int n8 = 126;
            int n9 = 2;
            do {
                List<BlockPos> objectl = new ArrayList<BlockPos>();
                for (int i2 = n7; i2 <= n8; i2 += n5) {
                    objectl.add(this.x.offset(i2, 0, n9));
                }
                objectl.add(this.x.offset(127, 0, n9));
                this.F.add(objectl);
                if ((n9 += n6) >= 128) {
                    if (n9 < 130) {
                        ArrayList<BlockPos> arrayList3 = new ArrayList<BlockPos>();
                        for (int arrayList4 = n8; arrayList4 >= 0; arrayList4 -= n5) {
                            arrayList3.add(this.x.offset(arrayList4, 0, n8));
                        }
                        arrayList3.add(this.x.offset(0, 0, n9));
                        this.F.add(arrayList3);
                    }
                    break block19;
                }
                List<BlockPos> arrayListl = new ArrayList<BlockPos>();
                for (int i3 = n8; i3 >= 0; i3 -= n5) {
                    arrayListl.add(this.x.offset(i3, 0, n9));
                }
                arrayListl.add(this.x.offset(0, 0, n9));
                this.F.add(arrayListl);
            } while ((n9 += n6) < 128);
            if (n9 < 130) {
                ArrayList<BlockPos> arrayList5 = new ArrayList<BlockPos>();
                for (int i4 = n7; i4 < 128; i4 += n5) {
                    arrayList5.add(this.x.offset(i4, 0, n8));
                }
                arrayList5.add(this.x.offset(127, 0, n9));
                this.F.add(arrayList5);
            }
        }
        int n10 = this.E.values().stream().mapToInt(List::size).sum();
        this.warning(b_0.a("\u5234\u59e2\u533f\u6239\u52b6\u0005\t\u5158r\fZt\u4e03\u884c\u7ef0\u7090\u0005\t\u5158\u9729\u627a\u5359r\fZt\u8865", 41), new Object[]{n10, this.F.size() + 1});
    }

    private BlockPos g(Predicate<Block> predicate) {
        int n2 = 8;
        for (int i2 = -2; i2 <= 1; ++i2) {
            for (int i3 = -n2; i3 < n2; ++i3) {
                for (int i4 = -n2; i4 < n2; ++i4) {
                    BlockPos class_23382 = this.y.offset(i3, i2, i4);
                    Block class_22482 = this.mc.level.getBlockState(class_23382).getBlock();
                    if (!predicate.test(class_22482)) continue;
                    return class_23382;
                }
            }
        }
        return null;
    }

    private List<BlockPos> a(BlockPos class_23382) {
        int n2 = 5;
        ArrayList<BlockPos> arrayList = new ArrayList<BlockPos>((2 + n2 + 1) * n2);
        if (this.P % 2 == 0) {
            int n3;
            for (int i2 = n3 = Math.max(-2 - n2, this.x.getX() - class_23382.getX()); i2 <= 1; ++i2) {
                for (int i3 = -2; i3 <= 2; ++i3) {
                    arrayList.add(class_23382.offset(i2, 0, i3));
                }
            }
        } else {
            int n4;
            for (int i4 = n4 = Math.min(2 + n2, this.x.getX() + 127 - class_23382.getX()); i4 >= -1; --i4) {
                for (int i5 = -2; i5 <= 2; ++i5) {
                    arrayList.add(class_23382.offset(i4, 0, i5));
                }
            }
        }
        return arrayList;
    }

    private List<BlockPos> c(BlockPos class_23382) {
        ArrayList<BlockPos> arrayList = new ArrayList<BlockPos>();
        if (this.P % 2 == 0) {
            for (int i2 = -2; i2 <= 2; ++i2) {
                this.a(class_23382, 2, i2, arrayList);
            }
        } else {
            for (int i3 = 2; i3 >= -2; --i3) {
                this.a(class_23382, 2, i3, arrayList);
            }
        }
        return arrayList;
    }

    private void a(BlockPos class_23382, int n2, int n3, List<BlockPos> list) {
        int[] nArray = new int[n2 * 2 + 1];
        int n4 = 1;
        int n5 = 1;
        while (n4 <= n2) {
            nArray[n5] = -n4;
            nArray[++n5] = n4++;
            ++n5;
        }
        for (int n6 : nArray) {
            Block class_22482;
            BlockPos class_23383 = class_23382.offset(n3, 0, n6);
            BlockState class_26802 = this.O.getBlockState(class_23383);
            if (class_26802.isAir()) continue;
            BlockState class_26803 = this.mc.level.getBlockState(class_23383);
            Item class_17922 = class_26802.getBlock().asItem();
            if (class_17922 == (class_22482 = class_26803.getBlock()).asItem() || !class_26803.isAir() && class_22482 != Blocks.WATER) continue;
            list.add(class_23383);
        }
    }

    private void O() {
        al al2 = (al)Modules.get().get(al.class);
        if (!al2.isActive()) {
            this.warning(b_0.a("\u5fa6\u633a\u7224\u548c\u6480\u4f11\u6a6c\u571a\u6767\u5f4d\u5462am\u8dbe\u8f8a\u63df\u5ec2", 77), new Object[0]);
            al2.toggle();
            return;
        }
        if (!(this.mc.gui.screen() instanceof InventoryScreen)) {
            this.mc.gui.setScreen((Screen)new InventoryScreen((Player)this.mc.player));
            this.l();
            return;
        }
        if (!this.N) {
            al2.a();
            this.N = true;
            this.l();
            return;
        }
        if (al2.b()) {
            this.l();
            return;
        }
        this.N = false;
        this.mc.gui.setScreen(null);
        this.c(bb.t);
    }

    private void P() {
        this.Q();
        this.c(bb.h);
    }

    private void Q() {
        this.R();
        bq.h();
    }

    private void R() {
        aq aq2 = (aq)Modules.get().get(aq.class);
        aq2.a(() -> {
            if (this.R == null) {
                return Collections.emptyList();
            }
            if (this.mc.player.position().distanceTo(Vec3.atCenterOf(this.R)) > 10.0) {
                return Collections.emptyList();
            }
            return this.c(this.R);
        });
    }

    private void S() {
        this.info(b_0.a("\u5745\u6b9a\u6226\u5305\u5bf9\u6ba0YU\u5f75\u59be\u7ead\u5243\u5745\u568b", 117), new Object[0]);
        bq.i();
        this.m = bb.k;
    }

    public WWidget getWidget(GuiTheme guiTheme) {
        WVerticalList wVerticalList = guiTheme.verticalList();
        WTable wTable = (WTable)wVerticalList.add((WWidget)guiTheme.table()).expandX().widget();
        WButton wButton = (WButton)wTable.add((WWidget)guiTheme.button(b_0.a("\u6215\u5f46\u62d3\u5f37\u76a8\u5f13", 70))).expandX().widget();
        wButton.action = () -> {
            Path path = DataManager.getSchematicsBaseDirectory();
            File file = path.toFile();
            bq.a(file);
        };
        WButton wButton2 = (WButton)wTable.add((WWidget)guiTheme.button(b_0.a("\u62ec\u5fbf\u578f\u5641\u7584\u7651\u5fea", 191))).expandX().widget();
        wButton2.action = () -> {
            File file = this.V().toFile();
            bq.a(file);
        };
        return wVerticalList;
    }

    private void T() {
        this.G.clear();
        this.H.clear();
        this.L.clear();
        this.I = null;
        this.K = null;
        this.M = null;
        this.N = false;
        this.R = null;
    }

    private void e(ba ba2) {
        bl.a();
        this.B();
        this.d(ba2);
    }

    private void b(String string2) {
        Collection<File> collection = this.U();
        String string3 = collection.stream().map(File::getName).map(string -> {
            int n2 = string.indexOf(46);
            return n2 > 0 ? string.substring(0, n2) : string;
        }).sorted(bz.a).collect(Collectors.joining(","));
        if (!string3.isEmpty()) {
            this.info(b_0.a("\u6247\u5fa3\u6555\u4e24\u5d20\u6626\u6562\u00fe\u00f2\u8b25\u911f\u6562\u6281\u5fd2\u759e\u97b0\u00f2\u00e8\u00f2\u00f7\u00a1", 210), new Object[]{string3});
            this.h.set(string3);
        }
    }

    private Collection<File> U() {
        Path path = this.W();
        File file = path.toFile();
        return file.exists() && file.isDirectory() ? FileUtils.listFiles((File)file, (String[])new String[]{".litematic"}, (boolean)false) : Collections.emptyList();
    }

    private Path V() {
        Path path = this.W();
        try {
            Files.createDirectories(path, new FileAttribute[0]);
        }
        catch (IOException iOException) {
            this.error(b_0.a("\u52bc\u5e5d\u6232\u5fd6\u7649\u5ff2\u5996\u8d82\u0087\u009d\u0087\u00dc\u00da", 167), new Object[]{iOException.getMessage()});
        }
        return path;
    }

    private Path W() {
        String string = (String)this.g.get();
        return DataManager.getSchematicsBaseDirectory().resolve(string);
    }

    private BlockPos d(BlockPos class_23382) {
        int n2 = this.mc.player.getBlockY();
        return class_23382.getY() < n2 ? new BlockPos(class_23382.getX(), n2, class_23382.getZ()) : class_23382;
    }

    @Override
    public void onDeactivate() {
        super.onDeactivate();
        bq.i();
        bq.g();
        this.T();
    }
}

