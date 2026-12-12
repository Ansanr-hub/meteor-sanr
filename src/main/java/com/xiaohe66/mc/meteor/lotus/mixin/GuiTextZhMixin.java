package com.xiaohe66.mc.meteor.lotus.mixin;

import com.xiaohe66.mc.meteor.lotus.ZhCn;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Meteor 界面的英文标签 → 中文（字典替换，开关在「显示」里） */
@Mixin(GuiGraphicsExtractor.class)
public class GuiTextZhMixin {

    @ModifyVariable(method = "text(Lnet/minecraft/client/gui/Font;Ljava/lang/String;III)V",
                    at = @At("HEAD"), index = 2, require = 0)
    private String sanr$zh(String text) {
        return ZhCn.map(text);
    }

    @ModifyVariable(method = "text(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;III)V",
                    at = @At("HEAD"), index = 2, require = 0)
    private net.minecraft.network.chat.Component sanr$zhComponent(net.minecraft.network.chat.Component c) {
        if (c == null) return null;
        String s = c.getString();
        String m = ZhCn.map(s);
        return m.equals(s) ? c : net.minecraft.network.chat.Component.literal(m);
    }

    @ModifyVariable(method = "text(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;IIIZ)V",
                    at = @At("HEAD"), index = 2, require = 0)
    private net.minecraft.network.chat.Component sanr$zhComponentShadow(net.minecraft.network.chat.Component c) {
        if (c == null) return null;
        String s = c.getString();
        String m = ZhCn.map(s);
        return m.equals(s) ? c : net.minecraft.network.chat.Component.literal(m);
    }

    @ModifyVariable(method = "text(Lnet/minecraft/client/gui/Font;Ljava/lang/String;IIIZ)V",
                    at = @At("HEAD"), index = 2, require = 0)
    private String sanr$zh2(String text) {
        return ZhCn.map(text);
    }
}
