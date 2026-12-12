/*
 * sanr：拿到 OpenAL 的 source id
 *
 * 为什么需要：{@code com.mojang.blaze3d.audio.Channel} 把 OpenAL 的
 * source 句柄存成 {@code private final int source}，没有 getter。
 * 要在通道上挂低通滤镜（{@code alSourcei(src, AL_DIRECT_FILTER, filter)}）
 * 就必须拿到这个整数。
 *
 * ★ 用 {@code @Accessor} 而不是反射：反射每次调用都要走
 *   setAccessible + 方法查找，而且我们要在音效线程上高频调（每 tick 一次）。
 *
 * ★ 这个 accessor 只读，不改任何状态。
 */
package com.xiaohe66.mc.meteor.lotus.mixin;

import com.mojang.blaze3d.audio.Channel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Channel.class)
public interface ChannelAccessor {

    @Accessor("source")
    int sanr$source();
}
