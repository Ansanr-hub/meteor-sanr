/*
 * sanr：游戏关闭时保存配置
 */
package com.xiaohe66.mc.meteor.lotus.mixin;

import com.xiaohe66.mc.meteor.lotus.AutoSaveConfig;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 游戏直接退出（点窗口 X、启动器关闭、菜单退出）时保存 Meteor 配置。
 *
 * <p>目标 {@code public void close()}（javap 实测 26.2 签名，无参实例方法）——
 * 它是 Minecraft 清理退出的必经路径。崩游戏（进程直接死）走不到这里，
 * 那种情况靠 AutoSaveConfig 的定时保存兜底（最多丢一个间隔内的改动）。
 *
 * <p>是否真的保存由 {@link AutoSaveConfig#saveOnExit()} 决定
 * （模块开着 + 「游戏关闭时保存」开着才存）。
 */
@Mixin(Minecraft.class)
public class MinecraftCloseMixin {

    @Inject(method = "close", at = @At("HEAD"))
    private void sanr$saveOnClose(CallbackInfo ci) {
        AutoSaveConfig.saveOnExit();
    }
}
