/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import com.xiaohe66.mc.meteor.lotus.b_0;
import com.xiaohe66.mc.meteor.lotus.bm;
import com.xiaohe66.mc.meteor.lotus.g;
import com.xiaohe66.mc.meteor.lotus.l;
import com.xiaohe66.mc.meteor.lotus.m;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.systems.modules.render.Freecam;
import meteordevelopment.meteorclient.utils.player.ChatUtils;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownExperienceBottle;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Position;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.block.state.properties.Property;
import java.util.ArrayList;

public class bn {
    public static boolean a(BlockPos class_23382, BlockState class_26802) {
        VoxelShape class_2652 = class_26802.getCollisionShape((BlockGetter)MeteorClient.mc.level, class_23382);
        if (class_2652.isEmpty()) {
            return false;
        }
        class_2652 = class_2652.move((double)class_23382.getX(), (double)class_23382.getY(), (double)class_23382.getZ());
        AABB class_2383 = new AABB(class_23382);
        List<Entity> list = new ArrayList<Entity>();
        ((net.minecraft.client.multiplayer.ClientLevel)MeteorClient.mc.level).getEntities().get(class_2383, (Entity class_12974) -> {
            if (class_12974.isAlive()
                && !(class_12974 instanceof ItemEntity)
                && !(class_12974 instanceof ExperienceOrb)
                && !(class_12974 instanceof ThrownExperienceBottle)
                && !(class_12974 instanceof Arrow)
                && !(class_12974 instanceof EndCrystal)) {
                list.add(class_12974);
            }
        });
        for (Entity class_12973 : list) {
            if (!Shapes.joinIsNotEmpty((VoxelShape)class_2652, (VoxelShape)Shapes.create((AABB)class_12973.getBoundingBox()), (BooleanOp)BooleanOp.AND)) continue;
            return true;
        }
        return false;
    }

    public static Map<g, m> a(int n2, int n3) {
        BlockPos class_23382 = MeteorClient.mc.player.blockPosition();
        int n4 = class_23382.getX();
        int n5 = class_23382.getY();
        int n6 = class_23382.getZ();
        List<ItemFrame> list = MeteorClient.mc.level.getEntitiesOfClass(ItemFrame.class, new AABB((double)(n4 - n2), (double)n5, (double)(n6 - n2), (double)(n4 + n2), (double)(n5 + n3), (double)(n6 + n2)), class_15332 -> !class_15332.getItem().isEmpty());
        Vec3 class_2432 = MeteorClient.mc.player.position();
        HashMap<g, m> hashMap = new HashMap<g, m>();
        for (ItemFrame class_15333 : list) {
            double d2;
            BlockPos class_23383;
            BlockPos class_23384;
            BlockState class_26802;
            ItemStack class_17992 = class_15333.getItem();
            g g2 = new g(class_17992);
            BlockPos class_23385 = class_15333.blockPosition();
            BlockPos class_23386 = class_15333.getPos();
            BlockPos class_23387 = class_23386.offset(0, 1, 0).relative(class_15333.getNearestViewDirection().getOpposite());
            if (MeteorClient.mc.level.getBlockState(class_23387).getBlock() != Blocks.CHEST || !(class_26802 = MeteorClient.mc.level.getBlockState(class_23384 = class_23385.offset(0, -2, 0))).isAir() && !(class_26802.getBlock() instanceof ShulkerBoxBlock) || MeteorClient.mc.level.getBlockState(class_23383 = class_23384.offset(0, -1, 0)).getBlock() != Blocks.PISTON || class_23384.getY() != MeteorClient.mc.player.blockPosition().getY()) continue;
            BlockPos class_23388 = class_23384.relative(class_15333.getNearestViewDirection());
            BlockPos class_23389 = class_23387.offset(0, -2, 0);
            if (!(MeteorClient.mc.level.getBlockState(class_23388).getBlock() instanceof ButtonBlock)) continue;
            l l2 = l.a(g2);
            m m2 = new m(l2, class_23385, class_23387, class_23389, class_23384, class_23388);
            m m3 = (m)hashMap.get(g2);
            if (m3 == null) {
                hashMap.put(g2, m2);
                continue;
            }
            ChatUtils.warning((String)b_0.a("\u5b21\u5751\u5963\u4e53\u4f34\u7f17CY\\\n", 121), (Object[])new Object[]{g2.e()});
            double d3 = Vec3.atCenterOf(m2.f()).distanceTo(class_2432);
            if (!(d3 < (d2 = Vec3.atCenterOf(m3.f()).distanceTo(class_2432)))) continue;
            hashMap.put(g2, m2);
        }
        return hashMap;
    }

    public static Map<g, m> b(int n2, int n3) {
        BlockPos class_23382 = MeteorClient.mc.player.blockPosition();
        int n4 = class_23382.getX();
        int n5 = class_23382.getY();
        int n6 = class_23382.getZ();
        List<ItemFrame> list = MeteorClient.mc.level.getEntitiesOfClass(ItemFrame.class, new AABB((double)(n4 - n2), (double)n5, (double)(n6 - n2), (double)(n4 + n2), (double)(n5 + n3), (double)(n6 + n2)), class_15332 -> !class_15332.getItem().isEmpty());
        Vec3 class_2432 = MeteorClient.mc.player.position();
        HashMap<g, m> hashMap = new HashMap<g, m>();
        for (ItemFrame class_15333 : list) {
            double d2;
            BlockPos class_23383;
            BlockState class_26802;
            ItemStack class_17992 = class_15333.getItem();
            g g2 = new g(class_17992);
            BlockPos class_23384 = class_15333.blockPosition();
            BlockPos class_23385 = class_15333.getPos();
            Direction class_23502 = class_15333.getNearestViewDirection();
            BlockPos class_23386 = class_23385.offset(0, 1, 0).relative(class_23502.getOpposite());
            if (MeteorClient.mc.level.getBlockState(class_23386).getBlock() != Blocks.CHEST || !(class_26802 = MeteorClient.mc.level.getBlockState(class_23383 = class_23384.offset(0, -2, 0))).isAir() && !(class_26802.getBlock() instanceof ShulkerBoxBlock) || class_23383.getY() != MeteorClient.mc.player.blockPosition().getY()) continue;
            BlockPos class_23387 = class_23383.relative(class_23502, 2);
            BlockPos class_23388 = class_23386.offset(0, -2, 0);
            l l2 = l.a(g2);
            m m2 = new m(l2, class_23384, class_23386, class_23388, class_23383, class_23387);
            m m3 = (m)hashMap.get(g2);
            if (m3 == null) {
                hashMap.put(g2, m2);
                continue;
            }
            ChatUtils.warning((String)b_0.a("\u5b7b\u570b\u5939\u4e09\u4f6e\u7f4d\u0019\u0003\u0006P", 35), (Object[])new Object[]{g2.e()});
            double d3 = Vec3.atCenterOf(m2.f()).distanceTo(class_2432);
            if (!(d3 < (d2 = Vec3.atCenterOf(m3.f()).distanceTo(class_2432)))) continue;
            hashMap.put(g2, m2);
        }
        return hashMap;
    }

    public static Map<g, BlockPos> a(int n2) {
        List<ItemFrame> list = MeteorClient.mc.level.getEntitiesOfClass(ItemFrame.class, MeteorClient.mc.player.getBoundingBox().inflate((double)n2), class_15332 -> true);
        HashMap<g, BlockPos> hashMap = new HashMap<g, BlockPos>();
        for (ItemFrame object : list) {
            BlockPos class_23382;
            BlockPos class_23383;
            BlockState class_26802;
            ItemStack object2 = object.getItem();
            if (object2.isEmpty() || !bm.a((class_26802 = MeteorClient.mc.level.getBlockState(class_23383 = (class_23382 = object.blockPosition()).relative(Direction.Axis.Y, -2))).getBlock().asItem())) continue;
            g g2 = new g((ItemStack)object2);
            hashMap.put(g2, class_23383);
        }
        if (hashMap.isEmpty()) {
            ChatUtils.warning((String)b_0.a("\u6cb5\u671d\u7b32\u541c\u6775\u4ee2\u7690\u76c6\u5b44", 20), (Object[])new Object[0]);
        } else {
            StringBuilder stringBuilder = new StringBuilder();
            for (Object object2 : hashMap.keySet()) {
                stringBuilder.append(',').append(((g)object2).e());
            }
            ChatUtils.info((String)("\u6210\u529f\u8bc6\u522b: " + stringBuilder.substring(1)), (Object[])new Object[0]);
        }
        return hashMap;
    }

    public static Optional<BlockPos> a(ItemFrame class_15332) {
        boolean bl2;
        BlockPos class_23382 = class_15332.getPos();
        if (class_23382 == null) {
            return Optional.empty();
        }
        BlockPos class_23383 = class_23382.relative(class_15332.getNearestViewDirection().getOpposite());
        BlockState class_26802 = MeteorClient.mc.level.getBlockState(class_23383);
        if (class_26802.getBlock() != Blocks.CHEST) {
            return Optional.empty();
        }
        ChestType class_27452 = (ChestType)class_26802.getValue((Property)ChestBlock.TYPE);
        if (class_27452 == ChestType.SINGLE) {
            return Optional.empty();
        }
        BlockEntity class_25862 = MeteorClient.mc.level.getBlockEntity(class_23383);
        if (!(class_25862 instanceof ChestBlockEntity)) {
            return Optional.empty();
        }
        ChestBlockEntity class_25952 = (ChestBlockEntity)class_25862;
        Direction class_23502 = (Direction)class_26802.getValue((Property)ChestBlock.FACING);
        BlockPos class_23384 = null;
        if (class_27452 == ChestType.LEFT) {
            class_23384 = bn.a(class_23383, class_23502);
        } else if (class_27452 == ChestType.RIGHT) {
            class_23384 = bn.b(class_23383, class_23502);
        }
        if (class_23384 == null) {
            return Optional.empty();
        }
        BlockState class_26803 = MeteorClient.mc.level.getBlockState(class_23384);
        if (class_26803.getBlock() != Blocks.CHEST) {
            return Optional.empty();
        }
        ChestType class_27453 = (ChestType)class_26803.getValue((Property)ChestBlock.TYPE);
        if (class_27453 == ChestType.SINGLE) {
            return Optional.empty();
        }
        Direction class_23503 = (Direction)class_26803.getValue((Property)ChestBlock.FACING);
        if (class_23502 != class_23503) {
            return Optional.empty();
        }
        boolean bl3 = bl2 = class_27452 == ChestType.LEFT && class_27453 == ChestType.RIGHT || class_27452 == ChestType.RIGHT && class_27453 == ChestType.LEFT;
        if (!bl2) {
            return Optional.empty();
        }
        return Optional.of(class_23384);
    }

    private static BlockPos a(BlockPos class_23382, Direction class_23502) {
        return switch (class_23502) {
            case Direction.NORTH -> class_23382.east();
            case Direction.SOUTH -> class_23382.west();
            case Direction.WEST -> class_23382.north();
            case Direction.EAST -> class_23382.south();
            default -> null;
        };
    }

    private static BlockPos b(BlockPos class_23382, Direction class_23502) {
        return switch (class_23502) {
            case Direction.NORTH -> class_23382.west();
            case Direction.SOUTH -> class_23382.east();
            case Direction.WEST -> class_23382.south();
            case Direction.EAST -> class_23382.north();
            default -> null;
        };
    }

    public static Vec3 a() {
        Freecam freecam = (Freecam)Modules.get().get(Freecam.class);
        if (freecam != null && freecam.isActive()) {
            return new Vec3(freecam.pos.x, freecam.pos.y, freecam.pos.z);
        }
        return MeteorClient.mc.player.position();
    }

    public static BlockPos a(Vec3 class_2432) {
        int n2 = MeteorClient.mc.player.getBlockY();
        if (class_2432.y < (double)n2 - 0.75 || class_2432.y > (double)n2 + 2.3) {
            return null;
        }
        double d2 = 2.030625;
        Vec3 class_2433 = MeteorClient.mc.player.position();
        BlockPos class_23382 = BlockPos.containing((Position)class_2432);
        BlockPos class_23383 = null;
        double d3 = Double.MAX_VALUE;
        for (int i2 = -1; i2 <= 1; ++i2) {
            for (int i3 = -1; i3 <= 1; ++i3) {
                double d4;
                double d5;
                BlockPos class_23384 = class_23382.offset(i2, 0, i3).atY(n2);
                double d6 = (double)class_23384.getX() + 0.5 - class_2432.x;
                if (d6 * d6 + (d5 = (double)class_23384.getZ() + 0.5 - class_2432.z) * d5 > d2 || !bn.a(class_23384) || !((d4 = Vec3.atCenterOf(class_23384).distanceToSqr(class_2433)) < d3)) continue;
                d3 = d4;
                class_23383 = class_23384;
            }
        }
        return class_23383;
    }

    private static boolean a(BlockPos class_23382) {
        if (!MeteorClient.mc.level.getBlockState(class_23382).getCollisionShape((BlockGetter)MeteorClient.mc.level, class_23382).isEmpty()) {
            return false;
        }
        BlockPos class_23383 = class_23382.above();
        if (!MeteorClient.mc.level.getBlockState(class_23383).getCollisionShape((BlockGetter)MeteorClient.mc.level, class_23383).isEmpty()) {
            return false;
        }
        BlockPos class_23384 = class_23382.below();
        return !MeteorClient.mc.level.getBlockState(class_23384).getCollisionShape((BlockGetter)MeteorClient.mc.level, class_23384).isEmpty();
    }
}

