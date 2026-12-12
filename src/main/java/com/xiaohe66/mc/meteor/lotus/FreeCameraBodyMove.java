/*
 * sanr：自由相机 · 本体移动
 */
package com.xiaohe66.mc.meteor.lotus;

import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.CameraType;
import net.minecraft.world.phys.Vec3;

/**
 * 「自由相机本体移动」—— 相机钉在原地，本体照常走动。
 *
 * <p>和 Tweakeroo 的「灵魂出窍」相反：
 * <ul>
 *   <li>灵魂出窍：<b>相机</b>飞出去，本体不动</li>
 *   <li>本模块：<b>相机</b>不动，<b>本体</b>走开（看着自己越走越远）</li>
 * </ul>
 *
 * <p>实现两部分：
 * <ol>
 *   <li>激活时切第三人称 —— 第一人称下本地玩家模型<b>根本不渲染</b>，
 *       不切视角就只能看到"自己消失了"</li>
 *   <li>激活时记下相机位置 {@link #ANCHOR}，由 {@code mixin/CameraAnchorMixin}
 *       每帧把 {@code Camera.update()} 的结果覆盖回这个点（只改位置，不改旋转）</li>
 * </ol>
 */
public class FreeCameraBodyMove extends Module {

    /** 相机锚点（世界坐标）；null = 未激活 */
    public static volatile Vec3 ANCHOR = null;

    /** 开启后本体的累计位移（诊断用） */
    public static volatile net.minecraft.world.phys.Vec3 DELTA = null;

    /** ★ 相机绝对锚点：开启时相机的世界坐标，之后每帧钉回这里 */
    public static volatile net.minecraft.world.phys.Vec3 CAM_ANCHOR = null;

    /** 假相机实体（旧方案，已不用） */
    private net.minecraft.world.entity.Entity camEntity = null;
    private int diagTick = 0;

    /** 开启时的本体位置 */
    private net.minecraft.world.phys.Vec3 startPos = null;

    /** 切第三人称前的视角，退出时还原 */
    private CameraType prevCameraType = null;

    public final SettingGroup sgMain = this.settings.getDefaultGroup();

    /** 相机是否跟随本体（关 = 钉住不动） */
    public final meteordevelopment.meteorclient.settings.Setting<Boolean> followBody =
        new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
            .name("相机跟随本体")
            .description("开 = 普通第三人称；关 = 相机钉在原地（本模块默认）。")
            .defaultValue(false)
            .build();

    /** 相机离本体多远 */
    public final meteordevelopment.meteorclient.settings.Setting<Integer> camDistance =
        new meteordevelopment.meteorclient.settings.IntSetting.Builder()
            .name("相机距离")
            .description("相机钉在身后多少格。太近会看不到本体。")
            .defaultValue(5).min(2).max(20)
            .build();

    /** 退出时还原视角 */
    public final Setting<Boolean> restorePerspective = new BoolSetting.Builder()
        .name("退出还原视角")
        .description("关掉模块时把第三人称切回原来的视角。")
        .defaultValue(true)
        .build();

    public FreeCameraBodyMove() {
        super(Sanr.SANR, "自由相机本体移动",
            "相机钉在原地不动，本体可以照常移动 —— 看着自己走开，视角还能转。");
        this.sgMain.add((Setting) this.followBody);
        this.sgMain.add((Setting) this.camDistance);
        this.sgMain.add((Setting) this.restorePerspective);
    }

    @Override
    public void onActivate() {
        this.prevCameraType = mc.options.getCameraType();
        // 第一人称看不到自己的身体，强制切第三人称背面
        try {
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        }
        catch (Throwable ignored) {
        }

        if (mc.player == null || mc.level == null) return;

        // ★ 换方案：相机实体保持为玩家（这样第三人称一定渲染本体），
        //   只把相机的世界坐标按本体位移量往回拉 —— 见 CameraAnchorMixin
        this.startPos = mc.player.position();
        this.camEntity = null;
        DELTA = net.minecraft.world.phys.Vec3.ZERO;
        // 26.2 拿不到 Camera 实例，直接按第三人称的几何算：眼位 - 视线 * 4 格
        var look0 = mc.player.getLookAngle();
        CAM_ANCHOR = mc.player.getEyePosition().subtract(look0.scale(4.0));

        try {
            if (mc.options.getCameraType() == CameraType.FIRST_PERSON) {
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            }
        }
        catch (Throwable ignored) {
        }

        // ★ 和 Meteor 自带的 Freecam 冲突：它会冻结本体，两个同时开就是「人动不了」
        try {
            var fm = meteordevelopment.meteorclient.systems.modules.Modules.get()
                .get(meteordevelopment.meteorclient.systems.modules.render.Freecam.class);
            if (fm != null && fm.isActive()) {
                fm.disable();
                System.out.println("[sanr 相机] 检测到 Meteor 自由相机，已自动关闭（否则会冻结本体）");
            }
        }
        catch (Throwable ignored) {
        }

        System.out.println("[sanr 相机] 锚定模式启动 player@=" + this.startPos + " cam@=" + CAM_ANCHOR);
    }

    @EventHandler
    private void onTick(meteordevelopment.meteorclient.events.world.TickEvent.Post event) {
        if (mc.player == null) return;

        // 每刻确保不被 Meteor 自由相机冻结（它可能被快捷键重新打开）
        try {
            var fm = meteordevelopment.meteorclient.systems.modules.Modules.get()
                .get(meteordevelopment.meteorclient.systems.modules.render.Freecam.class);
            if (fm != null && fm.isActive()) {
                fm.disable();
                // ★ Freecam 会把相机实体切走，关掉后必须切回来，否则画面卡在它那边
                if (mc.player != null) {
                    mc.setCameraEntity(mc.player);
                    var lookR = mc.player.getLookAngle();
                    CAM_ANCHOR = mc.player.getEyePosition().subtract(lookR.scale(4.0));
                    this.startPos = mc.player.position();
                    System.out.println("[sanr 相机] 已关闭 Meteor 自由相机并恢复相机实体");
                }
            }
        }
        catch (Throwable ignored) {
        }

        if (this.startPos == null) {
            this.startPos = mc.player.position();
            DELTA = net.minecraft.world.phys.Vec3.ZERO;
            return;
        }
        DELTA = mc.player.position().subtract(this.startPos);

        // 跟随模式：直接把锚点跟着本体走，等于普通第三人称
        if (this.followBody.get()) {
            var lookF = mc.player.getLookAngle();
            CAM_ANCHOR = mc.player.getEyePosition().subtract(lookF.scale(4.0));
        }

        if (++this.diagTick % 60 == 0) {
            try {
                boolean fc = false;
                try {
                    var fm = meteordevelopment.meteorclient.systems.modules.Modules.get()
                        .get(meteordevelopment.meteorclient.systems.modules.render.Freecam.class);
                    fc = fm != null && fm.isActive();
                }
                catch (Throwable ignored) {
                }
                System.out.println("[sanr 相机诊断] Meteor自由相机=" + fc
                    + " 旁观=" + mc.player.isSpectator()
                    + " 骑乘=" + mc.player.isPassenger()
                    + " 穿墙=" + mc.player.noPhysics
                    + " 速度=" + mc.player.getDeltaMovement()
                    + " 着地=" + mc.player.onGround()
                    + " 屏=略"
                    + " player=" + mc.player.position()
                    + " delta=" + DELTA
                    + " anchor=" + CAM_ANCHOR);
            }
            catch (Throwable ignored) {
            }
        }
    }

    @Override
    public void onDeactivate() {
        try {
            if (mc.player != null) mc.setCameraEntity(mc.player);
        }
        catch (Throwable ignored) {
        }
        this.camEntity = null;
        this.startPos = null;
        DELTA = null;
        CAM_ANCHOR = null;
        ANCHOR = null;
        if (this.restorePerspective.get() && this.prevCameraType != null) {
            try {
                mc.options.setCameraType(this.prevCameraType);
            }
            catch (Throwable ignored) {
            }
        }
        this.prevCameraType = null;
    }
}
