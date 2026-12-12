package com.xiaohe66.mc.meteor.lotus.mixin;

import com.xiaohe66.mc.meteor.lotus.DropdownOccluder;
import meteordevelopment.meteorclient.gui.renderer.GuiRenderer;
import meteordevelopment.meteorclient.gui.widgets.WWidget;
import meteordevelopment.meteorclient.gui.widgets.input.WDropdown;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 下拉框展开时，把弹层的矩形登记给 {@link DropdownOccluder}，
 * 后面的控件一画到这块区域就被跳过 —— 于是弹层上不会再糊着别的字。
 *
 * <p>为什么不在弹层里画不透明底：Meteor 的渲染器按「纯色 → 贴图 → 文字」三批画，
 * 文字永远在最上层，弹层的底再实也压不住它。详见 {@link DropdownOccluder} 的注释。
 */
@Mixin(value = WDropdown.class, remap = false)
public abstract class DropdownOccluderMixin {

    @Shadow
    protected boolean expanded;

    @Inject(method = "render", at = @At("TAIL"), remap = false)
    private void sanr$markPopupRect(GuiRenderer renderer, double dx, double dy, double delta,
                                    CallbackInfoReturnable<Boolean> cir) {
        if (!this.expanded) {
            DropdownOccluder.clear();
            return;
        }
        double popupH = DropdownOccluder.rootHeight(this);
        if (popupH <= 0) {
            DropdownOccluder.clear();
            return;
        }
        WWidget self = (WWidget) (Object) this;
        // 弹层就画在「下拉框正下方」，尺寸 = 下拉框宽 × 弹层高
        DropdownOccluder.set(self.x, self.y + self.height, self.width, popupH);
    }
}
