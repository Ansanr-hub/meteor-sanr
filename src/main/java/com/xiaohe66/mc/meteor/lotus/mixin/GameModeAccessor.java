/*
 * sanr：拿 MultiPlayerGameMode 的挖掘进度 / 目标方块
 */
package com.xiaohe66.mc.meteor.lotus.mixin;

import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(MultiPlayerGameMode.class)
public interface GameModeAccessor {

    @Accessor("destroyProgress")
    float sanr$destroyProgress();

    @Accessor("destroyBlockPos")
    BlockPos sanr$destroyBlockPos();

    /**
     * 是否**正在**破坏方块。
     *
     * <p>没有这个标志就会出事：{@code destroyBlockPos} 在方块挖掉之后
     * **仍然留着旧坐标**，那里已经是空气了 ——
     * 于是岛上会显示「挖掘 空气」这种鬼东西。
     */
    @Accessor("isDestroying")
    boolean sanr$isDestroying();
}
