/*
 * 26.2 新增：禁用铁砧交互的 mixin
 */
package com.xiaohe66.mc.meteor.lotus.mixin;

import com.xiaohe66.mc.meteor.lotus.DisableAnvil;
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
 * 在 {@code MultiPlayerGameMode.useItemOn} 入口拦下对铁砧的交互。
 *
 * <p>这个方法在**发包之前**执行，所以取消它等于这次交互根本没发生过，
 * 服务端不会收到、也不会打开界面。比事后去关界面干净得多。
 */
@Mixin(value = {MultiPlayerGameMode.class}, remap = false)
public abstract class DisableAnvilMixin {

    @Inject(method = {"useItemOn"}, at = {@At(value = "HEAD")}, cancellable = true)
    private void lotus$blockAnvil(LocalPlayer player, InteractionHand hand, BlockHitResult hit,
                                  CallbackInfoReturnable<InteractionResult> cir) {
        if (DisableAnvil.INSTANCE == null || hit == null || player == null) return;

        try {
            BlockPos pos = hit.getBlockPos();
            BlockState state = player.level().getBlockState(pos);
            if (state == null) return;

            if (DisableAnvil.isBlocked(state.getBlock())) {
                // PASS = 这次交互无效，原版会继续走其它分支（这里是直接吞掉）
                cir.setReturnValue(InteractionResult.PASS);
            }
        }
        catch (Throwable ignored) {
            // 出问题就不拦，别影响正常游戏
        }
    }
}
