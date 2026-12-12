/*
 * sanr：Meteor 界面关闭时保存配置
 */
package com.xiaohe66.mc.meteor.lotus.mixin;

import com.xiaohe66.mc.meteor.lotus.AutoSaveConfig;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Meteor 界面关闭时保存配置。
 *
 * <p>{@code Screen.removed()} 是所有屏幕关闭（含被新屏幕替换）的必经点
 * （javap 实测 26.2：{@code public void removed()}）。
 * {@link AutoSaveConfig#onGuiClosed(Object)} 只对
 * {@code meteordevelopment.meteorclient.gui} 包下的界面真正保存 ——
 * 改完设置随手关界面就落盘，之后用启动器强杀也不丢。
 */
@Mixin(Screen.class)
public class MeteorGuiSaveMixin {

    @Inject(method = "removed", at = @At("HEAD"))
    private void sanr$saveOnGuiClose(CallbackInfo ci) {
        AutoSaveConfig.onGuiClosed(this);
    }
}
