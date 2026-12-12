/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus.mixin;

import com.xiaohe66.mc.meteor.lotus.o_0;
import meteordevelopment.meteorclient.systems.hud.Hud;
import meteordevelopment.meteorclient.systems.hud.HudElement;
import meteordevelopment.meteorclient.systems.hud.HudElementInfo;
import meteordevelopment.meteorclient.systems.hud.XAnchor;
import meteordevelopment.meteorclient.systems.hud.YAnchor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value={Hud.class}, remap=false)
public class HudMixin {
    // 新版 meteor：Hud.add 的首参已是 HudElementInfo（不再是 HudElement）；
    // 且 Hud 上已经没有 remove 方法（remove() 挪到 HudElement 自己身上）。
    @Inject(method={"add(Lmeteordevelopment/meteorclient/systems/hud/HudElementInfo;IILmeteordevelopment/meteorclient/systems/hud/XAnchor;Lmeteordevelopment/meteorclient/systems/hud/YAnchor;)V"}, at={@At(value="HEAD")})
    private void onAdd(HudElementInfo info, int n2, int n3, XAnchor xAnchor, YAnchor yAnchor,
                       CallbackInfo callbackInfo) {
        Object obj = info;
        if (obj instanceof HudElement) {
            o_0.a.a((HudElement)obj);
        }
    }
}
