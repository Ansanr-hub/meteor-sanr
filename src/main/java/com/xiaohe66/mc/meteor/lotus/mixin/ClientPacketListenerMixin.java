/*
 * sanr：拦截客户端收到交易列表的数据包
 */
package com.xiaohe66.mc.meteor.lotus.mixin;

import com.xiaohe66.mc.meteor.lotus.VillagerTrades;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundMerchantOffersPacket;
import net.minecraft.world.inventory.MerchantMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public class ClientPacketListenerMixin {

    @Inject(method = "handleMerchantOffers", at = @At("TAIL"))
    private void sanr$captureTrades(ClientboundMerchantOffersPacket packet, CallbackInfo ci) {
        try {
            Object trader = null;
            String how = "无";
            try {
                net.minecraft.client.Minecraft mc =
                    net.minecraft.client.Minecraft.getInstance();

                // 路径 1：当前打开的交易界面里的商人（最准）
                if (mc.player != null && mc.player.containerMenu instanceof MerchantMenu mm) {
                    trader = ((MerchantMenuAccessor) mm).sanr$trader();
                    how = "containerMenu";
                }
                // 路径 2（兜底）：准星正指着的那���村民
                if (!(trader instanceof Villager)
                    && mc.hitResult instanceof net.minecraft.world.phys.EntityHitResult eh) {
                    if (eh.getEntity() instanceof Villager v) {
                        trader = v;
                        how = "hitResult";
                    }
                }
                // 路径 3（兜底）：附近最近的村民
                if (!(trader instanceof Villager) && mc.level != null && mc.player != null) {
                    Villager best = null;
                    double bd = 64;
                    for (net.minecraft.world.entity.Entity e :
                            mc.level.entitiesForRendering()) {
                        if (e instanceof Villager v && v.isAlive()) {
                            double d = mc.player.distanceToSqr(v);
                            if (d < bd) {
                                bd = d;
                                best = v;
                            }
                        }
                    }
                    if (best != null) {
                        trader = best;
                        how = "nearest";
                    }
                }
                System.out.println("[sanr 交易] 收到交易包: offers="
                    + ((MerchantOffersPacketAccessor) packet).sanr$offers().size()
                    + " 商人来源=" + how + " 商人=" + trader);
            }
            catch (Throwable t) {
                System.out.println("[sanr 交易] 找商人时出错: " + t);
            }
            VillagerTrades.onOffersReceived(packet,
                ((MerchantOffersPacketAccessor) packet).sanr$offers(), trader);
        }
        catch (Throwable t) {
            System.out.println("[sanr 交易] 处理交易包失败: " + t);
        }
    }
}
