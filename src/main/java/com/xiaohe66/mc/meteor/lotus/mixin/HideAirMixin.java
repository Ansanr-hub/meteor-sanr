/*
 * sanr：隐藏氧气气泡
 */
package com.xiaohe66.mc.meteor.lotus.mixin;

import com.xiaohe66.mc.meteor.lotus.HideArmor;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 「隐藏 → 隐藏气泡」：水下的氧气气泡图标不画。
 *
 * <p>目标 {@code private void extractAirBubbles(GuiGraphicsExtractor, Player, int, int, int)}
 * （javap 实测 26.2 签名）—— 氧气气泡的提取入口，取消它整排图标就没了。
 */
@Mixin(Hud.class)
public class HideAirMixin {

    @Inject(method = "extractAirBubbles", at = @At("HEAD"), cancellable = true)
    private void sanr$hideAir(GuiGraphicsExtractor graphics, Player player,
                              int x, int y, int color, CallbackInfo ci) {
        HideArmor m = HideArmor.get();
        if (m != null && m.isActive() && m.hideBubbles.get()) ci.cancel();
    }
}
