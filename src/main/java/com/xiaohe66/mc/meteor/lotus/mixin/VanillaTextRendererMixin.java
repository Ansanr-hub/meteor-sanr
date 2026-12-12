/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus.mixin;

import meteordevelopment.meteorclient.renderer.text.VanillaTextRenderer;
import meteordevelopment.meteorclient.utils.render.color.Color;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value={VanillaTextRenderer.class}, remap=false)
public class VanillaTextRendererMixin {
    @Shadow
    public boolean scaleIndividually;

    @Inject(method={"render"}, at={@At(value="HEAD")})
    public void render(String string, double d2, double d3, Color color, boolean bl2, CallbackInfoReturnable<Double> callbackInfoReturnable) {
        this.scaleIndividually = true;
    }
}

