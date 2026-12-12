package com.xiaohe66.mc.meteor.lotus.mixin;

import com.xiaohe66.mc.meteor.lotus.HideArmor;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 隐藏信标光柱（只跳过光柱渲染，信标方块本身还在） */
@Mixin(BeaconRenderer.class)
public class HideBeaconMixin {

    @Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true, require = 0)
    private void sanr$hideBeacon(BlockEntity be, Vec3 cam, CallbackInfoReturnable<Boolean> cir) {
        if (HideArmor.HIDE_BEACON) cir.setReturnValue(false);
    }
}
