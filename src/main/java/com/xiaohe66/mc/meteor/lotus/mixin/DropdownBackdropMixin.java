package com.xiaohe66.mc.meteor.lotus.mixin;

import meteordevelopment.meteorclient.gui.renderer.GuiRenderer;
import meteordevelopment.meteorclient.gui.themes.meteor.MeteorGuiTheme;
import meteordevelopment.meteorclient.gui.widgets.WWidget;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 下拉框的展开弹层：先铺一层不透明底色，解决「选项和底下的列表文字叠在一起」。
 *
 * <h2>原因</h2>
 * Meteor 主题的「背景色」默认是 {@code rgba(40, 40, 40, 200)}（alpha 200，见
 * {@code MeteorGuiTheme} 里 {@code backgroundColor} 的初值）。窗口用它没问题，
 * 但下拉弹层是<b>盖在别的控件上面</b>的：底下那层亮色文字会按 22% 透上来，
 * 看起来就是「选项文字和文件名糊在一起」。
 *
 * <h2>做法</h2>
 * 在弹层自己的 {@code onRender} 之前，用<b>同样颜色、alpha 拉满</b>的一层铺底。
 * 弹层随后又叠一层原本的半透明底 —— 同色叠加不改变颜色，只是把底下透上来的内容挡住。
 *
 * <h2>范围</h2>
 * 只影响 Meteor 主题的下拉弹层，不动窗口/其它控件（想全局不透明，
 * 去 设置 → GUI → 颜色 → 背景色 把 A 拉到 255）。
 *
 * <p>mixin 在 sanr-gui.mixins.json（required=false / defaultRequire=0）：
 * Meteor 换掉这个内部类就自动失效，不会崩。
 */
@Mixin(targets = "meteordevelopment.meteorclient.gui.themes.meteor.widgets.input.WMeteorDropdown$WRoot", remap = false)
public abstract class DropdownBackdropMixin {

    @Inject(method = "onRender", at = @At("HEAD"), remap = false)
    private void sanr$solidBackdrop(GuiRenderer renderer, double dx, double dy, double delta,
                                    CallbackInfo ci) {
        WWidget self = (WWidget) (Object) this;
        if (!(self.getTheme() instanceof MeteorGuiTheme theme)) return;

        SettingColor bg = theme.backgroundColor.get();
        if (bg == null || bg.a >= 255) return;   // 用户已经把背景色调成不透明，就不用管

        // ★ 同色不透明底：弹层随后叠的那层 200/255 的底会把 RGB 覆盖成一样的值，
        //   所以这里只要「不透明」即可，颜色交给主题自己决定。
        renderer.quad(self.x, self.y, self.width, self.height, new Color(bg.r, bg.g, bg.b, 255));
    }
}
