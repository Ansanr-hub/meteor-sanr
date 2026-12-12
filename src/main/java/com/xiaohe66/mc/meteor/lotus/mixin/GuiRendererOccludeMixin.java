package com.xiaohe66.mc.meteor.lotus.mixin;

import com.xiaohe66.mc.meteor.lotus.DropdownOccluder;
import meteordevelopment.meteorclient.gui.renderer.GuiRenderer;
import meteordevelopment.meteorclient.gui.renderer.packer.GuiTexture;
import meteordevelopment.meteorclient.utils.render.color.Color;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 渲染器侧的配合：落在下拉弹层矩形里的内容直接不画。
 *
 * <p>Meteor 的 {@code GuiRenderer} 把绘制分成三批（纯色 → 贴图 → 文字），
 * 文字永远最后画，所以弹层的底色压不住它后面的字。这里不去重排批次，
 * 而是在**入库前**把被弹层盖住的内容丢掉：反正它们本来也看不见。
 *
 * <p>{@code end()} 开头清空登记 —— 因为紧接着 postTasks 里画的就是弹层自身。
 *
 * <p>弹层收起时 {@link DropdownOccluder#active} 为 false，所有判断直接返回，等于不存在。
 */
@Mixin(value = GuiRenderer.class, remap = false)
public abstract class GuiRendererOccludeMixin {

    @Inject(method = "end()V", at = @At("HEAD"), remap = false)
    private void sanr$clearOccluder(CallbackInfo ci) {
        DropdownOccluder.clear();
    }

    /** 纯色方块（5 参版本最终也会走到这个 6 参版本，拦这里就够） */
    @Inject(
        method = "quad(DDDDLmeteordevelopment/meteorclient/utils/render/color/Color;Lmeteordevelopment/meteorclient/utils/render/color/Color;)V",
        at = @At("HEAD"), cancellable = true, remap = false
    )
    private void sanr$skipQuad(double x, double y, double w, double h, Color c1, Color c2,
                               CallbackInfo ci) {
        if (DropdownOccluder.coversQuad(x, y, w, h)) ci.cancel();
    }

    /** 贴图方块（列表行底、边框等） */
    @Inject(
        method = "quad(DDDDLmeteordevelopment/meteorclient/gui/renderer/packer/GuiTexture;Lmeteordevelopment/meteorclient/utils/render/color/Color;)V",
        at = @At("HEAD"), cancellable = true, remap = false
    )
    private void sanr$skipTexturedQuad(double x, double y, double w, double h, GuiTexture tex,
                                       Color color, CallbackInfo ci) {
        if (DropdownOccluder.coversQuad(x, y, w, h)) ci.cancel();
    }

    /** 文字 */
    @Inject(
        method = "text(Ljava/lang/String;DDLmeteordevelopment/meteorclient/utils/render/color/Color;Z)V",
        at = @At("HEAD"), cancellable = true, remap = false
    )
    private void sanr$skipText(String text, double x, double y, Color color, boolean title,
                               CallbackInfo ci) {
        if (DropdownOccluder.coversText(x, y)) ci.cancel();
    }
}
