/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import com.xiaohe66.mc.meteor.lotus.b_0;
import com.xiaohe66.mc.meteor.lotus.f;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.utils.player.ChatUtils;
import meteordevelopment.meteorclient.utils.player.Rotations;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import org.joml.Vector3fc;

public class bp {
    private static final f a = new f(0.0f, 0.0f);
    private static f b;

    public static void a(Vec3 class_2432) {
        double d2 = Rotations.getYaw((Vec3)class_2432);
        double d3 = Rotations.getPitch((Vec3)class_2432);
        Rotations.rotate((double)d2, (double)d3);
    }

    public static void a(BlockPos class_23382) {
        double d2 = Rotations.getYaw((BlockPos)class_23382);
        double d3 = Rotations.getPitch((BlockPos)class_23382);
        Rotations.rotate((double)d2, (double)d3);
    }

    public static void a(Vec3 class_2432, Runnable runnable) {
        double d2 = Rotations.getYaw((Vec3)class_2432);
        double d3 = Rotations.getPitch((Vec3)class_2432);
        Rotations.rotate((double)d2, (double)d3, (int)6666, (Runnable)runnable);
    }

    public static void a(BlockPos class_23382, Runnable runnable) {
        double d2 = Rotations.getYaw((BlockPos)class_23382);
        double d3 = Rotations.getPitch((BlockPos)class_23382);
        Rotations.rotate((double)d2, (double)d3, (int)6666, (Runnable)runnable);
    }

    public static void b(Vec3 class_2432) {
        f f2 = bp.c(class_2432);
        bp.a(f2);
    }

    public static void a(BlockPos class_23382, Direction class_23502) {
        f f2 = bp.b(class_23382, class_23502);
        bp.a(f2);
    }

    public static void a(f f2) {
        bp.a(f2.a(), f2.b());
    }

    public static void a(float f2, float f3) {
        MeteorClient.mc.getConnection().send((Packet)new ServerboundMovePlayerPacket.PosRot(MeteorClient.mc.player.getX(), MeteorClient.mc.player.getY(), MeteorClient.mc.player.getZ(), f2, f3, MeteorClient.mc.player.onGround(), MeteorClient.mc.player.horizontalCollision));
        Rotations.setCamRotation((double)f2, (double)f3);
    }

    public static f a() {
        return b;
    }

    public static void b() {
        if (b != null) {
            b = null;
        }
    }

    public static f c(Vec3 class_2432) {
        Vec3 class_2433 = MeteorClient.mc.player.getEyePosition();
        double d2 = class_2432.x - class_2433.x;
        double d3 = class_2432.y - class_2433.y;
        double d4 = class_2432.z - class_2433.z;
        double d5 = Math.sqrt(d2 * d2 + d4 * d4);
        float f2 = (float)Math.toDegrees(Math.atan2(d4, d2)) - 90.0f;
        float f3 = (float)(-Math.toDegrees(Math.atan2(d3, d5)));
        return new f(f2, f3);
    }

    public static f b(BlockPos class_23382, Direction class_23502) {
        Vec3 class_2432 = new Vec3((double)class_23382.getX() + 0.5, (double)class_23382.getY() + 0.5, (double)class_23382.getZ() + 0.5);
        Vec3 class_2433 = new Vec3((Vector3fc)class_23502.step()).scale(0.5);
        Vec3 class_2434 = class_2432.add(class_2433);
        return bp.c(class_2434);
    }

    public static void b(float f2, float f3) {
        ChatUtils.info((String)b_0.a("\u4f91\u634d\u899e\u5eea", 76), (Object[])new Object[0]);
        b = a;
        b.a(f2);
        b.b(f3);
    }
}

