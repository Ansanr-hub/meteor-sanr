/*
 * sanr：假人模型渲染门禁（配合 FakePlayerModel 模块）
 *
 * 背景：客户端侧我们已经把 PlayerCapability 的 modelId 设好、
 *   isModelReady/isModelActive/hasRenderableModel 全部 true，
 *   但游戏里假人仍画原版皮肤 —— 说明卡在 SPM 的渲染门禁上。
 *
 * SPM 的路径是：
 *   PlayerRendererMixin.ysm$onSubmit -> ReplacePlayerRenderEvent.onRenderPlayerPre
 *     -> PlayerRenderPolicy.decide(GateInputs) -> Decision
 *   只有 RENDER_CUSTOM 才会调 CustomPlayerRenderer.render(cap, ...)。
 *
 * 本 mixin 做两件事：
 *   1) 每 5 秒把 GateInputs 的 7 个门和最终 Decision 打到日志，便于定位；
 *   2) 如果 modelActive 已经为 true 但结论是 USE_VANILLA，强制改成 RENDER_CUSTOM。
 *      （modelActive=false 时不动，避免给没有模型的玩家强行渲染）
 *
 * @Pseudo + require=0：没装 sparkle-morpher 时本 mixin 自动跳过，不影响启动。
 */
package com.xiaohe66.mc.meteor.lotus.mixin;

import com.micaftic.morpher.client.render.PlayerRenderPolicy;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "com.micaftic.morpher.client.render.PlayerRenderPolicy", remap = false)
public abstract class SanrRenderPolicyMixin {

    private static long sanr$lastLogNs = 0L;

    static {
        // 探针：确认本 mixin 真的被 Mixin 加载并合并进目标类
        System.out.println("[sanrFPM] SanrRenderPolicyMixin <clinit> loaded");
    }

    @Inject(method = "decide", at = @At("RETURN"), cancellable = true, require = 0, remap = false)
    private static void sanr$decide(PlayerRenderPolicy.GateInputs in,
                                    CallbackInfoReturnable<PlayerRenderPolicy.Decision> cir) {
        try {
            PlayerRenderPolicy.Decision ret = cir.getReturnValue();
            boolean force = in.modelActive() && ret != PlayerRenderPolicy.Decision.RENDER_CUSTOM;
            if (force) cir.setReturnValue(PlayerRenderPolicy.Decision.RENDER_CUSTOM);

            long now = System.nanoTime();
            if (now - sanr$lastLogNs > 5_000_000_000L) {
                sanr$lastLogNs = now;
                System.out.println("[sanr/假人模型] decide: available=" + in.available()
                    + " self=" + in.self()
                    + " disableSelf=" + in.disableSelfModel()
                    + " disableOther=" + in.disableOtherModel()
                    + " spectator=" + in.spectator()
                    + " modelActive=" + in.modelActive()
                    + " fpOk=" + in.firstPersonSuppressionSatisfied()
                    + " ret=" + ret
                    + (force ? " -> 强制 RENDER_CUSTOM" : ""));
            }
        } catch (Throwable ignored) {
        }
    }
}
