/*
 * sanr：MiniHUD 文本降频
 */
package com.xiaohe66.mc.meteor.lotus.mixin;

import com.xiaohe66.mc.meteor.lotus.MiniHudTweaks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * MiniHUD 文本降频。
 *
 * <p>{@code RenderHandler.updateLines()} 默认**每帧**都跑一遍完整重建：
 * 清空两个集合、给每个开启的开关 new LinePos、排序、逐行 parse/格式化、
 * 重建 lines 列表（反编译实测 26.2，60 次/秒）。这里按「背包显示 → 性能」
 * 里的间隔跳帧执行，其余帧直接复用上一次的结果。
 *
 * <p>★ 用 {@code targets} 字符串而不是类字面量：MiniHUD 不在本项目的编译
 * classpath 里。mixin config 是 required=false / defaultRequire=0 ——
 * 没装 MiniHUD 或它哪天改了方法名，都只是静默不生效，不会崩。
 */
@Mixin(targets = "fi.dy.masa.minihud.event.RenderHandler")
public class MiniHudThrottleMixin {

    private int sanr$frame;
    private static boolean sanr$logged;
    private static boolean sanr$loggedFilters;
    /** 反射拿到的 lines 字段（不用 @Shadow：MiniHUD 哪天改字段名也不会崩） */
    private static java.lang.reflect.Field sanr$linesField;
    private static boolean sanr$linesTried;

    @Inject(method = "updateLines", at = @At("HEAD"), cancellable = true, require = 0)
    private void sanr$throttle(CallbackInfo ci) {
        // 实例引用存在模块类里（mixin 上的 public static 字段会被合并进目标类，自检会拦）
        MiniHudTweaks.LAST_HANDLER = this;
        int n = MiniHudTweaks.MINIHUD_INTERVAL;
        if (!sanr$logged) {
            sanr$logged = true;
            System.out.println("[sanr MiniHUD] 降频已注入，间隔=" + n + " 帧");
        }
        if (n <= 1) return;                       // 没开降频：原样每帧更新
        if ((++this.sanr$frame % n) != 0) ci.cancel();   // 跳过的帧：复用缓存
    }

    /**
     * 文本替换：updateLines 重建完 lines 后，按「背包显示 → 性能 → MiniHUD 文本替换」
     * 的规则逐行替换（包含匹配，替换留空 = 删除）。
     */
    /**
     * 在把 lines 交给 malilib 渲染的**前一刻**改文本。
     *
     * <p>为什么不只用 updateLines 的 TAIL：实测那条注入没跑（日志里从没出现过），
     * 而 renderText 的调用点是 javap 实测的精确描述符 —— 只要 updateLines 跑完
     * （lines 已更新），这里一定在渲染前。
     */
    @Inject(
        method = "onExtractGuiOverlayPost",
        at = @At(
            value = "INVOKE",
            target = "Lfi/dy/masa/malilib/render/RenderUtils;renderText(Lfi/dy/masa/malilib/render/GuiContext;IIDIILfi/dy/masa/malilib/config/HudAlignment;ZZZLjava/util/List;)I"
        ),
        require = 0
    )
    private void sanr$applyFiltersAtRender(CallbackInfo ci) {
        sanr$applyFilters(null);
    }

    @Inject(method = "updateLines", at = @At("TAIL"), require = 0)
    private void sanr$applyFilters(CallbackInfo ci) {
        var rules = MiniHudTweaks.MINIHUD_FILTERS;
        var prefixes = MiniHudTweaks.MINIHUD_HIDE_PREFIXES;
        boolean hasRules = rules != null && !rules.isEmpty();
        boolean hasPrefixes = prefixes != null && !prefixes.isEmpty();
        if (!hasRules && !hasPrefixes) {
            if (!sanr$loggedFilters) {
                sanr$loggedFilters = true;
                System.out.println("[sanr MiniHUD] 替换注入已生效（当前无规则）");
            }
            return;
        }
        if (!sanr$loggedFilters) {
            sanr$loggedFilters = true;
            System.out.println("[sanr MiniHUD] 替换注入已生效，规则=" + rules + " 删字=" + prefixes);
        }
        try {
            if (!sanr$linesTried) {
                sanr$linesTried = true;
                for (var f : this.getClass().getDeclaredFields()) {
                    if ("lines".equals(f.getName())
                        && java.util.List.class.isAssignableFrom(f.getType())) {
                        f.setAccessible(true);
                        sanr$linesField = f;
                        break;
                    }
                }
            }
            if (sanr$linesField == null) return;
            @SuppressWarnings("unchecked")
            var ls = (java.util.List<String>) sanr$linesField.get(this);
            if (ls == null || ls.isEmpty()) return;
            for (int i = 0; i < ls.size(); i++) {
                String s = ls.get(i);
                if (s == null) continue;
                // ★ 先按「要删的文字」删（简单模式：出现就删）
                if (hasPrefixes) {
                    for (String p : prefixes) {
                        if (p == null || p.isEmpty()) continue;
                        if (s.contains(p)) s = s.replace(p, "");
                    }
                }
                // 再按「原文=替换」规则（进阶模式）
                if (hasRules) {
                    for (String r : rules) {
                        if (r == null) continue;
                        int eq = r.indexOf('=');
                        if (eq <= 0) continue;        // 没有 "=" 或前缀为空：跳过
                        String find = r.substring(0, eq);
                        if (s.contains(find)) s = s.replace(find, r.substring(eq + 1));
                    }
                }
                if (s.isEmpty()) {
                    // ★ 不能 remove！malilib 的 renderText 可能正在遍历同一个 lines，
                    //   结构性修改（add/remove 会改 modCount）→ ConcurrentModificationException 崩游戏。
                    //   改成清空内容：set 不改 modCount，最多留一个空行（视觉上一条细缝）。
                    ls.set(i, "");
                }
                else {
                    ls.set(i, s);
                }
            }
        }
        catch (Throwable ignored) {
        }
    }
}
