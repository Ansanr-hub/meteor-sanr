/*
 * sanr：静默聊天栏里的模块开关提示（由「隐藏」模块的设置控制）。
 *
 * <h2>为什么要 Mixin</h2>
 * Meteor 的 {@code Module.toggle()} 里会直接调
 * {@code info("Toggled %s %s.", name, on ? "on" : "off")}，
 * 聊天栏那条消息就是这么来的 —— 没有任何开关能关掉它。
 * 唯一的拦法就是在 {@code info} 这一层把消息吞掉。
 *
 * <h2>为什么只吞「Toggled」</h2>
 * {@code info(String, Object...)} 是所有模块共用的报错/提示出口。
 * 只匹配含 {@code Toggled} 的那条，其余消息（错误、加载完成…）照常发。
 *
 * <h2>开关值从哪来</h2>
 * 「隐藏」模块里的「静默开关提示」设置项 —— 通过 INSTANCE 读取（null 时不静默）。
 */
package com.xiaohe66.mc.meteor.lotus.mixin;

import com.xiaohe66.mc.meteor.lotus.HideArmor;
import meteordevelopment.meteorclient.systems.modules.Module;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Module.class)
public class ModuleToggleMsgMixin {
    /** 已静默过几条（诊断用，只打一次）。 */
    private static boolean logged = false;

    private static boolean shouldSilence() {
        return HideArmor.SILENT_TOGGLE;
    }

    private static void markHit() {
        if (!logged) {
            logged = true;
            System.out.println("[sanr] 静默开关提示：mixin 已命中，聊天栏的 Toggled 消息会被吞掉");
        }
    }

    /** 拦字符串版 info —— 只吞含 "Toggled" 的，其他 info 消息照常。 */
    @Inject(method = "info(Ljava/lang/String;[Ljava/lang/Object;)V",
        at = @At("HEAD"), cancellable = true)
    private void sanr$silenceToggleMessage(String msg, Object[] args, CallbackInfo ci) {
        if (!shouldSilence()) return;
        if (msg != null && msg.contains("Toggled")) {
            markHit();
            ci.cancel();
        }
    }

    /**
     * ★ 真正的拦截点：Meteor 的 {@code Module.sendToggledMsg()}（public void 无参）
     *   —— 消息就是它发的，根本不走 info()。之前拦 info 两个重载都没命中，
     *   日志里一条命中记录都没有，就是被这个方法绕过去了。
     */
    @Inject(method = "sendToggledMsg()V", at = @At("HEAD"), cancellable = true)
    private void sanr$silenceToggledMsg(CallbackInfo ci) {
        if (!shouldSilence()) return;
        markHit();
        ci.cancel();
    }

    /**
     * 拦 Component 版 info —— 26.2 的 toggle() 可能走这个重载，
     * 只拦字符串版会出现"开关打开但消息照发"的情况。
     */
    @Inject(method = "info(Lnet/minecraft/network/chat/Component;)V",
        at = @At("HEAD"), cancellable = true)
    private void sanr$silenceToggleComponent(
            net.minecraft.network.chat.Component msg, CallbackInfo ci) {
        if (!shouldSilence()) return;
        if (msg != null && msg.getString() != null && msg.getString().contains("Toggled")) {
            markHit();
            ci.cancel();
        }
    }
}
