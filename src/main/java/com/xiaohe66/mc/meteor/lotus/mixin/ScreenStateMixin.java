/*
 * sanr：每帧开头把「本帧是否渲染了 GUI 屏幕」重置为 false。
 *
 * ★ 为什么不再用 ScreenManager / Minecraft.screen latch：
 *   26.2 的 Minecraft **没有 screen 字段**（javap -p 确认），也没有 ScreenManager 类，
 *   读不到当前屏幕。旧实现 latch 在 setScreenAndShow(Screen) 上，
 *   但「进世界切回 HUD」这条路**不走 setScreenAndShow(null)** → latch 永久卡 true
 *   → 每帧 flush 都提前 return → 液态玻璃彻底不显示（2026-10-19 实锤）。
 *
 * ★ 现在的判定（可靠、不 latch）：
 *   - 本 mixin：GameRenderer.render 每帧开头 → screenOpen = false
 *   - ScreenRenderMixin：Screen.extractRenderState（屏幕渲染必经）→ screenOpen = true
 *   时序：GameRenderer.render → [屏幕.extractRenderState] → GuiRenderer.render
 *        （Meteor 的 Render2DEvent 在 GuiRenderer.render 内投递，flush 在此后读这个标志）
 *   → HUD 帧读到 false（画玻璃），开 GUI 的帧读到 true（跳过玻璃，避免闪烁）。
 */
package com.xiaohe66.mc.meteor.lotus.mixin;

import com.xiaohe66.mc.meteor.lotus.ScreenState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(net.minecraft.client.renderer.GameRenderer.class)
public class ScreenStateMixin {
    @Inject(method = "render(Lnet/minecraft/client/DeltaTracker;Z)V", at = @At("HEAD"))
    private void sanr$resetScreenOpen(CallbackInfo ci) {
        ScreenState.screenOpen = false;
    }
}