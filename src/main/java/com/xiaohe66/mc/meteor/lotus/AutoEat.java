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
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Items;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.inventory.ShulkerBoxMenu;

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

    /** 取出的食物来自潜影盒第几个槽（0..26），用于原样放回 */
    private int shulkerFoodSlot = -1;
    /** 取出的食物种类 */
    private net.minecraft.world.item.Item takenItem = null;
    /** 待放回（吃完了，准备还回去） */
    private boolean returnPending = false;

    /** 吃完把食物放回潜影盒原来的格子 */
    public final Setting<Boolean> returnToShulker = new BoolSetting.Builder()
        .name("吃完放回原位")
        .description("从潜影盒第几行第几列拿的，吃完就放回那一格（会再开一次盒子，界面闪一下）。")
        .defaultValue(false)
        .build();

    /** 收回背包：0=空闲 1=等界面 2=点副手 3=点背包空格 4=收尾 */
    private int stowStep = 0;
    private int stowTargetSlot = -1;
    private long stowStepMs = -1000L;

    /** 吃完后要把副手食物收回快捷栏 */
    private boolean pendingStow = false;

    /** 吃完把食物收回快捷栏（副手腾给盾/图腾） */
    public final Setting<Boolean> stowOffhand = new BoolSetting.Builder()
        .name("吃完收回快捷栏")
        .description("用副手吃完后，把剩下的食物换回一个空的快捷栏格子，副手腾出来。")
        .defaultValue(true)
        .build();

    /** 自动进食是否正在操作副手（给补图腾让路） */
    public static volatile boolean OFFHAND_BUSY = false;

    /** 已发出「交换副手」包，等下一 tick 再吃 */
    private boolean pendingOffhandEat = false;
    private long pendingOffhandMs = 0L;

    /** 无感换手：用快捷栏选中 + SWAP_ITEM_WITH_OFFHAND（等同按 F），不打开任何界面 */
    public final Setting<Boolean> silentSwap = new BoolSetting.Builder()
        .name("无感换副手")
        .description("食物在快捷栏时，直接发交换副手的包（等同按 F 键），不弹任何界面。")
        .defaultValue(true)
        .build();

    // ---------------- 潜影盒取食状态机 ----------------
    /** 0=空闲 1=等界面 2=抓物品 3=点潜影盒 4=等开盒 5=取食物 6=收尾 */
    private int shulkerStep = 0;
    /** 潜影盒在玩家背包里的下标 */
    private int shulkerInvSlot = -1;
    /** 被临时抓到光标上的物品所在背包下标 */
    private int shulkerGrabSlot = -1;
    private long shulkerStepMs = -1000L;
    private long shulkerStartMs = 0L;
    /** 连续失败次数（>=3 就本局不再尝试，防抖） */
    private int shulkerFails = 0;

    /** 从潜影盒取食（需要 QuickShulker） */
    public final Setting<Boolean> fromShulker = new BoolSetting.Builder()
        .name("从潜影盒取")
        .description("背包里的潜影盒装着食物时，自动开盒取出再吃。需要装 QuickShulker（开盒瞬间界面会闪一下）。")
        .defaultValue(false)
        .build();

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
        this.sgFood.add((Setting)this.silentSwap);
        this.sgFood.add((Setting)this.returnToShulker);
        this.sgFood.add((Setting)this.stowOffhand);
        this.sgFood.add((Setting)this.fromShulker);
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

        // ---- 潜影盒取食：状态机，每个 tick 只推进一步 ----
        if (this.shulkerStep > 0) {
            stepShulkerExtract(player);
            return;
        }

        // ---- 吃完后：把剩下的食物放回潜影盒原来那一格 ----
        if (this.returnPending && !player.isUsingItem() && !shouldEat(player)) {
            if (startShulkerReturn(player)) return;
        }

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

        // ★ 冲突保护：补图腾正在换图腾 → 本 tick 不动
        if (AutoRefillTotem.TOTEM_BUSY) {
            OFFHAND_BUSY = false;
            return;
        }
        // 本模块是否正在占用副手（换手 / 等吃 / 收回 / 潜影盒流程）
        OFFHAND_BUSY = this.pendingOffhandEat || this.pendingStow
            || this.stowStep > 0 || this.shulkerStep > 0;

        // ---- 收回背包：状态机 ----
        if (this.stowStep > 0) {
            stepStowToBackpack(player);
            return;
        }

        // ---- 吃完了：把副手剩下的食物收回快捷栏（副手腾给盾/图腾） ----
        if (this.pendingStow && !player.isUsingItem() && !player.isHandsBusy()) {
            if (stowOffhandFood(player)) return;
        }

        // ---- 上一 tick 发了「交换副手」，这里看副手是否到位并开吃 ----
        if (this.pendingOffhandEat) {
            if (InvUtils.testInOffHand(st2 -> matches(st2, this.foods.get()))) {
                this.pendingOffhandEat = false;
                useAndSwing(player, InteractionHand.OFF_HAND);
                return;
            }
            if (System.currentTimeMillis() - this.pendingOffhandMs > 1200L) {
                this.pendingOffhandEat = false;   // 超时放弃，别卡住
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
        if (!found.found()) {
            // 背包/快捷栏都没有 -> 试试潜影盒
            if (this.fromShulker.get() && this.shulkerFails < 3) {
                if (startShulkerExtract(player)) return;
            }
            return;
        }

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

            // 食物在快捷栏 → 无感换到副手（发 SWAP_ITEM_WITH_OFFHAND，等同按 F）
            if (this.silentSwap.get()) {
                silentSwapToOffhand(player, slot);
                return;
            }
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

    // ================= 潜影盒取食 =================

    /** 找背包里第一个「装着可吃食物」的潜影盒；返回背包下标，找不到 -1 */
    private int findShulkerWithFood(LocalPlayer player) {
        Inventory inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack st = inv.getItem(i);
            if (st == null || st.isEmpty()) continue;
            if (!(st.getItem() instanceof BlockItem bi)) continue;
            if (!(bi.getBlock() instanceof ShulkerBoxBlock)) continue;
            ItemContainerContents cc = st.get(DataComponents.CONTAINER);
            if (cc == null) continue;
            List<Item> list = this.foods.get();
            for (ItemStack inner : cc.nonEmptyItemCopyStream().toList()) {
                if (matches(inner, list)) return i;
            }
        }
        return -1;
    }

    /** 开始「开盒取食」。返回 true = 已接手指令，调用方本 tick 直接 return */
    private boolean startShulkerExtract(LocalPlayer player) {
        if (MeteorClient.mc.gui.screen() != null) return false;   // 只在纯 HUD 时自己开界面
        int idx = findShulkerWithFood(player);
        if (idx < 0) return false;

        this.shulkerInvSlot = idx;
        this.shulkerGrabSlot = -1;
        this.shulkerStep = 1;
        this.shulkerStepMs = System.currentTimeMillis();
        this.shulkerStartMs = this.shulkerStepMs;
        openOwnScreen(player);
        return true;
    }

    /** 收尾：把状态清干净 */
    /** 开始「放回原位」流程 */
    private boolean startShulkerReturn(LocalPlayer player) {
        if (MeteorClient.mc.gui.screen() != null) return false;
        if (this.shulkerInvSlot < 0 || this.shulkerFoodSlot < 0 || this.takenItem == null) {
            this.returnPending = false;
            return false;
        }
        this.shulkerStep = 7;
        this.shulkerStepMs = System.currentTimeMillis();
        this.shulkerStartMs = this.shulkerStepMs;
        this.shulkerGrabSlot = -1;
        openOwnScreen(player);
        return true;
    }

    /**
     * 把副手的食物收回快捷栏：找个空格 -> 选中 -> 发 SWAP_ITEM_WITH_OFFHAND。
     * 仍然是「按 F 键」的原版操作，不开界面。找不到空格就把食物留在副手。
     */
    private boolean stowOffhandFood(LocalPlayer player) {
        this.pendingStow = false;

        ItemStack off = player.getOffhandItem();
        if (off == null || off.isEmpty()) return false;
        List<Item> list = this.foods.get();
        if (!matches(off, list)) return false;

        // 找一个空的快捷栏格子（0-8）
        int empty = -1;
        for (int i = 0; i < 9; i++) {
            ItemStack st = player.getInventory().getItem(i);
            if (st == null || st.isEmpty()) { empty = i; break; }
        }
        if (empty < 0) {
            // 快捷栏满了 -> 优先「服务端直改」（房主，零界面）；不行才退回开界面
            if (stowViaServer(player)) return true;
            return startStowToBackpack(player);
        }

        long now = System.currentTimeMillis();
        if (now - this.lastSwapMs < 400L) return false;
        this.lastSwapMs = now;

        try {
            InvUtils.swap(empty, false);
            player.connection.send(new ServerboundPlayerActionPacket(
                ServerboundPlayerActionPacket.Action.SWAP_ITEM_WITH_OFFHAND,
                BlockPos.ZERO, Direction.DOWN));
            return true;
        }
        catch (Throwable ignored) {
            return false;
        }
    }

    /**
     * 服务端直改：把副手物品塞进背包空格（单机 / LAN 房主）。
     * 完全不经过容器界面 —— 服务端直接改 ServerPlayer 的背包并广播同步。
     */
    private boolean stowViaServer(LocalPlayer player) {
        net.minecraft.server.MinecraftServer server = MeteorClient.mc.getSingleplayerServer();
        if (server == null) return false;

        try {
            java.util.UUID uuid = player.getUUID();
            server.execute(() -> {
                try {
                    ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                    if (sp == null) return;
                    Inventory inv = sp.getInventory();
                    ItemStack off = inv.getItem(Inventory.SLOT_OFFHAND);
                    if (off == null || off.isEmpty()) return;

                    // 背包 9-35 找空格
                    int target = -1;
                    for (int i = 9; i < 36; i++) {
                        ItemStack st = inv.getItem(i);
                        if (st == null || st.isEmpty()) { target = i; break; }
                    }
                    if (target < 0) return;

                    ItemStack moved = off.copy();
                    inv.setItem(target, moved);
                    inv.setItem(Inventory.SLOT_OFFHAND, ItemStack.EMPTY);
                    sp.containerMenu.broadcastChanges();   // 同步给客户端，界面不动
                }
                catch (Throwable ignored) {
                }
            });
            return true;
        }
        catch (Throwable t) {
            return false;
        }
    }

    /** 快捷栏没空格时：把副手食物收回背包（会开一次背包界面） */
    private boolean startStowToBackpack(LocalPlayer player) {
        if (MeteorClient.mc.gui.screen() != null) return false;

        int empty = -1;
        for (int i = 9; i < 36; i++) {
            ItemStack st = player.getInventory().getItem(i);
            if (st == null || st.isEmpty()) { empty = i; break; }
        }
        if (empty < 0) return false;   // 背包也满了：留在副手

        this.stowTargetSlot = empty;
        this.stowStep = 1;
        this.stowStepMs = System.currentTimeMillis();
        openOwnScreen(player);
        return true;
    }

    private void stepStowToBackpack(LocalPlayer player) {
        long now = System.currentTimeMillis();
        if (now - this.stowStepMs < 200L) return;
        this.stowStepMs = now;

        if (MeteorClient.mc.gui.screen() == null) { this.stowStep = 0; return; }

        try {
            switch (this.stowStep) {
                case 1: {
                    int cs = toContainerSlot(player, Inventory.SLOT_OFFHAND);
                    if (cs < 0) { this.stowStep = 0; closeOwnScreen(); return; }
                    MeteorClient.mc.gameMode.handleContainerInput(
                        player.containerMenu.containerId, cs, 0, ContainerInput.PICKUP, player);
                    this.stowStep = 2;
                    break;
                }
                case 2: {
                    int cs = toContainerSlot(player, this.stowTargetSlot);
                    if (cs < 0 || player.containerMenu.getCarried().isEmpty()) {
                        // 放不进去就把光标物品塞回副手
                        cs = toContainerSlot(player, Inventory.SLOT_OFFHAND);
                        if (cs >= 0 && !player.containerMenu.getCarried().isEmpty()) {
                            MeteorClient.mc.gameMode.handleContainerInput(
                                player.containerMenu.containerId, cs, 0, ContainerInput.PICKUP, player);
                        }
                        this.stowStep = 0;
                        closeOwnScreen();
                        return;
                    }
                    MeteorClient.mc.gameMode.handleContainerInput(
                        player.containerMenu.containerId, cs, 0, ContainerInput.PICKUP, player);
                    this.stowStep = 3;
                    break;
                }
                default: {
                    this.stowStep = 0;
                    this.stowTargetSlot = -1;
                    closeOwnScreen();
                    break;
                }
            }
        }
        catch (Throwable t) {
            this.stowStep = 0;
            closeOwnScreen();
        }
    }

    private void resetShulker(boolean fail) {
        if (fail) this.shulkerFails++;
        this.shulkerStep = 0;
        this.shulkerStartMs = 0L;
        this.shulkerInvSlot = -1;
        this.shulkerGrabSlot = -1;
        this.shulkerStepMs = -1000L;
    }

    /** 光标上有东西就放回原槽（避免玩家被光标锁死） */
    private void restoreCursor(LocalPlayer player, int grabSlot) {
        try {
            if (player.containerMenu.getCarried().isEmpty()) return;
            int cs = toContainerSlot(player, grabSlot);
            if (cs >= 0) {
                MeteorClient.mc.gameMode.handleContainerInput(
                    player.containerMenu.containerId, cs, 0, ContainerInput.PICKUP, player);
            }
        }
        catch (Throwable ignored) {
        }
    }

    /**
     * 潜影盒取食状态机。每步至少间隔 200ms，给服务端留处理时间。
     *
     * <p>安全阀：任何一步发现状态不对（界面被关、光标没抓起来、盒子没打开），
     * 都会把光标物品放回原位并放弃，**绝不留半截状态**。
     */
    private void stepShulkerExtract(LocalPlayer player) {
        long now = System.currentTimeMillis();
        if (now - this.shulkerStepMs < 200L) return;
        this.shulkerStepMs = now;

        // ★ 看门狗：整条流程卡住超过 8 秒 → 强制收尾（否则 OFFHAND_BUSY 永久为 true，
        //   补图腾会被永久挡住）
        if (this.shulkerStartMs > 0 && now - this.shulkerStartMs > 8000L) {
            this.shulkerStartMs = 0L;
            restoreCursor(player, this.shulkerGrabSlot);
            resetShulker(true);
            closeOwnScreen();
            System.out.println("[sanr 冲突] AutoEat 潜影盒流程超时，已强制复位");
            return;
        }

        // 界面没了（玩家按 ESC / 我们没打开）→ 放弃
        if (MeteorClient.mc.gui.screen() == null) {
            if (this.shulkerGrabSlot >= 0) restoreCursor(player, this.shulkerGrabSlot);
            resetShulker(true);
            return;
        }

        try {
            switch (this.shulkerStep) {
                case 1: {
                    // 抓一个非潜影盒、非副手的物品到光标
                    int grab = -1;
                    Inventory inv = player.getInventory();
                    for (int i = 0; i < 36; i++) {
                        if (i == this.shulkerInvSlot) continue;
                        if (i == Inventory.SLOT_OFFHAND) continue;
                        ItemStack st = inv.getItem(i);
                        if (st != null && !st.isEmpty()) { grab = i; break; }
                    }
                    if (grab < 0) { resetShulker(true); closeOwnScreen(); return; }

                    int cs = toContainerSlot(player, grab);
                    if (cs < 0) { resetShulker(true); closeOwnScreen(); return; }

                    MeteorClient.mc.gameMode.handleContainerInput(
                        player.containerMenu.containerId, cs, 0, ContainerInput.PICKUP, player);
                    this.shulkerGrabSlot = grab;
                    this.shulkerStep = 2;
                    break;
                }
                case 2: {
                    // 光标必须真的有东西
                    if (player.containerMenu.getCarried().isEmpty()) {
                        resetShulker(true); closeOwnScreen(); return;
                    }
                    int box = toContainerSlot(player, this.shulkerInvSlot);
                    if (box < 0) {
                        restoreCursor(player, this.shulkerGrabSlot);
                        resetShulker(true); closeOwnScreen(); return;
                    }
                    // 把光标物品「点」到潜影盒上 —— QuickShulker 在这里介入开盒
                    MeteorClient.mc.gameMode.handleContainerInput(
                        player.containerMenu.containerId, box, 1, ContainerInput.PICKUP, player);
                    this.shulkerStep = 3;
                    break;
                }
                case 3: {
                    // 等服务端把 containerMenu 换成潜影盒菜单
                    if (player.containerMenu instanceof ShulkerBoxMenu) {
                        this.shulkerStep = 4;
                    }
                    else if (now - this.shulkerStepMs > 600L) {
                        // 没开成（八成没装 QuickShulker）→ 把东西放回去
                        restoreCursor(player, this.shulkerGrabSlot);
                        resetShulker(true);
                        closeOwnScreen();
                        this.info("自动进食：开潜影盒失败，需要安装 QuickShulker。");
                    }
                    else {
                        this.shulkerStepMs = now;   // 继续等
                    }
                    break;
                }
                case 4: {
                    // 在盒子容器里找食物，shift 取出到背包
                    int foodSlot = -1;
                    net.minecraft.world.item.Item tookItem = null;
                    for (Slot slot : player.containerMenu.slots) {
                        if (slot.container == player.getInventory()) continue;
                        ItemStack st = slot.getItem();
                        if (matches(st, this.foods.get())) {
                            foodSlot = slot.index;
                            tookItem = st.getItem();
                            break;
                        }
                    }
                    if (foodSlot < 0) {
                        resetShulker(true);
                        closeOwnScreen();
                        return;
                    }
                    // ★ 记住「第几行第几列」：拿的是哪个槽，吃完原样放回去
                    this.shulkerFoodSlot = foodSlot;
                    this.takenItem = tookItem;
                    MeteorClient.mc.gameMode.handleContainerInput(
                        player.containerMenu.containerId, foodSlot, 0,
                        ContainerInput.QUICK_MOVE, player);
                    this.shulkerStep = 5;
                    break;
                }
                case 5: {
                    // 关盒子界面，回到 HUD
                    player.closeContainer();
                    MeteorClient.mc.setScreenAndShow(null);
                    this.shulkerStep = 6;
                    break;
                }
                default: {
                    // 取完了：如果勾了「吃完放回原位」，记下待还
                    boolean wantReturn = this.returnToShulker.get()
                        && this.takenItem != null && this.shulkerFoodSlot >= 0;
                    int keepBox = this.shulkerInvSlot;
                    resetShulker(false);
                    this.openedScreen = null;
                    if (wantReturn) {
                        this.returnPending = true;
                        this.shulkerInvSlot = keepBox;   // 还的时候还要用
                    }
                    break;
                }
                // ---------------- 放回流程（7~11） ----------------
                case 7: {
                    // 把食物抓到光标上（优先副手，其次背包）
                    int src = -1;
                    if (this.takenItem != null
                        && player.getOffhandItem().getItem() == this.takenItem) {
                        src = Inventory.SLOT_OFFHAND;
                    }
                    else {
                        for (int i = 0; i < 36; i++) {
                            ItemStack st = player.getInventory().getItem(i);
                            if (st != null && !st.isEmpty() && st.getItem() == this.takenItem) {
                                src = i;
                                break;
                            }
                        }
                    }
                    if (src < 0) {   // 找不到了（可能被吃光/丢掉了）→ 放弃
                        this.returnPending = false;
                        resetShulker(true);
                        closeOwnScreen();
                        return;
                    }
                    int cs = toContainerSlot(player, src);
                    if (cs < 0) {
                        this.returnPending = false;
                        resetShulker(true);
                        closeOwnScreen();
                        return;
                    }
                    MeteorClient.mc.gameMode.handleContainerInput(
                        player.containerMenu.containerId, cs, 0, ContainerInput.PICKUP, player);
                    this.shulkerGrabSlot = src;
                    this.shulkerStep = 8;
                    break;
                }
                case 8: {
                    if (player.containerMenu.getCarried().isEmpty()) {
                        this.returnPending = false;
                        resetShulker(true);
                        closeOwnScreen();
                        return;
                    }
                    int box = toContainerSlot(player, this.shulkerInvSlot);
                    if (box < 0) {
                        restoreCursor(player, this.shulkerGrabSlot);
                        this.returnPending = false;
                        resetShulker(true);
                        closeOwnScreen();
                        return;
                    }
                    MeteorClient.mc.gameMode.handleContainerInput(
                        player.containerMenu.containerId, box, 1, ContainerInput.PICKUP, player);
                    this.shulkerStep = 9;
                    break;
                }
                case 9: {
                    if (player.containerMenu instanceof ShulkerBoxMenu) {
                        this.shulkerStep = 10;
                    }
                    break;
                }
                case 10: {
                    // 放回第几行第几列那一格
                    if (this.shulkerFoodSlot < 0
                        || this.shulkerFoodSlot >= player.containerMenu.slots.size()) {
                        restoreCursor(player, this.shulkerGrabSlot);
                        this.returnPending = false;
                        resetShulker(true);
                        closeOwnScreen();
                        return;
                    }
                    MeteorClient.mc.gameMode.handleContainerInput(
                        player.containerMenu.containerId, this.shulkerFoodSlot, 0,
                        ContainerInput.PICKUP, player);
                    this.shulkerStep = 11;
                    break;
                }
                case 11: {
                    player.closeContainer();
                    MeteorClient.mc.setScreenAndShow(null);
                    this.returnPending = false;
                    this.shulkerFoodSlot = -1;
                    this.takenItem = null;
                    resetShulker(false);
                    this.openedScreen = null;
                    break;
                }
            }
        }
        catch (Throwable t) {
            restoreCursor(player, this.shulkerGrabSlot);
            resetShulker(true);
            closeOwnScreen();
        }
    }

    /**
     * 无感换副手：选中快捷栏槽 -> 发 SWAP_ITEM_WITH_OFFHAND。
     * 等价于玩家按 F 键，服务端当正常操作处理，**不打开任何界面**。
     */
    private void silentSwapToOffhand(LocalPlayer player, int hotbarSlot) {
        long now = System.currentTimeMillis();
        if (now - this.lastSwapMs < 400L) return;   // 防抖：两次交换至少间隔 400ms
        this.lastSwapMs = now;

        try {
            InvUtils.swap(hotbarSlot, false);
        }
        catch (Throwable ignored) {
        }
        try {
            player.connection.send(new ServerboundPlayerActionPacket(
                ServerboundPlayerActionPacket.Action.SWAP_ITEM_WITH_OFFHAND,
                BlockPos.ZERO, Direction.DOWN));
            this.pendingOffhandEat = true;
            this.pendingOffhandMs = now;
        }
        catch (Throwable ignored) {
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
                if (hand == InteractionHand.OFF_HAND && this.stowOffhand.get()) {
                    this.pendingStow = true;   // 吃完把副手食物收回快捷栏
                }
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
