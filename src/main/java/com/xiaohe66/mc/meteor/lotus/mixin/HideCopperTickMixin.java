package com.xiaohe66.mc.meteor.lotus.mixin;

import com.xiaohe66.mc.meteor.lotus.HideArmor;
import net.minecraft.world.entity.animal.golem.CopperGolem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 「完全隐藏铜傀儡 → 跳过客户端 tick」。
 *
 * <p>渲染在 {@code shouldRender} 那层已经全省了；这个开关再把 20 次/秒的客户端
 * tick（位置插值、动画状态、推挤、粒子）也停掉。
 *
 * <p>★ 必须判 {@code level().isClientSide()}：单人游戏里集成服务器线程和客户端
 * 共用同一份类与静态字段，不判的话会把服务端的铜傀儡 AI 一起冻住（农场直接停摆）。
 *
 * <p>★ 代价：位置插值停了，取消隐藏的瞬间会瞬移一下。
 *
 * <p>取消点是 {@code CopperGolem.tick} 的 HEAD —— 它是最派生的覆写，
 * 在这里 cancel 等于把 {@code Mob.tick → LivingEntity.tick → Entity.tick}
 * 整条链都跳过（只 cancel {@code Entity.tick} 只能省掉最底层那一小段）。
 */
@Mixin(CopperGolem.class)
public class HideCopperTickMixin {

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true, require = 0)
    private void sanr$skipCopperTick(CallbackInfo ci) {
        if (!HideArmor.ACTIVE || !HideArmor.HIDE_COPPER_TICK) return;
        try {
            // 服务端（单人 = 集成服务器线程）绝不能跳
            if (!((CopperGolem) (Object) this).level().isClientSide()) return;
            ci.cancel();
        }
        catch (Throwable ignored) {
        }
    }
}
