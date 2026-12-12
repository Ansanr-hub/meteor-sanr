/*
 * 26.2 新增：伪帧率的 mixin
 */
package com.xiaohe66.mc.meteor.lotus.mixin;

import com.xiaohe66.mc.meteor.lotus.FakeFps;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 覆写 {@code Minecraft.getFps()}，返回自定义帧率。
 *
 * <p>原版 F3（{@code DebugEntryFps}）和 MiniHUD（{@code InfoLineFPS}）
 * 都从这个方法取值，所以一处改动两边都生效。
 *
 * <p>方法每帧会被调用多次，这里只读一个 volatile 字段，不做任何计算。
 */
@Mixin(value = {Minecraft.class}, remap = false)
public abstract class FakeFpsMixin {

    /**
     * 注入点选 RETURN 而不是 HEAD —— 倍率模式需要**原来的返回值**再乘。
     * {@code Minecraft.getFps()} 每帧会被调用多次，所以这里只读 volatile 字段、
     * 只做一次乘法与取整，不碰任何可能阻塞的东西。
     */
    @Inject(method = {"getFps"}, at = {@At(value = "RETURN")}, cancellable = true)
    private void lotus$fakeFps(CallbackInfoReturnable<Integer> cir) {
        if (!FakeFps.ACTIVE) return;

        if (FakeFps.MODE == 1) {
            // 倍率：显示值 = 原值 × 倍数，跟着真实帧率一起变
            Integer real = cir.getReturnValue();
            int base = (real == null) ? 0 : real;
            int v = (int)Math.round(base * FakeFps.MULT);
            cir.setReturnValue(Math.max(1, v));
        }
        else {
            int v = FakeFps.FIXED;
            if (v > 0) {
                cir.setReturnValue(v);
            }
        }
    }
}
