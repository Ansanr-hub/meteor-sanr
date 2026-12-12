/*
 * sanr：屏幕每帧渲染必经的方法里置位「本帧有 GUI 屏幕」。
 *
 * 26.2 把 Screen.render 改成了 extractRenderState(GuiGraphicsExtractor, int, int, float)
 * （javap 实测）。HUD 场景不会走它 —— 所以它是「当前帧到底有没有屏幕」最可靠的信号，
 * 比 latch（setScreenAndShow）可靠得多：latch 会在「进世界切回 HUD」时永久卡在 true。
 *
 * 配合 ScreenStateMixin（GameRenderer.render 开头重置 false）构成完整判定：
 *   每帧 GameRenderer.render → false；开屏幕时 extractRenderState → true；
 *   flush 在 Render2DEvent 里读它 → 有屏幕就跳过玻璃（避免和 GUI 背景模糊交错闪烁）。
 */
package com.xiaohe66.mc.meteor.lotus.mixin;

import com.xiaohe66.mc.meteor.lotus.ScreenState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(net.minecraft.client.gui.screens.Screen.class)
public class ScreenRenderMixin {
    @Inject(method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V",
        at = @At("HEAD"))
    private void sanr$markScreenRendered(CallbackInfo ci) {
        ScreenState.screenOpen = true;
    }
}