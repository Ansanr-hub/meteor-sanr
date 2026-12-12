package com.xiaohe66.mc.meteor.lotus.mixin;

import com.xiaohe66.mc.meteor.lotus.HardcoreHearts;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * 强制使用原版极限模式的心形贴图。
 *
 * <p>目标（javap 实测）：
 * <pre>
 *   net.minecraft.client.gui.Hud$HeartType
 *     public Identifier getSprite(boolean hardcore, boolean half, boolean blinking)
 * </pre>
 * 第一个 boolean 直接决定取 {@code hardcoreFull / hardcoreHalf}，
 * 比改 {@code extractHearts} 的入参更准（那个参数可能被上层逻辑吞掉）。
 *
 * <p>实例方法：this=0，hardcore=1。
 */
@Mixin(targets = "net.minecraft.client.gui.Hud$HeartType")
public class HardcoreHeartsMixin {

    private static boolean loggedOnce = false;

    @ModifyVariable(method = "getSprite", at = @At("HEAD"), index = 1, require = 0)
    private boolean sanr$forceHardcore(boolean hardcore) {
        if (!loggedOnce) {
            loggedOnce = true;
            System.out.println("[sanr] 极限血条注入已生效 (getSprite 被调用)");
        }
        return HardcoreHearts.FORCE_HARDCORE || hardcore;
    }
}
