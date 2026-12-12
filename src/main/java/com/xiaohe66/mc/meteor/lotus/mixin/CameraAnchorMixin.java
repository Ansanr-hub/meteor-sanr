package com.xiaohe66.mc.meteor.lotus.mixin;

import com.xiaohe66.mc.meteor.lotus.FreeCameraBodyMove;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 把相机世界坐标**绝对钉死**在开启时的位置。
 *
 * <p>不用「减位移量」——那样只要 DELTA 不更新（本体没动 / tick 没跑）就会退回跟随手，
 * 表现出来就是"相机跟着人走"。这里直接覆盖成固定坐标，语义无歧义。
 *
 * <p>只改 position 字段，<b>不拦 position() getter</b>（拦了会让视锥/剔除用错坐标）。
 */
@Mixin(Camera.class)
public class CameraAnchorMixin {

    @Shadow
    private Vec3 position;

    @Shadow
    private net.minecraft.core.BlockPos.MutableBlockPos blockPosition;

    @Inject(method = "update", at = @At("TAIL"))
    private void sanr$pin(DeltaTracker deltaTracker, CallbackInfo ci) {
        Vec3 anchor = FreeCameraBodyMove.CAM_ANCHOR;
        if (anchor == null) return;

        this.position = anchor;
        this.blockPosition.set(anchor.x, anchor.y, anchor.z);
    }
}
