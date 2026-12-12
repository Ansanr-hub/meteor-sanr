/*
 * sanr：手部常显 —— 在 renderHand 里把 RenderType 换成无深度版本
 */
package com.xiaohe66.mc.meteor.lotus.mixin;

import com.xiaohe66.mc.meteor.lotus.HandOverlay;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * {@code AvatarRenderer.renderHand} 里原本是：
 * <pre>
 *   RenderType rt = RenderTypes.entityTranslucent(skin);
 *   collector.submitModelPart(part, pose, rt, OverlayTexture.NO_OVERLAY, light, ...);
 * </pre>
 * 把那个 {@code entityTranslucent} 换成「深度永远通过」的版本，手就画在所有方块之上。
 *
 * <p>两只手（左/右）都走 renderHand，所以一个注入点覆盖「2 个手」。
 *
 * <p>{@code require = 0}：万一将来 MC 改了 renderHand 的实现、注入点找不到，
 * 只是模块失效，不让游戏崩溃。
 */
@Mixin(AvatarRenderer.class)
public class AvatarRendererMixin {

    @Redirect(
        method = "renderHand(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/resources/Identifier;Lnet/minecraft/client/model/geom/ModelPart;Z)V",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/rendertype/RenderTypes;entityTranslucent(Lnet/minecraft/resources/Identifier;)Lnet/minecraft/client/renderer/rendertype/RenderType;"
        ),
        require = 0
    )
    private RenderType sanr$handAlwaysOnTop(Identifier texture) {
        if (HandOverlay.running()) {
            return HandOverlay.noDepthTranslucent(texture);
        }
        return RenderTypes.entityTranslucent(texture);
    }
}
