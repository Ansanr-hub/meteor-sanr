/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import com.xiaohe66.mc.meteor.lotus.b_0;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import meteordevelopment.meteorclient.MeteorClient;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.client.player.LocalPlayer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class bt {
    private static final Logger a = LoggerFactory.getLogger(bt.class);

    public static void a(BlockPos class_23382, LocalPlayer class_7462) {
        double d2 = (double)class_23382.getX() - class_7462.getX();
        double d3 = (double)class_23382.getY() - class_7462.getY();
        double d4 = (double)class_23382.getZ() - class_7462.getZ();
        a.info(b_0.a("\u0098\u00b8\u00be\u00ef\u00b8\u00be\u00ef\u00b8\u00be\u009e\u00e3\u00ee\u00e3\u0098\u00b8\u00be\u00ef\u00b8\u00be\u00ef\u00b8\u00be\u009e\u00e3\u00fe\u00e3\u0098\u00b8\u00be\u00ef\u00b8\u00be\u00ef\u00b8\u00be\u009e", 195), new Object[]{class_23382.getX(), class_23382.getY(), class_23382.getZ(), String.format("%.2f", class_7462.getX()), String.format("%.2f", class_7462.getY()), String.format("%.2f", class_7462.getZ()), String.format("%.2f", d2), String.format("%.2f", d3), String.format("%.2f", d4)});
    }

    public static List<BlockPos> a(BlockPos class_23382) {
        BlockState class_26802 = MeteorClient.mc.level.getBlockState(class_23382);
        if (!(class_26802.getBlock() instanceof ChestBlock)) {
            return Collections.singletonList(class_23382);
        }
        ArrayList<BlockPos> arrayList = new ArrayList<BlockPos>(2);
        arrayList.add(class_23382);
        ChestType class_27452 = (ChestType)class_26802.getValue((Property)ChestBlock.TYPE);
        if (class_27452 != ChestType.SINGLE) {
            Direction class_23502 = (Direction)class_26802.getValue((Property)ChestBlock.FACING);
            Direction class_23503 = class_27452 == ChestType.LEFT ? class_23502.getClockWise() : class_23502.getCounterClockWise();
            BlockPos class_23383 = class_23382.relative(class_23503);
            BlockState class_26803 = MeteorClient.mc.level.getBlockState(class_23383);
            if (class_26803.getBlock() instanceof ChestBlock && class_26803.getValue((Property)ChestBlock.FACING) == class_23502) {
                arrayList.add(class_23383);
            }
        }
        return arrayList;
    }
}

