/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import com.xiaohe66.mc.meteor.lotus.aj;
import com.xiaohe66.mc.meteor.lotus.b_0;
import com.xiaohe66.mc.meteor.lotus.bp;
import com.xiaohe66.mc.meteor.lotus.f;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.utils.player.ChatUtils;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import meteordevelopment.meteorclient.utils.world.BlockUtils;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.AnvilBlock;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BrewingStandBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.CraftingTableBlock;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.EnchantingTableBlock;
import net.minecraft.world.level.block.EnderChestBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.core.Vec3i;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.FurnaceBlock;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.level.LevelReader;
import org.joml.Vector3fc;

public class bj {
    public static boolean a(BlockPos class_23382) {
        return bj.a(class_23382, false);
    }

    public static boolean a(BlockPos class_23382, boolean bl2) {
        BlockState class_26802 = MeteorClient.mc.level.getBlockState(class_23382);
        if (class_26802.getShape((BlockGetter)MeteorClient.mc.level, class_23382).isEmpty()) {
            return false;
        }
        if (bl2) {
            return true;
        }
        Block class_22482 = class_26802.getBlock();
        if (bj.c(class_22482)) {
            return MeteorClient.mc.player.isShiftKeyDown();
        }
        return true;
    }

    public static boolean a(BlockPos class_23382, Direction class_23502) {
        if (class_23502 == null) {
            return false;
        }
        return bj.a(bj.g(class_23382, class_23502), class_23502);
    }

    public static boolean b(BlockPos class_23382) {
        return MeteorClient.mc.level.getBlockState(class_23382).canBeReplaced();
    }

    public static boolean a(Vec3 class_2432, Direction class_23502) {
        if (class_23502 == null) {
            return false;
        }
        BlockHitResult class_39652 = MeteorClient.mc.level.clip(new ClipContext(MeteorClient.mc.player.getEyePosition(), class_2432, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, (Entity)MeteorClient.mc.player));
        return class_39652 == null || class_39652.getType() == HitResult.Type.MISS;
    }

    public static void c(BlockPos class_23382) {
        Direction class_23502 = bj.j(class_23382);
        if (class_23502 != null) {
            bj.b(class_23382, class_23502);
        } else {
            ChatUtils.warning((String)b_0.a("\u6789\u62dd\u5293\u54ab\u90a1\u7627\u701a\u5158\u97c1", 163), (Object[])new Object[0]);
        }
    }

    private static Direction j(BlockPos class_23382) {
        Vec3 class_2432 = MeteorClient.mc.player.getEyePosition();
        Set<Direction> set = bj.a(class_2432, Vec3.atCenterOf(class_23382));
        Direction class_23502 = null;
        double d2 = Double.MAX_VALUE;
        Direction class_23503 = null;
        double d3 = Double.MAX_VALUE;
        for (Direction class_23504 : set) {
            BlockPos class_23383 = class_23382.relative(class_23504);
            BlockState class_26802 = MeteorClient.mc.level.getBlockState(class_23383);
            Vec3 class_2433 = Vec3.atCenterOf(class_23382).add((double)class_23504.getStepX() * 0.5, (double)class_23504.getStepY() * 0.5, (double)class_23504.getStepZ() * 0.5);
            double d4 = class_2432.distanceToSqr(class_2433);
            if (class_26802.isAir()) {
                if (!(d4 < d2)) continue;
                d2 = d4;
                class_23502 = class_23504;
                continue;
            }
            if (!bj.b(class_26802, class_23383) || !(d4 < d3)) continue;
            d3 = d4;
            class_23503 = class_23504;
        }
        if (class_23502 != null) {
            return class_23502;
        }
        return class_23503;
    }

    public static void b(BlockPos class_23382, Direction class_23502) {
        bp.a(class_23382, class_23502);
        Vec3i class_23822 = class_23502.getUnitVec3i();
        double d2 = 0.45;
        Vec3 class_2432 = new Vec3((double)class_23382.getX() + 0.5 + (double)class_23822.getX() * d2, (double)class_23382.getY() + 0.5 + (double)class_23822.getY() * d2, (double)class_23382.getZ() + 0.5 + (double)class_23822.getZ() * d2);
        bj.a(class_23382, class_23502, class_2432);
    }

    public static void a(BlockPos class_23382, Direction class_23502, Vec3 class_2432) {
        BlockHitResult class_39652 = new BlockHitResult(class_2432, class_23502, class_23382, false);
        MeteorClient.mc.gameMode.useItemOn(MeteorClient.mc.player, InteractionHand.MAIN_HAND, class_39652);
    }

    public static boolean d(BlockPos class_23382) {
        Direction class_23502 = bj.h(class_23382);
        if (class_23502 == null) {
            return false;
        }
        BlockPos class_23383 = class_23382.relative(class_23502.getOpposite());
        return bj.d(class_23383, class_23502);
    }

    public static boolean c(BlockPos class_23382, Direction class_23502) {
        BlockPos class_23383 = class_23382.relative(class_23502);
        return bj.d(class_23383, class_23502.getOpposite());
    }

    public static boolean d(BlockPos class_23382, Direction class_23502) {
        Vec3 class_2432 = bj.g(class_23382, class_23502);
        return bj.c(class_23382, class_23502, class_2432);
    }

    private static boolean b(BlockPos class_23382, Direction class_23502, Vec3 class_2432) {
        return bj.c(class_23382, class_23502, Vec3.atCenterOf(class_23382).add(class_2432));
    }

    private static boolean c(BlockPos class_23382, Direction class_23502, Vec3 class_2432) {
        float f2 = MeteorClient.mc.player.getYRot();
        float f3 = MeteorClient.mc.player.getXRot();
        f f4 = bp.c(class_2432);
        bp.a(f4);
        BlockHitResult class_39652 = new BlockHitResult(class_2432, class_23502, class_23382, false);
        boolean bl2 = bj.a(class_39652);
        bp.a(f2, f3);
        return bl2;
    }

    private static boolean a(BlockHitResult class_39652) {
        InteractionResult class_12692;
        boolean bl2;
        BlockState class_26802 = MeteorClient.mc.level.getBlockState(class_39652.getBlockPos());
        boolean bl3 = bl2 = bj.c(class_26802.getBlock()) && !MeteorClient.mc.player.isShiftKeyDown();
        if (bl2) {
            aj.a();
        }
        if ((class_12692 = MeteorClient.mc.gameMode.useItemOn(MeteorClient.mc.player, InteractionHand.MAIN_HAND, class_39652)).consumesAction()) {
            MeteorClient.mc.player.swing(InteractionHand.MAIN_HAND);
        }
        if (bl2) {
            aj.b();
        }
        return class_12692.consumesAction();
    }

    @Deprecated
    public static boolean a(BlockPos class_23382, int n2, boolean bl2, Direction class_23502) {
        BlockItem class_17472;
        if (n2 < 0 || n2 > 8) {
            return false;
        }
        Block class_22482 = Blocks.OBSIDIAN;
        Inventory class_16612 = MeteorClient.mc.player.getInventory();
        ItemStack class_17992 = class_16612.getItem(n2);
        Item class_17922 = class_17992.getItem();
        if (class_17922 instanceof BlockItem) {
            class_17472 = (BlockItem)class_17922;
            class_22482 = class_17472.getBlock();
        }
        if (!BlockUtils.canPlaceBlock((BlockPos)class_23382, (boolean)bl2, (Block)class_22482)) {
            return false;
        }
        BlockPos class_17472p = class_23382.relative(class_23502);
        Vec3i class_17922v = class_23502.getOpposite().getUnitVec3i();
        double d2 = 0.45;
        Vec3 class_2432 = new Vec3((double)class_17472p.getX() + 0.5 + (double)class_17922v.getX() * d2, (double)class_17472p.getY() + 0.5 + (double)class_17922v.getY() * d2, (double)class_17472p.getZ() + 0.5 + (double)class_17922v.getZ() * d2);
        BlockHitResult class_39652 = new BlockHitResult(class_2432, class_23502.getOpposite(), class_17472p, false);
        if (class_16612.getSelectedSlot() != n2) {
            InvUtils.swap((int)n2, (boolean)false);
        }
        bp.a(class_2432, () -> BlockUtils.interact(class_39652, InteractionHand.MAIN_HAND, true));
        return true;
    }

    public static boolean e(BlockPos class_23382, Direction class_23502) {
        Direction class_23503 = bj.h(class_23382);
        if (class_23503 == null) {
            return false;
        }
        BlockPos class_23383 = class_23382.relative(class_23503.getOpposite());
        return bj.a(class_23383, class_23503, class_23502, Vec3.ZERO);
    }

    public static boolean a(BlockPos class_23382, Direction class_23502, Direction class_23503) {
        BlockPos class_23383 = class_23382.relative(class_23503);
        Direction class_23504 = class_23503.getOpposite();
        return bj.a(class_23383, class_23504, class_23502, Vec3.ZERO);
    }

    private static boolean a(BlockPos class_23382, Direction class_23502, Direction class_23503, Vec3 class_2432) {
        Vec3 class_2433 = Vec3.atCenterOf(class_23382).add(new Vec3((Vector3fc)class_23502.step()).scale(0.5)).add(class_2432);
        Vec3 class_2434 = bj.a(class_2433, class_23502, true);
        if (class_2434 == null) {
            class_2434 = class_2433;
        }
        f f2 = bp.c(class_2434);
        bp.a(f2);
        float f3 = bj.a(class_23503);
        float f4 = class_23503 == Direction.UP ? -90.0f : (class_23503 == Direction.DOWN ? 90.0f : 5.0f);
        bp.a(f3, f4);
        BlockHitResult class_39652 = new BlockHitResult(class_2434, class_23502, class_23382, false);
        boolean bl2 = bj.a(class_39652);
        return bl2;
    }

    public static void a(BlockPos class_23382, BlockState class_26802) {
        if (!class_26802.getProperties().contains(BlockStateProperties.SLAB_TYPE)) {
            bj.d(class_23382);
            return;
        }
        SlabType class_27712 = (SlabType)class_26802.getValue((Property)BlockStateProperties.SLAB_TYPE);
        Direction class_23502 = bj.b(class_23382, class_27712 == SlabType.TOP);
        if (class_23502 == null) {
            return;
        }
        BlockPos class_23383 = class_23382.relative(class_23502.getOpposite());
        if (class_27712 == SlabType.TOP || class_27712 == SlabType.BOTTOM) {
            double d2 = class_27712 == SlabType.TOP ? 0.25 : -0.25;
            bj.c(class_23383, class_23502, bj.g(class_23383, class_23502).add(0.0, d2, 0.0));
        } else if (class_27712 == SlabType.DOUBLE) {
            bj.b(class_23383, class_23502, new Vec3(0.0, 0.25, 0.0));
        } else {
            bj.d(class_23382);
        }
    }

    public static void b(BlockPos class_23382, BlockState class_26802) {
        Direction class_23502 = (Direction)class_26802.getValue((Property)BlockStateProperties.HORIZONTAL_FACING);
        Half class_27602 = (Half)class_26802.getValue((Property)BlockStateProperties.HALF);
        if (class_27602 == Half.TOP) {
            Direction class_23503 = bj.b(class_23382, true);
            if (class_23503 == null) {
                return;
            }
            BlockPos class_23383 = class_23382.relative(class_23503.getOpposite());
            bj.a(class_23383, class_23503, class_23502, new Vec3(0.0, 0.25, 0.0));
        } else {
            Direction class_23504 = bj.b(class_23382, false);
            if (class_23504 == null) {
                return;
            }
            BlockPos class_23384 = class_23382.relative(class_23504.getOpposite());
            bj.a(class_23384, class_23504, class_23502, new Vec3(0.0, -0.25, 0.0));
        }
    }

    public static void c(BlockPos class_23382, BlockState class_26802) {
        if (bj.b(class_26802.getBlock())) {
            Direction class_23502 = (Direction)class_26802.getValue((Property)BlockStateProperties.HORIZONTAL_FACING);
            BlockPos class_23383 = class_23382.relative(class_23502.getOpposite());
            BlockState class_26803 = MeteorClient.mc.level.getBlockState(class_23383);
            if (class_26803.isAir() || !class_26803.getFluidState().isEmpty()) {
                return;
            }
            if (bj.a(class_23383, class_23502)) {
                bj.d(class_23383, class_23502);
            }
        } else {
            boolean bl2;
            BlockPos class_23384 = class_23382.below();
            BlockState class_26804 = MeteorClient.mc.level.getBlockState(class_23384);
            boolean bl3 = bl2 = !class_26804.isAir() && Block.canSupportCenter((LevelReader)MeteorClient.mc.level, (BlockPos)class_23384, (Direction)Direction.UP);
            if (bl2 && bj.a(class_23384, Direction.UP)) {
                bj.d(class_23384, Direction.UP);
            }
        }
    }

    public static void d(BlockPos class_23382, BlockState class_26802) {
        Direction class_23502 = (Direction)class_26802.getValue((Property)BlockStateProperties.FACING_HOPPER);
        BlockPos class_23383 = class_23382.relative(class_23502);
        BlockState class_26803 = MeteorClient.mc.level.getBlockState(class_23383);
        if (class_26803.isAir() || !class_26803.getFluidState().isEmpty()) {
            return;
        }
        if (bj.a(class_23383, class_23502.getOpposite())) {
            bj.d(class_23383, class_23502.getOpposite());
        }
    }

    public static Direction b(BlockPos class_23382, boolean bl2) {
        BlockState class_26802;
        Set<Direction> set = bj.a(MeteorClient.mc.player.getEyePosition(), Vec3.atCenterOf(class_23382));
        if (set.remove(Direction.DOWN) && bl2 && bj.b(class_26802 = MeteorClient.mc.level.getBlockState(class_23382.above()))) {
            return Direction.DOWN;
        }
        if (set.remove(Direction.UP) && !bl2 && bj.b(class_26802 = MeteorClient.mc.level.getBlockState(class_23382.below()))) {
            return Direction.UP;
        }
        for (Direction class_23502 : set) {
            BlockState class_26803 = MeteorClient.mc.level.getBlockState(class_23382.relative(class_23502.getOpposite()));
            if (!bj.b(class_26803)) continue;
            if (class_26803.getBlock() instanceof SlabBlock) {
                SlabType class_27712 = (SlabType)class_26803.getValue((Property)BlockStateProperties.SLAB_TYPE);
                if (class_27712 != SlabType.DOUBLE && (class_27712 != SlabType.BOTTOM || bl2) && (class_27712 != SlabType.TOP || !bl2)) continue;
                return class_23502;
            }
            return class_23502;
        }
        return null;
    }

    public static boolean a(BlockState class_26802) {
        return !bj.b(class_26802);
    }

    public static boolean b(BlockState class_26802) {
        return !class_26802.isAir() && class_26802.getFluidState().isEmpty();
    }

    public static boolean e(BlockPos class_23382) {
        BlockPos class_23383 = class_23382.above();
        return MeteorClient.mc.level.getBlockState(class_23383).getCollisionShape((BlockGetter)MeteorClient.mc.level, class_23383).isEmpty();
    }

    public static boolean a(BlockState class_26802, BlockPos class_23382) {
        return class_26802.getCollisionShape((BlockGetter)MeteorClient.mc.level, class_23382).isEmpty() && class_26802.getFluidState().isEmpty();
    }

    public static boolean c(BlockState class_26802) {
        return class_26802.is(BlockTags.RAILS);
    }

    public static boolean a(Block class_22482) {
        return class_22482 == Blocks.TORCH || class_22482 == Blocks.WALL_TORCH || class_22482 == Blocks.REDSTONE_TORCH || class_22482 == Blocks.REDSTONE_WALL_TORCH || class_22482 == Blocks.SOUL_TORCH || class_22482 == Blocks.SOUL_WALL_TORCH;
    }

    public static boolean b(Block class_22482) {
        return class_22482 == Blocks.WALL_TORCH || class_22482 == Blocks.REDSTONE_WALL_TORCH || class_22482 == Blocks.SOUL_WALL_TORCH;
    }

    private static boolean b(BlockState class_26802, BlockPos class_23382) {
        if (class_26802.isAir() || !class_26802.getFluidState().isEmpty()) {
            return false;
        }
        VoxelShape class_2652 = class_26802.getShape((BlockGetter)MeteorClient.mc.level, class_23382);
        if (class_2652.isEmpty()) {
            return false;
        }
        return !Block.isShapeFullBlock((VoxelShape)class_2652);
    }

    public static List<BlockPos> a(int n2, BlockPos class_23382) {
        Vec3 class_2432 = Vec3.atCenterOf(class_23382);
        ArrayList<BlockPos> arrayList = new ArrayList<BlockPos>();
        for (int i2 = class_23382.getX() - n2; i2 < class_23382.getX() + n2; ++i2) {
            for (int i3 = class_23382.getZ() - n2; i3 < class_23382.getZ() + n2; ++i3) {
                for (int i4 = class_23382.getY() - n2; i4 < class_23382.getY() + n2; ++i4) {
                    BlockPos class_23383 = new BlockPos(i2, i4, i3);
                    if (Vec3.atCenterOf(class_23383).distanceTo(class_2432) > (double)n2 || arrayList.contains(class_23383)) continue;
                    arrayList.add(class_23383);
                }
            }
        }
        return arrayList;
    }

    public static List<BlockPos> a(int n2, int n3, BlockPos class_23382) {
        ArrayList<BlockPos> arrayList = new ArrayList<BlockPos>();
        for (int i2 = class_23382.getX() - n2; i2 < class_23382.getX() + n2; ++i2) {
            for (int i3 = class_23382.getZ() - n2; i3 < class_23382.getZ() + n2; ++i3) {
                for (int i4 = class_23382.getY() - n3; i4 < class_23382.getY() + n3; ++i4) {
                    BlockPos class_23383 = new BlockPos(i2, i4, i3);
                    arrayList.add(class_23383);
                }
            }
        }
        return arrayList;
    }

    public static Direction d(BlockState class_26802) {
        if (class_26802.hasProperty((Property)BlockStateProperties.FACING)) {
            return (Direction)class_26802.getValue((Property)BlockStateProperties.FACING);
        }
        if (class_26802.hasProperty((Property)BlockStateProperties.HORIZONTAL_FACING)) {
            return (Direction)class_26802.getValue((Property)BlockStateProperties.HORIZONTAL_FACING);
        }
        if (class_26802.hasProperty((Property)BlockStateProperties.AXIS)) {
            Direction.Axis class_23512 = (Direction.Axis)class_26802.getValue((Property)BlockStateProperties.AXIS);
            return Direction.fromAxisAndDirection((Direction.Axis)class_23512, (Direction.AxisDirection)Direction.AxisDirection.POSITIVE);
        }
        return null;
    }

    public static Vec3 f(BlockPos class_23382, Direction class_23502) {
        AABB class_2383 = MeteorClient.mc.level.getBlockState(class_23382).getShape((BlockGetter)MeteorClient.mc.level, class_23382).bounds();
        double d2 = (double)class_23382.getX() + class_2383.minX + (class_2383.maxX - class_2383.minX) * 0.5;
        double d3 = (double)class_23382.getY() + class_2383.minY + (class_2383.maxY - class_2383.minY) * 0.5;
        double d4 = (double)class_23382.getZ() + class_2383.minZ + (class_2383.maxZ - class_2383.minZ) * 0.5;
        return new Vec3(d2 + (double)class_23502.getStepX() * (class_2383.maxX - class_2383.minX) * 0.5, d3 + (double)class_23502.getStepY() * (class_2383.maxY - class_2383.minY) * 0.5, d4 + (double)class_23502.getStepZ() * (class_2383.maxZ - class_2383.minZ) * 0.5);
    }

    private static Vec3 g(BlockPos class_23382, Direction class_23502) {
        VoxelShape class_2652 = MeteorClient.mc.level.getBlockState(class_23382).getShape((BlockGetter)MeteorClient.mc.level, class_23382);
        if (class_2652.isEmpty()) {
            return new Vec3((double)class_23382.getX() + 0.5, (double)class_23382.getY() + 0.5, (double)class_23382.getZ() + 0.5);
        }
        AABB class_2383 = class_2652.bounds();
        double d2 = (class_2383.maxX - class_2383.minX) * 0.5;
        double d3 = (class_2383.maxY - class_2383.minY) * 0.5;
        double d4 = (class_2383.maxZ - class_2383.minZ) * 0.5;
        double d5 = (double)class_23382.getX() + class_2383.minX + d2;
        double d6 = (double)class_23382.getY() + class_2383.minY + d3;
        double d7 = (double)class_23382.getZ() + class_2383.minZ + d4;
        return new Vec3(d5 + (double)class_23502.getStepX() * d2, d6 + (double)class_23502.getStepY() * d3, d7 + (double)class_23502.getStepZ() * d4);
    }

    private static boolean b(Vec3 class_2432, Vec3 class_2433) {
        BlockHitResult class_39652 = MeteorClient.mc.level.clip(new ClipContext(class_2432, class_2433, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, (Entity)MeteorClient.mc.player));
        return class_39652 == null || class_39652.getType() == HitResult.Type.MISS;
    }

    private static Vec3 a(Vec3 class_2432, Direction class_23502, boolean bl2) {
        double d2;
        Vec3 class_2433 = MeteorClient.mc.player.getEyePosition();
        if (bj.b(class_2433, class_2432)) {
            return class_2432;
        }
        double d3 = class_23502.getAxis() == Direction.Axis.X ? 0.0 : 0.25;
        double d4 = class_23502.getAxis() == Direction.Axis.Y ? 0.0 : 0.25;
        double d5 = d2 = class_23502.getAxis() == Direction.Axis.Z ? 0.0 : 0.25;
        if (!bl2) {
            d4 = 0.0;
        }
        Vec3 class_2434 = null;
        double d6 = Double.MAX_VALUE;
        for (double d7 : new double[]{-d3, 0.0, d3}) {
            for (double d8 : new double[]{-d4, 0.0, d4}) {
                for (double d9 : new double[]{-d2, 0.0, d2}) {
                    double d10;
                    Vec3 class_2435;
                    if (d7 == 0.0 && d8 == 0.0 && d9 == 0.0 || !bj.b(class_2433, class_2435 = class_2432.add(d7, d8, d9)) || !((d10 = class_2433.distanceToSqr(class_2435)) < d6)) continue;
                    d6 = d10;
                    class_2434 = class_2435;
                }
            }
        }
        return class_2434;
    }

    public static BlockPos a(BlockPos class_23382, int n2) {
        for (int i2 = class_23382.getX() - n2; i2 <= class_23382.getX() + n2; ++i2) {
            for (int i3 = class_23382.getZ() - n2; i3 <= class_23382.getZ() + n2; ++i3) {
                BlockPos class_23383 = new BlockPos(i2, class_23382.getY(), i3);
                if (!bj.f(class_23383)) continue;
                return class_23383;
            }
        }
        return null;
    }

    public static boolean f(BlockPos class_23382) {
        return MeteorClient.mc.level.getBlockState(class_23382).isAir() && MeteorClient.mc.level.getBlockState(class_23382.above()).isAir();
    }

    public static Block g(BlockPos class_23382) {
        return MeteorClient.mc.level.getBlockState(class_23382).getBlock();
    }

    public static Direction h(BlockPos class_23382) {
        Set<Direction> set = bj.a(MeteorClient.mc.player.getEyePosition(), Vec3.atCenterOf(class_23382));
        for (Direction class_23502 : Direction.values()) {
            Block class_22482;
            BlockState class_26802 = MeteorClient.mc.level.getBlockState(class_23382.relative(class_23502));
            if (class_26802.isAir() || (class_22482 = class_26802.getBlock()) instanceof LiquidBlock || bj.c(class_22482) && !MeteorClient.mc.player.isShiftKeyDown() || !set.contains(class_23502.getOpposite())) continue;
            return class_23502.getOpposite();
        }
        return null;
    }

    public static Set<Direction> a(Vec3 class_2432, Vec3 class_2433) {
        return bj.a(class_2432.x, class_2432.y, class_2432.z, class_2433.x, class_2433.y, class_2433.z);
    }

    public static Set<Direction> a(double d2, double d3, double d4, double d5, double d6, double d7) {
        double d8 = d2 - d5;
        double d9 = d3 - d6;
        double d10 = d4 - d7;
        HashSet<Direction> hashSet = new HashSet<Direction>(6);
        if (d9 > 0.5) {
            hashSet.add(Direction.UP);
        } else if (d9 < -0.5) {
            hashSet.add(Direction.DOWN);
        } else {
            hashSet.add(Direction.UP);
            hashSet.add(Direction.DOWN);
        }
        if (d8 > 0.5) {
            hashSet.add(Direction.EAST);
        } else if (d8 < -0.5) {
            hashSet.add(Direction.WEST);
        } else {
            hashSet.add(Direction.EAST);
            hashSet.add(Direction.WEST);
        }
        if (d10 > 0.5) {
            hashSet.add(Direction.SOUTH);
        } else if (d10 < -0.5) {
            hashSet.add(Direction.NORTH);
        } else {
            hashSet.add(Direction.SOUTH);
            hashSet.add(Direction.NORTH);
        }
        return hashSet;
    }

    public static Direction a(BlockPos class_23382, double d2, double d3) {
        double d4 = 2.147483647E9;
        Direction class_23502 = null;
        Vec3 class_2432 = MeteorClient.mc.player.getEyePosition();
        Set<Direction> set = bj.a(class_2432, Vec3.atCenterOf(class_23382));
        for (Direction class_23503 : Direction.values()) {
            double d5;
            Vec3 class_2433;
            BlockPos class_23383;
            if (!set.contains(class_23503.getOpposite()) || !bj.a(class_23383 = class_23382.relative(class_23503)) || bj.b(class_23383) || !bj.a(class_2433 = bj.g(class_23383, class_23503.getOpposite()), class_23503.getOpposite()) || (double)Mth.sqrt((float)((float)(d5 = class_2432.distanceToSqr(class_2433)))) > d2 || !(d5 < d4)) continue;
            class_23502 = class_23503;
            d4 = d5;
        }
        return class_23502;
    }

    public static float a(Direction class_23502) {
        if (class_23502 == null) {
            return 0.0f;
        }
        return switch (class_23502) {
            case Direction.NORTH -> 180.0f;
            case Direction.WEST -> 90.0f;
            case Direction.EAST -> -90.0f;
            default -> 0.0f;
        };
    }

    public static boolean i(BlockPos class_23382) {
        if (!MeteorClient.mc.level.isLoaded(class_23382)) {
            return true;
        }
        BlockEntity class_25862 = MeteorClient.mc.level.getBlockEntity(class_23382);
        return class_25862 instanceof Container;
    }

    public static boolean c(Block class_22482) {
        return class_22482 instanceof ChestBlock || class_22482 instanceof EnderChestBlock || class_22482 instanceof CraftingTableBlock || class_22482 instanceof FurnaceBlock || class_22482 instanceof AnvilBlock || class_22482 instanceof BrewingStandBlock || class_22482 instanceof HopperBlock || class_22482 instanceof DispenserBlock || class_22482 instanceof EnchantingTableBlock || class_22482 instanceof ShulkerBoxBlock || class_22482 instanceof BarrelBlock || class_22482 instanceof BedBlock || class_22482 instanceof TrapDoorBlock;
    }

    public static boolean d(Block class_22482) {
        return class_22482 == Blocks.OBSERVER || class_22482 == Blocks.HOPPER;
    }
}

