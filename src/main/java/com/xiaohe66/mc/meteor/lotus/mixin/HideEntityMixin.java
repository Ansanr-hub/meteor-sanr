package com.xiaohe66.mc.meteor.lotus.mixin;

import com.xiaohe66.mc.meteor.lotus.HideArmor;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 按名单隐藏生物 / 玩家。
 *
 * <p>语义（v1.3.70 起）：列表里的才是「要隐藏的」，不再全隐藏。
 * 名单为空时什么都不隐藏，即使总开关开着。
 *
 * <h2>性能（2026-11-20）</h2>
 * 这是「每实体每帧」的热路径，分三层：
 * <ol>
 *   <li>{@link HideArmor#ACTIVE} 为 false → 一次静态读就返回（模块没开时的常态）；</li>
 *   <li>只读 {@code HideArmor.HIDE_*} 静态标志（激活时 + 每 tick 由
 *       {@code syncFlags()} 同步），不再每个实体都走 {@code Setting.get()}；</li>
 *   <li>真要按名单过滤时才碰模块实例和列表。</li>
 * </ol>
 *
 * <p>★ 26.2 的 {@code LevelExtractor.extractVisibleEntities} 是**先**调
 * {@code isEntityVisible}（→ 本方法），**后**才调 {@code extractEntity}。
 * 所以这里返回 false = 连模型/装备/动画的提取都省了，不只是省一次 draw call。
 */
@Mixin(EntityRenderDispatcher.class)
public class HideEntityMixin {

    @Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true, require = 0)
    private <E extends Entity> void sanr$hideEntity(E entity, Frustum frustum,
                                                    double x, double y, double z,
                                                    CallbackInfoReturnable<Boolean> cir) {
        // ★ 模块没开 = 什么都不隐藏（顺带修掉「模块关着、勾选却还在生效」）
        if (!HideArmor.ACTIVE) return;

        // ★ 完全隐藏铜傀儡：独立开关，不看「隐藏生物」名单
        if (HideArmor.HIDE_COPPER_GOLEM
            && entity instanceof net.minecraft.world.entity.animal.golem.CopperGolem) {
            cir.setReturnValue(false);
            return;
        }

        // ★ 隐藏闪电：独立开关，不受「隐藏实体/玩家」影响
        if (HideArmor.HIDE_LIGHTNING
            && entity instanceof net.minecraft.world.entity.LightningBolt) {
            cir.setReturnValue(false);
            return;
        }

        boolean hideAll = HideArmor.HIDE_ENTITIES;
        boolean hidePlayers = HideArmor.HIDE_PLAYERS;
        if (!hideAll && !hidePlayers) return;

        HideArmor m = HideArmor.get();

        // 玩家名单：命中才隐藏
        if (hidePlayers && m != null && entity instanceof Player) {
            try {
                String name = entity.getName().getString();
                if (m.playerWhiteList.get().contains(name)) {
                    cir.setReturnValue(false);
                    return;
                }
            }
            catch (Throwable ignored) {
            }
        }

        // 生物名单：命中才隐藏
        if (hideAll && m != null) {
            try {
                if (m.entityWhiteList.get().contains(entity.getType())) {
                    cir.setReturnValue(false);
                    return;
                }
            }
            catch (Throwable ignored) {
            }
        }
        // ★ 不再有「全隐藏」兜底 —— 没命中名单就照常显示
    }
}
