/*
 * sanr：更好的拆半砖
 *
 * <p>纯客户端实现，不写 mixin、不改服务端、不需要服务端装任何 mod。
 * 参考 KleeSlabs 的服务端逻辑（BlockBreakHandler 里 hitVec.y > 0.5 判半边），
 * 改造成「原版正常破坏 + 客户端补放一个单层台阶」的纯客户端版本。
 */
package com.xiaohe66.mc.meteor.lotus;

import meteordevelopment.meteorclient.events.packets.PacketEvent;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.ColorSetting;
import meteordevelopment.meteorclient.settings.EnumSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * 「更好的拆半砖」
 *
 * <p>26.2 没有「半砖」这个方块，双层台阶是一个完整方块，状态为
 * {@code SLAB_TYPE=DOUBLE}。所以拆一半 = 原版照常挖掉（掉 2 个台阶）
 * → 客户端紧接着构造一个假的 {@link BlockHitResult} 指向那个空气格 →
 * {@code gameMode.useItemOn} 放一个单层台阶。服务端只看到「正常破坏 + 正常放置」，
 * 净消耗 1 个台阶，等价于只拆掉一半。
 *
 * <p>假命中只改 {@code SLAB_TYPE} 一个属性：{@code SlabBlock.getStateForPlacement}
 * 里点击面 DOWN → TOP、UP → BOTTOM，所以直接给这两个面，不依赖 hitVec.y。
 */
public class BetterSlab extends Module {

    public enum Mode {
        ALWAYS("总是"),
        ONLY_SNEAK("仅潜行时"),
        ONLY_NOT_SNEAK("仅不潜行时");

        private final String label;

        Mode(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return this.label;
        }
    }

    private final SettingGroup sgMain = this.settings.createGroup("拆半砖");

    public final Setting<Mode> mode = new EnumSetting.Builder<Mode>()
        .name("生效条件")
        .description("总是 / 仅潜行时 / 仅不潜行时。KleeSlabs 默认是「总是」。")
        .defaultValue(Mode.ALWAYS)
        .build();

    public final Setting<Boolean> diagnostics = new BoolSetting.Builder()
        .name("失败提示")
        .description("补放失败时在聊天栏说明原因（节流 3 秒），方便定位问题。")
        .defaultValue(true)
        .build();

    public final Setting<Boolean> autoSwap = new BoolSetting.Builder()
        .name("自动切到台阶")
        .description("手上不是对应台阶时，自动切到快捷栏里放着的那一格，放完切回。\n"
            + "关掉后只认当前手持物品。")
        .defaultValue(true)
        .build();

    public final Setting<Boolean> protectCreative = new BoolSetting.Builder()
        .name("创造模式防连破")
        .description("创造模式按住左键会连破，刚补上的半砖会立刻又被挖掉。\n"
            + "开启后补放成功就停一次破坏（松开再按即可继续），生存模式完全不受影响。")
        .defaultValue(true)
        .build();

    public final Setting<Integer> placeDelayTicks = new IntSetting.Builder()
        .name("补放延迟(tick)")
        .description("破坏完成后等几 tick 再补放单层台阶。0 = 下一 tick 立刻放（最快，约 50ms）；\n"
            + "1 = 默认；2 = 旧行为最稳。若调到 0 后偶发不生效，调回 1~2。")
        .defaultValue(1).min(0).max(5).sliderRange(0, 5)
        .build();

    public final Setting<Boolean> silentPlace = new BoolSetting.Builder()
        .name("无感补放")
        .description("补放单层台阶时不挥手、不播放放置音效，尽量接近「只挖掉一半」。\n"
            + "★ 破坏音效和粒子照常保留；把台阶放副手还能省掉切栏发包，最无感。")
        .defaultValue(true)
        .build();

    public final Setting<Boolean> halfHighlight = new BoolSetting.Builder()
        .name("半边高亮")
        .description("准心指向双层台阶时，只框住会被拆掉的那一半（纯视觉，任何服务器可用）。")
        .defaultValue(true)
        .build();

    public final Setting<SettingColor> highlightColor = new ColorSetting.Builder()
        .name("高亮颜色")
        .description("半边高亮线框的颜色。")
        .defaultValue(new SettingColor(255, 190, 60, 255))
        .build();

    /** 供 mixin 读取的模块实例 */
    private static volatile BetterSlab INSTANCE;

    /** 最近一次补放的位置与时间：HitSoundMixin 用它屏蔽放置音效 */
    public static volatile long LAST_PLACE_MS = 0L;
    public static volatile BlockPos LAST_PLACE_POS = null;
    /** 还能拦几次：客户端本地预测 + 服务端广播各一次 */
    public static volatile int LAST_PLACE_LEFT = 0;

    /**
     * 屏蔽「补放单层台阶」产生的放置音效。
     *
     * <p>HitSoundMixin 挂在 SoundManager.play 的 HEAD，直接 setReturnValue(NOT_STARTED)，
     * 所以客户端本地预测播放的和服务端广播的 ClientboundSoundPacket 都能挡住，
     * 且不会像 Meteor 的 PlaySoundEvent 那样破坏上游 handle() 导致断线。
     */
    public static boolean interceptPlaceSound(SoundInstance sound) {
        BetterSlab self = INSTANCE;
        if (self == null || !self.isActive() || !self.silentPlace.get()) return false;
        if (sound == null) return false;

        long t = LAST_PLACE_MS;
        long now = System.currentTimeMillis();
        if (t == 0L || now < t || now - t > 1200L || LAST_PLACE_LEFT <= 0) return false;
        BlockPos pos = LAST_PLACE_POS;
        if (pos == null) return false;

        double dx = sound.getX() - (pos.getX() + 0.5);
        double dy = sound.getY() - (pos.getY() + 0.5);
        double dz = sound.getZ() - (pos.getZ() + 0.5);
        if (dx * dx + dy * dy + dz * dz > 2.25) return false;   // 1.5 格内
        if (sound.getSource() != SoundSource.BLOCKS) return false;

        // 破坏 / 敲击 / 掉落音效保留，只挡放置音
        try {
            Identifier id = sound.getIdentifier();
            String path = (id == null) ? "" : id.getPath();
            if (path.endsWith(".break") || path.contains(".break.")
                || path.endsWith(".hit") || path.endsWith(".fall")) return false;
        }
        catch (Throwable ignored) {
        }

        // 最多挡两次（本地 + 服务端），挡完立刻失效，不误伤后续脚步声
        LAST_PLACE_LEFT--;
        if (LAST_PLACE_LEFT <= 0) LAST_PLACE_MS = 0L;
        return true;
    }

    /** 待补放的单层台阶 */
    private static final class Pending {
        BlockPos pos;
        Item slabItem;
        SlabType leave;      // 要留下的那半
        int hotbarSlot;      // -1 = 主手已拿好；-2 = 副手；>=0 = 需临时切到的快捷栏格
        long deadlineMs;
        /** -1 = 还没确认破坏完成；>0 = 等这些 tick 再放；0 = 可以放 */
        int placeDelay = -1;
        int waitTicks = 0;
    }

    private Pending pending = null;
    private long lastWarnMs = 0L;

    /** 防重复补放：同一格 1.5 秒内不再次 arm，否则单层台阶会被合并回 DOUBLE */
    private BlockPos lastSplitPos = null;
    private long lastSplitMs = 0L;

    /** 自动切栏后延后几 tick 再切回，避免和放置包在同一帧竞争服务端的手持物品状态 */
    private int restoreSlot = -1;
    private int restoreDelay = 0;

    public BetterSlab() {
        super(Sanr.SANR, "更好的拆半砖",
            "按准心只拆双层台阶的一半，留下另一半变成单层台阶。纯客户端，任何服务器可用。");
        this.sgMain.add((Setting) this.mode);
        this.sgMain.add((Setting) this.autoSwap);
        this.sgMain.add((Setting) this.protectCreative);
        this.sgMain.add((Setting) this.placeDelayTicks);
        this.sgMain.add((Setting) this.silentPlace);
        this.sgMain.add((Setting) this.halfHighlight);
        this.sgMain.add((Setting) this.highlightColor);
        this.sgMain.add((Setting) this.diagnostics);
        INSTANCE = this;
    }

    @Override
    public void onDeactivate() {
        this.pending = null;
        LAST_PLACE_MS = 0L;
        LAST_PLACE_POS = null;
        LAST_PLACE_LEFT = 0;
        this.lastSplitPos = null;
        this.restoreSlot = -1;
        this.restoreDelay = 0;
    }

    /**
     * 破坏开始/结束的包。
     * START 时方块状态仍是双层台阶（缓存原状态的最后时机）；
     * STOP 是「破坏完成」的确切信号 —— 比轮询客户端预测的 air 窗口可靠得多。
     */
    @EventHandler
    private void onSendPacket(PacketEvent.Send event) {
        if (!modeOk()) return;
        if (!(event.packet instanceof ServerboundPlayerActionPacket pa)) return;

        if (pa.getAction() == ServerboundPlayerActionPacket.Action.ABORT_DESTROY_BLOCK) {
            if (this.pending != null && this.pending.pos.equals(pa.getPos())) this.pending = null;
            return;
        }

        if (pa.getAction() == ServerboundPlayerActionPacket.Action.STOP_DESTROY_BLOCK) {
            Pending p = this.pending;
            if (p != null && p.pos.equals(pa.getPos()) && p.placeDelay < 0) {
                // 延迟可调：0 = 下一 tick 就放；数值大一点更稳（等服务端确认破坏）
                p.placeDelay = this.placeDelayTicks.get();
            }
            return;
        }

        if (pa.getAction() != ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK) return;
        if (mc.level == null || mc.player == null) return;

        BlockState st = mc.level.getBlockState(pa.getPos());
        if (!isDoubleSlab(st)) return;
        if (this.pending != null && this.pending.pos.equals(pa.getPos())) return;
        arm(pa.getPos(), st);
    }

    /** 双层台阶（用属性判断，模组台阶也认） */
    private static boolean isDoubleSlab(BlockState st) {
        try {
            return st.hasProperty(BlockStateProperties.SLAB_TYPE)
                && st.getValue(BlockStateProperties.SLAB_TYPE) == SlabType.DOUBLE;
        }
        catch (Throwable ignored) {
            return false;
        }
    }

    /** 记录一次待补放；手上/快捷栏完全没有对应台阶时不启用，让原版正常挖掉整个方块 */
    private void arm(BlockPos pos, BlockState st) {
        // 客户端状态同步有延迟，刚补放完可能还显示 DOUBLE —— 重复排队会把
        // 单层台阶又合并回双层（SlabBlock.getStateForPlacement 的同类型合并逻辑）
        if (this.lastSplitPos != null && this.lastSplitPos.equals(pos)
            && System.currentTimeMillis() - this.lastSplitMs < 1500L) return;

        Item needed = Item.byBlock(st.getBlock());
        if (needed == Items.AIR) return;

        int slot = findSlabSlot(needed);
        if (slot == Integer.MIN_VALUE) {
            if (hasSlabInBackpack(needed)) {
                warnOnce("§7[更好的拆半砖] §e台阶在背包里，放到快捷栏才能补放半砖");
            }
            return;
        }

        double hy = 0.5;
        if (mc.hitResult instanceof BlockHitResult bhr && bhr.getBlockPos().equals(pos)) {
            hy = bhr.getLocation().y - pos.getY();
        }

        Pending p = new Pending();
        p.pos = pos.immutable();
        p.slabItem = needed;
        // 命中上半 → 拆掉上半、留 BOTTOM；命中下半 → 留 TOP
        p.leave = (hy > 0.5) ? SlabType.BOTTOM : SlabType.TOP;
        p.hotbarSlot = slot;
        p.deadlineMs = System.currentTimeMillis() + 15_000L;
        this.pending = p;
    }

    /**
     * @return -1 主手已拿好；-2 副手拿着；0..8 快捷栏槽位；
     *         Integer.MIN_VALUE 找不到（或不允许自动切栏）
     */
    private int findSlabSlot(Item needed) {
        if (mc.player == null) return Integer.MIN_VALUE;
        Inventory inv = mc.player.getInventory();

        ItemStack main = mc.player.getMainHandItem();
        if (!main.isEmpty() && main.getItem() == needed) return -1;

        ItemStack off = mc.player.getOffhandItem();
        if (!off.isEmpty() && off.getItem() == needed) return -2;

        if (!this.autoSwap.get()) return Integer.MIN_VALUE;
        for (int i = 0; i < 9; i++) {
            ItemStack s = inv.getItem(i);
            if (!s.isEmpty() && s.getItem() == needed) return i;
        }
        return Integer.MIN_VALUE;
    }

    private boolean hasSlabInBackpack(Item needed) {
        if (mc.player == null) return false;
        Inventory inv = mc.player.getInventory();
        for (int i = 9; i < 36 && i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (!s.isEmpty() && s.getItem() == needed) return true;
        }
        return false;
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (mc.player == null || mc.level == null || mc.gameMode == null) return;

        tickRestoreSlot();
        tickPending();

        // 兜底：按住左键且准心指向双层台阶就 arm。
        // 不依赖 isDestroying()（创造模式连破时它是 false）或包事件是否投递。
        if (modeOk() && this.pending == null
            && mc.options.keyAttack.isDown()
            && mc.hitResult instanceof BlockHitResult bhr) {
            BlockPos pos = bhr.getBlockPos();
            BlockState st = mc.level.getBlockState(pos);
            if (isDoubleSlab(st)) arm(pos, st);
        }
    }

    /** 客户端把方块预测成空气 / 收到 STOP 后，延迟几 tick 再补一个单层台阶 */
    private void tickPending() {
        Pending p = this.pending;
        if (p == null) return;

        if (System.currentTimeMillis() > p.deadlineMs) {
            warnOnce("§7[更好的拆半砖] §c破坏一直没完成或被服务端拒绝，已跳过补放");
            this.pending = null;
            return;
        }

        if (p.placeDelay > 0) {
            p.placeDelay--;
            return;
        }

        BlockState st = mc.level.getBlockState(p.pos);
        boolean placeable = st.isAir() || st.canBeReplaced();

        if (p.placeDelay < 0) {
            // 还没收到 STOP：客户端预测的 air 窗口可能稍纵即逝，抓住就转成延迟
            if (placeable) p.placeDelay = this.placeDelayTicks.get();
            return;
        }

        if (!placeable) {
            // 客户端 destroyBlock 会立即把本地设成 air；若这里不是 air，多半是
            // 服务端回滚了破坏。给 1 秒网络延迟余量后放弃，立刻清空 pending，
            // 别让一次失败把后续 15 秒的拆半砖全卡住。
            if (++p.waitTicks > 20) {
                warnOnce("§7[更好的拆半砖] §c破坏未完成或被服务端拒绝，已跳过补放");
                this.pending = null;
            }
            return;
        }

        this.pending = null;
        if (mc.getConnection() == null) return;

        // ★ 放置前重新校验：挖掘期间玩家可能换过快捷栏物品
        int slot = findSlabSlot(p.slabItem);
        if (slot == Integer.MIN_VALUE) {
            warnOnce("§7[更好的拆半砖] §c快捷栏里没有对应台阶，补放取消");
            return;
        }

        Inventory inv = mc.player.getInventory();
        int oldSlot = inv.getSelectedSlot();
        boolean swapped = slot >= 0 && slot != oldSlot;
        InteractionHand hand = (slot == -2) ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;

        if (swapped) {
            inv.setSelectedSlot(slot);
            mc.getConnection().send(new ServerboundSetCarriedItemPacket(slot));
            // 延后切回，别和放置包挤在同一帧；只记第一次切栏之前的原槽位
            if (this.restoreSlot < 0) this.restoreSlot = oldSlot;
            this.restoreDelay = 2;
        }

        // 假命中：指向那个空气格本身（服务端只校验命中点在格中心 ±1 内，不要求格内有方块）。
        // 点击面 DOWN → SlabType.TOP；点击面 UP → SlabType.BOTTOM。
        Direction face = (p.leave == SlabType.TOP) ? Direction.DOWN : Direction.UP;
        double y = p.pos.getY() + ((p.leave == SlabType.TOP) ? 0.75 : 0.25);
        Vec3 loc = new Vec3(p.pos.getX() + 0.5, y, p.pos.getZ() + 0.5);
        BlockHitResult hit = new BlockHitResult(loc, face, p.pos, false);

        InteractionResult result;
        try {
            result = mc.gameMode.useItemOn(mc.player, hand, hit);
        }
        catch (Throwable t) {
            result = InteractionResult.FAIL;
        }

        if (result == null || !result.consumesAction()) {
            warnOnce("§7[更好的拆半砖] §c补放单层台阶失败，请确认手上/快捷栏有对应台阶");
        }
        else {
            if (!this.silentPlace.get()) mc.player.swing(hand);
            LAST_PLACE_MS = System.currentTimeMillis();
            LAST_PLACE_POS = p.pos;
            LAST_PLACE_LEFT = 2;
            this.lastSplitPos = p.pos;
            this.lastSplitMs = System.currentTimeMillis();

            // 创造模式按住左键会连破，刚补上的半砖马上又没了 —— 停一次破坏即可。
            if (this.protectCreative.get() && mc.player.isCreative()) {
                try {
                    mc.gameMode.stopDestroyBlock();
                }
                catch (Throwable ignored) {
                }
            }
        }
    }

    private void tickRestoreSlot() {
        if (this.restoreSlot < 0) return;
        if (--this.restoreDelay > 0) return;
        int slot = this.restoreSlot;
        this.restoreSlot = -1;
        if (mc.player == null || mc.getConnection() == null) return;
        try {
            mc.player.getInventory().setSelectedSlot(slot);
            mc.getConnection().send(new ServerboundSetCarriedItemPacket(slot));
        }
        catch (Throwable ignored) {
        }
    }

    @EventHandler
    private void onRender3D(Render3DEvent event) {
        if (!this.halfHighlight.get() || !modeOk()) return;
        if (mc.level == null || mc.player == null) return;
        if (!(mc.hitResult instanceof BlockHitResult bhr)) return;

        BlockPos pos = bhr.getBlockPos();
        BlockState st = mc.level.getBlockState(pos);
        if (!isDoubleSlab(st)) return;
        if (findSlabSlot(Item.byBlock(st.getBlock())) == Integer.MIN_VALUE) return;

        double hy = bhr.getLocation().y - pos.getY();
        double y0 = (hy > 0.5) ? pos.getY() + 0.5 : pos.getY();
        double y1 = y0 + 0.5;
        double x0 = pos.getX() - 0.002, x1 = pos.getX() + 1.002;
        double z0 = pos.getZ() - 0.002, z1 = pos.getZ() + 1.002;
        y0 -= 0.002;
        y1 += 0.002;

        Color c = this.highlightColor.get();
        line(event, x0, y0, z0, x1, y0, z0, c);
        line(event, x1, y0, z0, x1, y0, z1, c);
        line(event, x1, y0, z1, x0, y0, z1, c);
        line(event, x0, y0, z1, x0, y0, z0, c);
        line(event, x0, y1, z0, x1, y1, z0, c);
        line(event, x1, y1, z0, x1, y1, z1, c);
        line(event, x1, y1, z1, x0, y1, z1, c);
        line(event, x0, y1, z1, x0, y1, z0, c);
        line(event, x0, y0, z0, x0, y1, z0, c);
        line(event, x1, y0, z0, x1, y1, z0, c);
        line(event, x1, y0, z1, x1, y1, z1, c);
        line(event, x0, y0, z1, x0, y1, z1, c);
    }

    private static void line(Render3DEvent e, double ax, double ay, double az,
                             double bx, double by, double bz, Color c) {
        e.renderer.line(ax, ay, az, bx, by, bz, c);
    }

    private boolean modeOk() {
        if (mc.player == null) return false;
        boolean sneak = mc.player.isShiftKeyDown();
        switch (this.mode.get()) {
            case ONLY_SNEAK:
                return sneak;
            case ONLY_NOT_SNEAK:
                return !sneak;
            default:
                return true;
        }
    }

    private void warnOnce(String msg) {
        if (!this.diagnostics.get()) return;
        long now = System.currentTimeMillis();
        if (now - this.lastWarnMs < 3000L) return;
        this.lastWarnMs = now;
        info(msg);
    }
}
