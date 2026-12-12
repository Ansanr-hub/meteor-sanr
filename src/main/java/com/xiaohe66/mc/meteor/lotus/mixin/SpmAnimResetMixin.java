/*
 * sanr 诊断：SPM 的 AnimatableEntity.reset() 到底被谁调用
 *
 * 背景：假人模型动画「一抽一抽」。已确认 AnimatableEntity.seekTime 是动画时间轴，
 * 全类只有两处写它：reset() 置 0，setCustomAnimations() 里 += swing。
 * 日志实测 seek 序列 0.36 → 0.48 → 0.92 → 0.00，说明有人每 tick 调 reset()。
 *
 * 这个 mixin 只打前 5 次调用栈 + 累计次数，定位到调用点后就可以删掉。
 *
 * ⚠️ mixin 类里不能有非 private 的静态字段/方法（MixinPreProcessorStandard.validateField
 *    会直接抛 InvalidMixinException，游戏开不了）。所以计数器放在 SpmDiag。
 * @Pseudo：SPM 没装时静默跳过，不会崩游戏。
 */
package com.xiaohe66.mc.meteor.lotus.mixin;

import com.xiaohe66.mc.meteor.lotus.SpmDiag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.micaftic.morpher.geckolib3.core.AnimatableEntity", remap = false)
public class SpmAnimResetMixin {

    @Inject(method = "reset", at = @At("HEAD"), require = 0, remap = false)
    private void sanr$onReset(CallbackInfo ci) {
        SpmDiag.resetCount++;
        if (!SpmDiag.firstFew()) return;

        String tag = "AnimatableEntity.reset #" + SpmDiag.loggedCount();
        try {
            java.lang.reflect.Field f = this.getClass().getField("seekTime");
            tag += " seek=" + f.getFloat(this);
        } catch (Throwable ignored) {
        }
        SpmDiag.logStack(tag);
    }
}
