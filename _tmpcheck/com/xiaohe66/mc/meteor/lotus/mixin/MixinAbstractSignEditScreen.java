/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus.mixin;

import com.xiaohe66.mc.meteor.lotus.y;
import meteordevelopment.meteorclient.MeteorClient;
import net.minecraft.network.chat.Component;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractSignEditScreen;
import net.minecraft.world.level.block.entity.SignText;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value={AbstractSignEditScreen.class})
public abstract class MixinAbstractSignEditScreen
extends Screen {
    @Shadow
    public SignText text;
    @Shadow
    @Final
    public String[] messages;

    protected MixinAbstractSignEditScreen(Component class_25612) {
        super(class_25612);
    }

    @Inject(method={"init"}, at={@At(value="RETURN")})
    private void preventGuiOpen(CallbackInfo callbackInfo) {
        GuiGraphicsExtractor gfx = null; // TODO 26.2 渲染上下文需人工核对
        Minecraft class_3102 = Minecraft.getInstance();
        y y2 = y.a(class_3102.gui.screen());
        MeteorClient.EVENT_BUS.post((Object)y2);
        if (y2.a() != null) {
            this.text = y2.a();
            for (int i2 = 0; i2 < this.messages.length; ++i2) {
                this.messages[i2] = this.text.getMessage(i2, false).getString();
            }
        }
    }
}

