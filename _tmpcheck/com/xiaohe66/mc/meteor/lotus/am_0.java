/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import com.xiaohe66.mc.meteor.lotus.an_0;
import com.xiaohe66.mc.meteor.lotus.bj;
import com.xiaohe66.mc.meteor.lotus.bm;
import com.xiaohe66.mc.meteor.lotus.bn;
import com.xiaohe66.mc.meteor.lotus.bu;
import com.xiaohe66.mc.meteor.lotus.e;
import com.xiaohe66.mc.meteor.lotus.g;
import com.xiaohe66.mc.meteor.lotus.n;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.renderer.ShapeMode;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.meteorclient.utils.world.Dir;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.block.state.properties.Property;

/*
 * Renamed from com.xiaohe66.mc.meteor.lotus.aM
 */
public class am_0 {
    public final an_0 a;
    public final Setting<Boolean> b;
    public final Setting<Boolean> c;
    public final Setting<Integer> d;
    public final Setting<SettingColor> e;
    public final Setting<Integer> f;
    public final List<BlockPos> g = new ArrayList<BlockPos>();
    public final List<e> h = new ArrayList<e>();
    public final Set<ItemFrame> i = new HashSet<ItemFrame>();
    public int j = -1;

    public am_0(an_0 an_02, Setting<Boolean> setting, Setting<Boolean> setting2, Setting<Integer> setting3, Setting<SettingColor> setting4, Setting<Integer> setting5) {
        this.a = an_02;
        this.b = setting;
        this.c = setting2;
        this.d = setting3;
        this.e = setting4;
        this.f = setting5;
    }

    public void a(Render3DEvent render3DEvent) {
        int n2 = MeteorClient.mc.player.getInventory().getSelectedSlot();
        if (n2 != this.j) {
            this.j = n2;
            this.b();
        }
        Vec3 class_2432 = bn.a();
        if (((Boolean)this.b.get()).booleanValue()) {
            for (BlockPos object : this.g) {
                this.a(render3DEvent, object, class_2432);
            }
            for (e e2 : this.h) {
                this.a(render3DEvent, e2, class_2432);
            }
        }
        if (((Boolean)this.c.get()).booleanValue()) {
            this.a(render3DEvent, class_2432);
        }
    }

    private void b() {
        Object object;
        Object object2;
        this.c();
        ItemStack class_17992 = MeteorClient.mc.player.getInventory().getItem(this.j);
        if (class_17992 == null || class_17992.isEmpty()) {
            return;
        }
        if (bm.a(class_17992.getItem()) && !((bu)(object2 = new bu(class_17992))).a()) {
            class_17992 = ((bu)object2).g();
        }
        object2 = new g(class_17992);
        for (Map.Entry<BlockPos, n> entry2 : this.a.a().entrySet()) {
            object = entry2.getValue();
            if (!((n)object).a((g)object2)) continue;
            this.g.add(entry2.getKey());
        }
        for (Map.Entry<?, n> entry : this.a.b().entrySet()) {
            object = entry.getValue();
            if (!((n)object).a((g)object2)) continue;
            this.h.add((e)entry.getKey());
        }
        int n2 = (Integer)this.f.get();
        List<ItemFrame> list = MeteorClient.mc.level.getEntitiesOfClass(ItemFrame.class, MeteorClient.mc.player.getBoundingBox().inflate((double)n2), class_15332 -> true);
        for (ItemFrame class_15333 : list) {
            Object object3;
            ItemStack class_17993 = class_15333.getItem();
            if (class_17993 == null || class_17993.isEmpty()) continue;
            if (bm.a(class_17993.getItem()) && !((bu)(object3 = new bu(class_17993))).a()) {
                class_17993 = ((bu)object3).g();
            }
            if (!((g)object2).equals(object3 = new g(class_17993))) continue;
            this.i.add(class_15333);
        }
    }

    private void a(Render3DEvent render3DEvent, Vec3 class_2432) {
        int n2 = (Integer)this.d.get();
        for (ItemFrame class_15332 : this.i) {
            BlockPos class_23382;
            double d2;
            if (!class_15332.isAlive() || (d2 = class_2432.distanceTo(Vec3.atCenterOf((class_23382 = class_15332.blockPosition())))) > (double)n2) continue;
            AABB class_2383 = class_15332.getBoundingBox();
            render3DEvent.renderer.box(class_2383.minX, class_2383.minY, class_2383.minZ, class_2383.maxX, class_2383.maxY, class_2383.maxZ, (Color)this.e.get(), (Color)this.e.get(), ShapeMode.Both, 0);
        }
    }

    private void a(Render3DEvent render3DEvent, BlockPos class_23382, Vec3 class_2432) {
        if (!bj.i(class_23382)) {
            return;
        }
        double d2 = class_2432.distanceTo(Vec3.atCenterOf(class_23382));
        if (d2 > (double)((Integer)this.d.get()).intValue()) {
            return;
        }
        double d3 = class_23382.getX();
        double d4 = class_23382.getY();
        double d5 = class_23382.getZ();
        double d6 = class_23382.getX() + 1;
        double d7 = class_23382.getY() + 1;
        double d8 = class_23382.getZ() + 1;
        BlockEntity class_25862 = MeteorClient.mc.level.getBlockEntity(class_23382);
        int n2 = 0;
        if (class_25862 instanceof ChestBlockEntity) {
            double d9 = 0.0625;
            d3 += d9;
            d5 += d9;
            d6 -= d9;
            d7 -= d9 * 2.0;
            d8 -= d9;
        }
        render3DEvent.renderer.box(d3, d4, d5, d6, d7, d8, (Color)this.e.get(), (Color)this.e.get(), ShapeMode.Both, n2);
    }

    private void a(Render3DEvent render3DEvent, e e2, Vec3 class_2432) {
        double d2;
        double d3;
        BlockPos class_23382 = e2.a();
        BlockPos class_23383 = e2.b();
        if (!bj.i(class_23382) || !bj.i(class_23383)) {
            return;
        }
        double d4 = (double)(class_23382.getX() + class_23383.getX()) / 2.0 + 0.5;
        double d5 = class_2432.distanceTo(new Vec3(d4, d3 = (double)(class_23382.getY() + class_23383.getY()) / 2.0 + 0.5, d2 = (double)(class_23382.getZ() + class_23383.getZ()) / 2.0 + 0.5));
        if (d5 > (double)((Integer)this.d.get()).intValue()) {
            return;
        }
        double d6 = Math.min(class_23382.getX(), class_23383.getX());
        double d7 = Math.min(class_23382.getY(), class_23383.getY());
        double d8 = Math.min(class_23382.getZ(), class_23383.getZ());
        double d9 = Math.max(class_23382.getX(), class_23383.getX()) + 1;
        double d10 = Math.max(class_23382.getY(), class_23383.getY()) + 1;
        double d11 = Math.max(class_23382.getZ(), class_23383.getZ()) + 1;
        BlockEntity class_25862 = MeteorClient.mc.level.getBlockEntity(class_23382);
        int n2 = 0;
        if (class_25862 instanceof ChestBlockEntity) {
            double d12 = 0.0625;
            BlockState class_26802 = MeteorClient.mc.level.getBlockState(class_23382);
            if (class_26802.getBlock() instanceof ChestBlock && class_26802.getValue((Property)ChestBlock.TYPE) != ChestType.SINGLE) {
                Direction class_23502 = (Direction)class_26802.getValue((Property)ChestBlock.FACING);
                n2 = Dir.get((Direction)class_23502);
            }
            if (Dir.isNot((int)n2, (byte)32)) {
                d6 += d12;
            }
            if (Dir.isNot((int)n2, (byte)8)) {
                d8 += d12;
            }
            if (Dir.isNot((int)n2, (byte)64)) {
                d9 -= d12;
            }
            d10 -= d12 * 2.0;
            if (Dir.isNot((int)n2, (byte)16)) {
                d11 -= d12;
            }
        }
        render3DEvent.renderer.box(d6, d7, d8, d9, d10, d11, (Color)this.e.get(), (Color)this.e.get(), ShapeMode.Both, n2);
    }

    public void a() {
        this.j = -1;
        this.c();
    }

    private void c() {
        this.g.clear();
        this.h.clear();
        this.i.clear();
    }
}

