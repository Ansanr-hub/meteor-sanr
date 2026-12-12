/*
 * sanr：村民交易显示（静态工具类，设置项在「显示」模块里）
 */
package com.xiaohe66.mc.meteor.lotus;

import meteordevelopment.meteorclient.events.render.Render2DEvent;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.game.ClientboundMerchantOffersPacket;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.phys.EntityHitResult;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** 准星看向村民时列出交易内容。已并入「显示」，本类只留数据与渲染。 */
public final class VillagerTrades {

    private VillagerTrades() {
    }

    public static final class Trade {
        public final ItemStack result;
        public final int resultCount;
        public final ItemStack costA;
        public final int costACount;
        public final ItemStack costB;
        public final int costBCount;
        public final int uses;
        public final int maxUses;

        Trade(ItemStack result, int resultCount, ItemStack costA, int costACount,
              ItemStack costB, int costBCount, int uses, int maxUses) {
            this.result = result;
            this.resultCount = resultCount;
            this.costA = costA;
            this.costACount = costACount;
            this.costB = costB;
            this.costBCount = costBCount;
            this.uses = uses;
            this.maxUses = maxUses;
        }
    }

    private static final Map<UUID, List<Trade>> CACHE = new HashMap<>();
    private static UUID lastMerchantId = null;

    public static volatile String lastDiag = "（还没收到过交易数据）";

    public static void onOffersReceived(ClientboundMerchantOffersPacket packet,
                                        MerchantOffers offers, Object trader) {
        try {
            if (trader instanceof Villager v) lastMerchantId = v.getUUID();
            if (lastMerchantId == null || offers == null) {
                lastDiag = "§8收到交易包但没找到村民（trader=" + trader + "）";
                return;
            }

            List<Trade> list = new ArrayList<>();
            for (MerchantOffer o : offers) {
                ItemStack res = o.getResult().copy();
                int resCount = res.getCount();

                ItemStack ca = ItemStack.EMPTY;
                int caCount = 0;
                ItemCost ica = o.getItemCostA();
                if (ica != null) {
                    ca = new ItemStack(ica.item(), Math.max(1, ica.count()));
                    caCount = Math.max(1, ica.count());
                }

                ItemStack cb = ItemStack.EMPTY;
                int cbCount = 0;
                if (o.getItemCostB().isPresent()) {
                    ItemCost icb = o.getItemCostB().get();
                    cb = new ItemStack(icb.item(), Math.max(1, icb.count()));
                    cbCount = Math.max(1, icb.count());
                }

                list.add(new Trade(res, resCount, ca, caCount, cb, cbCount,
                    o.getUses(), o.getMaxUses()));
            }
            CACHE.put(lastMerchantId, list);
            lastDiag = "§7已记录 " + list.size() + " 条交易";
            lastMerchantId = null;
        }
        catch (Throwable ignored) {
        }
    }

    public static void clearCache() {
        CACHE.clear();
        lastMerchantId = null;
    }

    private static int argb(SettingColor c) {
        if (c == null) return 0xFFFFFFFF;
        return ((c.a & 0xFF) << 24) | ((c.r & 0xFF) << 16)
             | ((c.g & 0xFF) << 8) | (c.b & 0xFF);
    }

    public static void render(Render2DEvent event) {
        Minecraft mc = Minecraft.getInstance();
        HardcoreHearts h = HardcoreHearts.get();
        if (h == null || mc.player == null || mc.font == null) return;
        if (!(mc.hitResult instanceof EntityHitResult ehr)) return;
        if (!(ehr.getEntity() instanceof Villager v)) return;

        List<Trade> trades = CACHE.get(v.getUUID());
        float s = h.vFontSize.get() / 10f;
        int x = h.vPosX.get();
        int y = h.vPosY.get();
        int textArgb = argb(h.vTextColor.get());
        int subArgb = argb(h.vSubColor.get());

        if (h.vDebug.get()) {
            event.graphics.text(mc.font, "交易调试: " + lastDiag, 2, y - 12, 0xFFFF55);
        }

        if (trades == null || trades.isEmpty()) {
            if (!h.vShowHint.get()) return;
            event.graphics.pose().pushMatrix();
            event.graphics.pose().translate(x, y);
            event.graphics.pose().scale(s, s);
            event.graphics.text(mc.font, h.vHintText.get(), 0, 0, subArgb);
            event.graphics.pose().popMatrix();
            return;
        }

        int max = Math.min(trades.size(), h.vMaxRows.get());
        int lineH = h.vLineHeight.get();
        int iconH = 16;
        int rowH = lineH + iconH;
        int width = 150;
        int height = rowH * max + 14;

        if (h.vShowBackground.get() && h.vBgColor.get().a > 0) {
            event.graphics.fill(x - 3, y - 3, x + width + 3, y + height + 3,
                argb(h.vBgColor.get()));
        }

        event.graphics.pose().pushMatrix();
        event.graphics.pose().translate(x, y);
        event.graphics.pose().scale(s, s);

        int ty = 0;
        if (h.vShowProfession.get()) {
            String prof = "?";
            int lv = 1;
            try {
                prof = v.getVillagerData().profession().value().name().getString();
                lv = v.getVillagerData().level();
            }
            catch (Throwable ignored) {
            }
            event.graphics.text(mc.font, prof + "  Lv." + lv, 0, ty, textArgb);
            ty += lineH;
        }

        for (int i = 0; i < max; i++) {
            Trade t = trades.get(i);
            int ry = ty + i * rowH;

            event.graphics.item(t.result, 0, ry);
            if (h.vShowPrice.get()) {
                event.graphics.text(mc.font, "x" + t.resultCount, 18, ry + 4, textArgb);
            }
            int arrowX = 18 + mc.font.width("x" + t.resultCount) + 4;
            event.graphics.text(mc.font, "<-", arrowX, ry + 4, subArgb);
            int px = arrowX + mc.font.width("<-") + 4;
            if (!t.costA.isEmpty()) {
                event.graphics.item(t.costA, px, ry);
                if (h.vShowPrice.get()) {
                    event.graphics.text(mc.font, "x" + t.costACount, px + 18, ry + 4, subArgb);
                    px += 18 + mc.font.width("x" + t.costACount) + 2;
                }
            }
            if (!t.costB.isEmpty()) {
                event.graphics.item(t.costB, px, ry);
                if (h.vShowPrice.get()) {
                    event.graphics.text(mc.font, "x" + t.costBCount, px + 18, ry + 4, subArgb);
                }
            }
            if (t.maxUses > 0 && t.maxUses < 100) {
                event.graphics.text(mc.font,
                    String.valueOf(Math.max(0, t.maxUses - t.uses)),
                    0, ry + rowH - 4, subArgb);
            }
        }

        if (max < trades.size()) {
            event.graphics.text(mc.font, "… 还有 " + (trades.size() - max) + " 条",
                0, ty + max * rowH, subArgb);
        }

        event.graphics.pose().popMatrix();
    }
}
