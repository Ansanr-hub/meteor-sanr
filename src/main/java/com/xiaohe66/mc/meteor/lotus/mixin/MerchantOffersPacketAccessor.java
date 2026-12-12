/*
 * sanr：读取 ClientboundMerchantOffersPacket 里的交易列表
 */
package com.xiaohe66.mc.meteor.lotus.mixin;

import net.minecraft.network.protocol.game.ClientboundMerchantOffersPacket;
import net.minecraft.world.item.trading.MerchantOffers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ClientboundMerchantOffersPacket.class)
public interface MerchantOffersPacketAccessor {
    @Accessor("offers")
    MerchantOffers sanr$offers();
}
