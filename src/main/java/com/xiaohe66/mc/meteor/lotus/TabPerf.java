/*
 * sanr：Tab 列表的每帧缓存（性能）
 *
 * 为什么需要：
 *   26.2 的 PlayerTabOverlay.extractRenderState 每帧完整重建一次列表 ——
 *   对每个玩家都会：
 *     getNameForDisplay(info)  → Component.literal / PlayerTeam.formatNameForTeam /
 *                                 copy() + withStyle，每人每帧至少一个 Component
 *     minecraft.font.width(name) → 逐字形走一遍量宽度
 *   80 人上限 × 60fps 就是每秒 4800 次名字组装 + 宽度测量，全在渲染线程上，
 *   所以「按住 Tab 就掉帧」。这些数据一秒最多变几次，没有理由每帧重算。
 *
 * 做法（mixin 侧只做转发，逻辑都在这里）：
 *   - 名字按 PlayerInfo 实例缓存，用「显示名 Component / 队伍 / 游戏模式 / 档案名」
 *     的**引用**做失效判断（这些字段被替换时才会新建对象，正常情况下恒等）。
 *   - 宽度按名字 Component 的实例缓存，只记我们自己产出的那些 Component，
 *     别的（例如每帧新建的分数 Component）一律走原逻辑，不占用缓存、也不会算错。
 *   - 兜底：每 4096 次调用清一次表，万一有谁原地改了 Component（不符合惯例）
 *     最多 1 秒就自愈，不会一直显示错名字。
 *
 * 注意：mixin 类不能有非 private 静态字段，所以缓存必须放在这个普通类里。
 */
package com.xiaohe66.mc.meteor.lotus;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;

import java.util.IdentityHashMap;

public final class TabPerf {

    /** 名字缓存：key 用 PlayerInfo 实例（同一个玩家每帧是同一个对象） */
    private static final IdentityHashMap<PlayerInfo, Entry> NAMES = new IdentityHashMap<>();
    /** 反向索引：我们产出的 Component → 对应 Entry，供宽度缓存命中 */
    private static final IdentityHashMap<Component, Entry> BY_COMP = new IdentityHashMap<>();

    private static int calls = 0;
    /** 只在第一次命中时打一行日志：确认 mixin 真的注入成功（require=0 会静默失效） */
    private static boolean announced = false;

    private static final class Entry {
        final Object disp;      // info.getTabListDisplayName()
        final Object team;      // info.getTeam()
        final Object mode;      // info.getGameMode()
        final Object profile;   // info.getProfile()
        final Component comp;
        int width = -1;

        Entry(Object disp, Object team, Object mode, Object profile, Component comp) {
            this.disp = disp;
            this.team = team;
            this.mode = mode;
            this.profile = profile;
            this.comp = comp;
        }
    }

    private TabPerf() {
    }

    /** 替代 PlayerTabOverlay.getNameForDisplay(info)，只在数据真的变了时重算 */
    public static Component name(PlayerTabOverlay self, PlayerInfo info) {
        if (!announced) {
            announced = true;
            System.out.println("[sanr tab] 名字/宽度缓存已生效（TabPerfMixin 命中）");
        }
        if (info == null) return self.getNameForDisplay(info);

        Object disp = info.getTabListDisplayName();
        Object team = info.getTeam();
        Object mode = info.getGameMode();
        // ★ 不用 getProfile().name()：运行期 authlib 是 record 风格（name()），
        //   编译期 classpath 里是旧版（getName()），直接调必然一边编不过或运行期
        //   NoSuchMethodError。用 profile 对象的引用做失效判断既够用又不会踩这个坑。
        Object profile = info.getProfile();

        Entry e = NAMES.get(info);
        if (e != null && e.disp == disp && e.team == team && e.mode == mode && e.profile == profile) {
            return e.comp;
        }

        Component comp = self.getNameForDisplay(info);
        if (e != null) BY_COMP.remove(e.comp);

        if ((++calls & 0xFFF) == 0) {
            // 兜底自愈：极端情况下（有 mod 原地改 Component）最多错 1 秒
            NAMES.clear();
            BY_COMP.clear();
        }
        e = new Entry(disp, team, mode, profile, comp);
        NAMES.put(info, e);
        BY_COMP.put(comp, e);
        return comp;
    }

    /**
     * 替代 extractRenderState 里的 {@code font.width(FormattedText)}。
     *
     * <p>只缓存我们自己产出的名字 Component；分数那类每帧新建的 Component
     * 在 {@link #BY_COMP} 里查不到，直接走原逻辑 —— 结果永远正确。
     */
    public static int width(Font font, FormattedText text) {
        if (text instanceof Component c) {
            Entry e = BY_COMP.get(c);
            if (e != null) {
                if (e.width < 0) e.width = font.width(c);
                return e.width;
            }
        }
        return font.width(text);
    }
}
