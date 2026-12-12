/*
 * sanr：强制 Tab 列表 —— 单人也显示玩家列表
 */
package com.xiaohe66.mc.meteor.lotus.mixin;

import com.xiaohe66.mc.meteor.lotus.ForceTabList;
import com.xiaohe66.mc.meteor.lotus.TabRef;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.Scoreboard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 强制 Tab 列表：模块开启时接管 {@code Hud.extractTabList}，
 * 去掉原版的「单人不显示」判定（{@code !isLocalServer() || 人数&gt;1 || LIST 目标}）。
 *
 * <p>模块关闭时直接 return，完全走原版 —— 零影响。
 *
 * <p><b>★ 不用 @Redirect</b>：它的 {@code @At(target=...)} 完整描述符在
 * 无 refMap 环境下永远「Scanned 0 target(s)」注入失败 → 启动即崩
 * （2026-11-02 踩过两次，remap=false 也救不了）。
 * {@code @Inject + 方法名字符串} 是项目里已验证工作的模式
 * （同 BlockOutlineMixin / HideSoundMixin）。
 */
@Mixin(Hud.class)
public class ForceTabMixin {

    @Shadow
    private Minecraft minecraft;

    @Shadow
    private PlayerTabOverlay tabList;

    /**
     * 本帧接管失败后置位，避免每帧重复抛异常刷屏。
     * <p>★ 必须是 private 实例字段：mixin 类不允许非 private 的静态字段
     * （2026-11-08 踩过，启动即 InvalidMixinException）。
     */
    private boolean sanr$tabBroken;

    @Inject(method = "extractTabList", at = @At("HEAD"), cancellable = true)
    private void sanr$forceTab(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker, CallbackInfo ci) {
        ForceTabList m = ForceTabList.get();
        if (m == null || !m.isActive()) return;   // 模块关：原版逻辑全走
        if (this.sanr$tabBroken) return;          // 接管已失败过：永久退回原版，不再重试

        // ★ 整个接管体包在 try 里：这是渲染线程，任何 Throwable 外抛都是直接崩游戏。
        //   实测触发过（2026-11-14）：游戏运行时 jar 被覆盖写，Fabric 惰性加载
        //   TabRef 时报 `ZipFile invalid LOC header` → 抛 RuntimeException →
        //   `Failed to load class file for '...TabRef'` → 渲染线程崩。
        //   现在失败只打一行日志并永久退回原版（Tab 列表照常显示，只是不强制单人可见），
        //   绝不再把游戏带走。
        try {
            // 接管：复制原版 extractTabList 的逻辑，只把
            //   (!isLocalServer() || 列表人数>1 || 有 LIST 计分板目标)
            // 这段「单人不显示」判定去掉 —— 只剩 keyPlayerList.isDown()。
            Scoreboard scoreboard = this.minecraft.level.getScoreboard();
            Objective displayObjective = scoreboard.getDisplayObjective(DisplaySlot.LIST);
            if (this.minecraft.options.keyPlayerList.isDown()) {
                this.tabList.setVisible(true);
                graphics.nextStratum();
                // 抓 footer 文本（Carpet 的 TPS/MSPT 就写在这里）
                TabRef.capture(this.tabList);
                // TPS/MSPT/延迟 已改成 Render2DEvent 自绘（位置/字号可调），这里只管列表本身
                this.tabList.extractRenderState(graphics, graphics.guiWidth(), scoreboard, displayObjective);
            }
            else {
                this.tabList.setVisible(false);
            }
            ci.cancel();
        }
        catch (Throwable t) {
            this.sanr$tabBroken = true;
            System.out.println("[sanr tab] 强制 Tab 接管失败，已退回原版逻辑："
                + t.getClass().getSimpleName() + ": " + t.getMessage());
        }
    }
}
