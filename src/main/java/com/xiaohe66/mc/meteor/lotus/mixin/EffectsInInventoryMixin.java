/*
 * sanr：物品栏药水效果 - 自定义位置
 */
package com.xiaohe66.mc.meteor.lotus.mixin;

import com.xiaohe66.mc.meteor.lotus.HideArmor;
import net.minecraft.client.gui.screens.inventory.EffectsInInventory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * 改物品栏界面「药水效果列表」的绘制坐标。
 *
 * <p>26.2 里效果列表由 {@code EffectsInInventory.extractRenderState(graphics, x, y)} 画，
 * 直接改它的 x/y 参数即可（参数索引：this=0, graphics=1, x=2, y=3）。
 */
@Mixin(EffectsInInventory.class)
public class EffectsInInventoryMixin {

    @ModifyVariable(method = "extractRenderState", at = @At("HEAD"), argsOnly = true, index = 2, require = 0)
    private int sanr$effectX(int x) {
        HideArmor h = HideArmor.INSTANCE;
        return h != null && h.isActive() && h.invCustomEffectPos.get() ? h.invEffectX.get() : x;
    }

    @ModifyVariable(method = "extractRenderState", at = @At("HEAD"), argsOnly = true, index = 3, require = 0)
    private int sanr$effectY(int y) {
        HideArmor h = HideArmor.INSTANCE;
        return h != null && h.isActive() && h.invCustomEffectPos.get() ? h.invEffectY.get() : y;
    }
}
