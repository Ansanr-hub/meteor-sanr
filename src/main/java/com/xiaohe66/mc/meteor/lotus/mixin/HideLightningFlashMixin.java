/*
 * sanr：隐藏闪电的天空闪光
 */
package com.xiaohe66.mc.meteor.lotus.mixin;

import com.xiaohe66.mc.meteor.lotus.HideArmor;
import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 「隐藏 → 隐藏闪电」的天空闪光部分。
 *
 * <p>闪电时服务器会让客户端天空闪白：{@code ClientLevel.setSkyFlashTime(int)}
 * 是唯一入口（javap 实测 26.2），拦掉它 skyFlashTime 就一直是 0，天空不再闪。
 */
@Mixin(ClientLevel.class)
public class HideLightningFlashMixin {

    @Inject(method = "setSkyFlashTime", at = @At("HEAD"), cancellable = true)
    private void sanr$noSkyFlash(int time, CallbackInfo ci) {
        if (!HideArmor.ACTIVE || !HideArmor.HIDE_LIGHTNING) return;
        ci.cancel();
    }
}
