/*
 * sanr：毛玻璃 —— 在「世界渲染完 / GUI 开始前」抓取画面
 */
package com.xiaohe66.mc.meteor.lotus.mixin;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.xiaohe66.mc.meteor.lotus.GlassService;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 抓取「世界画面」的 mixin —— 方案 C 的核心。
 *
 * <h2>为什么必须在这里抓</h2>
 * 上一版原型直接在 {@code Render2DEvent}（GUI 渲染进行中）里
 * {@code blitAndBlendToTexture(主target, ...)} → <b>GPU 设备丢失</b>：
 * <pre>
 * VK_ERROR_DEVICE_LOST: Failed to wait for semaphore
 * </pre>
 * 原因是那一刻主 target 正被 GUI 渲染器当作 <b>render attachment</b> 用，
 * 同时又当 texture 去读 —— Vulkan 不允许这种状态冲突。
 *
 * <h2>正确的位置（javap 实测 GameRenderer.render 的调用序列）</h2>
 * <pre>
 *   renderLevel(...)                  ← 世界渲染完
 *   PostChain.process(...)            ← 后处理跑完
 *   FogRenderer.endFrame()
 *   GuiRenderer.render()              ← ★ 注入点：在这之前
 *   GuiRenderer.endFrame()
 * </pre>
 * 此时主 target 里是「世界的最终画面」，且尚未被 GUI 占用 —— 可以安全 blit。
 *
 * <p>抓下来的画面交给 {@link BlurGlassTest#captureMainTarget}，
 * 之后由模块在 Render2DEvent 里做模糊并贴到屏幕上。
 */
@Mixin(GameRenderer.class)
public class BlurCaptureMixin {

    @Inject(
        method = "render",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/gui/render/GuiRenderer;render()V",
            shift = At.Shift.BEFORE
        ),
        require = 0
    )
    private void sanr$captureBeforeGui(DeltaTracker deltaTracker, boolean renderLevel, CallbackInfo ci) {
        try {
            RenderTarget main = ((GameRenderer) (Object) this).mainRenderTarget();
            if (main == null) return;
            // 交给共享服务：它会自己判断有没有模块需要，并完成「复制 + 模糊」
            GlassService.capture(main);
        }
        catch (Throwable t) {
            System.out.println("[sanr 毛玻璃] 抓取失败: " + t);
        }
    }
}