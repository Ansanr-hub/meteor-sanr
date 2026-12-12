package com.xiaohe66.mc.meteor.lotus.mixin;

import com.xiaohe66.mc.meteor.lotus.UiTextZh;
import meteordevelopment.meteorclient.gui.themes.meteor.MeteorGuiTheme;
import meteordevelopment.meteorclient.gui.widgets.WWidget;
import meteordevelopment.meteorclient.gui.widgets.containers.WSection;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 生物列表的分节标题汉化（"Water Animals" → "水生动物"）。
 *
 * <p>{@code EntityTypeListSettingScreen} 里这五个标题是<b>字面量</b>，没有翻译键，
 * 它最终都走 {@code GuiTheme.section(String, boolean, WWidget)}。
 *
 * <p>★ 注入目标必须是 {@code MeteorGuiTheme} 的<b>三参实现</b>（2026-11-02 修）：
 * 字节码实测生物列表调的是三参版 {@code section:(String;Z;WWidget;)}，
 * 而两参版 {@code section(String, boolean)} 是个没人调的壳 ——
 * 之前注入两参版 + require=0 一直静默失败，标题永远是英文。
 * （三参在 GuiTheme 里是 abstract 不能注，只能注它的具体实现类。）
 *
 * <p>转调 {@code section(zh, ...)} 会再进一次本 mixin，
 * 但中文标题查映射表返回 null 直接放行，不会无限递归。
 *
 * <p>mixin 在 sanr-gui.mixins.json（required=false / defaultRequire=0），失效不影响启动。
 */
@Mixin(value = MeteorGuiTheme.class, remap = false)
public abstract class SectionTitleMixin {

    /** 汉化失败后置位，避免每帧重复抛异常（必须是 private 实例字段） */
    private boolean sanr$zhBroken;

    @Inject(
        method = "section(Ljava/lang/String;ZLmeteordevelopment/meteorclient/gui/widgets/WWidget;)Lmeteordevelopment/meteorclient/gui/widgets/containers/WSection;",
        at = @At("HEAD"),
        cancellable = true,
        remap = false
    )
    private void sanr$zhSectionTitle(String title, boolean expanded, WWidget body,
                                     CallbackInfoReturnable<WSection> cir) {
        if (this.sanr$zhBroken) return;
        try {
            String zh = UiTextZh.section(title);
            if (zh == null) return;
            // 和原版一样的走法：换成中文标题再走一遍原实现
            cir.setReturnValue(((MeteorGuiTheme) (Object) this).section(zh, expanded, body));
        }
        catch (Throwable t) {
            // ★ 兜底：这是 GUI 渲染路径，外抛会把界面搞崩。
            //   实测触发过（2026-11-14）：游戏运行时 jar 被覆盖写，
            //   惰性加载 UiTextZh 报 `ZipFile invalid LOC header`。
            //   失败就永久退回英文标题，绝不连累游戏。
            this.sanr$zhBroken = true;
            System.out.println("[sanr gui] 分区标题汉化已停用：" + t.getClass().getSimpleName());
        }
    }
}
