package com.xiaohe66.mc.meteor.lotus.mixin;

import com.xiaohe66.mc.meteor.lotus.HideArmor;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.framegraph.FrameGraphBuilder;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 隐藏天空：不添加 sky pass */
@Mixin(LevelRenderer.class)
public class HideSkyMixin {

    @Inject(method = "addSkyPass", at = @At("HEAD"), cancellable = true, require = 0)
    private void sanr$hideSky(FrameGraphBuilder builder, CameraRenderState state,
                              GpuBufferSlice slice, CallbackInfo ci) {
        if (HideArmor.HIDE_SKY) ci.cancel();
    }
}
