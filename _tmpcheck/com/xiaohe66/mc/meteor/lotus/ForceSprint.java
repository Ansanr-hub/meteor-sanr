/*
 * sanr：强制疾跑
 */
package com.xiaohe66.mc.meteor.lotus;

import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.player.LocalPlayer;

/**
 * 「强制疾跑」模块
 *
 * <p>保持一直疾跑，越过原版会打断疾跑的条件（饥饿值低、撞方块、松手等）。
 *
 * <p>用双保险：
 * <ol>
 *   <li>{@code mc.options.keySprint.setDown(true)} —— 让原版自己的逻辑持续维持</li>
 *   <li>{@code player.setSprinting(true)} —— 直接改状态，绕过原版打断条件</li>
 * </ol>
 * 只做 1 的话饥饿值低时原版仍会取消；只做 2 的话下一 tick 可能被原版覆盖。
 */
public class ForceSprint extends Module {

    public final SettingGroup sgMain;

    /** 只在真正移动时强制，避免松开方向键后原地跑 */
    public final Setting<Boolean> onlyWhileMoving = new BoolSetting.Builder()
        .name("只在移动时")
        .description("不在移动就不强制，避免松开方向键后原地跑。")
        .defaultValue(true)
        .build();

    public final Setting<Boolean> whileSneaking = new BoolSetting.Builder()
        .name("潜行时也疾跑")
        .description("按着潜行键也保持疾跑。原版是潜行时自动取消疾跑。")
        .defaultValue(false)
        .build();

    public final Setting<Boolean> whileUsing = new BoolSetting.Builder()
        .name("用物品时也疾跑")
        .description("吃东西/拉弓/格挡时也保持疾跑。")
        .defaultValue(false)
        .build();

    public final Setting<Boolean> ignoreHunger = new BoolSetting.Builder()
        .name("无视饥饿")
        .description("饱食度不足（原版会禁止疾跑）时也强制疾跑。")
        .defaultValue(true)
        .build();

    /** 原疾跑键的状态，模块关掉时恢复 */
    private boolean prevKeyDown;

    public ForceSprint() {
        super(Sanr.SANR, "强制疾跑", "保持一直疾跑，越过原版的打断条件。");

        this.sgMain = this.settings.getDefaultGroup();
        this.sgMain.add((Setting)this.onlyWhileMoving);
        this.sgMain.add((Setting)this.whileSneaking);
        this.sgMain.add((Setting)this.whileUsing);
        this.sgMain.add((Setting)this.ignoreHunger);
    }

    @Override
    public void onActivate() {
        this.prevKeyDown = mc.options != null && mc.options.keySprint.isDown();
    }

    @Override
    public void onDeactivate() {
        // 恢复疾跑键，别把按键状态留成「按住」
        if (mc.options != null) {
            mc.options.keySprint.setDown(this.prevKeyDown);
        }
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        LocalPlayer player = mc.player;
        if (player == null || !player.isAlive()) return;

        // 已经满足了就不用管，省点开销
        boolean ok = true;
        if (!this.whileSneaking.get() && player.isShiftKeyDown()) {
            ok = false;
        }
        if (ok && !this.whileUsing.get() && player.isUsingItem()) {
            ok = false;
        }
        if (ok && this.onlyWhileMoving.get() && !isMoving(player)) {
            ok = false;
        }

        if (!ok) {
            // 条件不满足时不动按键，交回原版逻辑
            return;
        }

        // 双保险：按住疾跑键 + 直接设疾跑状态
        if (mc.options != null) {
            mc.options.keySprint.setDown(true);
        }
        if (this.ignoreHunger.get() || player.getFoodData().getFoodLevel() > 6) {
            player.setSprinting(true);
        }
    }

    /** 玩家是否在移动（水平速度接近 0 视作没动） */
    private boolean isMoving(LocalPlayer player) {
        double dx = player.getX() - player.xOld;
        double dz = player.getZ() - player.zOld;
        return (dx * dx + dz * dz) > 1.0E-6;
    }
}
