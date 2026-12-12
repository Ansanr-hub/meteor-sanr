/*
 * sanr：Xaero 小地图 radar —— 隐藏铜傀儡图标
 *
 * <p>注入点（javap 实测 xaerominimap 26.6.2）：
 * <pre>
 * public boolean renderElement(Entity, boolean, boolean, double, float, double, double,
 *     MinimapElementRenderInfo, MinimapElementGraphics, XaeroBufferProvider)
 * </pre>
 * 每个被画成雷达点的实体都过这个方法；返回 false = 这个实体不画。
 *
 * <p>放在 sanr-gui.mixins.json（required=false）：没装 Xaero 时目标类不存在，
 * 只记日志不崩游戏。
 */
package com.xiaohe66.mc.meteor.lotus.mixin;

import com.xiaohe66.mc.meteor.lotus.HideArmor;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "xaero.hud.minimap.radar.render.element.RadarRenderer", remap = false)
public class XaeroCopperGolemMixin {

    // 完整描述符：目标类有两个 renderElement 重载（Entity 版 + 泛型擦除的 Object 桥接），
    // 用描述符消歧，确保只拦 Entity 版。
    @Inject(
        method = "renderElement(Lnet/minecraft/world/entity/Entity;ZZDFFDD"
            + "Lxaero/hud/minimap/element/render/MinimapElementRenderInfo;"
            + "Lxaero/hud/minimap/element/render/MinimapElementGraphics;"
            + "Lxaero/lib/client/graphics/XaeroBufferProvider;)Z",
        at = @At("HEAD"), cancellable = true, require = 0)
    private void sanr$hideCopperGolemRadar(
        Entity entity, boolean b1, boolean b2, double d1, float f,
        double d2, double d3,
        xaero.hud.minimap.element.render.MinimapElementRenderInfo info,
        xaero.hud.minimap.element.render.MinimapElementGraphics g,
        xaero.lib.client.graphics.XaeroBufferProvider bp,
        CallbackInfoReturnable<Boolean> cir) {

        if (!HideArmor.HIDE_XAERO_COPPER_GOLEM || entity == null) return;
        try {
            // 字符串判断，不硬依赖 CopperGolem 类（版本间改包名也不会崩）
            // 26.2 的 EntityType 没有公开 getKey()，走注册表反查
            var id = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE
                .getKey(entity.getType());
            if ("copper_golem".equals(id.getPath())) {
                cir.setReturnValue(false);
            }
        }
        catch (Throwable ignored) {
        }
    }
}
