/*
 * sanr：禁用血条 / 饥饿条的「跳动」
 *
 * 26.2 原版 Hud（javap 实测，各只有一处 RandomSource.nextInt）：
 *   extractHearts(...) 低血量时： y += random.nextInt(2)          → 心形上下抖
 *   extractFood(...)   饱和度 0 时：y += random.nextInt(3) - 1    → 鸡腿上下抖
 *
 * 用 @Redirect 把这两个随机数的结果固定住，y 偏移就恒为 0；
 * 其它绘制逻辑（贴图、数量、闪烁、护甲条）完全不动，条本身照常显示。
 *
 * ★ require = 0：26.2 编译期不校验 mixin 目标，万一以后 Mojang 改了方法，
 *   宁可这两个开关失效，也不能让游戏起不来。
 * ★ 状态放在 WinKeyBlocker（普通类）的静态 volatile 字段里，
 *   mixin 类本身不含任何静态字段（MixinPreProcessorStandard 会拒非 private 静态字段）。
 */
package com.xiaohe66.mc.meteor.lotus.mixin;

import com.xiaohe66.mc.meteor.lotus.WinKeyBlocker;
import net.minecraft.util.RandomSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(targets = "net.minecraft.client.gui.Hud", remap = false)
public abstract class HudBounceMixin {

    /** y += 0 → 心形不再抖 */
    @Redirect(
        method = "extractHearts",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/util/RandomSource;nextInt(I)I"),
        require = 0
    )
    private int sanr$noHeartBounce(RandomSource random, int bound) {
        if (WinKeyBlocker.DISABLE_HEART_BOUNCE) return 0;
        return random.nextInt(bound);
    }

    /**
     * 血条闪烁：extractHearts 的最后一个 boolean 参数就是 blink。
     * javap 实测签名：
     * {@code extractHearts(GuiGraphicsExtractor, Player, int,int,int,int, float, int,int,int, boolean)}
     * 实例方法 → 局部变量 0=this，blink 在 index 11。
     */
    @ModifyVariable(
        method = "extractHearts",
        at = @At("HEAD"),
        argsOnly = true,
        index = 11,
        require = 0
    )
    private boolean sanr$noHeartBlink(boolean blink) {
        return WinKeyBlocker.DISABLE_HEART_BLINK ? false : blink;
    }

    /** y += 1 - 1 = 0 → 鸡腿不再抖 */
    @Redirect(
        method = "extractFood",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/util/RandomSource;nextInt(I)I"),
        require = 0
    )
    private int sanr$noFoodBounce(RandomSource random, int bound) {
        if (WinKeyBlocker.DISABLE_FOOD_BOUNCE) return 1;
        return random.nextInt(bound);
    }
}
