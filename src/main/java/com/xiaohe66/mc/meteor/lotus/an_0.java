/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import com.xiaohe66.mc.meteor.lotus.ap_0;
import com.xiaohe66.mc.meteor.lotus.bj;
import com.xiaohe66.mc.meteor.lotus.bl;
import com.xiaohe66.mc.meteor.lotus.bm;
import com.xiaohe66.mc.meteor.lotus.bq;
import com.xiaohe66.mc.meteor.lotus.bt;
import com.xiaohe66.mc.meteor.lotus.e;
import com.xiaohe66.mc.meteor.lotus.g;
import com.xiaohe66.mc.meteor.lotus.l_0;
import com.xiaohe66.mc.meteor.lotus.n;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.events.entity.player.InteractBlockEvent;
import meteordevelopment.meteorclient.events.game.OpenScreenEvent;
import meteordevelopment.meteorclient.settings.Setting;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.client.gui.screens.Screen;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.core.HolderLookup;
import net.minecraft.client.renderer.LevelRenderer;
import com.mojang.math.Axis;
import net.minecraft.world.item.ItemDisplayContext;
import org.joml.Quaternionfc;

/*
 * Renamed from com.xiaohe66.mc.meteor.lotus.aN
 */
public class an_0 {
    public final Setting<Double> a;
    public final Setting<Integer> b;
    public final Setting<Boolean> c;
    public final Map<BlockPos, n> d = new HashMap<BlockPos, n>();
    public final Map<e, n> e = new HashMap<e, n>();
    public final Map<g, ItemStackRenderState> f = new HashMap<g, ItemStackRenderState>();
    public BlockPos g;
    public BlockPos h;
    public long i = -1L;
    public int j = -1;
    public int k = -1;

    public an_0(Setting<Double> setting, Setting<Integer> setting2, Setting<Boolean> setting3) {
        this.a = setting;
        this.b = setting2;
        this.c = setting3;
    }

    public Map<BlockPos, n> a() {
        return this.d;
    }

    public Map<e, n> b() {
        return this.e;
    }

    public void c() {
        if (!((Boolean)this.c.get()).booleanValue() || MeteorClient.mc.level == null) {
            return;
        }
        if (this.d.isEmpty() && this.e.isEmpty()) {
            return;
        }
        String string = bq.b();
        String string2 = bq.a();
        ap_0.a(string, string2, this.d, this.e, (HolderLookup.Provider)MeteorClient.mc.level.registryAccess());
    }

    public void d() {
        if (!((Boolean)this.c.get()).booleanValue()) {
            return;
        }
        String string = bq.b();
        String string2 = bq.a();
        ap_0.b(string, string2, this.d, this.e, (HolderLookup.Provider)MeteorClient.mc.level.registryAccess());
    }

    public void e() {
        String string = bq.b();
        String string2 = bq.a();
        ap_0.a(string, string2);
    }

    public void a(InteractBlockEvent interactBlockEvent) {
        BlockPos class_23382 = interactBlockEvent.result.getBlockPos();
        if (bj.i(class_23382)) {
            this.h = class_23382.immutable();
            this.i = MeteorClient.mc.level == null ? -1L : MeteorClient.mc.level.getGameTime();
        } else {
            this.h = null;
        }
    }

    public void a(OpenScreenEvent openScreenEvent) {
        Screen class_4372 = openScreenEvent.screen;
        if (class_4372 instanceof AbstractContainerScreen) {
            AbstractContainerScreen class_4652 = (AbstractContainerScreen)class_4372;
            if (class_4652.getMenu() instanceof InventoryMenu || class_4652.getMenu() instanceof CreativeModeInventoryScreen.ItemPickerMenu) {
                this.j();
                return;
            }
            BlockPos class_4372p = this.i();
            if (class_4372p != null) {
                this.g = class_4372p.immutable();
                this.j = -1;
            }
        }
    }

    private BlockPos i() {
        BlockHitResult class_39652;
        if (this.h != null && MeteorClient.mc.level != null && MeteorClient.mc.level.getGameTime() - this.i <= 5L && bj.i(this.h)) {
            return this.h;
        }
        HitResult class_2392 = MeteorClient.mc.hitResult;
        if (class_2392 instanceof BlockHitResult && bj.i((class_39652 = (BlockHitResult)class_2392).getBlockPos())) {
            return class_39652.getBlockPos();
        }
        return null;
    }

    public void f() {
        if (!(MeteorClient.mc.gui.screen() instanceof AbstractContainerScreen)) {
            this.j();
        }
    }

    private void j() {
        this.g = null;
        this.h = null;
        this.j = -1;
        this.k = -1;
    }

    public void a(AbstractContainerMenu class_17032) {
        Object object;
        if (this.g == null) {
            return;
        }
        if (class_17032.containerId == this.j && class_17032.getStateId() == this.k) {
            return;
        }
        this.j = class_17032.containerId;
        this.k = class_17032.getStateId();
        int n2 = bl.h();
        ItemStack[] class_1799Array = new ItemStack[n2];
        for (int i2 = 0; i2 < n2; ++i2) {
            ItemStack objecti = class_17032.getSlot(i2).getItem();
            class_1799Array[i2] = objecti == null ? ItemStack.EMPTY : objecti;
        }
        n n3 = new n(class_1799Array);
        List<BlockPos> objectl = bt.a(this.g);
        if (objectl.size() > 1) {
            e e2 = new e(objectl.get(0), objectl.get(1));
            this.e.put(e2, n3);
        } else {
            this.d.put(objectl.getFirst(), n3);
        }
    }

    public void a(l_0 l_02) {
        this.b(l_02);
        this.c(l_02);
    }

    private void b(l_0 l_02) {
        Vec3 class_2432 = l_02.c();
        this.d.entrySet().removeIf(entry -> {
            BlockPos class_23382 = (BlockPos)entry.getKey();
            return !bj.i(class_23382);
        });
        for (Map.Entry<BlockPos, n> entry2 : this.d.entrySet()) {
            BlockPos class_23382 = entry2.getKey();
            n n2 = entry2.getValue();
            Direction class_23502 = this.a(class_23382, class_2432);
            this.a(l_02, class_23382, class_23502, class_2432, n2);
        }
    }

    private void c(l_0 l_02) {
        Vec3 class_2432 = l_02.c();
        this.e.entrySet().removeIf(entry -> {
            e e2 = (e)entry.getKey();
            return !bj.i(e2.a()) || !bj.i(e2.b());
        });
        for (Map.Entry<e, n> entry2 : this.e.entrySet()) {
            e e2 = entry2.getKey();
            n n2 = entry2.getValue();
            Direction class_23502 = null;
            BlockPos class_23382 = null;
            double d2 = -1.7976931348623157E308;
            for (BlockPos class_23383 : Arrays.asList(e2.a(), e2.b())) {
                Vec3 class_2433 = new Vec3((double)class_23383.getX() + 0.5, (double)class_23383.getY() + 0.5, (double)class_23383.getZ() + 0.5);
                for (Direction class_23503 : Direction.values()) {
                    double d3 = this.a(class_2433, class_2432, class_23503);
                    if (!(d3 > 0.0) || !(d3 > d2) || this.a(class_23383, class_23503)) continue;
                    d2 = d3;
                    class_23502 = class_23503;
                    class_23382 = class_23383;
                }
            }
            if (class_23502 == null) continue;
            this.a(l_02, class_23382, class_23502, class_2432, n2);
        }
    }

    private void a(l_0 l_02, BlockPos class_23382, Direction class_23502, Vec3 class_2432, n n2) {
        float f2;
        float f3;
        com.mojang.blaze3d.vertex.PoseStack class_45872;
        ItemStack class_17992;
        Vec3 class_2433 = this.b(class_23382, class_23502);
        double d2 = class_2432.distanceTo(class_2433);
        if (d2 > (double)((Integer)this.b.get()).intValue()) {
            return;
        }
        g g2 = n2.c();
        ItemStack class_45873 = null;
        if (g2 == null) {
            class_17992 = Items.BARRIER.getDefaultInstance();
        } else if (bm.a(g2.a())) {
            class_17992 = g2.a().getDefaultInstance();
            ItemStack class_45872i = n2.b();
            if (!class_45872i.isEmpty()) {
                class_45873 = class_45872i;
            }
        } else {
            class_17992 = n2.b();
        }
        com.mojang.blaze3d.vertex.PoseStack class_45872p = l_02.a();
        class_45872p.pushPose();
        class_45872p.translate(class_2433.x - class_2432.x, class_2433.y - class_2432.y, class_2433.z - class_2432.z);
        if (class_23502.getAxis().isHorizontal()) {
            f3 = 0.0f;
            f2 = 180.0f - class_23502.toYRot();
        } else {
            f3 = -90 * class_23502.getAxisDirection().getStep();
            f2 = 180.0f;
        }
        class_45872p.mulPose((Quaternionfc)com.mojang.math.Axis.XP.rotationDegrees(f3));
        class_45872p.mulPose((Quaternionfc)com.mojang.math.Axis.YP.rotationDegrees(f2));
        int nb = MeteorClient.mc.level.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, class_23382.relative(class_23502));
                int n3 = (nb << 20) | (nb << 8) | nb;
        float f4 = ((Double)this.a.get()).floatValue();
        float f5 = f4 * 0.5f;
        if (class_45873 != null) {
            float f6 = f4 * 0.8f;
            this.a(l_02, class_45872p, class_17992, n3, f6);
            class_45872p.translate(0.0, 0.0, -0.25 * (double)f6);
            this.a(l_02, class_45872p, class_45873, n3, f5 * 0.6f);
        } else {
            this.a(l_02, class_45872p, class_17992, n3, f5);
        }
        class_45872p.popPose();
    }

    private void a(l_0 l_02, com.mojang.blaze3d.vertex.PoseStack class_45872p, ItemStack class_17992, int n2, float f2) {
        class_45872p.pushPose();
        class_45872p.scale(f2, f2, f2);
        this.a(class_17992).submit(class_45872p, l_02.b(), n2, OverlayTexture.NO_OVERLAY, 0);
        class_45872p.popPose();
    }

    private ItemStackRenderState a(ItemStack class_17992) {
        return this.f.computeIfAbsent(new g(class_17992), g2 -> {
            ItemStackRenderState class_104442 = new ItemStackRenderState();
            MeteorClient.mc.getItemModelResolver().updateForTopItem(class_104442, class_17992, ItemDisplayContext.FIXED, (Level)MeteorClient.mc.level, null, 0);
            return class_104442;
        });
    }

    private Direction a(BlockPos class_23382, Vec3 class_2432) {
        Vec3 class_2433 = new Vec3((double)class_23382.getX() + 0.5, (double)class_23382.getY() + 0.5, (double)class_23382.getZ() + 0.5);
        List<Direction> list = Arrays.stream(Direction.values()).sorted((class_23502, class_23503) -> Double.compare(this.a(class_2433, class_2432, (Direction)class_23503), this.a(class_2433, class_2432, (Direction)class_23502))).toList();
        for (Direction class_23504 : list) {
            if (this.a(class_2433, class_2432, class_23504) <= 0.0) break;
            if (this.a(class_23382, class_23504)) continue;
            return class_23504;
        }
        return list.getFirst();
    }

    private double a(Vec3 class_2432, Vec3 class_2433, Direction class_23502) {
        Vec3 class_2434 = this.a(class_2432, class_23502);
        Vec3 class_2435 = class_2433.subtract(class_2434);
        Vec3i class_23822 = class_23502.getUnitVec3i();
        return class_2435.x * (double)class_23822.getX() + class_2435.y * (double)class_23822.getY() + class_2435.z * (double)class_23822.getZ();
    }

    private Vec3 a(Vec3 class_2432, Direction class_23502) {
        return switch (class_23502) {
            default -> throw new MatchException(null, null);
            case Direction.UP -> class_2432.add(0.0, 0.51, 0.0);
            case Direction.DOWN -> class_2432.add(0.0, -0.51, 0.0);
            case Direction.NORTH -> class_2432.add(0.0, 0.0, -0.51);
            case Direction.SOUTH -> class_2432.add(0.0, 0.0, 0.51);
            case Direction.WEST -> class_2432.add(-0.51, 0.0, 0.0);
            case Direction.EAST -> class_2432.add(0.51, 0.0, 0.0);
        };
    }

    private boolean a(BlockPos class_23382, Direction class_23502) {
        BlockPos class_23383 = class_23382.relative(class_23502);
        BlockState class_26802 = MeteorClient.mc.level.getBlockState(class_23383);
        if (class_26802.isAir()) {
            return false;
        }
        if (class_26802.canOcclude() && class_26802.isCollisionShapeFullBlock((BlockGetter)MeteorClient.mc.level, class_23383)) {
            return true;
        }
        BlockEntity class_25862 = MeteorClient.mc.level.getBlockEntity(class_23383);
        return class_25862 instanceof Container;
    }

    private Vec3 b(BlockPos class_23382, Direction class_23502) {
        double d2 = (double)class_23382.getX() + 0.5;
        double d3 = (double)class_23382.getY() + 0.5;
        double d4 = (double)class_23382.getZ() + 0.5;
        switch (class_23502) {
            case UP: {
                d3 += 0.51;
                break;
            }
            case DOWN: {
                d3 -= 0.51;
                break;
            }
            case NORTH: {
                d4 -= 0.51;
                break;
            }
            case SOUTH: {
                d4 += 0.51;
                break;
            }
            case WEST: {
                d2 -= 0.51;
                break;
            }
            case EAST: {
                d2 += 0.51;
            }
        }
        return new Vec3(d2, d3, d4);
    }

    public void g() {
    }

    public void h() {
        this.d.clear();
        this.e.clear();
        this.f.clear();
        this.j();
    }
}

