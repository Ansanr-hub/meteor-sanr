/*
 * 26.2 新增：防误触的 mixin
 */
package com.xiaohe66.mc.meteor.lotus.mixin;

import com.xiaohe66.mc.meteor.lotus.AntiMisclick;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 在 {@code MultiPlayerGameMode.useItemOn} 入口拦下黑名单方块的交互。
 * 与 {@code DisableAnvilMixin} 思路一致，只是判断依据换成用户的方块列表。
 */
@Mixin(value = {MultiPlayerGameMode.class}, remap = false)
public abstract class AntiMisclickMixin {

    @Inject(method = {"useItemOn"}, at = {@At(value = "HEAD")}, cancellable = true)
    private void lotus$antiMisclick(LocalPlayer player, InteractionHand hand, BlockHitResult hit,
                                    CallbackInfoReturnable<InteractionResult> cir) {
        if (AntiMisclick.INSTANCE == null || hit == null || player == null) return;

        try {
            BlockPos pos = hit.getBlockPos();
            BlockState state = player.level().getBlockState(pos);
            if (state == null) return;

            if (AntiMisclick.isBlocked(state.getBlock())) {
                if (AntiMisclick.shouldNotify()) {
                    AntiMisclick.INSTANCE.info("已拦截右键：%s",
                        state.getBlock().getName().getString());
                }
                cir.setReturnValue(InteractionResult.PASS);
            }
        }
        catch (Throwable ignored) {
        }
    }
}
