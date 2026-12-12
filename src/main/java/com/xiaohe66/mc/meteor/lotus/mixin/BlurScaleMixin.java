/*
 * sanr：让「星云界面」的「模糊强度」真正生效
 *
 * 26.2 的模糊强度链路（javap 实测）：
 *   Options.menuBackgroundBlurriness (0~10)
 *     → GameRenderState.optionsRenderState.menuBackgroundBlurriness
 *     → GlobalSettingsUniform.update(..., int menuBlurRadius, ...)
 *     → UBO 里的 MenuBlurRadius
 *     → box_blur.fsh: actualRadius = Radius >= 0.5 ? round(Radius) : MenuBlurRadius
 *
 * box_blur 的 Radius 在 post_effect/blur.json 里写死 0.0，所以强度**只**由
 * MenuBlurRadius 决定 —— 这就是原来「模糊强度」滑块调了没反应的原因。
 *
 * 这里在 update 的入参上乘倍率（只在 Meteor 界面、且开着模糊时），
 * 不动用户的游戏选项，退出界面立刻恢复。
 */
package com.xiaohe66.mc.meteor.lotus.mixin;

import com.xiaohe66.mc.meteor.lotus.GuiBlur;
import meteordevelopment.meteorclient.gui.WidgetScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlobalSettingsUniform;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(value = GlobalSettingsUniform.class, remap = false)
public class BlurScaleMixin {

    /**
     * 第 6 个参数是 menuBlurRadius。实例方法局部变量表：
     * 0=this, 1=int(w), 2=int(h), 3-4=double, 5-6=long, 7=DeltaTracker,
     * 8=int(menuBlurRadius), 9=Vec3, 10=boolean。
     */
    @ModifyVariable(
        method = "update",
        at = @At("HEAD"),
        argsOnly = true,
        index = 8,
        require = 0
    )
    private int sanr$scaleMenuBlur(int radius) {
        try {
            Minecraft mc = Minecraft.getInstance();
            if (!(mc.gui.screen() instanceof WidgetScreen)) return radius;
            if (!GuiBlur.isBlurOn()) return radius;
            double scale = GuiBlur.blurScale();
            if (scale <= 0.0) return radius;
            // 游戏选项是 0 时也要能糊：拿 4 当基准
            int base = radius > 0 ? radius : 4;
            int out = (int) Math.round(base * scale);
            if (out < 1) out = 1;
            if (out > 10) out = 10;
            return out;
        }
        catch (Throwable ignored) {
            return radius;
        }
    }
}
