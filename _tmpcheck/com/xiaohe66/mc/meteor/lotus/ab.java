/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import net.minecraft.world.phys.Vec3;

import com.xiaohe66.mc.meteor.lotus.ai_0;
import com.xiaohe66.mc.meteor.lotus.au;
import com.xiaohe66.mc.meteor.lotus.b_0;
import com.xiaohe66.mc.meteor.lotus.bb;
import com.xiaohe66.mc.meteor.lotus.bl;
import com.xiaohe66.mc.meteor.lotus.bz;
import com.xiaohe66.mc.meteor.lotus.o;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.renderer.ShapeMode;
import meteordevelopment.meteorclient.settings.EnumSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.utils.player.FindItemResult;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import meteordevelopment.meteorclient.utils.player.SlotUtils;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.meteorclient.utils.world.BlockUtils;
import meteordevelopment.orbit.EventHandler;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.core.Vec3i;
import net.minecraft.world.phys.HitResult;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.item.BundleItem;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.core.component.DataComponents;

public class ab
extends au {
    public final Setting<o> a;
    public boolean b;
    public BlockPos c;
    public BlockPos d;
    public Direction e;
    public final List<ai_0> f;
    public int g;

    public ab() {
        super(b_0.a("\u00ea\u814d\u520f\u8d93\u759c", 167), b_0.a("\u5f9c\u54b3\u5203\u8061\u5492\u00b0\u00bc\u7e45\u00ae\u4eb6\u894e\u65a2\u7ff2\u5cc9\u79a6\u68da\u5492\u8176\u5234\u8da8\u75a7\u309e\u65b3\u639d\u4e52\u65aa\u7e2f\u8817\u534a\u75a7\u00b0\u00bc\u8d19\u5166\u62d7\u95e3\u839f\u5668\u7618\u4fd1\u7ff2\u4f86\u7bd5\u97fc\u8f4d\u5492\u5111\u8da8\u309e\u75ad\u00a0\u00f4\u00f2\u00ae\u00a2\u5357\u6059\u8dc2\u5235\u5f9c\u534d", 156));
        this.a = this.j.add((Setting)((EnumSetting.Builder)((EnumSetting.Builder)((EnumSetting.Builder)new EnumSetting.Builder().name(b_0.a("\u65dd\u7f8d\u9899\u5e6c", 227))).description(b_0.a("\u65d6\u7f86\u57d8\u5616\u75d3\u766c\u9892\u5e67", 232))).defaultValue(com.xiaohe66.mc.meteor.lotus.o.b)).build());
        this.b = false;
        this.f = new ArrayList<ai_0>();
        this.a(bb.e, this::w);
        this.a(bb.l, this::x);
        ClientTickEvents.END_CLIENT_TICK.register(class_3102 -> {
            if (this.mc.player == null || !this.isActive() || this.m == bb.l) {
                return;
            }
            boolean bl2 = this.mc.options.keyUse.isDown();
            if (bl2 && !this.b) {
                this.D();
            }
            this.b = bl2;
        });
    }

    public void onActivate() {
        this.G();
    }

    private void w() {
        ItemFrame class_15332 = this.a(this.c);
        ItemFrame class_15333 = this.a(this.d);
        if (class_15332 == null || class_15333 == null) {
            return;
        }
        Direction class_23502 = class_15332.getNearestViewDirection();
        if (class_23502 != class_15333.getNearestViewDirection()) {
            this.warning(b_0.a("\u65de\u5476\u4e6a\u4e67\u8193", 103), new Object[0]);
            return;
        }
        this.e = class_23502.getOpposite();
        this.f.clear();
        this.F();
        this.E();
        this.l();
        this.g = 1;
        this.m = bb.l;
    }

    private void x() {
        ItemFrame class_15332;
        ai_0 ai_022;
        HashMap<String, Integer> hashMap = new HashMap<String, Integer>();
        for (ai_0 ai_022f : this.f) {
            class_15332 = this.a(ai_022f.a());
            if (class_15332 != null && !class_15332.getItem().isEmpty()) continue;
            hashMap.merge(ai_022f.b(), 1, Integer::sum);
        }
        if (hashMap.isEmpty()) {
            this.warning(b_0.a("\u65ba\u7fea\u5b08\u6b51", 132), new Object[0]);
            this.toggle();
            return;
        }
        Set<String> set = this.a(hashMap);
        if (!set.isEmpty() && this.a(set)) {
            return;
        }
        ai_022 = null;
        class_15332 = null;
        ai_0 ai_03 = null;
        ItemFrame class_15333 = null;
        ai_0 ai_04 = null;
        ItemFrame class_15334 = null;
        int n2 = this.f.size();
        for (int i2 = 0; i2 < n2; ++i2) {
            ItemFrame class_15335;
            ai_0 ai_05 = this.f.get(this.g);
            ++this.g;
            if (this.g >= n2) {
                this.g = 0;
            }
            if ((class_15335 = this.a(ai_05.a())) != null && !class_15335.getItem().isEmpty() || this.a(ai_05.a(), class_15335)) continue;
            if (class_15335 == null) {
                if (ai_04 != null) continue;
                ai_04 = ai_05;
                continue;
            }
            FindItemResult findItemResult = this.b(ai_05.b());
            if (!findItemResult.found()) continue;
            if (findItemResult.isMainHand()) {
                ai_022 = ai_05;
                class_15332 = class_15335;
                break;
            }
            if (findItemResult.isHotbar()) {
                if (ai_03 != null) continue;
                ai_03 = ai_05;
                class_15333 = class_15335;
                continue;
            }
            if (ai_04 != null) continue;
            ai_04 = ai_05;
            class_15334 = class_15335;
        }
        if (ai_022 != null) {
            this.a(ai_022, class_15332);
            return;
        }
        if (ai_03 != null) {
            this.a(ai_03, class_15333);
            return;
        }
        if (ai_04 != null) {
            this.a(ai_04, class_15334);
            return;
        }
        if (!set.isEmpty() && this.b(set) == -1) {
            this.info(b_0.a("\u7f5c\u5c77Z\u5756\u5698\u755dXJF\u8ecd\u4e6c\u54ea\u6550\u7ed5\u88ed\u4e4b\u909b\u6cc7\u676f\\FC\u0015", 102), new Object[]{set});
        } else {
            this.info(b_0.a("\u52d0\u4fe0\u4ff4\u7fd7\u8d3c\u5143\u62f2\u95c6\u83ba\u564d\u0095\u0099\u7bf0\u5f3c\u7310\u5b0f\u97d9\u8f68", 185), new Object[0]);
        }
        this.c(20);
    }

    private Set<String> a(Map<String, Integer> map) {
        for (int i2 = 0; i2 < 36; ++i2) {
            ItemStack class_17992 = this.a(i2);
            Component class_25612 = class_17992.getCustomName();
            if (class_17992.getItem() != Items.FILLED_MAP || class_25612 == null) continue;
            map.merge(class_25612.getString(), -class_17992.getCount(), Integer::sum);
        }
        HashSet<String> hashSet = new HashSet<String>();
        map.forEach((string, n2) -> {
            if (n2 > 0) {
                hashSet.add((String)string);
            }
        });
        return hashSet;
    }

    private void a(ai_0 ai_02, ItemFrame class_15332) {
        if (class_15332 == null) {
            FindItemResult findItemResult = this.C();
            if (findItemResult.found()) {
                bl.a(findItemResult.slot(), () -> BlockUtils.place((BlockPos)ai_02.a(), (FindItemResult)findItemResult, (int)0));
                this.l();
            } else {
                this.info(b_0.a("\u7f50\u5c7bV\u5c3f\u7950\u682cT", 106), new Object[0]);
                this.toggle();
            }
            return;
        }
        FindItemResult findItemResult = this.b(ai_02.b());
        if (findItemResult.found()) {
            if (findItemResult.isHotbar()) {
                if (findItemResult.getHand() == null) {
                    InvUtils.swap((int)findItemResult.slot(), (boolean)false);
                } else {
                    this.a((Entity)class_15332);
                    this.l();
                }
            } else {
                bl.a(findItemResult.slot(), 7);
            }
        } else {
            this.info("\u7f3a\u5c11<\u5730\u56fe\u753b>:" + ai_02.b(), new Object[0]);
            this.l();
        }
    }

    private boolean a(Set<String> set) {
        if (!(this.mc.player.containerMenu instanceof InventoryMenu)) {
            bl.a();
            this.l();
            return true;
        }
        int n2 = this.b(set);
        if (n2 == -1) {
            return false;
        }
        int n3 = this.p();
        if (n3 == -1) {
            return false;
        }
        bl.c();
        bl.d(SlotUtils.indexToId((int)n2), SlotUtils.indexToId((int)n3));
        bl.d();
        this.l();
        return true;
    }

    private int b(Set<String> set) {
        for (int i2 = 0; i2 < 36; ++i2) {
            BundleContents class_92762;
            ItemStack class_17992 = this.a(i2);
            if (!(class_17992.getItem() instanceof BundleItem) || (class_92762 = (BundleContents)class_17992.get(DataComponents.BUNDLE_CONTENTS)) == null) continue;
            for (ItemStack class_17993 : class_92762.items().stream().map(net.minecraft.world.item.ItemStackTemplate::create).toList()) {
                Component class_25612 = class_17993.getCustomName();
                if (class_17993.getItem() != Items.FILLED_MAP || class_25612 == null || !set.contains(class_25612.getString())) continue;
                return i2;
            }
        }
        return -1;
    }

    private boolean a(BlockPos class_23382, ItemFrame class_15332) {
        double d2 = class_15332 == null ? this.mc.player.blockInteractionRange() : this.mc.player.entityInteractionRange();
        return this.mc.player.getEyePosition().distanceToSqr(Vec3.atCenterOf(class_23382)) > d2 * d2;
    }

    private FindItemResult b(String string) {
        return InvUtils.find(class_17992 -> class_17992.getItem() == Items.FILLED_MAP && class_17992.getCustomName() != null && string.equals(class_17992.getCustomName().getString()));
    }

    private FindItemResult C() {
        return InvUtils.find(class_17992 -> class_17992.getItem() == Items.ITEM_FRAME || class_17992.getItem() == Items.GLOW_ITEM_FRAME);
    }

    private void D() {
        boolean bl2;
        LocalPlayer class_7462 = this.mc.player;
        ItemStack class_17992 = class_7462.getItemInHand(InteractionHand.MAIN_HAND);
        ItemStack class_17993 = class_7462.getItemInHand(InteractionHand.OFF_HAND);
        boolean bl3 = bl2 = class_17992.is(Items.ITEM_FRAME) || class_17993.is(Items.ITEM_FRAME) || class_17992.is(Items.GLOW_ITEM_FRAME) || class_17993.is(Items.GLOW_ITEM_FRAME);
        if (!bl2) {
            return;
        }
        if (this.mc.hitResult == null || this.mc.hitResult.getType() != HitResult.Type.BLOCK) {
            return;
        }
        BlockHitResult class_39652 = (BlockHitResult)this.mc.hitResult;
        BlockPos class_23382 = class_39652.getBlockPos();
        Direction class_23502 = class_39652.getDirection();
        BlockPos class_23383 = class_23382.relative(class_23502);
        if (this.c == null) {
            this.c = new BlockPos((Vec3i)class_23383);
        } else {
            this.d = new BlockPos((Vec3i)class_23383);
            this.m = bb.e;
        }
    }

    private void E() {
        int n2;
        int n3 = 0;
        for (ai_0 ai_02 : this.f) {
            ItemFrame objectf = this.a(ai_02.a());
            if (objectf != null && !objectf.getItem().isEmpty()) {
                ai_02.a(true);
                continue;
            }
            ++n3;
        }
        ArrayList arrayList = new ArrayList();
        for (n2 = 0; n2 < 36; ++n2) {
            BundleContents object2;
            ItemStack object = this.a(n2);
            if (object.getItem() == Items.FILLED_MAP) {
                this.a(arrayList, object);
                continue;
            }
            if (!(object.getItem() instanceof BundleItem) || (object2 = (BundleContents)object.get(DataComponents.BUNDLE_CONTENTS)) == null) continue;
            for (ItemStack class_17992 : object2.items().stream().map(net.minecraft.world.item.ItemStackTemplate::create).toList()) {
                if (class_17992.getItem() != Items.FILLED_MAP) continue;
                this.a(arrayList, class_17992);
            }
        }
        if (arrayList.size() < n3) {
            this.info(b_0.a("\u575d\u5693\u7556\u651d\u91a2\u4e60\u5b94AM\u8fb5\u976d\u89ec6H\u001e0\u5f4dAM\u8ec6\u4e67\u54e1\u655b\u7ede\u88e6\u4e40\u5387\u67646H\u001e0\u5f4d", 109), new Object[]{n3, arrayList.size()});
            this.toggle();
        } else {
            arrayList.sort(bz.a);
            n2 = 0;
            for (ai_0 ai_02 : this.f) {
                if (ai_02.c()) continue;
                ai_02.a((String)arrayList.get(n2));
                ++n2;
            }
        }
    }

    private void a(List<String> list, ItemStack class_17992) {
        Component class_25612 = class_17992.getCustomName();
        if (class_25612 != null) {
            int n2 = class_17992.getCount();
            for (int i2 = 0; i2 < n2; ++i2) {
                list.add(class_25612.getString());
            }
        }
    }

    private void F() {
        block29: {
            block31: {
                block30: {
                    block28: {
                        if (this.e != Direction.NORTH) break block28;
                        if (this.c.getZ() != this.d.getZ()) {
                            this.info(b_0.a("\u4e44\u5761\u5e3a\u972b\u4e43", 73), new Object[0]);
                            this.toggle();
                            return;
                        }
                        if (this.a.get() == com.xiaohe66.mc.meteor.lotus.o.b) {
                            int n2 = this.d.getX();
                            for (int i2 = this.c.getX(); i2 <= n2; ++i2) {
                                int n3 = this.d.getY();
                                for (int i3 = this.c.getY(); i3 >= n3; --i3) {
                                    this.f.add(new ai_0(i2, i3, this.c.getZ()));
                                }
                            }
                        } else {
                            int n4 = this.d.getY();
                            for (int i4 = this.c.getY(); i4 >= n4; --i4) {
                                int n5 = this.d.getX();
                                for (int i5 = this.c.getX(); i5 <= n5; ++i5) {
                                    this.f.add(new ai_0(i5, i4, this.c.getZ()));
                                }
                            }
                        }
                        break block29;
                    }
                    if (this.e != Direction.SOUTH) break block30;
                    if (this.c.getZ() != this.d.getZ()) {
                        this.info(b_0.a("\u4e4d\u5768\u5e33\u9722\u4e4a", 64), new Object[0]);
                        this.toggle();
                        return;
                    }
                    if (this.a.get() == com.xiaohe66.mc.meteor.lotus.o.b) {
                        int n6 = this.d.getX();
                        for (int i6 = this.c.getX(); i6 >= n6; --i6) {
                            int n7 = this.d.getY();
                            for (int i7 = this.c.getY(); i7 >= n7; --i7) {
                                this.f.add(new ai_0(i6, i7, this.c.getZ()));
                            }
                        }
                    } else {
                        int n8 = this.d.getY();
                        for (int i8 = this.c.getY(); i8 >= n8; --i8) {
                            int n9 = this.d.getX();
                            for (int i9 = this.c.getX(); i9 >= n9; --i9) {
                                this.f.add(new ai_0(i9, i8, this.c.getZ()));
                            }
                        }
                    }
                    break block29;
                }
                if (this.e != Direction.WEST) break block31;
                if (this.c.getX() != this.d.getX()) {
                    this.info(b_0.a("\u4ebe\u579b\u5ec0\u97d1\u4eb9", 179), new Object[0]);
                    this.toggle();
                    return;
                }
                if (this.a.get() == com.xiaohe66.mc.meteor.lotus.o.b) {
                    int n10 = this.d.getZ();
                    for (int i10 = this.c.getZ(); i10 >= n10; --i10) {
                        int n11 = this.d.getY();
                        for (int i11 = this.c.getY(); i11 >= n11; --i11) {
                            this.f.add(new ai_0(this.c.getX(), i11, i10));
                        }
                    }
                } else {
                    int n12 = this.d.getY();
                    for (int i12 = this.c.getY(); i12 >= n12; --i12) {
                        int n13 = this.d.getZ();
                        for (int i13 = this.c.getZ(); i13 >= n13; --i13) {
                            this.f.add(new ai_0(this.c.getX(), i12, i13));
                        }
                    }
                }
                break block29;
            }
            if (this.e != Direction.EAST) break block29;
            if (this.c.getX() != this.d.getX()) {
                this.info(b_0.a("\u4e3d\u5718\u5e43\u9752\u4e3a", 48), new Object[0]);
                this.toggle();
                return;
            }
            if (this.a.get() == com.xiaohe66.mc.meteor.lotus.o.b) {
                int n14 = this.d.getZ();
                for (int i14 = this.c.getZ(); i14 <= n14; ++i14) {
                    int n15 = this.d.getY();
                    for (int i15 = this.c.getY(); i15 >= n15; --i15) {
                        this.f.add(new ai_0(this.c.getX(), i15, i14));
                    }
                }
            } else {
                int n16 = this.d.getY();
                for (int i16 = this.c.getY(); i16 >= n16; --i16) {
                    int n17 = this.d.getZ();
                    for (int i17 = this.c.getZ(); i17 <= n17; ++i17) {
                        this.f.add(new ai_0(this.c.getX(), i16, i17));
                    }
                }
            }
        }
    }

    public ItemFrame a(BlockPos class_23382) {
        if (this.mc.level == null) {
            return null;
        }
        AABB class_2383 = new AABB((double)class_23382.getX(), (double)class_23382.getY(), (double)class_23382.getZ(), (double)(class_23382.getX() + 1), (double)(class_23382.getY() + 1), (double)(class_23382.getZ() + 1));
        List<ItemFrame> list = this.mc.level.getEntitiesOfClass(ItemFrame.class, class_2383, class_15332 -> class_15332.blockPosition().equals((Object)class_23382));
        return list.isEmpty() ? null : (ItemFrame)list.getFirst();
    }

    @EventHandler
    public void onRenderWorld(Render3DEvent render3DEvent) {
        if (this.f.isEmpty()) {
            if (this.c != null) {
                render3DEvent.renderer.box(this.c, Color.ORANGE, Color.BLUE, ShapeMode.Lines, 0);
            }
        } else {
            for (ai_0 ai_02 : this.f) {
                render3DEvent.renderer.box(ai_02.a(), Color.ORANGE, Color.BLUE, ShapeMode.Lines, 0);
            }
        }
    }

    private void G() {
        this.c = null;
        this.d = null;
        this.f.clear();
        this.m = bb.a;
    }

    @Override
    public void onDeactivate() {
        this.G();
    }
}

