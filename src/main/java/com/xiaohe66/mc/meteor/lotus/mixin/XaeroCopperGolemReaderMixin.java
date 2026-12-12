/*
 * sanr：Xaero 小地图 radar —— 隐藏铜傀儡图标（稳定路径）
 *
 * <p>注入点是 Xaero 自己的扩展点：
 * <pre>
 * public boolean isHidden(Entity, RadarRenderContext)
 * </pre>
 * 返回 true = 这个实体不在 radar 上显示。只有 2 个参数、语义明确，
 * 比 RadarRenderer.renderElement（10 个参数）稳定得多，Xaero 升级时不容易变。
 *
 * <p>和 XaeroCopperGolemMixin 并存作双保险：哪个注入成功用哪个，
 * 都失败也只是功能不生效，不会崩游戏（required=false）。
 */
package com.xiaohe66.mc.meteor.lotus.mixin;

import com.xiaohe66.mc.meteor.lotus.HideArmor;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "xaero.hud.minimap.radar.render.element.RadarElementReader", remap = false)
public class XaeroCopperGolemReaderMixin {

    @Inject(method = "isHidden", at = @At("HEAD"), cancellable = true, require = 0)
    private void sanr$hideCopperGolem(
        Entity entity,
        xaero.hud.minimap.radar.render.element.RadarRenderContext ctx,
        CallbackInfoReturnable<Boolean> cir) {

        if (!HideArmor.HIDE_XAERO_COPPER_GOLEM || entity == null) return;
        try {
            // 注册表反查，字符串判断——不硬依赖 CopperGolem 类
            var id = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE
                .getKey(entity.getType());
            if ("copper_golem".equals(id.getPath())) {
                cir.setReturnValue(true);
            }
        }
        catch (Throwable ignored) {
        }
    }
}
