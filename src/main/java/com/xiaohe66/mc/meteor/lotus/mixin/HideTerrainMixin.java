package com.xiaohe66.mc.meteor.lotus.mixin;

import com.xiaohe66.mc.meteor.lotus.HideArmor;
import com.mojang.blaze3d.textures.GpuSampler;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.chunk.ChunkSectionLayerGroup;
import net.minecraft.client.renderer.chunk.ChunkSectionsToRender;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 隐藏方块：只跳过「区块几何」的提交，实体/方块实体照常画。
 *
 * <p>直接 cancel addMainPass 会把实体一起干掉（同一个 pass），
 * 所以改成拦截它内部对 {@code ChunkSectionsToRender.renderGroup(...)} 的调用。
 */
@Mixin(LevelRenderer.class)
public class HideTerrainMixin {

    /** ★ 名字不能和 HideBlocksMixin 的 sanr$on 撞车 ——
     *  两个 mixin 注入同一个 LevelRenderer，同名方法会导致后加载的那个被整体跳过。 */
    private static boolean sanr$terrainOn() {
        // 和 HideBlocksMixin / HideBlockEntityMixin 保持一致：模块关 = 不隐藏
        return HideArmor.ACTIVE && HideArmor.HIDE_BLOCKS;
    }

    @Redirect(method = "lambda$addMainPass$0",
              at = @At(value = "INVOKE",
                       target = "Lnet/minecraft/client/renderer/chunk/ChunkSectionsToRender;renderGroup(Lnet/minecraft/client/renderer/chunk/ChunkSectionLayerGroup;Lcom/mojang/blaze3d/textures/GpuSampler;)V"),
              require = 0)
    private void sanr$skipChunkLayer(ChunkSectionsToRender self,
                                     ChunkSectionLayerGroup group,
                                     GpuSampler sampler) {
        if (sanr$terrainOn()) return;        // 隐藏方块 → 不画这一组
        self.renderGroup(group, sampler);
    }
}
