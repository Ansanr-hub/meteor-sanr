/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus.mixin;

import com.xiaohe66.mc.meteor.lotus.a_0;
import meteordevelopment.meteorclient.MeteorClient;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.client.player.ClientInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value={KeyboardInput.class})
public abstract class MixinKeyboardInput
extends ClientInput {
    @Inject(method={"tick"}, at={@At(value="TAIL")})
    private void isPressed(CallbackInfo callbackInfo) {
        a_0 a_02 = new a_0();
        a_02.a(this.keyPresses);
        MeteorClient.EVENT_BUS.post((Object)a_02);
        this.keyPresses = a_02.a();
    }
}

