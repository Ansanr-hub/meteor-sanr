/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus.mixin;

import com.xiaohe66.mc.meteor.lotus.i_0;
import meteordevelopment.meteorclient.MeteorClient;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value={Screen.class})
public class ScreenMixin {
    // 26.2：Screen.render 已改为 extractRenderState（渲染状态提取）
    @Inject(method={"extractRenderState"}, at={@At(value="RETURN")})
    private void onRender(GuiGraphicsExtractor gfx, int n2, int n3, float f2, CallbackInfo callbackInfo) {
        Screen class_4372 = (Screen)(Object)this;
        MeteorClient.EVENT_BUS.post((Object)i_0.a(gfx, class_4372.getFont(), n2, n3));
    }
}

