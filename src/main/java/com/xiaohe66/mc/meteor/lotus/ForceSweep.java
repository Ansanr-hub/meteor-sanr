/*
 * sanr：强制横扫（纯客户端）
 *
 * <p>26.2 的服务端横扫判定 Player.isSweepAttack(...) 有五个硬条件，纯客户端改不了。
 * 但服务端每次 Player.attack() 都会 onAttack() → resetOnlyAttackStrengthTicker()，
 * 也就是「每次攻击都重置攻击冷却、拿满额伤害」。
 * 因此只要在同一 tick 内对身前扇形里的所有目标各调用一次 gameMode.attack()，
 * 就能得到等价于横扫的效果：一次挥剑、扇形内多个目标、每个满额伤害，
 * 而且不依赖横扫附魔 / onGround / 移动速度等条件。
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
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.network.protocol.game.ServerboundAttackPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;

import java.util.ArrayList;
import java.util.List;

/** 强制横扫：同一 tick 对身前扇形内所有目标各打一下（满额伤害）。 */
public class ForceSweep extends Module {

    public enum Trigger {
        ON_ATTACK("攻击时"),
        CONTINUOUS("持续"),
        ON_HOLD_RIGHT("按住右键时");

        private final String label;
        Trigger(String label) { this.label = label; }
        @Override public String toString() { return this.label; }
    }

    private final SettingGroup sg = this.settings.getDefaultGroup();

    public final Setting<Trigger> trigger = new EnumSetting.Builder<Trigger>()
        .name("触发方式")
        .description("攻击时 / 持续 / 按住右键时。")
        .defaultValue(Trigger.ON_ATTACK)
        .build();

    public final Setting<Integer> interval = new IntSetting.Builder()
        .name("间隔(tick)")
        .description("持续模式的触发间隔。")
        .defaultValue(4).min(1).max(40).sliderRange(1, 20)
        .visible(() -> this.trigger.get() == Trigger.CONTINUOUS)
        .build();

    public final Setting<Double> range = new meteordevelopment.meteorclient.settings.DoubleSetting.Builder()
        .name("范围(格)")
        .description("扇形攻击的半径。")
        .defaultValue(3.0).min(1.0).max(6.0).sliderRange(1.0, 5.0)
        .build();

    public final Setting<Integer> arc = new IntSetting.Builder()
        .name("扇形角度(度)")
        .description("身前多少度内的目标会被命中。原版横扫约 90°。")
        .defaultValue(120).min(30).max(360).sliderRange(30, 360)
        .build();

    public final Setting<Boolean> swing = new BoolSetting.Builder()
        .name("挥剑动画")
        .description("播放手臂挥动动画。")
        .defaultValue(true)
        .build();

    public final Setting<Boolean> particles = new BoolSetting.Builder()
        .name("横扫粒子")
        .description("在身前生成横扫粒子。")
        .defaultValue(true)
        .build();

    public final Setting<Boolean> sound = new BoolSetting.Builder()
        .name("播放音效")
        .description("播放横扫音效。")
        .defaultValue(true)
        .build();

    public final Setting<Boolean> requireSword = new BoolSetting.Builder()
        .name("仅剑触发")
        .description("开启则只在主手持剑时生效；关掉任何物品都能横扫。")
        .defaultValue(false)
        .build();

    public final Setting<Boolean> players = new BoolSetting.Builder()
        .name("打玩家")
        .description("是否把玩家作为目标。")
        .defaultValue(true)
        .build();

    public final Setting<Boolean> mobs = new BoolSetting.Builder()
        .name("打生物")
        .description("是否把生物作为目标。")
        .defaultValue(true)
        .build();

    /** 目标列表复用，避免每帧 new */
    private final List<Entity> targets = new ArrayList<>();
    private int tickCount = 0;
    private boolean wasAttack = false;

    public ForceSweep() {
        super(Sanr.SANR, "强制横扫", "同一 tick 对身前扇形内所有目标攻击（满额伤害，无需横扫附魔）。");
        this.sg.add((Setting) this.trigger);
        this.sg.add((Setting) this.interval);
        this.sg.add((Setting) this.range);
        this.sg.add((Setting) this.arc);
        this.sg.add((Setting) this.swing);
        this.sg.add((Setting) this.particles);
        this.sg.add((Setting) this.sound);
        this.sg.add((Setting) this.requireSword);
        this.sg.add((Setting) this.players);
        this.sg.add((Setting) this.mobs);
    }

    @Override
    public void onDeactivate() {
        this.tickCount = 0;
        this.wasAttack = false;
        this.targets.clear();
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (mc.player == null || mc.level == null || mc.gameMode == null || mc.options == null) return;
        if (mc.gui != null && mc.gui.screen() != null) return;

        if (this.requireSword.get()) {
            ItemStack held = mc.player.getMainHandItem();
            if (!held.is(net.minecraft.tags.ItemTags.SWORDS)) return;
        }

        boolean doIt = false;
        switch (this.trigger.get()) {
            case CONTINUOUS -> {
                if (++this.tickCount >= Math.max(1, this.interval.get())) {
                    this.tickCount = 0;
                    doIt = true;
                }
            }
            case ON_HOLD_RIGHT -> doIt = mc.options.keyUse.isDown();
            default -> {
                boolean now = mc.options.keyAttack.isDown();
                doIt = now && !this.wasAttack;   // 按下沿
                this.wasAttack = now;
            }
        }
        if (doIt) fire();
    }

    /** 同一 tick：先收集扇形内目标，再一次性全部攻击。 */
    private void fire() {
        collectTargets();
        if (this.targets.isEmpty()) {
            // 没有目标也要有横扫表现（用户要的"没怪也扫"）
            playVisual();
            return;
        }

        // ★ 直接发攻击包，不走 gameMode.attack()：
        //   gameMode.attack() 内部还会调本地 Player.attack()，
        //   那会触发本地顿悟/横扫预测并 resetAttackStrengthTicker，
        //   导致后面几个包在客户端侧被"已经攻击过"的假象干扰，出现时有时无的掉伤害。
        //   直接发包让服务端统一处理，每个包都独立、满额。
        for (Entity e : this.targets) {
            mc.getConnection().send(new ServerboundAttackPacket(e.getId()));
        }

        // 挥剑动画靠本地 swing，不影响服务端判定
        if (this.swing.get()) mc.player.swing(InteractionHand.MAIN_HAND);
        this.targets.clear();
        playVisual();
    }

    /** 横扫表现：粒子 + 音效（有目标时挥剑已经在 fire 里做了） */
    private void playVisual() {
        if (this.swing.get()) mc.player.swing(InteractionHand.MAIN_HAND);

        if (this.particles.get()) {
            float yawRad = mc.player.getYRot() * ((float) Math.PI / 180f);
            double fx = -Math.sin(yawRad);
            double fz = Math.cos(yawRad);
            mc.level.addParticle(ParticleTypes.SWEEP_ATTACK,
                mc.player.getX() + fx, mc.player.getY(0.5), mc.player.getZ() + fz,
                fx, 0.0, fz);
        }
        if (this.sound.get()) {
            mc.level.playSound(mc.player, mc.player.getX(), mc.player.getY(), mc.player.getZ(),
                SoundEvents.PLAYER_ATTACK_SWEEP, mc.player.getSoundSource(), 1f, 1f);
        }
    }

    /** 收集身前扇形内的可攻击目标 */
    private void collectTargets() {
        this.targets.clear();
        double r = this.range.get();
        Vec3 eye = mc.player.getEyePosition();

        AABB box = new AABB(
            mc.player.getX() - r, mc.player.getY() - r, mc.player.getZ() - r,
            mc.player.getX() + r, mc.player.getY() + r, mc.player.getZ() + r);

        // 视线水平方向（与 MC 的 yaw 一致：yaw=0 朝 +Z）
        float yawRad = mc.player.getYRot() * ((float) Math.PI / 180f);
        double fx = -Math.sin(yawRad);
        double fz = Math.cos(yawRad);
        double halfArcCos = Math.cos(Math.toRadians(this.arc.get() * 0.5));

        for (Entity e : mc.level.getEntities(mc.player, box)) {
            if (e == mc.player || e == mc.getCameraEntity() || !e.isAlive()) continue;
            if (!(e instanceof LivingEntity)) continue;
            if (e instanceof Player && !this.players.get()) continue;
            if (!(e instanceof Player) && !this.mobs.get()) continue;
            if (e.distanceTo(mc.player) > r) continue;

            // 扇形判定：目标方向与视线的夹角
            Vec3 d = e.getEyePosition().subtract(eye).horizontal();
            if (d.lengthSqr() < 1e-6) continue;
            d = d.normalize();
            if (d.x * fx + d.z * fz < halfArcCos) continue;

            this.targets.add(e);
        }
    }
}
