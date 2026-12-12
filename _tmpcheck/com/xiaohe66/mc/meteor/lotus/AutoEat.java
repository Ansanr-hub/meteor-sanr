/*
 * 26.2 新增：自动进食
 */
package com.xiaohe66.mc.meteor.lotus;

import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.DoubleSetting;
import meteordevelopment.meteorclient.settings.ItemListSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.player.FindItemResult;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Items;

import java.util.List;

/**
 * 「自动进食」模块
 *
 * <p>从快捷栏或背包里按你指定的食物列表挑选食物，必要时先换到副手再食用。
 * 触发条件（可同时开启）：
 * <ul>
 *   <li>血量低于设定值</li>
 *   <li>饱食度低于设定值</li>
 * </ul>
 */
public class AutoEat extends Module {

    /** 上次成功进食的时刻（毫秒），避免每 tick 反复挥手 */
    private long lastEatMs = -1000L;

    /** 上次换副手的时刻（毫秒），避免每 tick 反复交换 */
    private long lastSwapMs = -1000L;

    /** 待交换的背包内下标；-1 表示没有待办 */
    private int pendingSwapSlot = -1;

    /**
     * 交换进度：0=待开始 1=已点来源槽 2=已点副手槽 3=收尾
     * 每 tick 只推进一步，等服务端的回应。
     */
    private int swapStep = 0;

    /** 上一步点击的槽位（容器下标） */
    private int swapFromContainer = -1;
    private int swapToContainer = -1;

    /** 每步之间至少间隔多久（毫秒），给服务端留出处理时间 */
    private long lastClickMs = -1000L;

    /** 我们自己打开的背包界面，交换完成后要关掉 */
    private net.minecraft.client.gui.screens.Screen openedScreen;

    /** 允许从背包（9-35 格）取食物换到副手 */
    public final Setting<Boolean> fromInventory = new BoolSetting.Builder()
        .name("从背包取")
        .description("食物在背包里时，自动打开背包换到副手（界面会闪一下）。关闭则只认快捷栏。")
        .defaultValue(true)
        .build();

    public final SettingGroup sgFood;
    public final SettingGroup sgTrigger;

    /** 参与自动进食的食物（快捷栏 + 背包都算） */
    public final Setting<List<Item>> foods = new ItemListSetting.Builder()
        .name("食物列表")
        .description("自动进食时优先选用的食物。可在快捷栏与背包里寻找。")
        .defaultValue(List.of(
            Items.BEETROOT_SOUP,
            Items.MUSHROOM_STEW,
            Items.RABBIT_STEW,
            Items.BEETROOT,
            Items.CARROT,
            Items.GOLDEN_CARROT,
            Items.POTATO,
            Items.BAKED_POTATO,
            Items.COOKIE,
            Items.BREAD,
            Items.MELON_SLICE,
            Items.APPLE,
            Items.GOLDEN_APPLE,
            Items.ENCHANTED_GOLDEN_APPLE,
            Items.BEEF,
            Items.COOKED_BEEF,
            Items.PORKCHOP,
            Items.COOKED_PORKCHOP,
            Items.CHICKEN,
            Items.COOKED_CHICKEN,
            Items.MUTTON,
            Items.COOKED_MUTTON,
            Items.RABBIT,
            Items.COOKED_RABBIT,
            Items.COD,
            Items.COOKED_COD,
            Items.SALMON,
            Items.COOKED_SALMON,
            Items.TROPICAL_FISH,
            Items.POTION))
        .build();

    /**
     * 放到副手食用（关闭则用主手）。
     *
     * <p><b>为什么默认关闭</b>：副手要走「容器点击」把食物挪过去，
     * 而 26.2 的容器点击<b>只有在背包等容器界面打开时才被服务端接受</b> ——
     * 不开界面时点击会被忽略，于是既不换手也不吃。
     * 主手走的是快捷栏换手（InvUtils.swap），任何时候都能用。
     */
    public final Setting<Boolean> useOffhand = new BoolSetting.Builder()
        .name("使用副手")
        .description("优先用副手吃。**注意：26.2 里自动换副手需要开着背包界面**，所以没打开背包时会自动改用主手。关闭则始终用主手。")
        .defaultValue(false)
        .build();

    /** 血量低于该值时进食 */
    public final Setting<Boolean> eatOnLowHealth = new BoolSetting.Builder()
        .name("低血量进食")
        .description("血量低于阈值时自动进食。")
        .defaultValue(true)
        .build();

    public final Setting<Double> healthThreshold = new DoubleSetting.Builder()
        .name("血量阈值")
        .description("血量（0-20）低于该值时进食。")
        .defaultValue(14.0)
        .min(0.0)
        .max(20.0)
        .build();

    /** 饱食度低于该值时进食 */
    public final Setting<Boolean> eatOnLowFood = new BoolSetting.Builder()
        .name("低饱食进食")
        .description("饱食度低于阈值时自动进食。")
        .defaultValue(true)
        .build();

    public final Setting<Double> foodThreshold = new DoubleSetting.Builder()
        .name("饱食度阈值")
        .description("饱食度（0-20）低于该值时进食。")
        .defaultValue(14.0)
        .min(0.0)
        .max(20.0)
        .build();

    public AutoEat() {
        super(Sanr.SANR, "自动进食", "血量或饱食度过低时，自动从快捷栏/背包挑食物吃。");

        // 26.2 的 SettingGroup 构造器不是 public，只能用默认组
        this.sgFood = this.settings.getDefaultGroup();
        this.sgTrigger = this.settings.getDefaultGroup();

        this.sgFood.add((Setting)this.foods);
        this.sgFood.add((Setting)this.useOffhand);
        this.sgFood.add((Setting)this.fromInventory);
        this.sgTrigger.add((Setting)this.eatOnLowHealth);
        this.sgTrigger.add((Setting)this.healthThreshold);
        this.sgTrigger.add((Setting)this.eatOnLowFood);
        this.sgTrigger.add((Setting)this.foodThreshold);
    }

    @Override
    public void onActivate() {
        // 启用时先把光标清空。MC 里光标上有物品时**任何交互都被禁用**，
        // 而光标状态会被存进存档 —— 一旦卡住，光重启游戏也解不开，
        // 除非在代码里主动清一次（ContainerInput.THROW）。
        clearCursor();
    }

    /** 清空鼠标指针上的物品，避免玩家被自己的光标锁死 */
    private void clearCursor() {
        try {
            LocalPlayer p = MeteorClient.mc.player;
            if (p == null) return;
            if (p.containerMenu.getCarried().isEmpty()) return;

            MeteorClient.mc.gameMode.handleContainerInput(
                p.containerMenu.containerId, 0, 0, ContainerInput.THROW, p);
        }
        catch (Throwable ignored) {
        }
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        LocalPlayer player = MeteorClient.mc.player;
        if (player == null || player.isSpectator() || !player.isAlive()) return;

        // 解卡兜底：光标上有物品时玩家无法进行任何交互（连手动吃东西都不行）
        clearCursor();

        // ---- 待办的「背包 -> 副手」交换：状态机，每个 tick 只点一下 ----
        if (this.pendingSwapSlot >= 0) {
            if (MeteorClient.mc.gui.screen() == null) {
                // 界面被关掉了（玩家自己按了 ESC），放弃
                this.pendingSwapSlot = -1;
                this.swapStep = 0;
                this.openedScreen = null;
            }
            else {
                stepSwap(player);
                return;
            }
        }

        // 关键：**已经在吃了就彻底退出**。
        // 吃东西需要持续按住 32 tick；每 250ms 重新调一次 useItem 会不断重启
        // 进食动画，玩家被卡在 isHandsBusy 状态 —— 这会禁用**所有**物品使用，
        // 手动吃东西也会一起失效。
        if (player.isUsingItem()) return;
        if (player.isHandsBusy()) return;
        if (!shouldEat(player)) return;

        // 吃完之前不再重复尝试：留出 2 秒让上一次进食完整走完
        long nowMs = System.currentTimeMillis();
        if (nowMs - this.lastEatMs < 2000L) return;

        List<Item> list = this.foods.get();
        if (list == null || list.isEmpty()) return;

        // 副手已经有合适的食物 → 直接吃
        if (InvUtils.testInOffHand(stack -> matches(stack, list))) {
            useAndSwing(player, InteractionHand.OFF_HAND);
            return;
        }

        // 否则从快捷栏 + 背包里找一个
        FindItemResult found = InvUtils.find((ItemStack stack) -> matches(stack, list));
        if (!found.found()) return;

        int slot = found.slot();

        // 26.2 的容器点击（handleContainerInput）**只有背包等容器界面打开时
        // 才被服务端接受**，关掉界面就完全无效 —— 所以「自动换到副手」这条路
        // 只能在开着背包时用。这里不做界面判断（26.2 也没有公开的当前界面 getter），
        // 改成：副手已经有食物就直接用副手吃；否则一律走主手，任何时候都能用。
        boolean offhandHasFood = InvUtils.testInOffHand(stack -> matches(stack, list));

        if (this.useOffhand.get() && offhandHasFood) {
            useAndSwing(player, InteractionHand.OFF_HAND);
            return;
        }

        if (this.useOffhand.get() && !offhandHasFood) {
            // 副手还没有食物
            if (slot > 8) {
                // 食物在背包里：InvUtils.swap 换不了手，需要开背包做容器点击
                if (this.fromInventory.get() && MeteorClient.mc.gui.screen() == null) {
                    openOwnScreen(player);
                    this.pendingSwapSlot = slot;
                    this.swapStep = 0;
                    this.swapFromContainer = -1;
                    this.swapToContainer = -1;
                    return;
                }
                if (MeteorClient.mc.gui.screen() != null) {
                    // 界面已经开着（玩家自己开的），直接换
                    if (clickToOffhand(player, slot)) return;
                }
                // 否则退回主手 / 提示
                this.warnNoHotbar();
                return;
            }

            // 食物在快捷栏：直接换到主手吃（任何时候都可用）
            eatFromMainHand(player, slot);
            return;
        }

        // 不用副手
        eatFromMainHand(player, slot);
    }

    /** 达到任一进食条件即返回 true */
    private boolean shouldEat(LocalPlayer player) {
        boolean hit = false;

        if (this.eatOnLowHealth.get()) {
            hit = player.getHealth() < this.healthThreshold.get();
        }

        if (!hit && this.eatOnLowFood.get()) {
            hit = player.getFoodData().getFoodLevel() < this.foodThreshold.get();
        }

        return hit;
    }

    private boolean matches(ItemStack stack, List<Item> list) {
        if (stack == null || stack.isEmpty()) return false;
        return list.contains(stack.getItem());
    }

    /**
     * 把背包内下标 {@code invSlot} 的食物挪到副手。
     *
     * <p>26.2 里 {@code handleContainerInput} 用的是**容器下标**，
     * 而 {@code FindItemResult.slot()} 给的是**背包内下标**，两者不是一回事。
     * 这里不写死任何数字，直接从当前打开的容器里反查，避免版本差异。
     */
    /**
     * 交换状态机：每 tick 只发一次点击，给服务端留出处理时间。
     *
     * <p>三步：
     * <ol>
     *   <li>点来源槽 -> 光标 = 食物</li>
     *   <li>点副手槽 -> 交换：副手 = 食物，光标 = 旧副手物品</li>
     *   <li>再点来源槽 -> 旧副手物品放回来源槽，光标清空</li>
     * </ol>
     */
    private void stepSwap(LocalPlayer player) {
        long now = System.currentTimeMillis();
        if (now - this.lastClickMs < 120L) return;   // 每步至少间隔 120ms
        this.lastClickMs = now;

        if (this.swapFromContainer < 0 || this.swapToContainer < 0) {
            // 第一次：解析出两个容器下标
            this.swapFromContainer = toContainerSlot(player, this.pendingSwapSlot);
            this.swapToContainer = offhandContainerSlot(player);
            if (this.swapFromContainer < 0 || this.swapToContainer < 0) {
                this.abortSwap();
                return;
            }
        }

        try {
            MeteorClient.mc.gameMode.handleContainerInput(
                player.containerMenu.containerId,
                this.swapStep == 1 ? this.swapToContainer : this.swapFromContainer,
                0, ContainerInput.PICKUP, player);

            this.swapStep++;

            if (this.swapStep >= 4) {
                // 三下点完，确认光标已清空
                if (!player.containerMenu.getCarried().isEmpty()) {
                    this.swapStep = 1;   // 还有残留，再来一轮
                    return;
                }
                this.abortSwap();
            }
        }
        catch (Throwable t) {
            this.abortSwap();
        }
    }

    private void abortSwap() {
        this.pendingSwapSlot = -1;
        this.swapStep = 0;
        this.swapFromContainer = -1;
        this.swapToContainer = -1;
        closeOwnScreen();

        // 换完手就直接吃
        LocalPlayer p = MeteorClient.mc.player;
        if (p != null && this.useOffhand.get()
            && InvUtils.testInOffHand(st -> matches(st, this.foods.get()))) {
            useAndSwing(p, InteractionHand.OFF_HAND);
        }
    }

    @SuppressWarnings("unused")
    private boolean clickToOffhand(LocalPlayer player, int invSlot) {
        // 换手有独立冷却：两次交换之间至少间隔 600ms，
        // 否则每个 tick 都会把食物在两个槽位之间来回倒，手一直挥
        long now = System.currentTimeMillis();
        if (now - this.lastSwapMs < 600L) return true;
        this.lastSwapMs = now;

        try {
            int containerId = player.containerMenu.containerId;
            int from = toContainerSlot(player, invSlot);
            int to = offhandContainerSlot(player);

            if (from < 0 || to < 0 || from == to) return false;

            // ---- 必须点三次，否则会把旧副手物品留在鼠标指针上 ----
            // MC 的规则：光标上有物品时**任何交互都被禁用**（连手动吃东西都不行）。
            // 只点两次的话，第二次是「交换」，结果旧副手物品会留在光标上，
            // 于是玩家之后什么都干不了。
            //   1) 点来源槽  -> 光标 = 食物
            //   2) 点副手槽  -> 交换：副手 = 食物，光标 = 旧副手物品
            //   3) 再点来源槽 -> 来源槽 = 旧副手物品，光标清空
            MeteorClient.mc.gameMode.handleContainerInput(
                containerId, from, 0, ContainerInput.PICKUP, player);
            MeteorClient.mc.gameMode.handleContainerInput(
                containerId, to, 0, ContainerInput.PICKUP, player);

            // 第三下要等前两下被服务端处理，否则可能点空
            try {
                Thread.sleep(30L);
            }
            catch (InterruptedException ignored) {
            }

            if (!player.containerMenu.getCarried().isEmpty()) {
                MeteorClient.mc.gameMode.handleContainerInput(
                    containerId, from, 0, ContainerInput.PICKUP, player);
            }
            return true;
        }
        catch (Throwable t) {
            return false;
        }
    }

    /** 背包内下标 -> 当前容器里的下标；-1 表示找不到 */
    private int toContainerSlot(LocalPlayer player, int invSlot) {
        for (Slot slot : player.containerMenu.slots) {
            if (slot.container == player.getInventory() && slot.getContainerSlot() == invSlot) {
                return slot.index;
            }
        }
        return -1;
    }

    /** 副手在当前容器里的下标；-1 表示当前容器没有副手 */
    private int offhandContainerSlot(LocalPlayer player) {
        for (Slot slot : player.containerMenu.slots) {
            if (slot.container == player.getInventory()
                && slot.getContainerSlot() == Inventory.SLOT_OFFHAND) {
                return slot.index;
            }
        }
        return -1;
    }

    /**
     * 换到主手再吃。
     *
     * <p>{@code InvUtils.swap} 只认 0-8 的快捷栏 —— 食物在背包里（9-35）时它直接返回 false，
     * 换不了手。之前这里兜底去「用副手吃」，而副手往往是空的，结果什么都没发生，
     * 表现为「只有开着背包才能吃」。
     */
    private void eatFromMainHand(LocalPlayer player, int slot) {
        if (slot < 0 || slot > 8) {
            // 食物不在快捷栏：InvUtils.swap 换不了手。
            // 这种情况下只能靠打开背包时的容器点击，��里直接放弃（不做无效尝试）。
            this.warnNoHotbar();
            return;
        }

        InvUtils.swap(slot, false);
        useAndSwing(player, InteractionHand.MAIN_HAND);
    }

    /** 自动打开背包界面（为了做容器点击） */
    private void openOwnScreen(LocalPlayer player) {
        try {
            this.openedScreen = new InventoryScreen(player);
            MeteorClient.mc.setScreenAndShow(this.openedScreen);
        }
        catch (Throwable ignored) {
            this.openedScreen = null;
        }
    }

    /** 关掉我们自己打开的那个界面 */
    private void closeOwnScreen() {
        if (this.openedScreen == null) return;
        try {
            if (MeteorClient.mc.gui.screen() == this.openedScreen) {
                MeteorClient.mc.setScreenAndShow(null);
            }
        }
        catch (Throwable ignored) {
        }
        this.openedScreen = null;
    }

    private long lastWarnMs = -10000L;

    /** 提示：食物需要放在快捷栏里 */
    private void warnNoHotbar() {
        long now = System.currentTimeMillis();
        if (now - this.lastWarnMs < 5000L) return;
        this.lastWarnMs = now;
        this.info("自动进食：关掉「从背包取」时，食物需放在快捷栏前 9 格。");
    }

    /** 用指定手吃东西；只有服务端确认消耗动作时才挥手 */
    private void useAndSwing(LocalPlayer player, InteractionHand hand) {
        if (player.isUsingItem() || player.isHandsBusy()) return;

        // 手不能是空的（放进去的都是食物列表里的东西，不必再单独判定）
        ItemStack held = (hand == InteractionHand.OFF_HAND)
            ? player.getOffhandItem()
            : player.getMainHandItem();
        if (held == null || held.isEmpty()) return;

        try {
            if (MeteorClient.mc.gameMode.useItem(player, hand).consumesAction()) {
                // **不要**再调 player.swing()。
                // 吃东西时 MC 自己会播进食动画；额外挥一次手在视觉上
                // 就像「点了一下左键」，而且会被服务端当成攻击动作。
                // 记录为「已尝试」，2 秒内不再重复触发，让这次进食能走完。
                this.lastEatMs = System.currentTimeMillis();
            }
        }
        catch (Throwable ignored) {
        }
    }


}
