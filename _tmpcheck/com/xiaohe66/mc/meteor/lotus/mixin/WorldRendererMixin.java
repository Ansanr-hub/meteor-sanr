/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus.mixin;

import com.xiaohe66.mc.meteor.lotus.l_0;
import meteordevelopment.meteorclient.MeteorClient;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.client.renderer.SubmitNodeCollector;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value={LevelRenderer.class})
public abstract class WorldRendererMixin {
    @Inject(method={"submitEntities"}, at={@At(value="TAIL")})
    private void onPushEntityRenders(com.mojang.blaze3d.vertex.PoseStack class_45872, LevelRenderState class_116582, SubmitNodeCollector class_116592, CallbackInfo callbackInfo) {
        MeteorClient.EVENT_BUS.post((Object)l_0.a(class_45872, class_116592, class_116582.cameraRenderState.pos));
    }
}

