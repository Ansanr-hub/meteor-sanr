/*
 * sanr：取消飞行惯性
 */
package com.xiaohe66.mc.meteor.lotus;

import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.systems.modules.movement.Flight;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/**
 * 「取消飞行惯性」—— 创造/旁观/彗星飞行时，松手即停。
 *
 * <p>原版飞行（{@code Abilities.flying}）在 {@code travel()} 里带 0.91 的摩擦，
 * 松开 WASD 后还会滑一段。本模块在每 tick 结束后把水平速度清零，
 * 做到「即松即停」。
 *
 * <p>为什么放在 {@code TickEvent.Post}：彗星（Meteor）的 Flight 模块在 Pre 阶段
 * 写速度，Post 阶段清零才能压住它。
 */
public class NoFlightInertia extends Module {

    public final SettingGroup sgMain = this.settings.getDefaultGroup();

    /** 垂直方向也停（默认关：垂直惯性小，关掉可以保留下落手感） */
    public final Setting<Boolean> stopVertical = new BoolSetting.Builder()
        .name("垂直也停")
        .description("打开后连上下方向的惯性也清零（近似悬停）。")
        .defaultValue(false)
        .build();

    /** 只在彗星 Flight 开启时生效 */
    public final Setting<Boolean> includeMeteorFlight = new BoolSetting.Builder()
        .name("包含彗星飞行")
        .description("彗星（Meteor）的 Flight 模块开着时也取消惯性。")
        .defaultValue(true)
        .build();

    /** 飞行时自动切甲：只把鞘翅换成胸甲，绝不换回鞘翅 */
    public final Setting<Boolean> autoChestplate = new BoolSetting.Builder()
        .name("自动切换胸甲")
        .description("飞行开启时，把胸甲槽的鞘翅换成背包里最好的胸甲；\n"
            + "★ 不再自动换回鞘翅（落地/关飞行都保持胸甲）。\n"
            + "★ 即使你手动换回鞘翅，只要还在飞行，700ms 后也会再换成胸甲。\n"
            + "★ 会模拟物品栏点击（合法操作，但个别反作弊服务器可能误判）。")
        .defaultValue(false)
        .build();

    public NoFlightInertia() {
        super(Sanr.SANR, "取消飞行惯性",
            "创造 / 旁观 / 彗星飞行时，松开方向键立即停住，不再滑行。");
        this.sgMain.add((Setting) this.stopVertical);
        this.sgMain.add((Setting) this.includeMeteorFlight);
        this.sgMain.add((Setting) this.autoChestplate);
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        LocalPlayer p = mc.player;
        if (p == null || !p.isAlive()) return;

        if (this.autoChestplate.get()) tickChestplateSwap(p);

        if (!isFlying(p)) return;
        if (hasMoveInput()) return;

        Vec3 d = p.getDeltaMovement();
        double y = this.stopVertical.get() ? 0.0 : d.y;
        // 只在真的有水平速度时写，避免每 tick 干扰
        if (Math.abs(d.x) > 1.0E-4 || Math.abs(d.z) > 1.0E-4) {
            p.setDeltaMovement(0.0, y, 0.0);
        }
        else if (this.stopVertical.get() && Math.abs(d.y) > 1.0E-4) {
            p.setDeltaMovement(0.0, 0.0, 0.0);
        }
    }

    // ---------------------------------------------------------------- 自动换胸甲

    private long lastChestSwap = 0L;

    /**
     * 只做单向切换：飞行中且胸甲槽是鞘翅 → 换成背包里最好的胸甲。
     *
     * <p>不再有「换回鞘翅」的分支；也不再依赖状态切换标志 —— 每 tick 都检查，
     * 所以玩家手动把鞘翅穿回去时，700ms 防抖一过就会自动再换成胸甲。
     * 飞行关闭 / 落地时什么都不做，保持当前胸甲。
     */
    private void tickChestplateSwap(LocalPlayer p) {
        if (System.currentTimeMillis() - this.lastChestSwap < 700) return;
        if (!isFlying(p)) return;                     // 创造 / 旁观 / 彗星飞行

        Inventory inv = p.getInventory();
        ItemStack chest = inv.getItem(38);            // 胸甲槽
        if (!chest.is(Items.ELYTRA)) return;          // 已经是胸甲（或空），不动

        int slot = findBestChestplate(inv);
        if (slot >= 0) swapWithChestSlot(slot);
    }

    /** 背包里找某个物品（0-35）；-1 = 没有 */
    private static int findItem(Inventory inv, net.minecraft.world.item.Item item) {
        for (int i = 0; i < 36; i++) {
            if (inv.getItem(i).is(item)) return i;
        }
        return -1;
    }

    /** 找最好的胸甲：下界合金 > 钻石 > 铁 > 金 > 锁链 > 皮革 */
    private static int findBestChestplate(Inventory inv) {
        int best = -1;
        int bestRank = -1;
        for (int i = 0; i < 36; i++) {
            int rank = chestRank(inv.getItem(i));
            if (rank > bestRank) {
                bestRank = rank;
                best = i;
            }
        }
        return best;
    }

    private static boolean isChestplate(ItemStack st) {
        return chestRank(st) > 0;
    }

    private static int chestRank(ItemStack st) {
        var it = st.getItem();
        if (it == Items.NETHERITE_CHESTPLATE) return 6;
        if (it == Items.DIAMOND_CHESTPLATE) return 5;
        if (it == Items.IRON_CHESTPLATE) return 4;
        if (it == Items.GOLDEN_CHESTPLATE) return 3;
        if (it == Items.CHAINMAIL_CHESTPLATE) return 2;
        if (it == Items.LEATHER_CHESTPLATE) return 1;
        return 0;
    }

    /** 背包槽 ↔ 胸甲槽（GUI 槽位 6）交换：三次 PICKUP 点击 */
    private void swapWithChestSlot(int invSlot) {
        var gm = mc.gameMode;
        if (gm == null) return;
        int guiSlot = invSlot < 9 ? 36 + invSlot : invSlot;   // 快捷栏 → 36-44
        gm.handleContainerInput(0, guiSlot, 0, ContainerInput.PICKUP, mc.player);
        gm.handleContainerInput(0, 6, 0, ContainerInput.PICKUP, mc.player);
        gm.handleContainerInput(0, guiSlot, 0, ContainerInput.PICKUP, mc.player);
        this.lastChestSwap = System.currentTimeMillis();
    }

    /** 是否处于「飞行」状态 */
    private boolean isFlying(LocalPlayer p) {
        if (p.isSpectator()) return true;
        if (p.getAbilities().flying) return true;

        if (this.includeMeteorFlight.get()) {
            try {
                Flight f = Modules.get().get(Flight.class);
                return f != null && f.isActive();
            }
            catch (Throwable ignored) {
            }
        }
        return false;
    }

    /** 有没有按方向键（含跳跃/潜行，用于垂直） */
    private boolean hasMoveInput() {
        if (mc.options == null) return true;
        return mc.options.keyUp.isDown()
            || mc.options.keyDown.isDown()
            || mc.options.keyLeft.isDown()
            || mc.options.keyRight.isDown()
            || mc.options.keyJump.isDown()
            || mc.options.keyShift.isDown();
    }
}
