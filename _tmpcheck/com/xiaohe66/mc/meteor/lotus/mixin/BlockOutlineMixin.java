/*
 * sanr：方块轮廓 —— 取消原版轮廓，交给 BlockOutline 自己画
 */
package com.xiaohe66.mc.meteor.lotus.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.xiaohe66.mc.meteor.lotus.BlockOutline;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 模块激活时，取消原版的方块轮廓绘制。
 *
 * <h2>目标方法（javap 实测 26.2 签名）</h2>
 * <pre>
 *   private void submitBlockOutline(
 *       com.mojang.blaze3d.vertex.PoseStack,
 *       net.minecraft.client.renderer.SubmitNodeCollector,
 *       net.minecraft.client.renderer.state.level.LevelRenderState)
 * </pre>
 *
 * <h2>★ 两个必须注意的点</h2>
 * <ol>
 *   <li>目标是<b>实例方法</b>（不是 static），所以下面这个注入方法
 *       <b>不能</b>加 static —— 否则启动就崩
 *       （{@code InvalidInjectionException: ... targets a static method}）。
 *       反过来也一样：目标若是 static，注入方法也必须 static。
 *       已踩过（见 HudArmorMixin）。</li>
 *   <li>参数列表必须与目标<b>逐位一致</b>，末尾再补 {@link CallbackInfo}。</li>
 * </ol>
 *
 * <p>原版轮廓的颜色是硬编码的（普通 {@code 0xFF57FFE1} / 高对比度
 * {@code 0xFF000000}），大小也不可调 —— 光改参数无法满足「自定义粗细」，
 * 所以这里直接取消，由 {@code BlockOutline} 用 Render3DEvent 自己画。
 */
@Mixin(LevelRenderer.class)
public class BlockOutlineMixin {

    /** 探针只打一次，避免刷屏。 */
    private static boolean LOGGED = false;

    @Inject(
        method = "submitBlockOutline",
        at = @At("HEAD"),
        cancellable = true,
        require = 0
    )
    private void sanr$hideVanillaBlockOutline(
        PoseStack pose,
        SubmitNodeCollector collector,
        LevelRenderState renderState,
        CallbackInfo ci) {
        BlockOutline mod = BlockOutline.get();
        boolean active = mod != null && mod.isActive();

        // 诊断探针：只打一次，确认 mixin 到底有没有生效
        if (!LOGGED) {
            LOGGED = true;
            System.out.println("[sanr 轮廓] mixin 已生效 ✓ 模块存在="
                + (mod != null) + " 当前激活=" + active);
        }

        if (active) {
            ci.cancel();
        }
    }
}