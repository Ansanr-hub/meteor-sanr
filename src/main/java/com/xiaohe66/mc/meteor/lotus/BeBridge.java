/*
 * sanr：BE 搭路
 *
 * <p>纯客户端实现，不写 mixin、不改服务端、不需要服务端装任何 mod。
 * 参考 Pro Placer 的 reach-around placement：客户端构造假 BlockHitResult
 * 走 gameMode.useItemOn 正常发包，服务端只看到一次普通放置。
 */
package com.xiaohe66.mc.meteor.lotus;

import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.EnumSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.lang.reflect.Field;

/**
 * 「BE 搭路」
 *
 * <p>准心指向空气 + 低头 + 按住右键时，沿<b>实际视线的水平分量</b>逐格往外找空格放置，
 * 方向连续（不是 getDirection() 的四方向量化），所以斜向和转弯都能跟住。
 *
 * <p>连放（第二格起）才锁定放置朝向与高度层；单点右键不锁，每次都按当前视角/脚下高度放。
 */
public class BeBridge extends Module {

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

    /** 放置记忆朝向的三种模式 */
    public enum FacingMemory {
        HOLD("按住右键期间"),
        KEEP("一直保持"),
        OFF("关闭");

        private final String label;

        FacingMemory(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return this.label;
        }
    }

    private final SettingGroup sgMain = this.settings.createGroup("搭路");

    public final Setting<Mode> mode = new EnumSetting.Builder<Mode>()
        .name("生效条件")
        .description("总是 / 仅潜行时 / 仅不潜行时。")
        .defaultValue(Mode.ALWAYS)
        .build();

    public final Setting<Integer> reach = new IntSetting.Builder()
        .name("延伸距离(格)")
        .description("按住右键不动时，方块最多能沿视线方向铺出去几格（受交互距离限制）。\n"
            + "调大 = 手更长。转弯/斜向会跟着视线连续变化。")
        .defaultValue(3).min(1).max(8).sliderRange(1, 8)
        .build();

    public final Setting<Boolean> flatBridge = new BoolSetting.Builder()
        .name("水平搭路")
        .description("① 锁定同一高度层：走上刚放的方块也不会把下一格抬成楼梯；\n"
            + "② 台阶/楼梯按水平正放（下半），不再倒置。\n"
            + "★ 高度层同样只在按住右键连放时锁定；单点右键不锁。\n"
            + "关掉则恢复基岩版的倒置台阶 + 跟随脚下高度。")
        .defaultValue(true)
        .build();

    public final Setting<FacingMemory> facingMemory = new EnumSetting.Builder<FacingMemory>()
        .name("放置记忆朝向")
        .description("连放时记住第一次的放置朝向，方块（台阶/楼梯）朝向不再随视角微动。\n"
            + "按住右键期间：松开就重新记忆；一直保持：直到手动重置或关模块；关闭：每格都跟随当前视角。\n"
            + "★ 只在「按住右键连放」时锁定（第二格起生效）；单点右键不锁，每次都按当前视角放。\n"
            + "★ 连放时锁定朝向：视角小幅抖动不歪，超过「转向阈值」的大转弯会自动重新记忆。")
        .defaultValue(FacingMemory.HOLD)
        .build();

    public final Setting<Boolean> lockDirection = new BoolSetting.Builder()
        .name("记忆延伸方向")
        .description("★ 默认开：连放时沿第一次的方向铺，视角小幅抖动也不会把路带歪。\n"
            + "这就是「放置记忆朝向」的主要效果；关掉则只锁方块朝向（普通方块看不出差别）。")
        .defaultValue(true)
        .build();

    public final Setting<Integer> turnThreshold = new IntSetting.Builder()
        .name("转向阈值(度)")
        .description("记忆朝向生效期间，当前视线与记忆方向夹角超过这个角度，就当作主动转弯并重新记忆。\n"
            + "默认 35：小幅偏头保持直线，明显转身能跟着转。0 = 完全锁死不跟随转弯。")
        .defaultValue(35).min(0).max(90).sliderRange(0, 90)
        .build();

    public final ButtonSetting resetFacing = new ButtonSetting(
        "重置记忆朝向",
        "清掉已记住的朝向与高度层，下一次放置会重新记忆。",
        "重置", () -> {
            this.rememberedFace = null;
            this.bridgeY = Integer.MIN_VALUE;
            this.placedInHold = 0;
        });

    public final Setting<Integer> minPitch = new IntSetting.Builder()
        .name("最低低头角度")
        .description("俯视角达到这个角度才触发搭路，避免平视时误放。调低可以搭得更远。")
        .defaultValue(45).min(0).max(90).sliderRange(0, 90)
        .build();

    public final Setting<Integer> placeInterval = new IntSetting.Builder()
        .name("放置间隔(tick)")
        .description("按住右键时每多少 tick 放一次。1 = 每 tick（≈20 格/秒）。\n"
            + "★ 每格都会等服务端确认后才作为下一格锚点，确认与下一格放置在同一 tick 完成，\n"
            + "   所以 1 tick 既能跑满速又不会因回退而吞方块。\n"
            + "数值太小在部分服务器可能被反作弊盯上，遇到就调 2~3。")
        .defaultValue(1).min(1).max(20).sliderRange(1, 10)
        .build();

    public final Setting<Boolean> blockVanillaUse = new BoolSetting.Builder()
        .name("接管原版右键")
        .description("搭路生效期间把 Minecraft.rightClickDelay 保持为 4，阻止原版 startUseItem，\n"
            + "避免同一次右键既被原版使用物品、又被我们放方块。关掉后由原版自行处理。")
        .defaultValue(true)
        .build();

    private int bridgeCooldown = 0;

    /** 上次放下的格子：悬空/站在边缘时作为新的锚点，保证转弯连续 */
    private BlockPos lastPlaced = null;

    /** 记住的放置朝向 + 当时的水平视线方向 */
    private Direction rememberedFace = null;
    private double rememberedDx = 0.0, rememberedDz = 0.0;

    /** 水平搭路锁定的高度层；MIN_VALUE = 还没锁定 */
    private int bridgeY = Integer.MIN_VALUE;

    /** 本次按住右键期间成功放下的方块数：0 = 单点，>=1 = 进入连放（才启用锁定） */
    private int placedInHold = 0;

    /**
     * ★ 已发出放置、但还没等到服务端确认的格子。
     *   gameMode.useItemOn 返回 consumesAction() 只是客户端预判，不代表服务端真放成了；
     *   立刻按它推进锚点会出现「方块出现 1 秒又消失」（服务端回退 + 客户端按幽灵方块续铺）。
     */
    private BlockPos pendingTarget = null;
    private int pendingTicks = 0;

    /** Minecraft.rightClickDelay 是 private，反射缓存一次 */
    private static Field fRightClickDelay = null;
    private static boolean rightClickDelayProbed = false;

    public BeBridge() {
        super(Sanr.SANR, "BE 搭路",
            "基岩版式伸手搭路：沿视线连续延伸、水平搭路、放置记忆朝向。纯客户端，任何服务器可用。");
        this.sgMain.add((Setting) this.mode);
        this.sgMain.add((Setting) this.reach);
        this.sgMain.add((Setting) this.flatBridge);
        this.sgMain.add((Setting) this.minPitch);
        this.sgMain.add((Setting) this.placeInterval);
        this.sgMain.add((Setting) this.facingMemory);
        this.sgMain.add((Setting) this.lockDirection);
        this.sgMain.add((Setting) this.turnThreshold);
        this.sgMain.add((Setting) this.resetFacing);
        this.sgMain.add((Setting) this.blockVanillaUse);
    }

    @Override
    public void onDeactivate() {
        this.bridgeCooldown = 0;
        this.lastPlaced = null;
        this.rememberedFace = null;
        this.bridgeY = Integer.MIN_VALUE;
        this.placedInHold = 0;
        this.pendingTarget = null;
        this.pendingTicks = 0;
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (mc.player == null || mc.level == null || mc.gameMode == null) return;

        // ★ 只要模块开着、按住右键、手上拿方块、没开界面，就无条件接管原版右键。
        //   否则准心短暂命中刚放的方块时 tickBridge 会 return，原版 startUseItem
        //   就自己贴一个方块到侧面/上面 —— 那一格既不受水平层管，也不受记忆朝向管。
        if (this.blockVanillaUse.get() && mc.gui != null && mc.gui.screen() == null
            && mc.options.keyUse.isDown()
            && mc.player.getMainHandItem().getItem() instanceof BlockItem) {
            forceRightClickDelay();
        }

        tickBridge();
    }

    private void tickBridge() {
        if (!modeOk()) return;
        if (mc.gui == null || mc.gui.screen() != null) return;   // 26.2 拿当前界面
        if (!mc.options.keyUse.isDown()) {
            this.bridgeCooldown = 0;
            if (this.facingMemory.get() != FacingMemory.KEEP) {
                this.rememberedFace = null;
                this.lastPlaced = null;
            }
            this.bridgeY = Integer.MIN_VALUE;   // 每次重新按住右键起一条新的水平路
            this.placedInHold = 0;              // 重新数「单点 / 连放」
            this.pendingTarget = null;
            this.pendingTicks = 0;
            return;
        }
        HitResult hr = mc.hitResult;
        if (hr != null && hr.getType() != HitResult.Type.MISS) return;   // 只在对着空气时
        if (mc.player.getXRot() < this.minPitch.get()) return;

        ItemStack held = mc.player.getMainHandItem();
        if (held.isEmpty() || !(held.getItem() instanceof BlockItem)) return;

        // ★ 方向用「实际视线的水平分量」，不是 getDirection() 的四方向量化 ——
        //   斜向/转弯时方向连续变化，不会在 45° 附近左右横跳。
        Vec3 look = mc.player.getLookAngle();
        double dx = look.x, dz = look.z;
        double len = Math.sqrt(dx * dx + dz * dz);
        if (len < 0.05) return;                    // 几乎垂直看地，没有延伸方向
        dx /= len;
        dz /= len;

        // ★ 等上一格的服务端确认：只有目标格真的变成非空气，才把它记为锚点并继续。
        //   超过 8 tick 还没出现 = 服务端拒绝了，直接放弃这一格，绝不按幽灵方块续铺。
        if (this.pendingTarget != null) {
            if (!mc.level.getBlockState(this.pendingTarget).isAir()) {
                this.lastPlaced = this.pendingTarget.immutable();
                this.placedInHold++;
                this.pendingTarget = null;
                this.pendingTicks = 0;
            } else if (++this.pendingTicks > 8) {
                this.pendingTarget = null;
                this.pendingTicks = 0;
                return;
            } else {
                return;   // 还没确认，这一 tick 不放下一格
            }
        }

        // ★ 单点右键（本次还没放满 1 格）不锁：每格都用当前视角。
        //   第二格起才算「一直右键连放」，才沿用第一格记下的朝向。
        FacingMemory fm = this.facingMemory.get();
        Direction curFace = Direction.fromYRot(mc.player.getYRot());
        boolean memoryOn = (fm != FacingMemory.OFF);
        boolean locking = memoryOn && this.placedInHold >= 1;
        boolean lockDir = this.lockDirection.get();

        if (!memoryOn) {
            this.rememberedFace = null;
        }
        else if (this.rememberedFace == null) {
            // 第一格记下候选朝向与方向（此时 face 等于 curFace，行为与不锁一致）
            this.rememberedFace = curFace;
            this.rememberedDx = dx;
            this.rememberedDz = dz;
        }
        else if (locking && lockDir) {
            // 当前视线与记忆方向的夹角（两者都是归一化的水平单位向量）
            double dot = this.rememberedDx * dx + this.rememberedDz * dz;
            double ang = Math.toDegrees(Math.acos(Math.max(-1.0, Math.min(1.0, dot))));
            int thr = this.turnThreshold.get();
            if (thr > 0 && ang > thr) {
                // 明显转身 = 主动转弯：重新记忆，路跟着转
                this.rememberedFace = curFace;
                this.rememberedDx = dx;
                this.rememberedDz = dz;
            }
            else {
                // 小幅偏头 = 视角抖动：沿用记忆方向，铺出笔直的一排
                dx = this.rememberedDx;
                dz = this.rememberedDz;
            }
        }

        Direction face = (locking && this.rememberedFace != null) ? this.rememberedFace : curFace;

        if (this.bridgeCooldown > 0) {
            this.bridgeCooldown--;
            return;
        }
        this.bridgeCooldown = Math.max(0, this.placeInterval.get() - 1);

        BlockPos onPos = mc.player.onGround()
            ? mc.player.getOnPos() : mc.player.blockPosition().below();

        // ★ 连放锁定期间：锚点固定用「上一格」，沿记忆方向逐格推进。
        //   原来每 tick 都用 getOnPos() 重新算第一个空格，玩家走动 / 站在方块边缘 /
        //   视角抖动都会让锚点漂移，路就分叉突出一格。
        boolean chained = lockDir && locking && this.lastPlaced != null
            && !mc.level.getBlockState(this.lastPlaced).isAir()
            && mc.player.getEyePosition().distanceTo(Vec3.atCenterOf(this.lastPlaced)) < 12.0;

        BlockPos base;
        if (chained) {
            base = this.lastPlaced;
        }
        else if (!mc.level.getBlockState(onPos).isAir()) {
            base = onPos;
        }
        else if (this.lastPlaced != null
            && !mc.level.getBlockState(this.lastPlaced).isAir()
            && mc.player.getEyePosition().distanceTo(Vec3.atCenterOf(this.lastPlaced)) < 12.0) {
            // 站在边缘/悬空时，从上一格继续，转弯也能接上
            base = this.lastPlaced;
        }
        else {
            return;
        }

        // ★ 水平搭路：只在连放第二格起锁死高度层。
        int layerY;
        if (chained) {
            layerY = base.getY();
            this.bridgeY = layerY;
        }
        else if (!this.flatBridge.get()) {
            layerY = base.getY();
            this.bridgeY = Integer.MIN_VALUE;
        }
        else if (this.placedInHold < 1) {
            layerY = base.getY();
            this.bridgeY = layerY;
        }
        else {
            layerY = this.bridgeY;
            if (layerY == Integer.MIN_VALUE || Math.abs(layerY - base.getY()) > 2) {
                layerY = base.getY();
                this.bridgeY = layerY;
            }
        }

        Vec3 eye = mc.player.getEyePosition();
        int maxSteps = this.reach.get();
        BlockPos target = null;

        if (chained) {
            // 严格沿记忆方向推进一格（斜向为对角格），不再每 tick 重扫整排
            int sx = (int) Math.round(this.rememberedDx);
            int sz = (int) Math.round(this.rememberedDz);
            if (sx == 0 && sz == 0) sx = 1;
            BlockPos next = atLayer(base.offset(sx, 0, sz), layerY);
            if (eye.distanceTo(Vec3.atCenterOf(next)) <= 5.5) {
                BlockState st = mc.level.getBlockState(next);
                if (st.isAir() || st.canBeReplaced()) target = next;
            }
        }
        else {
            BlockPos prev = base;
            // 沿视线从近到远找第一个空格：连续按住时逐格往外铺，手能伸到 reach 格
            for (int i = 1; i <= maxSteps; i++) {
                int ox = (int) Math.round(dx * i);
                int oz = (int) Math.round(dz * i);
                BlockPos cand = atLayer(base.offset(ox, 0, oz), layerY);
                if (cand.equals(prev)) continue;
                prev = cand;

                if (eye.distanceTo(Vec3.atCenterOf(cand)) > 5.5) break;
                BlockState st = mc.level.getBlockState(cand);
                if (st.isAir() || st.canBeReplaced()) {
                    target = cand;
                    break;
                }
            }

            if (target == null) {
                // 这一排已经铺满：再往外探一格，够得着就继续铺
                int i = maxSteps + 1;
                BlockPos cand = atLayer(
                    base.offset((int) Math.round(dx * i), 0, (int) Math.round(dz * i)), layerY);
                if (eye.distanceTo(Vec3.atCenterOf(cand)) <= 5.5) {
                    BlockState st = mc.level.getBlockState(cand);
                    if (st.isAir() || st.canBeReplaced()) target = cand;
                }
            }
        }
        if (target == null) return;

        // 水平搭路：hit 点贴格子下部 → 台阶 BOTTOM（正放）；关掉则贴上部 → TOP（BE 倒置）
        double hitY = target.getY() + (this.flatBridge.get() ? 0.25 : 0.75);
        Vec3 loc = new Vec3(
            target.getX() + 0.5 + dx * 0.25,
            hitY,
            target.getZ() + 0.5 + dz * 0.25);

        // ★ 吞物品修复：假命中的 blockPos 必须是「旁边一个实心格」，不是 target 空格本身。
        //   26.2 服务端 BlockPlaceContext 这么算放置格：
        //     replaceClicked = 服务端 hit.blockPos 那格.canBeReplaced()
        //     getClickedPos() = replaceClicked ? hit.blockPos : hit.blockPos.relative(face)
        //   原来传 target（空格）：客户端看着是空气，但服务端若因延迟/他人放置认为是实心，
        //   就会改放到 target.relative(face) —— 物品扣了，目标格却没方块（就是「吞方块」）。
        //   现在传实心邻居 + 指向 target 的面：replaceClicked 恒为 false，
        //   放置格恒等于 hitPos.relative(hitFace) == target，和 target 自身状态无关。
        Direction hitFace = null;
        Direction[] candidates = { face, face.getClockWise(), face.getCounterClockWise(), face.getOpposite() };
        for (Direction d : candidates) {
            BlockPos neighbour = target.relative(d.getOpposite());
            BlockState st = mc.level.getBlockState(neighbour);
            if (!st.isAir() && !st.canBeReplaced()) {
                hitFace = d;
                break;
            }
        }
        BlockPos hitPos = (hitFace == null) ? target : target.relative(hitFace.getOpposite());
        if (hitFace == null) hitFace = face;   // 完全悬空时退化为旧行为
        BlockHitResult hit = new BlockHitResult(loc, hitFace, hitPos, false);

        try {
            InteractionResult r = mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, hit);
            if (r != null && r.consumesAction()) {
                mc.player.swing(InteractionHand.MAIN_HAND);
                // ★ 不在这里推进 lastPlaced / placedInHold，等下一 tick 确认服务端真的放成了
                this.pendingTarget = target.immutable();
                this.pendingTicks = 0;
            }
        }
        catch (Throwable ignored) {
        }
    }

    /** 把候选格强制拉到锁定的水平层 */
    private static BlockPos atLayer(BlockPos pos, int y) {
        return new BlockPos(pos.getX(), y, pos.getZ());
    }

    private void forceRightClickDelay() {
        try {
            if (!rightClickDelayProbed) {
                rightClickDelayProbed = true;
                fRightClickDelay = net.minecraft.client.Minecraft.class.getDeclaredField("rightClickDelay");
                fRightClickDelay.setAccessible(true);
            }
            if (fRightClickDelay != null) fRightClickDelay.setInt(mc, 4);
        }
        catch (Throwable ignored) {
            // 反射拿不到就退化成「原版 + 我们各放各的」，不影响主功能
        }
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
}
