/*
 * sanr：隐藏受伤动画（实体变红闪烁）
 */
package com.xiaohe66.mc.meteor.lotus.mixin;

import com.xiaohe66.mc.meteor.lotus.HideArmor;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 「隐藏 → 隐藏受伤动画」。
 *
 * <p>26.2 的受伤红闪由渲染状态里的 {@code LivingEntityRenderState.hasRedOverlay}
 * 决定（javap 实测）。实体渲染状态提取完（TAIL）后把它清掉，
 * 受伤的实体就不会再闪红。
 *
 * <p>只影响外观：伤害/死亡判定走服务端，完全不动。
 */
@Mixin(LivingEntityRenderer.class)
public class HideHurtTintMixin {

    @Inject(
        method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V",
        at = @At("TAIL")
    )
    private void sanr$noHurtTint(LivingEntity entity, LivingEntityRenderState state,
                                 float partialTick, CallbackInfo ci) {
        if (HideArmor.HIDE_HURT_TINT) state.hasRedOverlay = false;
    }
}
