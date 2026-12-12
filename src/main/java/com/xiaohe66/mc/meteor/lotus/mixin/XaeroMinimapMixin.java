/*
 * sanr：Xaero 小地图坐标偏移（实时拖动）
 */
package com.xiaohe66.mc.meteor.lotus.mixin;

import com.xiaohe66.mc.meteor.lotus.XaeroMinimapOffset;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * 注入 Xaero 小地图的渲染坐标。
 *
 * <p>目标（javap 实测，Xaero 自己的类，不是混淆名）：
 * <pre>
 *   public void renderMinimap(MinimapSession, MinimapProcessor,
 *       int x, int y, int w, int h, double, float, int, float, XaeroBufferProvider)
 * </pre>
 * 实例方法 this 占 0 → x=3, y=4, w=5, h=6。
 *
 * <p>四个参数都过一遍：x/y 叠加偏移，w/h 只顺手记下（给拖动命中框用）。
 */
@Mixin(targets = "xaero.common.minimap.render.MinimapRenderer")
public class XaeroMinimapMixin {

    @ModifyVariable(method = "renderMinimap", at = @At("HEAD"), index = 3, require = 0)
    private int sanr$offsetX(int x) {
        if (!XaeroMinimapOffset.isNormalSize()) return x;   // 放大版不加偏移
        XaeroMinimapOffset.recordX(x);
        return x + XaeroMinimapOffset.offX;
    }

    @ModifyVariable(method = "renderMinimap", at = @At("HEAD"), index = 4, require = 0)
    private int sanr$offsetY(int y) {
        if (!XaeroMinimapOffset.isNormalSize()) return y;
        XaeroMinimapOffset.recordY(y);
        return y + XaeroMinimapOffset.offY;
    }

    @ModifyVariable(method = "renderMinimap", at = @At("HEAD"), index = 5, require = 0)
    private int sanr$recordW(int w) {
        XaeroMinimapOffset.recordW(w);
        XaeroMinimapOffset.noteSize(w);
        return w;
    }

    @ModifyVariable(method = "renderMinimap", at = @At("HEAD"), index = 6, require = 0)
    private int sanr$recordH(int h) {
        XaeroMinimapOffset.recordH(h);
        return h;
    }
}
