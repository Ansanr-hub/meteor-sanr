package com.xiaohe66.mc.meteor.lotus.mixin;

import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.xiaohe66.mc.meteor.lotus.HideArmor;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.chunk.ChunkSectionsToRender;
import org.joml.Matrix4fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.EnumMap;

/**
 * 隐藏方块：把「待绘制区块」换成空表。
 *
 * <p>26.2 是 framegraph 架构，真正决定画哪些区块的是
 * {@code LevelRenderer.prepareChunkRenders(Matrix4fc)} 的返回值。
 */
@Mixin(LevelRenderer.class)
public class HideBlocksMixin {

    private static boolean SANR_LOGGED = false;

    /**
     * 模块没激活 = 什么都不隐藏。
     *
     * <p>★ 以前这里带 {@code m.hideBlocks.get()} 兜底，模块关着也会藏地形 ——
     * 而方块实体的 mixin 现在会看 {@code ACTIVE}，两边不一致就会出现
     * 「地形没了、箱子还浮着」。统一成「模块关 = 全不隐藏」。
     */
    private static boolean sanr$on() {
        return HideArmor.ACTIVE && HideArmor.HIDE_BLOCKS;
    }

    @Inject(method = "prepareChunkRenders", at = @At("RETURN"), cancellable = true, require = 0)
    private void sanr$hideBlocksHead(Matrix4fc matrix,
                                     CallbackInfoReturnable<ChunkSectionsToRender> cir) {
        if (!SANR_LOGGED) {
            SANR_LOGGED = true;
            System.out.println("[sanr 隐藏] HideBlocksMixin 已命中 prepareChunkRenders");
        }
        if (!sanr$on()) return;

        ChunkSectionsToRender orig = cir.getReturnValue();
        if (orig == null) return;
        try {
            cir.setReturnValue(new ChunkSectionsToRender(
                orig.textureView(), new EnumMap<>(ChunkSectionLayer.class), 0,
                new GpuBufferSlice[0]));
        }
        catch (Throwable t) {
            System.out.println("[sanr 隐藏] 空表构造失败: " + t);
        }
    }
}
