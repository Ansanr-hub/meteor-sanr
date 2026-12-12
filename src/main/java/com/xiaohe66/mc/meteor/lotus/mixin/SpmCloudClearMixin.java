/*
 * sanr 修复：SPM 未连云端时，每 tick 清掉所有「其他玩家」的模型
 *
 * 实锤调用栈（sanr-spm-reset.log）：
 *   CloudPlayerModelSync.tick()                     ← 每 tick
 *     CloudPlayerModelSync.clearRemote(Player)       ← CPS.java:53
 *       PlayerCapability.clearModel()  → GeoEntity.clearModel()
 *         GeoEntity.reset() → AnimatableEntity.reset()  ← seekTime = 0，动画从头播
 *
 * tick() 字节码：
 *   RuntimeState st = CloudClientRuntime.state();
 *   if (st == null) {                       // 没连云端
 *       for (Player p : mc.level.players())
 *           if (p != mc.player) clearRemote(p);   // 除自己外的所有玩家
 *       return;
 *   }
 * 所以「自己正常、假人一抽一抽」——自己被 p != mc.player 排除了。
 *
 * 处理：state()==null（云端没连接）时直接取消 clearRemote。
 *       此时 SPM 本来就没有云端数据可清，取消它没有副作用。
 *       一旦真的连上云端（state != null），逻辑照常，不干预。
 */
package com.xiaohe66.mc.meteor.lotus.mixin;

import com.xiaohe66.mc.meteor.lotus.SpmDiag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.micaftic.morpher.cloud.client.CloudPlayerModelSync", remap = false)
public class SpmCloudClearMixin {

    @Inject(method = "clearRemote", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private static void sanr$skipClearRemote(CallbackInfo ci) {
        if (SpmDiag.shouldSkipClear()) {
            SpmDiag.skippedClears++;
            ci.cancel();
        }
    }
}
