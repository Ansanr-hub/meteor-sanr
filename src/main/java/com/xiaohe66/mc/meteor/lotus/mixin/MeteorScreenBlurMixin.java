/*
 * 26.2 新增：把 Meteor 界面的背景换成可自定义的模糊
 */
package com.xiaohe66.mc.meteor.lotus.mixin;

import com.xiaohe66.mc.meteor.lotus.GuiBlur;
import meteordevelopment.meteorclient.gui.WidgetScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Meteor 的所有界面都继承 {@link WidgetScreen}，它的 {@code extractBackground}
 * 默认只画一层暗色遮罩。这里改成：先真模糊，再叠一层可自定义颜色的蒙层
 * （分白 / 黑色，浓度可调）。
 *
 * <p><b>为什么不直接调 {@code Screen.extractBlurredBackground}？</b><br>
 * 26.2 里那个方法的实现是：
 * <pre>
 *     float f = minecraft.options.getMenuBackgroundBlurring();
 *     if (f >= 1.0f) gfx.blurBeforeThisStratum();
 * </pre>
 * 它<b>受游戏选项「菜单背景模糊」控制</b>，该值为 0 时什么都不画，
 * 结果就只剩下暗色遮罩（看起来只是变暗）。所以这里直接调
 * {@code GuiGraphicsExtractor.blurBeforeThisStratum()}，绕开该选项。
 */
@Mixin(value = {WidgetScreen.class}, remap = false)
public abstract class MeteorScreenBlurMixin {

    @Inject(method = {"extractBackground"}, at = {@At(value = "HEAD")}, cancellable = true)
    private void lotus$blurBackground(GuiGraphicsExtractor gfx, int mouseX, int mouseY,
                                      float delta, CallbackInfo ci) {
        if (!GuiBlur.isBlurOn()) return;
        // ★ HUD 编辑时完全让路给原版 extractBackground。
        //   ci.cancel() 会跳过原版的 extractBlurredBackground / extractMenuBackground，
        //   把 GuiRenderState 的 stratum 流程改掉；退出彗星 GUI 后 HUD 编辑自己
        //   插的 blur 标记就不生效（2026-11-11 实测日志 blur=ok/ns=ok radius=6
        //   opt=6，画面却不糊）。
        //   ★ 另注意 GuiBlur.INSTANCE 在构造函数就赋值，isBlurOn() 与模块是否
        //     激活无关，所以这个 mixin 平时一直在跑，必须显式让路。
        if (com.xiaohe66.mc.meteor.lotus.HudDrag.editMode) return;

        try {
            if (GuiBlur.blurScale() > 0.0) {
                gfx.blurBeforeThisStratum();
            }

            if (GuiBlur.overlayOn()) {
                Minecraft mc = Minecraft.getInstance();
                int w = mc.getWindow().getScreenWidth();
                int h = mc.getWindow().getScreenHeight();
                gfx.fill(0, 0, w, h, GuiBlur.overlayColor());
            }
        }
        catch (Throwable t) {
            return;   // 失败就退回原版遮罩，不要让界面直接崩
        }

        ci.cancel();
    }
}
