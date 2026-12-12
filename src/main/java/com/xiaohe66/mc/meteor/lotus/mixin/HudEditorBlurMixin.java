/*
 * sanr：HUD 编辑 —— 只虚化世界，不虚化 HUD
 */
package com.xiaohe66.mc.meteor.lotus.mixin;

import com.xiaohe66.mc.meteor.lotus.HudEditor;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.utils.render.MeteorMcGuiRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.render.GuiRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 在【主】{@code GuiRenderer.render()} 的 HEAD 执行原版模糊 pass。
 *
 * <h2>为什么必须是这个点</h2>
 * {@code GameRenderer.render()} 的顺序（javap 实测 26.2）：
 * <pre>
 *   ... renderLevel(delta)          // 世界 → mainRenderTarget
 *   ... guiRenderer.render()        // ← 本 mixin 注入它的 HEAD
 *   ... guiRenderer.endFrame()
 * </pre>
 * HEAD 这一刻 {@code mainRenderTarget} 里<b>只有世界</b>；物品栏、准心、
 * 小地图等 HUD 元素还只是 {@code guiRenderState} 里的待绘制状态，会在模糊
 * pass 之后才画出来 —— 于是「背景虚化、HUD 保持清晰」。
 *
 * <p>在 {@code Render2DEvent}（挂在 render 的 TAIL）里跑是错的：那时 HUD
 * 已经画进 framebuffer，会被一起糊掉（2026-11-12 用户反馈「物品栏和地图糊了」）。
 *
 * <h2>为什么一帧只跑一次</h2>
 * Meteor 自己又 {@code new} 了一个 {@link MeteorMcGuiRenderer}（GuiRenderer 子类）
 * 用来画它的 HUD，它也会走 {@code render()}。这里显式排除，避免
 * {@code PostChain.process()} 一帧被调用两次。
 * 另外 {@link HudEditor#runWorldBlur()} 内部还有 1ms 时间兜底。
 *
 * <p>★ 有界面（暂停菜单 / 彗星 GUI / 背包）时让路：原版
 * {@code Screen.extractBlurredBackground} 会插标记，由主 GuiRenderer 自己跑。
 */
@Mixin(GuiRenderer.class)
public abstract class HudEditorBlurMixin {

    @Inject(
        method = "render()V",
        at = @At("HEAD"),
        require = 0
    )
    private void sanr$blurWorldBeforeGui(CallbackInfo ci) {
        // (Object) this 是必须的：mixin 类与 GuiRenderer 在编译期没有继承关系，
        // 直接写 this instanceof MeteorMcGuiRenderer 会编译失败。
        if ((Object) this instanceof MeteorMcGuiRenderer) return;

        try {
            Minecraft mc = Minecraft.getInstance();
            if (mc == null || mc.gui == null || mc.gui.screen() != null) return;

            HudEditor editor = Modules.get().get(HudEditor.class);
            if (editor == null || !editor.wantsWorldBlur()) return;

            editor.runWorldBlur();
        }
        catch (Throwable ignored) {
            // 游戏还没加载完 / Modules 未就绪：这一帧不模糊即可，绝不能崩游戏
        }
    }
}
