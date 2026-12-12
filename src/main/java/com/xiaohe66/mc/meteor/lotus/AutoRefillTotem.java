/*
 * sanr：补图腾（副手自动补不死图腾）
 */
package com.xiaohe66.mc.meteor.lotus;

import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.lang.reflect.Method;

/**
 * 「补图腾」模块 —— 副手的图腾没了就自动补一个（全程无动画）
 *
 * <p>不死图腾放在副手才会自动生效；被消耗掉后副手会空出来，
 * 这个模块负责立刻从背包 / 潜影盒补一个回去。
 *
 * <p>逻辑与「烟花自动补货」共用同一套：
 * 容器点击搬运（不需要开界面）+ 潜影盒后台开箱（拦 {@code Gui.setScreen}）。
 */
public class AutoRefillTotem extends Module {

    /** 副手在玩家背包里的下标 */
    private static final int OFFHAND_INV = 40;

    // ---- 界面屏蔽状态：必须【模块自己一份】----
    //
    // ⚠️ 踩过的坑：原先和 AutoRefillFirework 共用 SUPPRESSING / SUPPRESS_UNTIL，
    //    而两个模块的 onTick 都会「按自己的状态」去清那两个字段 ——
    //    图腾刚把它置位，烟花模块在 IDLE 的 onTick 里立刻又清掉 → 屏蔽失效
    //    → 潜影盒界面「闪一下」。各管各的，mixin 那边取「或」。
    /** 补图腾是否正在操作副手（给 AutoEat 让路） */
    public static volatile boolean TOTEM_BUSY = false;
    /** 冲突日志限流 */
    private static long LAST_CONFLICT_MS = 0L;

    public static volatile boolean TOTEM_SUPPRESSING = false;
    public static volatile long TOTEM_SUPPRESS_UNTIL = 0;

    public final SettingGroup sgMain;
    public final SettingGroup sgShulker;

    public final Setting<Integer> totemDelay = new IntSetting.Builder()
        .name("检查间隔(刻)")
        .description("每隔多少刻检查一次副手。")
        .defaultValue(2)
        .min(1)
        .max(100)
        .sliderRange(1, 40)
        .build();

    public final Setting<Integer> totemClicks = new IntSetting.Builder()
        .name("每刻点击")
        .description("一 tick 最多发几个容器点击包。")
        .defaultValue(8)
        .min(1)
        .max(32)
        .sliderRange(1, 32)
        .build();

    public final Setting<Boolean> totemShulker = new BoolSetting.Builder()
        .name("从潜影盒补货")
        .description("背包没图腾时，从装图腾的潜影盒里取（靠 Quickshulker 开箱，全程无动画）。")
        .defaultValue(true)
        .build();

    public final Setting<Integer> totemTimeout = new IntSetting.Builder()
        .name("开箱超时(刻)")
        .description("开箱到取完最多允许多少刻，超时就关箱放弃。")
        .defaultValue(40)
        .min(5)
        .max(200)
        .sliderRange(5, 200)
        .visible(this.totemShulker::get)
        .build();

    public final Setting<Integer> totemCooldown = new IntSetting.Builder()
        .name("开箱冷却(刻)")
        .description("一次补货结束后至少等多少刻再试，避免反复开箱。")
        .defaultValue(40)
        .min(5)
        .max(400)
        .sliderRange(5, 200)
        .build();

    public final Setting<Boolean> totemDbg = new BoolSetting.Builder()
        .name("调试")
        .description("把每一步打到聊天栏。")
        .defaultValue(false)
        .build();

    // ---------------- 状态机 ----------------
    private static final int S_IDLE = 0;
    private static final int S_SHULKER_OPEN = 1;
    private static final int S_SHULKER_TAKE = 2;
    private static final int S_PICK = 3;
    private static final int S_PLACE = 4;
    private static final int S_RETURN = 5;

    private int state = S_IDLE;
    private int stateTicks;
    private int tickCounter;
    private int cooldown;
    private boolean weOpened = false;
    private int srcSlot = -1;
    private boolean srcIsContainer = false;

    private static boolean qsTried;
    private static Method qsCheckAndSend;
    private static Method qsGetInv;

    public AutoRefillTotem() {
        super(Sanr.SANR, "补图腾", "副手的图腾没了自动补一个，可从未开箱的潜影盒取。");

        this.sgMain = this.settings.getDefaultGroup();
        this.sgShulker = this.settings.getDefaultGroup();

        this.sgMain.add((Setting)this.totemDelay);
        this.sgMain.add((Setting)this.totemClicks);
        this.sgMain.add((Setting)this.totemCooldown);
        this.sgMain.add((Setting)this.totemDbg);
        this.sgShulker.add((Setting)this.totemShulker);
        this.sgShulker.add((Setting)this.totemTimeout);
    }

    @Override
    public void onActivate() {
        this.resetAll();
    }

    @Override
    public void onDeactivate() {
        this.abort();
    }

    private void resetAll() {
        this.state = S_IDLE;
        this.stateTicks = 0;
        this.tickCounter = 0;
        this.weOpened = false;
        this.srcSlot = -1;
        this.srcIsContainer = false;
        // ★ 只清自己的屏蔽字段（另一个模块的它自己会管）
        TOTEM_SUPPRESSING = false;
        TOTEM_SUPPRESS_UNTIL = 0;
    }

    private void abort() {
        try {
            LocalPlayer p = mc.player;
            if (p != null && p.containerMenu != null && p.containerMenu.containerId != 0) {
                p.closeContainer();
            }
        }
        catch (Throwable ignored) {
        }
        this.cooldown = this.totemCooldown.get();
        this.resetAll();
    }

    private void dbg(String fmt, Object... args) {
        if (!this.totemDbg.get()) return;
        // ★ 同时写进 latest.log —— 聊天栏刷得太快，排查冲突还是看文件方便
        try {
            System.out.println("[sanr 补图腾][dbg] " + String.format(fmt, args));
        }
        catch (Throwable ignored) {
        }
        this.info(fmt, args);
    }

    // ---------------- 主循环 ----------------

    @EventHandler
    private void onTick(TickEvent.Post event) {
        // ★★ 不变式（必须每刻强制）：只有「正在等潜影盒打开」时才允许屏蔽界面。
        //    其余任何状态立刻解除 —— 否则屏蔽窗口会在无关时刻仍然生效，
        //    把玩家自己开的 Meteor GUI / 背包也拦掉（用户反馈过「自动关 GUI 和背包」）。
        if (this.state != S_SHULKER_OPEN) {
            TOTEM_SUPPRESSING = false;
            TOTEM_SUPPRESS_UNTIL = 0;
        }

        LocalPlayer player = mc.player;
        if (player == null || !player.isAlive()) {
            if (this.state != S_IDLE) this.abort();
            return;
        }

        if (this.cooldown > 0) this.cooldown--;

        TOTEM_BUSY = this.state != S_IDLE;

        if (this.state == S_IDLE) {
            if (++this.tickCounter < this.totemDelay.get()) return;
            this.tickCounter = 0;
            this.begin(player);
        }
        else {
            this.step(player);
        }
    }

    /** 把副手里的食物换回空的快捷栏格（等同按 F），成功返回 true */
    private boolean swapFoodOutOfOffhand(LocalPlayer player) {
        int empty = -1;
        for (int i = 0; i < 9; i++) {
            ItemStack st = player.getInventory().getItem(i);
            if (st == null || st.isEmpty()) { empty = i; break; }
        }
        if (empty < 0) return false;
        long now = System.currentTimeMillis();
        if (now - LAST_CONFLICT_MS < 400L) return false;
        LAST_CONFLICT_MS = now;
        try {
            meteordevelopment.meteorclient.utils.player.InvUtils.swap(empty, false);
            player.connection.send(new net.minecraft.network.protocol.game.ServerboundPlayerActionPacket(
                net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action.SWAP_ITEM_WITH_OFFHAND,
                net.minecraft.core.BlockPos.ZERO, net.minecraft.core.Direction.DOWN));
            return true;
        }
        catch (Throwable t) {
            return false;
        }
    }

    private void begin(LocalPlayer player) {
        // ★ 冲突保护：自动进食正在用副手（换手/吃/收回）→ 这次别插手
        if (AutoEat.OFFHAND_BUSY) {
            long n = System.currentTimeMillis();
            if (n - LAST_CONFLICT_MS > 2000L) {
                LAST_CONFLICT_MS = n;
                System.out.println("[sanr 冲突] 补图腾：AutoEat 正在占用副手，本次跳过"
                    + "（副手=" + player.getOffhandItem().getItem() + "）");
            }
            return;
        }

        // ★ 副手被食物占着（自动进食换过去的）→ 立刻换回快捷栏，给图腾让位。
        //   图腾是保命的，不能让食物一直占着副手。
        if (player.getOffhandItem().has(net.minecraft.core.component.DataComponents.FOOD)
            && !player.isUsingItem()) {
            if (swapFoodOutOfOffhand(player)) {
                this.dbg("副手被食物占用，已换回快捷栏，下一轮补图腾");
                return;
            }
        }

        // 副手已经有图腾就不动
        if (isTotem(player.getOffhandItem())) return;

        // ① 背包 / 快捷栏里有图腾 → 直接搬一个到副手
        int src = this.findTotem(player);
        if (src >= 0) {
            this.dbg("找到图腾：背包槽 %d，补给副手", src);
            this.startMove(player, src, OFFHAND_INV, 1);
            return;
        }

        // ② 潜影盒
        if (!this.totemShulker.get()) return;
        if (this.cooldown > 0) return;

        // ★ 玩家此刻自己开着容器就绝不开箱：否则会顶掉他的容器，
        //   他那个界面还会被屏蔽窗口一起拦掉。
        if (player.containerMenu != null && player.containerMenu.containerId != 0) {
            this.dbg("玩家正开着容器，跳过潜影盒");
            return;
        }

        int box = this.findShulkerWithTotem(player);
        if (box < 0) return;
        if (!ensureQuickshulker()) return;

        int boxContainer = this.toContainerSlot(player, box);
        if (boxContainer < 0) return;

        this.state = S_SHULKER_OPEN;
        this.stateTicks = 0;
        this.weOpened = true;
        TOTEM_SUPPRESSING = true;
        TOTEM_SUPPRESS_UNTIL = System.currentTimeMillis() + 800L;

        try {
            Object ok = qsCheckAndSend.invoke(null, player.getInventory().getItem(box), boxContainer);
            this.dbg("请求开潜影盒(图腾)：容器槽 %d，返回 %s", boxContainer, ok);
        }
        catch (Throwable t) {
            TOTEM_SUPPRESSING = false;
            this.state = S_IDLE;
            this.weOpened = false;
        }
    }

    private void step(LocalPlayer player) {
        this.stateTicks++;
        if (this.stateTicks > 400) { this.abort(); return; }

        switch (this.state) {
            case S_SHULKER_OPEN: {
                if (!this.weOpened) { this.resetAll(); break; }
                if (player.containerMenu != null && player.containerMenu.containerId != 0) {
                    // 容器已开 —— 立刻结束屏蔽窗口，别继续拦玩家自己的界面
                    TOTEM_SUPPRESS_UNTIL = 0;
                    TOTEM_SUPPRESSING = false;
                    this.dbg("容器已打开：%s（setScreen 调用%d 拦截%d 最后=%s 最后拦截=%s）",
                        player.containerMenu.getClass().getSimpleName(),
                        AutoRefillFirework.MIXIN_CALLS, AutoRefillFirework.MIXIN_BLOCKED,
                        AutoRefillFirework.MIXIN_LAST, AutoRefillFirework.MIXIN_LAST_BLOCKED);
                    this.state = S_SHULKER_TAKE;
                    this.stateTicks = 0;
                }
                else if (this.stateTicks > this.totemTimeout.get()) {
                    this.dbg("等开箱超时，放弃");
                    this.abort();
                }
                break;
            }
            case S_SHULKER_TAKE: {
                // ★ 直接把图腾从箱子换进副手，**不经过玩家背包**。
                //   原因：背包满的时候，「先塞进背包再搬副手」这条路走不通
                //   （用户反馈「背包满时无法补货」）。
                //
                //   原理（AbstractContainerMenu.doClick 的 SWAP 分支，javap 实测）：
                //     ContainerInput.SWAP 且 button == 40 时，
                //     执行的是 player.getInventory().getItem(40)  ← 副手
                //     与 slots.get(clickedSlot) 互换。
                //     所以从**任意容器槽**（潜影盒也行）都能直接换进副手，
                //     完全不需要背包有空位。
                //
                //   注意：不能像老代码那样去找「容器菜单里的副手槽」——
                //   容器菜单只带 36 个背包格，护甲 4 + 副手 1 根本不在里面
                //   （只有 InventoryMenu 有 SHIELD_SLOT）。
                if (this.stateTicks == 1) {
                    this.swapTotemToOffhand(player);
                }
                if (this.stateTicks >= 3) {
                    int before = AutoRefillFirework.MIXIN_BLOCKED;
                    this.closeShulker(player);
                    this.dbg("关箱完成（屏蔽拦截累计 %d → %d：若 +1 说明「关箱清屏」被成功拦下）",
                        before, AutoRefillFirework.MIXIN_BLOCKED);
                    this.cooldown = this.totemCooldown.get();
                    this.resetAll();
                }
                break;
            }
            case S_PICK: {
                this.state = S_PLACE;
                this.stateTicks = 0;
                break;
            }
            case S_PLACE: {
                int to = this.toContainerSlot(player, OFFHAND_INV);
                if (to < 0) { this.abort(); return; }
                int budget = this.totemClicks.get();
                int done = 0;
                while (done < budget) {
                    this.sendClick(player, to, 1);
                    done++;
                    if (player.containerMenu.getCarried().isEmpty()) break;
                }
                if (player.containerMenu.getCarried().isEmpty()) {
                    this.state = S_RETURN;
                    this.stateTicks = 0;
                }
                break;
            }
            case S_RETURN: {
                if (!player.containerMenu.getCarried().isEmpty()) {
                    int from = this.srcIsContainer ? this.srcSlot
                        : this.toContainerSlot(player, this.srcSlot);
                    if (from >= 0) this.sendClick(player, from, 0);
                }
                this.cooldown = 2;
                this.resetAll();
                break;
            }
            default:
                this.abort();
        }
    }

    // ---------------- 移动 ----------------

    private void startMove(LocalPlayer player, int src, int dst, int count) {
        this.srcSlot = src;
        this.srcIsContainer = false;
        int from = this.toContainerSlot(player, src);
        if (from < 0) { this.resetAll(); return; }
        this.sendClick(player, from, 0);      // 抓整组到光标
        this.state = S_PICK;
        this.stateTicks = 0;
    }

    private void sendClick(LocalPlayer player, int slot, int button) {
        try {
            mc.gameMode.handleContainerInput(
                player.containerMenu.containerId, slot, button, ContainerInput.PICKUP, player);
        }
        catch (Throwable ignored) {
        }
    }

    // ---------------- 潜影盒 ----------------

    /**
     * 把潜影盒里的图腾**直接换进副手**（不经过玩家背包，所以背包满也能用）。
     *
     * <p>用 {@code ContainerInput.SWAP} + {@code button = 40}：
     * 原版 {@code AbstractContainerMenu.doClick} 在这个组合下执行的是
     * {@code player.getInventory().getItem(40)}（副手）与被点槽位互换 ——
     * javap 实测的分支：{@code bipush 9 / if_icmplt}（快捷栏）
     * 之后紧跟 {@code bipush 40 / if_icmpne}（副手）。
     *
     * @return 是否真的找到并点了一个图腾
     */
    private boolean swapTotemToOffhand(LocalPlayer player) {
        try {
            var menu = player.containerMenu;
            if (menu == null) return false;

            for (int i = 0; i < menu.slots.size(); i++) {
                var slot = menu.slots.get(i);
                if (slot.container == player.getInventory()) continue;   // 只看箱子那部分
                if (!isTotem(slot.getItem())) continue;
                this.dbg("把图腾直接换进副手（容器槽 %d，共 %d 个；SWAP button=40）",
                    i, slot.getItem().getCount());
                mc.gameMode.handleContainerInput(
                    menu.containerId, i, 40, ContainerInput.SWAP, player);
                return true;
            }
            this.dbg("潜影盒里没有图腾");
            return false;
        }
        catch (Throwable t) {
            return false;
        }
    }

    private void closeShulker(LocalPlayer player) {
        this.weOpened = false;
        try {
            if (player.containerMenu != null && player.containerMenu.containerId != 0) {
                // ★★★ 关箱会顺带清屏：LocalPlayer.clientSideCloseContainer() 里
                //    有一句 Minecraft.gui.setScreen(null)，会把玩家自己开着的
                //    Meteor GUI / 背包一起清掉（用户报的「补的时候会关闭 GUI」）。
                //    用这个瞬时标志让 mixin 拦下「由关箱引发的这一发 null」。
                //    try/finally 保证异常时也不会把标志一直挂着。
                AutoRefillFirework.SUPPRESS_CLOSE_SCREEN = true;
                try {
                    player.closeContainer();
                }
                finally {
                    AutoRefillFirework.SUPPRESS_CLOSE_SCREEN = false;
                }
            }
        }
        catch (Throwable ignored) {
        }
        TOTEM_SUPPRESSING = false;
        TOTEM_SUPPRESS_UNTIL = 0;
    }

    private int findTotem(LocalPlayer player) {
        for (int i = 0; i < 36; i++) {
            if (isTotem(player.getInventory().getItem(i))) return i;
        }
        return -1;
    }

    private int findShulkerWithTotem(LocalPlayer player) {
        for (int i = 0; i < 36; i++) {
            ItemStack s = player.getInventory().getItem(i);
            if (s == null || s.isEmpty()) continue;
            if (!isShulker(s)) continue;
            if (this.shulkerHasTotem(player, s)) return i;
        }
        return -1;
    }

    // ---------------- 工具 ----------------

    private boolean isTotem(ItemStack s) {
        try {
            return s != null && !s.isEmpty() && s.is(Items.TOTEM_OF_UNDYING);
        }
        catch (Throwable t) {
            return false;
        }
    }

    private boolean isShulker(ItemStack s) {
        try {
            return net.minecraft.core.registries.BuiltInRegistries.ITEM
                .getKey(s.getItem()).getPath().contains("shulker_box");
        }
        catch (Throwable t) {
            return false;
        }
    }

    private boolean shulkerHasTotem(LocalPlayer player, ItemStack shulker) {
        if (!ensureQuickshulker() || qsGetInv == null) return false;
        try {
            Object container = qsGetInv.invoke(null, player, shulker);
            if (container == null) return false;
            Method sizeM = container.getClass().getMethod("getContainerSize");
            Method getM = container.getClass().getMethod("getItem", int.class);
            int n = (Integer)sizeM.invoke(container);
            for (int i = 0; i < n; i++) {
                Object it = getM.invoke(container, i);
                if (it instanceof ItemStack && isTotem((ItemStack)it)) return true;
            }
        }
        catch (Throwable ignored) {
        }
        return false;
    }

    /** 玩家背包下标 → 当前容器菜单里的槽位下标 */
    private int toContainerSlot(LocalPlayer player, int invIndex) {
        try {
            var menu = player.containerMenu;
            if (menu == null) return -1;
            for (int i = 0; i < menu.slots.size(); i++) {
                var s = menu.slots.get(i);
                if (s.container == player.getInventory() && s.getContainerSlot() == invIndex) {
                    return i;
                }
            }
        }
        catch (Throwable ignored) {
        }
        return -1;
    }

    private static boolean ensureQuickshulker() {
        if (qsTried) return qsCheckAndSend != null;
        qsTried = true;
        try {
            Class<?> clientUtil = Class.forName("net.kyrptonaught.quickshulker.client.ClientUtil");
            qsCheckAndSend = clientUtil.getMethod("CheckAndSend", ItemStack.class, int.class);
        }
        catch (Throwable t) {
            qsCheckAndSend = null;
        }
        try {
            Class<?> util = Class.forName("net.kyrptonaught.quickshulker.api.Util");
            qsGetInv = util.getMethod("getQuickItemInventory",
                net.minecraft.world.entity.player.Player.class, ItemStack.class);
        }
        catch (Throwable t) {
            qsGetInv = null;
        }
        return qsCheckAndSend != null;
    }
}
