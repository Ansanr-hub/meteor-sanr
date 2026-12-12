/*
 * sanr：烟花自动补货（无动画）
 */
package com.xiaohe66.mc.meteor.lotus;

import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.lang.reflect.Method;

/**
 * 「烟花自动补货」模块 —— 全程无动画
 *
 * <p>手持烟花降到「补货阈值」以下时，从背包 / 潜影盒补到「补到数量」个。
 *
 * <p><b>无动画</b>的两种手段：
 * <ul>
 *   <li>背包内的移动：容器点击本来就不需要开界面</li>
 *   <li>潜影盒：拦 {@code Minecraft.setScreenAndShow}，服务端照常开箱、
 *       容器菜单照常建立，但客户端不创建 Screen，屏幕上什么都不显示</li>
 * </ul>
 */
public class AutoRefillFirework extends Module {

    /** mixin 读这个：为 true 时不显示新界面（无动画开箱用） */
    public static volatile boolean SUPPRESSING = false;

    /**
     * 屏蔽时间窗：当前毫秒时间 &lt;= 这个值期间，mixin 一律拦下新界面。
     *
     * <p>用「时间窗」而不是 {@link #SUPPRESSING} 布尔值，是因为布尔值会被
     * {@code reset()} 复位 —— 请求开箱到服务端回应之间若状态机动过，
     * 它可能已经变回 false，导致 mixin 不再拦截（这就是「会闪一下」的原因）。
     */
    public static volatile long SUPPRESS_UNTIL = 0;

    /**
     * 「这一次 setScreen(null) 是关箱子引发」的瞬时标志。
     *
     * <p>{@code LocalPlayer.clientSideCloseContainer()} 里有这么一句
     * （javap 实测）：
     * <pre>
     *   super.closeContainer();
     *   Minecraft.gui.setScreen(null);      // ← 无条件清屏！
     * </pre>
     * 所以「关掉我们开的潜影盒」会顺手把玩家自己开着的
     * Meteor GUI / 背包一起清掉（用户报的「补的时候会关闭 GUI」）。
     *
     * <p>这个标志只在 {@code player.closeContainer()} 这一次【同步调用】前后为 true，
     * 让 mixin 把这一发 null 拦下来；其它任何时刻的「关闭界面」都照常放行。
     */
    public static volatile boolean SUPPRESS_CLOSE_SCREEN = false;

    // ---- 诊断计数器：由 mixin 写入，模块读取。
    //      放在这里而不是 mixin 里，因为 mixin 不允许声明 public static 字段。----
    public static volatile int MIXIN_CALLS = 0;
    public static volatile int MIXIN_BLOCKED = 0;
    public static volatile String MIXIN_LAST = "-";
    /** 最近一次【被拦下】的界面类名 —— 用来查「拦错了谁」 */
    public static volatile String MIXIN_LAST_BLOCKED = "-";

    public final SettingGroup sgMain;
    public final SettingGroup sgShulker;

    /** 手持烟花 ≤ 这个数就补 */
    public final Setting<Integer> refillThreshold = new IntSetting.Builder()
        .name("补货阈值")
        .description("手持烟花数量 ≤ 这个值就触发补货。")
        .defaultValue(5)
        .min(1)
        .max(64)
        .sliderRange(1, 64)      // 必须给滑块范围，否则滑块默认只到 10
        .build();

    /** 补到这个数量 */
    public final Setting<Integer> refillTarget = new IntSetting.Builder()
        .name("补到数量")
        .description("把手持烟花补到这个数量。")
        .defaultValue(50)
        .min(1)
        .max(64)
        .sliderRange(1, 64)
        .build();

    /** 开箱失败/完成后的冷却（刻），避免「一直开箱」死循环 */
    public final Setting<Integer> shulkerCooldown = new IntSetting.Builder()
        .name("开箱冷却(刻)")
        .description("一次潜影盒补货结束后至少等多少刻再试，避免反复开箱。")
        .defaultValue(40)
        .min(5)
        .max(400)
        .sliderRange(5, 200)
        .build();

    /** 调试：把每一步打到聊天栏，用来定位「为什么不补」 */
    public final Setting<Boolean> dbg = new BoolSetting.Builder()
        .name("调试")
        .description("把每一步打到聊天栏，排查「为什么不补货」。")
        .defaultValue(false)
        .build();

    /** 允许切换快捷栏选中格 */
    public final Setting<Boolean> allowSwap = new BoolSetting.Builder()
        .name("允许切换快捷栏")
        .description("关（默认）时只往当前格补，选中格不动；开则在快捷栏里找到整组烟花就切过去（会看到快捷栏高亮跳一下）。")
        .defaultValue(false)
        .build();

    /** 一 tick 最多发几个容器点击 */
    public final Setting<Integer> refillClicks = new IntSetting.Builder()
        .name("每刻点击")
        .description("一 tick 最多发几个容器点击包。太大可能被服务端拒绝，太小会很慢。")
        .defaultValue(8)
        .min(1)
        .max(32)
        .sliderRange(1, 32)
        .build();

    public final Setting<Integer> refillDelay = new IntSetting.Builder()
        .name("检查间隔(刻)")
        .description("两次补货尝试之间至少间隔多少刻。")
        .defaultValue(4)
        .min(1)
        .max(100)
        .sliderRange(1, 100)
        .build();

    public final Setting<Boolean> refillShulker = new BoolSetting.Builder()
        .name("从潜影盒补货")
        .description("背包没烟花时，从装烟花的潜影盒里取（靠 Quickshulker 开箱，全程无动画）。")
        .defaultValue(true)
        .build();

    public final Setting<Integer> refillTimeout = new IntSetting.Builder()
        .name("开箱超时(刻)")
        .description("开箱到取完最多允许多少刻，超时就关箱放弃，避免卡住。")
        .defaultValue(40)
        .min(5)
        .max(200)
        .visible(this.refillShulker::get)
        .build();

    // ---------------------------------------------------------------- 状态

    private static final int S_IDLE = 0;
    private static final int S_SHULKER_OPEN = 1;    // 已请求开箱，等容器出现
    private static final int S_SHULKER_TAKE = 2;    // 从潜影盒往背包搬
    private static final int S_PICK = 3;            // 已抓取源整组到光标
    private static final int S_PLACE = 4;           // 逐个个放上目标槽
    private static final int S_RETURN = 5;          // 余数放回

    private int state = S_IDLE;
    private int stateTicks;
    private int tickCounter;

    /**
     * 是否是我们自己请求开的箱。
     * 玩家手动打开潜影盒时，{@code containerId != 0} 同样成立 ——
     * 不加这个标记就会「抢」玩家自己开的箱子（用户反馈过）。
     */
    private boolean weOpened = false;

    /**
     * 最后一次「手上拿着烟花」时所在的快捷栏选中格。
     *
     * <p>用来区分两种「手为空」：
     * <ul>
     *   <li>烟花正好用光 —— 还停在原来那一格 → 应该补</li>
     *   <li>玩家主动切到别的空槽 —— 格子变了 → 不该补</li>
     * </ul>
     * 没有这个标记就只能二选一：要么「用光不补」，要么「切槽也被补」。
     */
    private int lastFireworkSlot = -1;

    /** 开箱冷却计时 */
    private int shulkerCd;

    /** true 表示 srcInvSlot 存的是【容器菜单下标】而不是玩家背包下标（潜影盒路径） */
    private boolean srcIsContainer = false;

    /** 本轮开箱是否已清过一次屏（避免反复 setScreen —— 它会让鼠标被反复释放/抓取） */
    private boolean screenCleared = false;

    /** 本次补货：源槽（玩家背包下标）、目标槽（玩家背包下标）、还要放几个 */
    private int srcInvSlot = -1;
    private int dstInvSlot = -1;
    private int remain;

    // ---- Quickshulker 反射句柄 ----
    private static boolean qsTried;
    /** 客户端开箱入口：net.kyrptonaught.quickshulker.client.ClientUtil.CheckAndSend(ItemStack, int) */
    private static Method qsCheckAndSend;
    private static Method qsGetInv;

    public AutoRefillFirework() {
        super(Sanr.SANR, "烟花自动补货", "手持烟花快没了自动补，可从未开箱的潜影盒取（全程无动画）。");

        this.sgMain = this.settings.getDefaultGroup();
        this.sgShulker = this.settings.getDefaultGroup();

        this.sgMain.add((Setting)this.refillThreshold);
        this.sgMain.add((Setting)this.refillTarget);
        this.sgMain.add((Setting)this.shulkerCooldown);
        this.sgMain.add((Setting)this.dbg);
        this.sgMain.add((Setting)this.allowSwap);
        this.sgMain.add((Setting)this.refillClicks);
        this.sgMain.add((Setting)this.refillDelay);
        this.sgShulker.add((Setting)this.refillShulker);
        this.sgShulker.add((Setting)this.refillTimeout);
    }

    @Override
    public void onActivate() {
        this.reset();
    }

    @Override
    public void onDeactivate() {
        this.abort();
    }

    private void reset() {
        this.weOpened = false;
        this.screenCleared = false;
        this.lastFireworkSlot = -1;
        // ★ 必须清窗口：否则失败重试时会一直把玩家自己的界面也拦掉
        SUPPRESS_UNTIL = 0;
        SUPPRESSING = false;
        this.shulkerCd = this.refillShulker.get() ? this.shulkerCooldown.get() : 0;
        this.state = S_IDLE;
        this.stateTicks = 0;
        this.tickCounter = 0;
        this.srcInvSlot = -1;
        this.dstInvSlot = -1;
        this.remain = 0;
        SUPPRESSING = false;
    }

    /** 中断并收尾：关掉可能开着的容器、解除界面屏蔽、把光标上的东西放回去 */
    private void abort() {
        try {
            LocalPlayer p = mc.player;
            if (p != null && p.containerMenu != null) {
                // 光标上还有东西就丢回背包，别把它留在光标上（否则玩家以后点不动）
                if (!p.containerMenu.getCarried().isEmpty() && this.srcInvSlot >= 0) {
                    int slot = toContainerSlot(p, this.srcInvSlot);
                    if (slot >= 0) {
                        mc.gameMode.handleContainerInput(
                            p.containerMenu.containerId, slot, 0, ContainerInput.PICKUP, p);
                    }
                }
                if (p.containerMenu.containerId != 0) {
                    p.closeContainer();
                }
            }
        }
        catch (Throwable ignored) {
        }
        this.reset();
    }

    // ---------------------------------------------------------------- 主循环

    @EventHandler
    private void onTick(TickEvent.Post event) {
        // ★★ 不变式（必须每刻强制）：只有「正在等潜影盒打开」时才允许屏蔽界面。
        //    其余任何状态立刻解除屏蔽 —— 否则屏蔽窗口会在无关时刻仍然生效，
        //    把玩家自己开的 Meteor GUI / 背包也拦掉（用户反馈过「自动关 GUI 和背包」）。
        if (this.state != S_SHULKER_OPEN) {
            SUPPRESSING = false;
            SUPPRESS_UNTIL = 0;
        }

        LocalPlayer player = mc.player;
        if (player == null || !player.isAlive()) {
            if (this.state != S_IDLE) {
                this.abort();
            }
            return;
        }

        if (this.shulkerCd > 0) this.shulkerCd--;

        if (this.state == S_IDLE) {
            if (++this.tickCounter < this.refillDelay.get()) return;
            this.tickCounter = 0;
            this.begin(player);
        }
        else {
            this.step(player);
        }
    }

    private long lastDbg;

    private void dbg(String fmt, Object... args) {
        if (!this.dbg.get()) return;
        long now = System.currentTimeMillis();
        if (now - this.lastDbg < 5000L) return;   // 限速：5 秒最多一条，别刷屏
        this.lastDbg = now;
        this.info(fmt, args);
    }

    /** 状态变化时强制打一条（不受限速影响），方便看流程 */
    private void dbgState(String fmt, Object... args) {
        if (!this.dbg.get()) return;
        this.lastDbg = System.currentTimeMillis();
        this.info(fmt, args);
    }

    // ---------------------------------------------------------------- 触发判断

    private int heldCount(LocalPlayer player) {
        ItemStack held = player.getMainHandItem();
        if (held == null || held.isEmpty()) return 0;
        return isFirework(held) ? held.getCount() : 0;
    }

    private void begin(LocalPlayer player) {
        int sel = player.getInventory().getSelectedSlot();
        ItemStack held = player.getMainHandItem();
        boolean empty = (held == null || held.isEmpty());
        boolean holdingFirework = !empty && isFirework(held);

        if (holdingFirework) {
            // 记下「烟花格」，用完那一刻才认得出是同一格
            this.lastFireworkSlot = sel;
        }
        else if (!empty) {
            // 手上拿着别的物品 → 不动（不抢玩家正在用的东西）
            this.lastFireworkSlot = -1;
            return;
        }
        else {
            // 手为空：只有「还停在原来那个烟花格」才补。
            // 玩家主动切到别的空槽时 sel != lastFireworkSlot → 不补。
            if (this.lastFireworkSlot < 0 || sel != this.lastFireworkSlot) return;
        }

        int have = empty ? 0 : held.getCount();
        this.dbg("手持烟花 %d 个（阈值 %d）%s", have, this.refillThreshold.get(),
            empty ? " 手为空(原烟花格)" : "");
        if (have > this.refillThreshold.get()) return;

        int need = this.refillTarget.get() - have;
        if (need <= 0) return;

        // 可选：快捷栏里有整组烟花时直接切过去（默认关 —— 会看到高亮跳一下）
        if (this.allowSwap.get()) {
            for (int i = 0; i < 9; i++) {
                if (i == sel) continue;
                ItemStack st = player.getInventory().getItem(i);
                if (!isFirework(st)) continue;
                if (st.getCount() >= need) {
                    InvUtils.swap(i, false);
                    return;
                }
            }
        }

        // 默认路径：用容器点击往「当前选中的那一格」补，**不动选中格**
        int src = this.findSource(player, sel);
        this.dbg("需要补 %d 个；选中格 %d；找到烟花源槽 %d", need, sel, src);
        if (src >= 0) {
            this.startPartial(player, src, sel, need);
            return;
        }
        this.dbg("背包里没有烟花源，尝试潜影盒");

        // 最后考虑潜影盒（冷却中就不试，避免「一直开箱」）
        if (!this.refillShulker.get()) return;
        if (this.shulkerCd > 0) {
            this.dbg("潜影盒冷却中(%d 刻)", this.shulkerCd);
            return;
        }
        // ★ 玩家此刻自己开着容器（箱子/潜影盒/工作台…）就绝不开箱：
        //   否则会顶掉他的容器，而且他那个界面会被屏蔽窗口一起拦掉。
        if (player.containerMenu != null && player.containerMenu.containerId != 0) {
            this.dbg("玩家正开着容器，跳过潜影盒");
            return;
        }
        int box = this.findShulkerWithFirework(player);
        if (box < 0) return;
        if (!ensureQuickshulker()) return;

        // ⚠️ Quickshulker 的 Util.openItem(player, slot) 里做的是
        //     player.containerMenu.slots.get(slot).getContainerSlot()
        // 所以它要的是【容器菜单的槽位下标】，不是玩家背包下标！
        // 背包下标 0~8（快捷栏）对应的容器槽是 36~44，直接传会错位。
        int boxContainerSlot = this.toContainerSlot(player, box);
        if (boxContainerSlot < 0) {
            this.resetCooldown();
            return;
        }

        this.state = S_SHULKER_OPEN;
        this.stateTicks = 0;
        this.weOpened = true;
        SUPPRESSING = true;
        SUPPRESS_UNTIL = System.currentTimeMillis() + 800L;   // 800ms 窗口
        try {
            ItemStack boxStack = player.getInventory().getItem(box);
            this.dbgState("请求开潜影盒：背包%d -> 容器槽%d", box, boxContainerSlot);
            Object ok = qsCheckAndSend.invoke(null, boxStack, boxContainerSlot);
            this.dbgState("CheckAndSend 返回: %s", ok);
        }
        catch (Throwable t) {
            SUPPRESSING = false;
            this.state = S_IDLE;
            this.weOpened = false;
        }
    }

    /** 找烟花最多的那一格（含快捷栏 0~8），排除指定槽 */
    private int findSource(LocalPlayer player, int exclude) {
        int best = -1;
        int bestN = 0;
        for (int i = 0; i < 36; i++) {
            if (i == exclude) continue;
            ItemStack s = player.getInventory().getItem(i);
            if (!isFirework(s)) continue;
            if (s.getCount() > bestN) {
                bestN = s.getCount();
                best = i;
            }
        }
        return best;
    }

    // ---------------------------------------------------------------- 精确补货

    private void startPartial(LocalPlayer player, int src, int dst, int need) {
        this.srcInvSlot = src;
        this.dstInvSlot = dst;
        this.remain = need;

        int from = this.srcIsContainer ? src : this.toContainerSlot(player, src);
        this.dbg("源槽 %d -> 容器槽 %d（%s）；目标槽 %d -> 容器槽 %d",
            src, from, this.srcIsContainer ? "潜影盒内" : "背包",
            dst, this.toContainerSlot(player, dst));
        if (from < 0) {
            this.resetCooldown();
            return;
        }
        // ① 抓源整组到光标
        this.sendClick(player, from, 0);
        this.state = S_PICK;
        this.stateTicks = 0;
    }

    private void step(LocalPlayer player) {
        this.stateTicks++;
        if (this.stateTicks > 400) {   // 兜底，别永远卡住
            this.abort();
            return;
        }

        switch (this.state) {
            case S_SHULKER_OPEN:
                // 只认我们自己请求开的箱；玩家手动开的箱不碰
                if (!this.weOpened) {
                    this.resetCooldown();
                    break;
                }

                // ★ 判别「谁的箱」：我们自己开箱时界面被屏蔽了（screen == null）；
                //   玩家手动开箱会真的弹出界面（screen != null）。
                //   一旦看到界面出现，说明这次是玩家自己开的 —— 立刻退出，别去搬他的东西。
                try {
                    // 每轮开箱只打印一次 mixin 计数器（无条件，不受调试限速影响）
                    if (this.stateTicks == 1) {
                        this.dbgState("屏蔽：Gui.setScreen 调用%d 拦截%d 最后=%s 最后拦截=%s",
                            MIXIN_CALLS, MIXIN_BLOCKED, MIXIN_LAST, MIXIN_LAST_BLOCKED);
                    }
                    // 不再做任何「事后清屏」——
                    // 那会绕过正常关闭流程，导致鼠标抓取状态异常（转不动 / 变卡）。
                    // 屏蔽已经由 mixin 在源头拦住了，界面根本不会被设上。
                }
                catch (Throwable ignored) {
                }

                if (player.containerMenu != null && player.containerMenu.containerId != 0) {
                    // 容器已经开了 —— 立刻结束屏蔽窗口，别继续拦玩家自己的界面
                    SUPPRESS_UNTIL = 0;
                    AutoRefillFirework.SUPPRESSING = false;
                    this.dbgState("容器已打开：id=%d 类型=%s 槽数=%d",
                        player.containerMenu.containerId,
                        player.containerMenu.getClass().getSimpleName(),
                        player.containerMenu.slots.size());
                    this.state = S_SHULKER_TAKE;
                    this.stateTicks = 0;
                }
                else if (this.stateTicks > this.refillTimeout.get()) {
                    this.dbgState("等待开箱超时，放弃");
                    this.abort();
                }
                break;

            case S_SHULKER_TAKE:
                if (this.takeFromShulker(player) || this.stateTicks > this.refillTimeout.get()) {
                    // 搬完直接关箱，回到 IDLE；下一轮从背包补到手
                    this.closeShulker(player);
                    this.state = S_IDLE;
                    this.stateTicks = 0;
                    this.tickCounter = 0;
                }
                break;

            case S_PICK:
                // 抓取上一 tick 已发出，这里开始放
                this.dbg("S_PICK -> S_PLACE，光标有 %d 个",
                    player.containerMenu == null ? -1 : player.containerMenu.getCarried().getCount());
                this.state = S_PLACE;
                this.stateTicks = 0;
                break;

            case S_PLACE: {
                int to = this.toContainerSlot(player, this.dstInvSlot);
                if (to < 0) { this.abort(); return; }

                int budget = this.refillClicks.get();
                int done = 0;
                while (done < budget && this.remain > 0) {
                    this.sendClick(player, to, 1);   // 右键 = 放 1 个
                    this.remain--;
                    done++;
                    // 光标空了就没得放了
                    if (player.containerMenu.getCarried().isEmpty()) break;
                }

                if (this.remain <= 0 || player.containerMenu.getCarried().isEmpty()) {
                    this.dbg("S_PLACE 结束，剩余待放 %d，光标 %d",
                        this.remain, player.containerMenu.getCarried().getCount());
                    this.state = S_RETURN;
                    this.stateTicks = 0;
                }
                break;
            }

            case S_RETURN: {
                if (!player.containerMenu.getCarried().isEmpty()) {
                    int from = this.srcIsContainer
                        ? this.srcInvSlot
                        : this.toContainerSlot(player, this.srcInvSlot);
                    if (from >= 0) this.sendClick(player, from, 0);
                }
                this.srcIsContainer = false;
                this.state = S_IDLE;
                this.stateTicks = 0;
                this.tickCounter = 0;
                break;
            }

            default:
                this.abort();
        }
    }

    private void sendClick(LocalPlayer player, int slot, int button) {
        this.dbg("点击 槽%d 按键%d 光标=%d", slot, button,
            player.containerMenu == null ? -1 : player.containerMenu.getCarried().getCount());
        try {
            mc.gameMode.handleContainerInput(
                player.containerMenu.containerId, slot, button, ContainerInput.PICKUP, player);
        }
        catch (Throwable ignored) {
        }
    }

    private void resetCooldown() {
        this.state = S_IDLE;
        this.stateTicks = 0;
        this.tickCounter = 0;
    }

    // ---------------------------------------------------------------- 潜影盒

    /** 统计玩家背包(0~35)里烟花的总数 */
    private int countCarriedFireworks(LocalPlayer player) {
        int n = 0;
        for (int i = 0; i < 36; i++) {
            ItemStack st = player.getInventory().getItem(i);
            if (isFirework(st)) n += st.getCount();
        }
        return n;
    }

    /**
     * 把潜影盒里的烟花整组搬进玩家背包，返回是否已搬够。
     *
     * <p><b>不要搬空整箱</b>：每次搬之前先看背包里攒够了没有，
     * 够就停 —— 用户整箱都是烟花时，否则会被全部搬出来。
     */
    private boolean takeFromShulker(LocalPlayer player) {
        try {
            var menu = player.containerMenu;
            if (menu == null) return true;

            // 手里 + 背包里 已经够了就不再搬
            int goal = this.refillTarget.get();
            int carried = this.countCarriedFireworks(player);
            if (carried >= goal) {
                this.dbgState("背包已攒够 %d 个（目标 %d），停止搬", carried, goal);
                return true;
            }

            // 诊断：这个菜单里到底哪些槽是「非玩家背包」的
            int nonPlayer = 0, fw = 0;
            for (int k = 0; k < menu.slots.size(); k++) {
                var sl = menu.slots.get(k);
                if (sl.container != player.getInventory()) {
                    nonPlayer++;
                    if (isFirework(sl.getItem())) fw++;
                }
            }
            this.dbgState("潜影盒菜单：槽%d 非玩家槽%d 其中烟花%d",
                menu.slots.size(), nonPlayer, fw);

            // 找箱子里的第一格烟花
            int srcContainer = -1;
            int srcCount = 0;
            for (int i = 0; i < menu.slots.size(); i++) {
                var slot = menu.slots.get(i);
                if (slot.container == player.getInventory()) continue;
                if (!isFirework(slot.getItem())) continue;
                srcContainer = i;
                srcCount = slot.getItem().getCount();
                break;
            }
            if (srcContainer < 0) return true;        // 箱子里没烟花了

            int sel = player.getInventory().getSelectedSlot();
            int dstContainer = this.toContainerSlot(player, sel);
            if (dstContainer < 0) return true;

            // 还差多少个（手上 + 背包已有 与目标值的差）
            int need = goal - carried;
            // 只从箱子里取「还差的」和「这一组有的」中较小的那个 —— 不搬空整箱
            int take = Math.min(need, srcCount);
            if (take <= 0) return true;

            this.dbgState("从潜影盒精确取 %d 个（还差 %d，该组 %d）", take, need, srcCount);

            // 复用同一套序列：抓取 -> 右键逐个放 -> 余数放回
            this.srcInvSlot = srcContainer;
            this.srcIsContainer = true;
            this.dstInvSlot = sel;
            this.remain = take;

            this.sendClick(player, srcContainer, 0);   // ① 抓整组到光标
            this.state = S_PICK;
            this.stateTicks = 0;
            return false;
        }
        catch (Throwable t) {
            return true;
        }
    }

    private void closeShulker(LocalPlayer player) {
        this.weOpened = false;
        try {
            if (player.containerMenu != null && player.containerMenu.containerId != 0) {
                // ★★★ 关箱会顺带清屏：LocalPlayer.clientSideCloseContainer() 里
                //    有一句 Minecraft.gui.setScreen(null)。用这个瞬时标志让 mixin
                //    把「由关箱引发的这一发 null」拦下来，保住玩家自己的界面。
                //    必须用 try/finally —— 中途抛异常也不能让标志一直挂着。
                SUPPRESS_CLOSE_SCREEN = true;
                try {
                    player.closeContainer();
                }
                finally {
                    SUPPRESS_CLOSE_SCREEN = false;
                }
            }
        }
        catch (Throwable ignored) {
        }
        SUPPRESSING = false;
        SUPPRESS_UNTIL = 0;      // ★ 补上：关箱即解除屏蔽窗口，别让它继续拦玩家界面
    }

    /** 找背包里第一个装了烟花的潜影盒，返回玩家背包下标；没有返回 -1 */
    private int findShulkerWithFirework(LocalPlayer player) {
        int firstShulker = -1;
        boolean anyReadable = false;
        for (int i = 0; i < 36; i++) {
            ItemStack s = player.getInventory().getItem(i);
            if (s == null || s.isEmpty()) continue;
            if (!isShulker(s)) continue;
            if (firstShulker < 0) firstShulker = i;

            Boolean has = shulkerHasFirework(player, s);
            if (has == null) continue;         // 读不出内容
            anyReadable = true;
            if (has) return i;
        }
        // 一个都读不出内容时（Quickshulker API 变了/不可用），
        // 退化成「试第一个潜影盒」—— 总比什么都不做好
        return anyReadable ? -1 : firstShulker;
    }

    private boolean isShulker(ItemStack s) {
        try {
            String id = net.minecraft.core.registries.BuiltInRegistries.ITEM
                .getKey(s.getItem()).getPath();
            return id.contains("shulker_box");
        }
        catch (Throwable t) {
            return false;
        }
    }

    /** 不开箱，读潜影盒内容看有没有烟花。返回 null 表示读不出来 */
    private Boolean shulkerHasFirework(LocalPlayer player, ItemStack shulker) {
        if (!ensureQuickshulker() || qsGetInv == null) return null;
        try {
            Object container = qsGetInv.invoke(null, player, shulker);
            if (container == null) return null;
            Method sizeM = container.getClass().getMethod("getContainerSize");
            Method getM = container.getClass().getMethod("getItem", int.class);
            int n = (Integer)sizeM.invoke(container);
            for (int i = 0; i < n; i++) {
                Object it = getM.invoke(container, i);
                if (it instanceof ItemStack && isFirework((ItemStack)it)) return Boolean.TRUE;
            }
            return Boolean.FALSE;
        }
        catch (Throwable t) {
            return null;
        }
    }

    // ---------------------------------------------------------------- 工具

    private boolean isFirework(ItemStack s) {
        try {
            return s != null && !s.isEmpty() && s.is(Items.FIREWORK_ROCKET);
        }
        catch (Throwable t) {
            return false;
        }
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

    // ---------------------------------------------------------------- Quickshulker 反射

    private static boolean ensureQuickshulker() {
        if (qsTried) return qsCheckAndSend != null;
        qsTried = true;
        try {
            // ★ 必须用【客户端】入口 ClientUtil.CheckAndSend。
            //   api.Util.openItem 是【服务端】方法，里面有 (ServerPlayer) 强转，
            //   在客户端调用会抛 ClassCastException（被 try/catch 静默吞掉，表现为「什么都不发生」）。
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
