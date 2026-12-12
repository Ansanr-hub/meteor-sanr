/*
 * sanr：村民交易显示
 */
package com.xiaohe66.mc.meteor.lotus;

import meteordevelopment.meteorclient.events.render.Render2DEvent;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.ColorSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.StringSetting;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;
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

/**
 * 准星看向村民时，直接在屏幕上列出它的交易内容。
 *
 * <p>数据来自打开交易界面时收到的 {@link ClientboundMerchantOffersPacket}，
 * 缓存到村民 UUID；HUD 渲染时用 {@code mc.hitResult} 判断正在看谁。
 */
public class VillagerTrades extends Module {

    // ---------------------------------------------------------------- 缓存

    /** 一条交易的快照（不持有服务端对象引用） */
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

    /** 村民 UUID -> 交易列表 */
    private static final Map<UUID, List<Trade>> CACHE = new HashMap<>();
    /** 上一次打开交易界面时的村民（数据包到达时用它对号入座） */
    private static UUID lastMerchantId = null;

    /**
     * 由 mixin 调用：收到了交易列表。
     *
     * @param packet  原始数据包
     * @param offers  从包里取出的交易列表
     * @param trader  当前打开的商人（可能是 null）
     */
    /** 最近一次捕获的诊断信息，设置里开「调试」后可以在 HUD 看到 */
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

    // ---------------------------------------------------------------- 设置

    public final SettingGroup sgMain = this.settings.getDefaultGroup();

    public final Setting<Integer> posX = new IntSetting.Builder()
        .name("位置 X")
        .defaultValue(10)
        .min(-2000).max(4000)
        .sliderRange(0, 1920)
        .build();

    public final Setting<Integer> posY = new IntSetting.Builder()
        .name("位置 Y")
        .defaultValue(10)
        .min(-2000).max(2000)
        .sliderRange(0, 1000)
        .build();

    public final Setting<Integer> fontSize = new IntSetting.Builder()
        .name("字体大小")
        .description("文字与图标的整体缩放。10 = 原版大小。")
        .defaultValue(10)
        .min(4).max(40)
        .sliderRange(6, 28)
        .build();

    public final Setting<SettingColor> textColor = new ColorSetting.Builder()
        .name("文字颜色")
        .defaultValue(new SettingColor(255, 255, 255, 255))
        .build();

    public final Setting<SettingColor> subColor = new ColorSetting.Builder()
        .name("次要文字颜色")
        .description("价格、数量等次要信息。")
        .defaultValue(new SettingColor(170, 170, 170, 255))
        .build();

    public final Setting<SettingColor> bgColor = new ColorSetting.Builder()
        .name("背景颜色")
        .description("半透明背景。全透明 = 不画背景。")
        .defaultValue(new SettingColor(0, 0, 0, 140))
        .build();

    public final Setting<Boolean> showBackground = new BoolSetting.Builder()
        .name("显示背景")
        .defaultValue(true)
        .build();

    public final Setting<Boolean> showPrice = new BoolSetting.Builder()
        .name("显示价格")
        .defaultValue(true)
        .build();

    public final Setting<Boolean> showProfession = new BoolSetting.Builder()
        .name("显示职业和等级")
        .defaultValue(true)
        .build();

    public final Setting<Boolean> showHint = new BoolSetting.Builder()
        .name("未获取时显示提示")
        .description("没缓存过的村民会提示先按一次 E 打开交易界面。")
        .defaultValue(true)
        .build();

    public final Setting<Boolean> dbg = new BoolSetting.Builder()
        .name("调试")
        .description("在屏幕上显示交易数据包的捕获情况。")
        .defaultValue(false)
        .build();

    public final Setting<String> hintText = new StringSetting.Builder()
        .name("提示文字")
        .description("没记录过的村民时显示的提示。按你自己的键位改。")
        .defaultValue("按一次交互键打开交易界面即可记录")
        .wide()
        .build();

    public final Setting<Integer> lineHeight = new IntSetting.Builder()
        .name("行高")
        .description("每一行的间距。原版字高是 9，12 略松，调大更松。")
        .defaultValue(12)
        .min(6).max(40)
        .sliderRange(8, 28)
        .build();

    public final Setting<Integer> maxRows = new IntSetting.Builder()
        .name("最多显示条数")
        .defaultValue(6)
        .min(1).max(20)
        .sliderRange(1, 12)
        .build();

    public VillagerTrades() {
        super(Sanr.SANR, "村民交易", "看向村民时直接显示它的交易内容，不用打开界面。");
        this.sgMain.add((Setting)this.posX);
        this.sgMain.add((Setting)this.posY);
        this.sgMain.add((Setting)this.fontSize);
        this.sgMain.add((Setting)this.textColor);
        this.sgMain.add((Setting)this.subColor);
        this.sgMain.add((Setting)this.bgColor);
        this.sgMain.add((Setting)this.showBackground);
        this.sgMain.add((Setting)this.showPrice);
        this.sgMain.add((Setting)this.showProfession);
        this.sgMain.add((Setting)this.showHint);
        this.sgMain.add((Setting)this.hintText);
        this.sgMain.add((Setting)this.dbg);
        this.sgMain.add((Setting)this.lineHeight);
        this.sgMain.add((Setting)this.maxRows);
    }

    private static int argb(SettingColor c) {
        if (c == null) return 0xFFFFFFFF;
        return ((c.a & 0xFF) << 24) | ((c.r & 0xFF) << 16)
             | ((c.g & 0xFF) << 8) | (c.b & 0xFF);
    }

    // ---------------------------------------------------------------- 渲染

    @EventHandler
    private void onRender2D(Render2DEvent event) {
        if (mc.player == null) return;
        if (!(mc.hitResult instanceof EntityHitResult ehr)) return;
        if (!(ehr.getEntity() instanceof Villager v)) return;

        List<Trade> trades = CACHE.get(v.getUUID());
        float s = this.fontSize.get() / 10f;
        int x = this.posX.get();
        int y = this.posY.get();
        int textArgb = argb(this.textColor.get());
        int subArgb = argb(this.subColor.get());

        if (this.dbg.get()) {
            event.graphics.text(mc.font, "交易调试: " + lastDiag, 2, y - 12, 0xFFFF55);
        }

        // ---- 未缓存：给提示 ----
        if (trades == null || trades.isEmpty()) {
            if (!this.showHint.get()) return;
            event.graphics.pose().pushMatrix();
            event.graphics.pose().translate(x, y);
            event.graphics.pose().scale(s, s);
            event.graphics.text(mc.font,
                this.hintText.get(), 0, 0, subArgb);
            event.graphics.pose().popMatrix();
            return;
        }

        int max = Math.min(trades.size(), this.maxRows.get());
        int lineH = this.lineHeight.get();   // 文字行距（可调）
        int iconH = 16;                      // 物品图标高度
        int rowH = lineH + iconH;            // 每条交易的总高
        int width = 150;
        int height = rowH * max + 14;

        // ---- 背景 ----
        if (this.showBackground.get() && this.bgColor.get().a > 0) {
            event.graphics.fill(x - 3, y - 3, x + width + 3, y + height + 3, argb(this.bgColor.get()));
        }

        event.graphics.pose().pushMatrix();
        event.graphics.pose().translate(x, y);
        event.graphics.pose().scale(s, s);

        // ---- 标题 ----
        int ty = 0;
        if (this.showProfession.get()) {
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

        // ---- 交易条目 ----
        for (int i = 0; i < max; i++) {
            Trade t = trades.get(i);
            int ry = ty + i * rowH;

            // 卖给你的
            event.graphics.item(t.result, 0, ry);
            if (this.showPrice.get()) {
                String txt = "x" + t.resultCount;
                event.graphics.text(mc.font, txt, 18, ry + 4, textArgb);
            }
            // 箭头
            int arrowX = 18 + mc.font.width("x" + t.resultCount) + 4;
            event.graphics.text(mc.font, "<-", arrowX, ry + 4, subArgb);
            // 价格
            int px = arrowX + mc.font.width("<-") + 4;
            if (!t.costA.isEmpty()) {
                event.graphics.item(t.costA, px, ry);
                if (this.showPrice.get()) {
                    event.graphics.text(mc.font, "x" + t.costACount, px + 18, ry + 4, subArgb);
                    px += 18 + mc.font.width("x" + t.costACount) + 2;
                }
            }
            if (!t.costB.isEmpty()) {
                event.graphics.item(t.costB, px, ry);
                if (this.showPrice.get()) {
                    event.graphics.text(mc.font, "x" + t.costBCount, px + 18, ry + 4, subArgb);
                }
            }
            // 剩余次数
            if (t.maxUses > 0 && t.maxUses < 100) {
                event.graphics.text(mc.font,
                    String.valueOf(Math.max(0, t.maxUses - t.uses)),
                    0, ry + rowH - 4, subArgb);
            }
        }

        if (max < trades.size()) {
            event.graphics.text(mc.font,
                "… 还有 " + (trades.size() - max) + " 条",
                0, ty + max * rowH, subArgb);
        }

        event.graphics.pose().popMatrix();
    }
}
