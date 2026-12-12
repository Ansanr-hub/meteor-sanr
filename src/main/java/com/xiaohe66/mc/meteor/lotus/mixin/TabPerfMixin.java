/*
 * sanr：Tab 列表每帧重算的缓存（性能）
 *
 * 26.2 的 PlayerTabOverlay.extractRenderState 每帧把整张表重建一遍：
 *   - 每个玩家调一次 getNameForDisplay(info)：Component.literal / formatNameForTeam /
 *     copy() + withStyle，至少一个新 Component
 *   - 每个玩家量一次 font.width(name)：逐字形走一遍
 * 80 人 × 60fps = 每秒 4800 次名字组装 + 4800 次宽度测量，全在渲染线程。
 *
 * 这里只做转发，缓存实现和失效规则见 TabPerf（mixin 类不许有静态字段）。
 * require = 0：Mojang 改了签名也最多是优化失效（退回每帧重算），不会崩。
 */
package com.xiaohe66.mc.meteor.lotus.mixin;

import com.xiaohe66.mc.meteor.lotus.TabPerf;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(targets = "net.minecraft.client.gui.components.PlayerTabOverlay", remap = false)
public abstract class TabPerfMixin {

    /** 名字：数据没变就直接复用上次的 Component */
    @Redirect(
        method = "extractRenderState",
        at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/components/PlayerTabOverlay;"
                + "getNameForDisplay(Lnet/minecraft/client/multiplayer/PlayerInfo;)"
                + "Lnet/minecraft/network/chat/Component;"),
        require = 0
    )
    private Component sanr$cachedName(PlayerTabOverlay self, PlayerInfo info) {
        return TabPerf.name(self, info);
    }

    /** 宽度：只对上面缓存出来的名字 Component 生效，其它一律原逻辑 */
    @Redirect(
        method = "extractRenderState",
        at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/Font;width("
                + "Lnet/minecraft/network/chat/FormattedText;)I"),
        require = 0
    )
    private int sanr$cachedWidth(Font font, FormattedText text) {
        return TabPerf.width(font, text);
    }
}
