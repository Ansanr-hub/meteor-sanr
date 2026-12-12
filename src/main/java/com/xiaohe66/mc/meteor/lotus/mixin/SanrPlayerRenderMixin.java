/*
 * sanr：假人模型渲染前补救 + 诊断
 *
 * 机制（反汇编实证，SPM 2.0.0-fa26.2 / MC 26.2）：
 *   ReplacePlayerRenderEvent.onRenderPlayerPre(player,...)   ← 每帧调用
 *     └ cap.tickModel()                                       ← 每 tick 一次 refreshModel()
 *         └ refreshModel() → getModelContext(modelId)
 *              present → updateRenderShape(assembly, isDefault=false)
 *              empty   → 用「本机玩家模型」兜底 updateRenderShape(local, isDefault=true)
 *                        （或 clearModel）
 *     └ decide(GateInputs) → RENDER_CUSTOM / USE_VANILLA
 *
 *   updateRenderShape 只在 renderShape==null || renderShape.isDefault != isDefault
 *   || renderShape.context != assembly 时重建，重建后必定 initAnimationControllers()。
 *   也就是说：isDefault 一旦在 true/false 之间来回翻，就会每 tick 重建一次动画控制器
 *   → 模型"一抽一抽"。
 *
 * 本 mixin 的职责：
 *   1) 渲染线程每帧、在门禁判定之前，把掉下去的状态补回来（限流，避免每帧重建）
 *   2) 每 2 秒往日志打一条 [sanrFPM] 采样，含 isDefault / loaded，
 *      用来判断到底是「目标模型」还是「本机模型兜底」在画
 *   3) <clinit> 探针：确认 mixin 到底有没有被加载
 *
 * 编译期依赖 SPM（libs/sparkle-morpher-*.jar，仅 classpath，不会打进 jar）；
 * @Pseudo + require=0：没装 SPM 时自动跳过，不影响启动。
 */
package com.xiaohe66.mc.meteor.lotus.mixin;

import com.micaftic.morpher.capability.PlayerCapability;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.lang.reflect.Field;

@Pseudo
@Mixin(targets = "com.micaftic.morpher.client.event.ReplacePlayerRenderEvent", remap = false)
public abstract class SanrPlayerRenderMixin {

    /** 同一玩家两次重建之间的最小间隔，避免每帧重建把动画一直重置 */
    private static final long REPAIR_GAP_NS = 300_000_000L;   // 300ms

    private static long lastRepairNs = 0L;
    private static long lastSampleMs = 0L;
    private static long frames = 0L;
    private static int repairs = 0;
    private static Field fRenderShape;
    private static Field fLoaded;

    static {
        System.out.println("[sanrFPM] SanrPlayerRenderMixin <clinit> loaded");
        try {
            Class<?> geo = Class.forName("com.micaftic.morpher.client.entity.GeoEntity");
            fRenderShape = geo.getDeclaredField("renderShape");
            fRenderShape.setAccessible(true);
            fLoaded = geo.getDeclaredField("loaded");
            fLoaded.setAccessible(true);
        } catch (Throwable t) {
            System.out.println("[sanrFPM] reflect init failed: " + t);
        }
    }

    @Inject(
        method = "onRenderPlayerPre(Lnet/minecraft/world/entity/player/Player;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/client/renderer/SubmitNodeCollector;I)Z",
        at = @At("HEAD"),
        require = 0,
        remap = false
    )
    private static void sanr$beforeRender(Player player, float yRot, float partialTick,
                                         PoseStack poseStack, MultiBufferSource buffers,
                                         SubmitNodeCollector collector, int light,
                                         CallbackInfoReturnable<Boolean> cir) {
        try {
            PlayerCapability cap = PlayerCapability.get(player).orElse(null);
            if (cap == null) return;

            String id = cap.getModelId();
            if (id == null || id.isEmpty() || "default".equals(id)) return;

            boolean active = cap.isModelActive();
            boolean ready = cap.isModelReady();
            boolean renderable = cap.hasRenderableModel();

            // 1) 状态修补（限流，避免每帧重建）
            if (!active) {
                cap.markModelInitialized();
                active = cap.isModelActive();
            }
            if (!ready) {
                long now = System.nanoTime();
                if (now - lastRepairNs > REPAIR_GAP_NS) {
                    lastRepairNs = now;
                    cap.setModelId(id);
                    cap.markModelInitialized();
                    repairs++;
                    ready = cap.isModelReady();
                }
            }

            // 2) 采样：每 2 秒一条，判断画的是目标模型还是本机兜底
            frames++;
            long nowMs = System.currentTimeMillis();
            if (nowMs - lastSampleMs > 2000L) {
                lastSampleMs = nowMs;
                boolean isDefault = false;
                boolean loaded = false;
                try {
                    Object rs = fRenderShape == null ? null : fRenderShape.get(cap);
                    if (rs != null) {
                        Field f = rs.getClass().getField("isDefault");
                        isDefault = f.getBoolean(rs);
                    }
                    if (fLoaded != null) loaded = fLoaded.getBoolean(cap);
                } catch (Throwable ignored) {
                }
                System.out.println("[sanrFPM] name=" + player.getScoreboardName()
                    + " id=" + id
                    + " active=" + active
                    + " ready=" + ready
                    + " renderable=" + renderable
                    + " isDefault=" + isDefault
                    + " loaded=" + loaded
                    + " frames=" + frames
                    + " repairs=" + repairs);
            }
        } catch (Throwable ignored) {
            // 任何异常都不影响正常渲染
        }
    }
}
