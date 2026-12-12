package com.xiaohe66.mc.meteor.lotus.mixin;

import com.xiaohe66.mc.meteor.lotus.HideArmor;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 方块实体（箱子/潜影盒/告示牌/刷怪笼/熔炉…）按白名单显示。
 *
 * <p>隐藏方块时：白名单里的方块实体照常渲染，其余不提取渲染状态（=不画）。
 *
 * <p>★ 26.2 的「铜傀儡雕像」也是方块实体（{@code CopperGolemStatueBlockEntity}），
 * 所以「完全隐藏铜傀儡」在这里再挡一条 —— 光挡生物实体藏不掉雕像。
 *
 * <h2>性能（2026-11-20）</h2>
 * 这个方法每个可见方块实体每帧都会走一次。第一行先读
 * {@link HideArmor#ACTIVE}，模块没开时一次静态读就返回，
 * 不再做 {@code Setting.get()} 和 {@code instanceof}。
 */
@Mixin(BlockEntityRenderDispatcher.class)
public class HideBlockEntityMixin {

    @Inject(method = "tryExtractRenderState", at = @At("HEAD"), cancellable = true, require = 0)
    private void sanr$filterBlockEntity(BlockEntity be, float partial,
                                        ModelFeatureRenderer.CrumblingOverlay overlay,
                                        boolean bl,
                                        CallbackInfoReturnable<BlockEntityRenderState> cir) {
        // 模块没开 = 不隐藏任何东西（也顺带修掉「模块关着、勾选却还在生效」）
        if (!HideArmor.ACTIVE) return;
        if (be == null) return;

        // 铜傀儡雕像：独立开关，和「隐藏方块」互不影响
        if (HideArmor.HIDE_COPPER_GOLEM
            && be instanceof net.minecraft.world.level.block.entity.CopperGolemStatueBlockEntity) {
            cir.setReturnValue(null);
            return;
        }

        if (!HideArmor.HIDE_BLOCKS) return;

        try {
            HideArmor m = HideArmor.get();
            var block = be.getBlockState().getBlock();
            if (m != null && m.whiteList.get().contains(block)) return;   // 白名单 → 保留
        }
        catch (Throwable ignored) {
        }
        cir.setReturnValue(null);
    }
}
