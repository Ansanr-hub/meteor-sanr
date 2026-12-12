/*
 * sanr：隐藏 HUD 护甲值条
 */
package com.xiaohe66.mc.meteor.lotus.mixin;

import com.xiaohe66.mc.meteor.lotus.HideArmor;
import com.xiaohe66.mc.meteor.lotus.DetailArmorBar;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 直接让 HUD 的护甲条绘制方法什么都不做。
 *
 * <h2>26.2 的实现</h2>
 * 护甲条由这个方法单独绘制（javap 实测签名）：
 * <pre>
 *   private static void extractArmor(
 *       GuiGraphicsExtractor, Player, int left, int top, int rowHeight, int xOffset)
 * </pre>
 * 开头是 {@code int armor = player.getArmorValue(); if (armor <= 0) return;}，
 * 之后按10 个格子分别 blit full / half / empty 三种贴图。
 *
 * <h2>★ 为什么注入这个方法，而不是改 getArmorValue()</h2>
 * 我实测过26.2 全部客户端 class，<b>只有 Hud</b> 调用 {@code getArmorValue}
 * （另两处一个在服务端{@code ServerPlayer}、一个是通用实体
 * {@code LivingEntity}，都不在本注入路径上）。
 * 但直接取消绘制更保险：<b>完全不动任何原版方法</b>，
 * 即使将来别处也开始读这个值，也不会被波及。
 *
 * <h2>★ 注入方法必须与目标同为 static</h2>
 * 目标 {@code extractArmor} 是 {@code private static} ——
 * 所以这里的注入方法也<b>必须是 static</b>。
 * 写成实例方法会启动崩溃：
 * <pre>
 *   InvalidInjectionException: non-static callback method
 *   ... targets a static method which is not supported
 * </pre>
 * 这个错误<b>编译期不报</b>，只在运行时暴露，踩过一次。
 *
 * <h2>为什么用 @Inject(HEAD, cancellable) 而不是 @Redirect</h2>
 * 原版用了 3 次不同类型的 {@code blitSprite} 重载，
 * {@code @Redirect} 要逐个匹配签名，版本一变就容易失效。
 * 直接 return 不依赖任何调用签名。
 */
@Mixin(targets = "net.minecraft.client.gui.Hud", remap = false)
public class HudArmorMixin {

    @Inject(
        method = "extractArmor",
        at = @At("HEAD"),
        cancellable = true,
        require = 0
    )
    private static void litematicapass$hideArmor(
        GuiGraphicsExtractor graphics,
        Player player,
        int left,
        int top,
        int rowHeight,
        int xOffset,
        CallbackInfo ci) {
        // 细节盔甲条开着时也要压掉原版（两块护甲条不能重叠）
        if (DetailArmorBar.SUPPRESS_VANILLA) {
            ci.cancel();
            return;
        }

        if (HideArmor.HIDE_BAR) {
            ci.cancel();
        }
    }
}