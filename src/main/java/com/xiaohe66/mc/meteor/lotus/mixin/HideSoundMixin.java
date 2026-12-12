package com.xiaohe66.mc.meteor.lotus.mixin;

import com.xiaohe66.mc.meteor.lotus.HideArmor;
import com.xiaohe66.mc.meteor.lotus.SoundMute;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.client.sounds.SoundManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 隐藏指定音效（箱子 / 铜傀儡 / 侦测类方块 / 凋灵） */
@Mixin(SoundManager.class)
public class HideSoundMixin {

    private static final java.util.Set<String> SEEN =
        java.util.Collections.synchronizedSet(new java.util.HashSet<>());

    /** 直接读模块设置（不依赖 tick 同步，模块没激活也能用来查 ID） */
    private static boolean sanr$on(boolean cached,
                                   java.util.function.Function<com.xiaohe66.mc.meteor.lotus.HideArmor,
                                       meteordevelopment.meteorclient.settings.Setting<Boolean>> getter) {
        if (cached) return true;
        try {
            var m = com.xiaohe66.mc.meteor.lotus.HideArmor.get();
            // ★ 必须连模块总开关一起看：HideArmor 的 INSTANCE 在**构造函数**里就赋值了，
            //   光判 null 等于「启动后永远算开着」。少了 isActive() 的话，模块关掉以后
            //   只要子开关还开着，声音照样被静音。
            return m != null && m.isActive() && getter.apply(m).get();
        }
        catch (Throwable ignored) {
            return false;
        }
    }

    /** 声音模块（SoundMute）的开关判断：同 sanr$on，读 SoundMute */
    private static boolean sanr$onMute(boolean cached,
                                       java.util.function.Function<SoundMute,
                                           meteordevelopment.meteorclient.settings.Setting<Boolean>> getter) {
        if (cached) return true;
        try {
            var m = SoundMute.get();
            return m != null && m.isActive() && getter.apply(m).get();
        }
        catch (Throwable ignored) {
            return false;
        }
    }

    private static boolean sanr$muted(String path) {
        if (path == null) return false;

        if (sanr$on(HideArmor.HIDE_CHEST_SOUND, m -> m.hideChestSound)
            && (path.contains("chest.open") || path.contains("chest.close")
                || path.contains("shulker_box.open") || path.contains("shulker_box.close")
                || path.contains("barrel.open") || path.contains("barrel.close"))) {
            return true;
        }

        if (sanr$on(HideArmor.HIDE_COPPER_GOLEM_SOUND, m -> m.hideCopperGolemSound)
            && (path.contains("copper_golem") || path.contains("copper_chest"))) {
            return true;
        }

        if (sanr$on(HideArmor.HIDE_OBSERVER_SOUND, m -> m.hideObserverSound)
            && (path.contains("sculk_sensor") || path.contains("observer")
                || path.contains("tripwire") || path.contains("sculk_shrieker")
                || path.contains("pressure_plate") || path.contains("detector")
                || path.contains("dispenser.fail") || path.contains("dispenser.dispense"))) {
            return true;
        }

        // 末影人：26.2 里整套都在 entity.enderman.* 下 —— ambient / hurt / death
        // / scream / stare / teleport。★ 别写成 contains("enderman")：
        //   末影螨是 entity.endermite.*，前缀不同不会误伤。
        if (sanr$on(HideArmor.HIDE_ENDERMAN_SOUND, m -> m.hideEndermanSound)
            && path.contains("entity.enderman.")) {
            return true;
        }

        // 闪电：雷声/击中声（entity.lightning_bolt.thunder / impact）
        if (sanr$on(HideArmor.HIDE_LIGHTNING, m -> m.hideLightning)
            && path.contains("entity.lightning_bolt.")) {
            return true;
        }

        // 凋灵：26.2 里一共 6 个 —— entity.wither.ambient / hurt / death / shoot
        // / spawn / break_block，全都落在这个前缀下，所以前缀匹配就等于「全部声音」。
        // ★ 别写成 contains("wither")：那会把凋灵骷髅（entity.wither_skeleton.*）
        //   和凋灵玫瑰一起吞掉。注意 "entity.wither." 里的点是关键 ——
        //   凋灵骷髅是 "entity.wither_skeleton."，中间是下划线，不会命中。
        // ★ 2026-11-02：开关已从 HideArmor（隐藏）移到 SoundMute（声音）。
        if (sanr$onMute(SoundMute.HIDE_WITHER_SOUND, m -> m.hideWitherSound)
            && path.contains("entity.wither.")) {
            return true;
        }

        // 爆炸：26.2 里所有爆炸共用 entity.generic.explode
        // （TNT / 苦力怕 / 床 / 末地水晶 / 重生锚），另有 entity.tnt.primed 是点燃的嘶嘶声。
        if (sanr$onMute(SoundMute.HIDE_EXPLOSION, m -> m.hideExplosion)
            && (path.contains("entity.generic.explode") || path.contains("entity.tnt.primed"))) {
            return true;
        }

        // 村民：entity.villager.ambient / hurt / death / trade / yes / no
        // / celebrate / work_xxx 全在这个前缀下。
        // ★ 用 "entity.villager." 带点前缀：僵尸村民是 entity.zombie_villager.*，
        //   不会命中（避免把僵尸村民的叫声一起吞掉）。
        if (sanr$onMute(SoundMute.HIDE_VILLAGER, m -> m.hideVillager)
            && path.contains("entity.villager.")) {
            return true;
        }

        return false;
    }

    @Inject(method = "play", at = @At("HEAD"), cancellable = true, require = 0)
    private void sanr$filterSound(SoundInstance sound,
                                  CallbackInfoReturnable<SoundEngine.PlayResult> cir) {
        if (sound == null) return;
        String path;
        try {
            path = sound.getIdentifier().getPath();
        }
        catch (Throwable ignored) {
            return;
        }
        if (sanr$on(HideArmor.DEBUG_SOUND, m -> m.debugSound) && SEEN.add(path)) {
            System.out.println("[sanr 音效] " + path);
        }
        if (sanr$muted(path)) {
            cir.setReturnValue(SoundEngine.PlayResult.NOT_STARTED);
        }
    }
}
