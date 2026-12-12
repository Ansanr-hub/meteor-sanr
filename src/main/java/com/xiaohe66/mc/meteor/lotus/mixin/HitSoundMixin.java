package com.xiaohe66.mc.meteor.lotus.mixin;

import com.xiaohe66.mc.meteor.lotus.BetterSlab;
import com.xiaohe66.mc.meteor.lotus.HitSound;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.client.sounds.SoundManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 打击音效的拦截点 —— 挂在 **{@code SoundManager.play}** 的 HEAD。
 *
 * <h2>为什么不用 Meteor 的 PlaySoundEvent</h2>
 * Meteor 那个事件挂在**更深层**的 {@code SoundEngine.play} 上。而在它里面
 * {@code cancel()} 会让 {@code SoundManager.play()} 拿到
 * {@code PlayResult.NOT_STARTED}，破坏上游 {@code ClientboundSoundPacket.handle()}
 * 的状态 —— 实测后果是 MC 判「协议错误」直接断线（19:34 那次）。
 *
 * <p>挂在这一层，直接 {@code setReturnValue} 就返回了，
 * {@code SoundEngine.play} **根本不会被调用**：
 * <ul>
 *   <li>Meteor 的事件不会触发 → 不会有人再 cancel 一次</li>
 *   <li>{@code handle()} 拿到的是一个正常的 {@code PlayResult} → 不会抛异常</li>
 * </ul>
 */
@Mixin(SoundManager.class)
public class HitSoundMixin {

    @Inject(
        method = "play(Lnet/minecraft/client/resources/sounds/SoundInstance;)"
            + "Lnet/minecraft/client/sounds/SoundEngine$PlayResult;",
        at = @At("HEAD"),
        cancellable = true
    )
    private void sanr$hitSound(SoundInstance sound,
                               CallbackInfoReturnable<SoundEngine.PlayResult> cir) {
        if (HitSound.intercept(sound) || BetterSlab.interceptPlaceSound(sound)) {
            cir.setReturnValue(SoundEngine.PlayResult.NOT_STARTED);
        }
    }
}
