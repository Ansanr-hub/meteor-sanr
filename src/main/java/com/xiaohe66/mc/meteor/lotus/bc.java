/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import com.xiaohe66.mc.meteor.lotus.bf;
import java.util.UUID;
import meteordevelopment.meteorclient.utils.player.ChatUtils;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.Minecraft;

public class bc {
    private static final Minecraft a = Minecraft.getInstance();
    public final bf b;
    public final UUID c;
    public final BlockPos d;
    public final Vec3 e;
    public final Direction f;
    public final BlockPos g;
    public long h;
    public long i;

    public bc(bf bf2, UUID uUID, BlockPos class_23382) {
        this(bf2, uUID, class_23382, null, null);
    }

    public bc(bf bf2, UUID uUID, BlockPos class_23382, Direction class_23502, BlockPos class_23383) {
        this.b = bf2;
        this.c = uUID;
        this.d = class_23382;
        this.e = Vec3.atCenterOf(class_23382);
        this.f = class_23502;
        this.g = class_23383;
    }

    public UUID a() {
        return this.c;
    }

    public Villager b() {
        try {
            return (Villager)((net.minecraft.client.multiplayer.ClientLevel)bc.a.level).getEntities().get(this.c);
        }
        catch (Exception exception) {
            ChatUtils.error((String)("\u83b7\u53d6\u6751\u6c11\u72b6\u6001\u5f02\u5e38 : " + exception.getMessage()), (Object[])new Object[0]);
            exception.printStackTrace();
            return null;
        }
    }

    public bf c() {
        return this.b;
    }

    public BlockPos d() {
        return this.d;
    }

    public Vec3 e() {
        return this.e;
    }

    public long f() {
        return this.h;
    }

    public void a(long l2) {
        this.h = l2;
    }

    public long g() {
        return this.i;
    }

    public void b(long l2) {
        this.i = l2;
    }

    public long h() {
        return this.h % 24000L;
    }

    public long i() {
        return this.h / 24000L;
    }

    public Direction j() {
        return this.f;
    }

    public BlockPos k() {
        return this.g;
    }
}

