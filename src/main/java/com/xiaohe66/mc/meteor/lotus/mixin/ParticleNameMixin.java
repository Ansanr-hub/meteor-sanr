package com.xiaohe66.mc.meteor.lotus.mixin;

import com.xiaohe66.mc.meteor.lotus.ParticleNamesZh;
import net.minecraft.core.particles.ParticleType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 让 Meteor 显示粒子名时优先用中文。
 *
 * <h2>为什么</h2>
 * 原版粒子没有翻译键，Meteor 的 {@code Names.get(ParticleType)} 只能把
 * {@code minecraft:campfire_cosy_smoke} 变成 "Campfire Cosy Smoke"，
 * 于是「隐藏粒子 → 粒子白名单」整页都是英文。
 *
 * <h2>做法</h2>
 * 在 {@code Names.get(ParticleType)} 入口查 {@link ParticleNamesZh}：
 * 命中就返回中文，没命中（mod 加的粒子）就放行，用 Meteor 原来的英文名 —— 不会出现空白。
 *
 * <p>mixin 在 sanr-gui.mixins.json（required=false / defaultRequire=0），
 * Meteor 改了这个方法只会失效，不会崩。
 */
@Mixin(value = meteordevelopment.meteorclient.utils.misc.Names.class, remap = false)
public abstract class ParticleNameMixin {

    @Inject(
        method = "get(Lnet/minecraft/core/particles/ParticleType;)Ljava/lang/String;",
        at = @At("HEAD"),
        cancellable = true,
        remap = false
    )
    private static void sanr$zhParticleName(ParticleType<?> type, CallbackInfoReturnable<String> cir) {
        String zh = ParticleNamesZh.of(type);
        if (zh != null) cir.setReturnValue(zh);
    }
}
