/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus.mixin;

import com.mojang.authlib.GameProfile;
import com.xiaohe66.mc.meteor.lotus.g_0;
import meteordevelopment.meteorclient.MeteorClient;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value={LocalPlayer.class})
public abstract class MixinClientPlayerEntity
extends AbstractClientPlayer {
    public MixinClientPlayerEntity(ClientLevel class_6382, GameProfile gameProfile) {
        super(class_6382, gameProfile);
    }

    @Inject(method={"move"}, at={@At(value="INVOKE", target="Lnet/minecraft/client/player/LocalPlayer;move(Lnet/minecraft/world/entity/MoverType;Lnet/minecraft/world/phys/Vec3;)V")}, cancellable=true)
    public void onMoveHook(MoverType class_13132, Vec3 class_2432, CallbackInfo callbackInfo) {
        g_0 g_02 = new g_0(class_2432.x, class_2432.y, class_2432.z);
        MeteorClient.EVENT_BUS.post((Object)g_02);
        callbackInfo.cancel();
        if (!g_02.g()) {
            super.move(class_13132, new Vec3(g_02.a(), g_02.b(), g_02.c()));
        }
    }
}

