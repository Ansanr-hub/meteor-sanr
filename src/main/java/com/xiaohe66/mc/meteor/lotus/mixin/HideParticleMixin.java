package com.xiaohe66.mc.meteor.lotus.mixin;

import com.xiaohe66.mc.meteor.lotus.HideArmor;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.core.particles.ParticleOptions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 按名单隐藏粒子。
 *
 * <p>语义（v1.3.70 起）：列表里的才是「要隐藏的」，不再全隐藏。
 * 名单为空时什么都不隐藏，即使总开关开着。
 */
@Mixin(ParticleEngine.class)
public class HideParticleMixin {

    @Inject(method = "createParticle", at = @At("HEAD"), cancellable = true, require = 0)
    private void sanr$filterParticle(ParticleOptions options,
                                     double x, double y, double z,
                                     double dx, double dy, double dz,
                                     CallbackInfoReturnable<Particle> cir) {
        // 模块没开 = 不隐藏任何粒子（别让「模块关着、勾选还在生效」）
        if (!HideArmor.ACTIVE || !HideArmor.HIDE_PARTICLES) return;
        if (options == null) return;

        HideArmor m = HideArmor.get();

        try {
            if (m != null && m.particleWhiteList.get().contains(options.getType())) {
                cir.setReturnValue(null);
            }
        }
        catch (Throwable ignored) {
        }
    }
}
