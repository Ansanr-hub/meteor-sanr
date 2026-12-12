/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import meteordevelopment.meteorclient.MeteorClient;
import net.minecraft.world.entity.player.Input;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundPlayerInputPacket;

public class aj {
    public static void a() {
        Input class_101852 = new Input(false, false, false, false, false, true, false);
        MeteorClient.mc.player.connection.send((Packet)new ServerboundPlayerInputPacket(class_101852));
    }

    public static void b() {
        Input class_101852 = new Input(false, false, false, false, false, false, false);
        MeteorClient.mc.player.connection.send((Packet)new ServerboundPlayerInputPacket(class_101852));
    }
}

