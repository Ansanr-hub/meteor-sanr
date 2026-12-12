/*
 * 26.2：让 Catppuccin 主题的列宽可调（配合「界面列宽」模块）
 *
 * ★★ 为什么最终选 TextScale，而不是"只缩列"：
 *   这个主题里【列宽】和【文字位置】都由 textWidth（文字测量）决定 —— 两者绑死。
 *   试过的两条错路：
 *     ① 改 textWidth → 列变窄，但文字跑位（定位也用它）✗
 *     ② 只改控件自己的 width（onCalculateSize）→ 容器会重新拉伸，列宽不变 ✗
 *   而 TextScale 是【测量 + 绘制】共用的缩放：
 *     改它 → 文字和列一起缩，排版完全一致、不跑位 ✓
 *
 * ★ 安全设计：
 *   1) 字符串形式 targets，不 import 目标类 → 没装 Catppuccin 也能安全加载
 *   2) 独立配置 required=false + defaultRequire=0 → 目标不存在只记日志，不崩
 *   3) 系数 1.0 直接 return，零干预
 */
package com.xiaohe66.mc.meteor.lotus.mixin;

import com.xiaohe66.mc.meteor.lotus.GuiWidth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 拦 Catppuccin 的 {@code TextScale.get()}，乘以「界面列宽」模块的系数。
 *
 * <p>TextScale 是那个主题文字缩放的收口点 —— 宽度测量和文字绘制都经过它，
 * 所以缩它一处，列宽和文字会【一致地】变小，不会错位。
 */
@Mixin(targets = "me.pindour.catppuccin.api.text.TextScale", remap = false)
public class CatppuccinTextScaleMixin {

    @Inject(method = "get", at = @At("RETURN"), cancellable = true, remap = false)
    private void sanr$applyGuiWidth(CallbackInfoReturnable<Double> cir) {
        GuiWidth.MIXIN_HITS.incrementAndGet();   // 诊断计数
        double f = GuiWidth.factor;
        if (f == 1.0) return;                    // 不干预
        try {
            Double v = cir.getReturnValue();
            if (v == null) return;
            cir.setReturnValue(v * f);
        }
        catch (Throwable ignored) {
        }
    }
}
