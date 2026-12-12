/*
 * sanr：一格高
 *
 * 要的效果：**一直保持 1 格高**（碰撞箱 0.6），头顶有没有方块都一样；
 * 站在 1 格高的缝前面原地按一下就能直接进去，不用跳、不用助跑。
 *
 * 两种实现方式（设置里切）：
 *   · 鞘翅滑翔：把玩家强制置为滑翔状态（isFallFlying → 碰撞箱 0.6 高），
 *     并按视线方向往前推，适合穿窄缝。服务端要靠 START_FALL_FLYING 包同步。
 *   · 爬行姿态：把姿态设成 SWIMMING（0.6 高）+ 游泳标志，
 *     平地上能正常走，不停下来也不会站起来。
 *
 * ★ 关键点：原版每刻都会按碰撞情况重算姿态（Player.updatePlayerPose），
 *   所以「保持一格」必须**每刻重新施加**，否则一离开天花板就站回去了。
 */
package com.xiaohe66.mc.meteor.lotus;

import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.DoubleSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

public class ElytraSqueeze extends Module {

    private final SettingGroup sgGeneral = this.settings.createGroup("常规");

    /** true = 鞘翅滑翔（能往前推）；false = 爬行姿态（平地能走） */
    public final Setting<Boolean> useElytra = new BoolSetting.Builder()
        .name("用鞘翅滑翔")
        .description("开：强制滑翔姿态（碰撞箱 0.6 高），并按视线方向往前推，适合穿窄缝。\\n"
            + "关：用爬行姿态，碰撞箱同样 0.6 高，但能在平地正常走。")
        .defaultValue(true)
        .build();

    /** 一直保持 1 格高（每刻重新施加，头顶没方块也不站起来） */
    public final Setting<Boolean> keepOneBlock = new BoolSetting.Builder()
        .name("一直保持一格高")
        .description("每刻都重新施加姿态，所以头顶没有方块时也不会站起来。\\n"
            + "关掉 = 只在开模块那一刻施加一次。")
        .defaultValue(true)
        .build();

    public final Setting<Double> speed = new DoubleSetting.Builder()
        .name("推进速度")
        .description("鞘翅模式下每刻沿视线方向推多少格。0.3 ~ 0.5 最稳，太大服务端会拉回。")
        .defaultValue(0.35)
        .range(0.05, 1.5)
        .sliderRange(0.1, 0.8)
        .visible(this.useElytra::get)
        .build();

    public final Setting<Integer> ticks = new IntSetting.Builder()
        .name("推进刻数")
        .description("鞘翅模式下推多少刻（20 刻 = 1 秒）。0 = 不自动推，只保持滑翔。")
        .defaultValue(10)
        .range(0, 60)
        .sliderRange(0, 30)
        .visible(this.useElytra::get)
        .build();

    public final Setting<Boolean> keepHeight = new BoolSetting.Builder()
        .name("推进时保持高度")
        .description("推进期间把垂直速度清零，避免往下掉。")
        .defaultValue(true)
        .visible(this.useElytra::get)
        .build();

    private int timer = 0;
    private int glideRetry = 0;

    public ElytraSqueeze() {
        super(Sanr.SANR, "一格高",
            "一直保持 1 格高（碰撞箱 0.6），原地就能钻进 1 格高的缝隙；头顶没方块也不会站起来。");
        this.sgGeneral.add((Setting) this.useElytra);
        this.sgGeneral.add((Setting) this.keepOneBlock);
        this.sgGeneral.add((Setting) this.speed);
        this.sgGeneral.add((Setting) this.ticks);
        this.sgGeneral.add((Setting) this.keepHeight);
    }

    @Override
    public void onActivate() {
        this.timer = 0;
        this.glideRetry = 0;
        if (mc.player == null || mc.level == null) {
            if (this.isActive()) toggle();
            return;
        }
        if (this.useElytra.get() && !hasElytra()) {
            warning("胸甲不是鞘翅，滑翔模式用不了 —— 已在设置里关掉「用鞘翅滑翔」就能用爬行模式");
        }
        applyOnce();
    }

    private boolean hasElytra() {
        try {
            return mc.player.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA);
        }
        catch (Throwable t) {
            return false;
        }
    }

    /** 施加一次「一格高」状态 */
    private void applyOnce() {
        if (mc.player == null) return;
        if (this.useElytra.get() && hasElytra()) {
            forceGlide();
            return;
        }
        // 爬行姿态：0.6 高，平地也能走
        mc.player.setPose(Pose.SWIMMING);
        mc.player.setSwimming(true);
    }

    /**
     * 强制进入滑翔：本地置标志 + 补一个 START_FALL_FLYING 包。
     *
     * <p>只调 startFallFlying() 不够 —— 那个只改客户端状态，
     * 服务端还按走路算，移动会被当成非法位置拉回。
     */
    private void forceGlide() {
        try {
            if (mc.player == null) return;
            if (!mc.player.isFallFlying()) {
                mc.player.startFallFlying();
                if (mc.player.connection != null) {
                    mc.player.connection.send(new ServerboundPlayerCommandPacket(
                        mc.player,
                        ServerboundPlayerCommandPacket.Action.START_FALL_FLYING));
                }
            }
        }
        catch (Throwable t) {
            warning("进入滑翔失败：%s", String.valueOf(t));
        }
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (mc.player == null || mc.level == null) {
            if (this.isActive()) toggle();
            return;
        }

        // ★ 一直一格高：原版每刻会重算姿态，必须每刻重新压回去
        if (this.keepOneBlock.get() && this.timer % 1 == 0) {
            applyOnce();
        }

        if (!this.useElytra.get()) return;

        // 滑翔状态偶尔会被服务端掐掉，每 5 刻补一次
        if (!mc.player.isFallFlying()) {
            if (this.glideRetry++ % 5 == 0) forceGlide();
        }

        int limit = this.ticks.get();
        if (limit <= 0 || this.timer >= limit) {
            this.timer++;
            return;
        }
        this.timer++;

        Vec3 look = mc.player.getLookAngle();
        double len = Math.sqrt(look.x * look.x + look.z * look.z);
        if (len < 1.0E-4) return;

        double sp = this.speed.get();
        double vy = this.keepHeight.get() ? 0.0 : mc.player.getDeltaMovement().y;
        mc.player.setDeltaMovement(look.x / len * sp, vy, look.z / len * sp);
    }
}
