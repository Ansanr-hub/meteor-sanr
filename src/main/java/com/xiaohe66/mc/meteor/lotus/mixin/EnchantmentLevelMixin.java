/*
 * sanr：附魔等级 V / III -> 5 / 3
 */
package com.xiaohe66.mc.meteor.lotus.mixin;

import com.xiaohe66.mc.meteor.lotus.HardcoreHearts;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.enchantment.Enchantment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 原版 {@code Enchantment.getFullname(Holder, int)} 是附魔书、已附魔装备/武器
 * 提示里等级文本的<b>唯一</b>来源：
 * <pre>
 *   description.copy() + " " + Component.translatable("enchantment.level." + level)
 * </pre>
 * 后面那段由语言文件翻译成罗马数字（I / II / III / V ...）。
 *
 * <p>这里在 RETURN 处把结果文本末尾的罗马数字换成阿拉伯数字，再套回原来的
 * Style（诅咒是红色、普通是灰色），所以颜色不会丢。
 * 换不成（比如服务端自定义语言文件不是罗马数字）就原样放行。
 */
@Mixin(Enchantment.class)
public class EnchantmentLevelMixin {

    private static final String[] ROMAN = {
        "", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X",
        "XI", "XII", "XIII", "XIV", "XV", "XVI", "XVII", "XVIII", "XIX", "XX"
    };

    @Inject(method = "getFullname", at = @At("RETURN"), cancellable = true, require = 0)
    private static void sanr$arabicLevel(Holder<Enchantment> holder, int level,
                                         CallbackInfoReturnable<Component> cir) {
        if (!HardcoreHearts.ARABIC_ENCHANT_LEVEL) return;
        try {
            Component orig = cir.getReturnValue();
            if (orig == null) return;

            String roman = (level >= 1 && level < ROMAN.length) ? ROMAN[level] : "";
            if (roman.isEmpty()) return;

            String text = orig.getString();
            if (!text.endsWith(roman)) return;      // 等级 1 且上限 1 时没有后缀，别动

            String out = text.substring(0, text.length() - roman.length()) + level;
            cir.setReturnValue(Component.literal(out).setStyle(orig.getStyle()));
        }
        catch (Throwable ignored) {
            // 文本处理出错就保持原样，绝不影响物品提示
        }
    }
}
