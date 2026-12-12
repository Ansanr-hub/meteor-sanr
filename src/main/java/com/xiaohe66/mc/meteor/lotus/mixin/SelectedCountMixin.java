package com.xiaohe66.mc.meteor.lotus.mixin;

import com.xiaohe66.mc.meteor.lotus.UiTextZh;
import meteordevelopment.meteorclient.gui.renderer.GuiRenderer;
import meteordevelopment.meteorclient.gui.widgets.WLabel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 列表设置下面那行 {@code "(0 selected)"} → {@code "（已选 0）"}。
 *
 * <p>这个标签是 {@code DefaultSettingsWidgetFactory} 内部的 {@code WSelectedCountLabel}，
 * 它只在数量变化时 {@code set("(N selected)")}，所以在这里（TAIL）把已经写好的英文换掉即可：
 * 数量不变时它不会重设，我们的中文就一直保留。最多晚一帧（约 16ms）显示，看不出来。
 *
 * <p>目标类没有导出（包级私有），只能用 {@code targets} 字符串匹配。
 * mixin 在 sanr-gui.mixins.json（required=false / defaultRequire=0），失效不影响启动。
 */
@Mixin(targets = "meteordevelopment.meteorclient.gui.DefaultSettingsWidgetFactory$WSelectedCountLabel", remap = false)
public abstract class SelectedCountMixin {

    /** 汉化失败后置位，避免每帧重复抛异常（必须是 private 实例字段） */
    private boolean sanr$zhBroken;

    @Inject(method = "onRender", at = @At("TAIL"), remap = false)
    private void sanr$zhSelectedCount(GuiRenderer renderer, double dx, double dy, double delta,
                                      CallbackInfo ci) {
        if (this.sanr$zhBroken) return;
        try {
            WLabel self = (WLabel) (Object) this;
            String zh = UiTextZh.selectedCount(self.get());
            if (zh != null) self.set(zh);
        }
        catch (Throwable t) {
            // 兜底：同 SectionTitleMixin，jar 损坏导致类加载失败时只停用汉化，不崩 GUI
            this.sanr$zhBroken = true;
            System.out.println("[sanr gui] 已选计数汉化已停用：" + t.getClass().getSimpleName());
        }
    }
}
