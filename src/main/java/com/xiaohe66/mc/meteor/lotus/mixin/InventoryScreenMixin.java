/*
 * sanr：物品栏界面 - 隐藏药水效果
 */
package com.xiaohe66.mc.meteor.lotus.mixin;

import com.xiaohe66.mc.meteor.lotus.HideArmor;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 原版「物品栏右侧要不要画药水效果」由 {@code showsActiveEffects()} 决定，
 * 这里在开关打开时直接返回 false（只影响物品栏界面）。
 */
@Mixin(InventoryScreen.class)
public class InventoryScreenMixin {

    @Inject(method = "showsActiveEffects", at = @At("HEAD"), cancellable = true, require = 0)
    private void sanr$hideEffects(CallbackInfoReturnable<Boolean> cir) {
        HideArmor h = HideArmor.INSTANCE;
        if (h != null && h.isActive() && h.invHideEffects.get()) {
            cir.setReturnValue(false);
        }
    }
}
