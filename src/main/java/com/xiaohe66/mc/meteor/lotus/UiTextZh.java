package com.xiaohe66.mc.meteor.lotus;

/**
 * Meteor 界面里那些「写死的英文」的中文替换。
 *
 * <p>Meteor 没有 i18n 层，界面文字全是硬编码英文：
 * <ul>
 *   <li>生物列表按 {@code MobCategory} 分节，节标题是 "Animals" / "Water Animals" /
 *       "Monsters" / "Ambient" / "Misc"（字面量写在 {@code EntityTypeListSettingScreen} 里）</li>
 *   <li>列表类设置下面那行计数是 {@code "(N selected)"}</li>
 * </ul>
 * 这里集中放替换表，由 {@code SectionTitleMixin} / {@code SelectedCountMixin} 调用。
 */
public final class UiTextZh {

    private UiTextZh() {
    }

    /** 分节标题：命中返回中文，否则 null（保持原样） */
    public static String section(String title) {
        if (title == null) return null;
        switch (title) {
            case "Animals":
                return "动物";
            case "Water Animals":
                return "水生动物";
            case "Monsters":
                return "怪物";
            case "Ambient":
                return "环境生物";
            case "Misc":
                return "其他";
            default:
                return null;
        }
    }

    /**
     * {@code "(3 selected)"} → {@code "（已选 3）"}。
     * 不是这个格式就返回 null。
     */
    public static String selectedCount(String text) {
        if (text == null) return null;
        String t = text.trim();
        if (!t.startsWith("(") || !t.endsWith(" selected)")) return null;
        String num = t.substring(1, t.length() - " selected)".length()).trim();
        for (int i = 0; i < num.length(); i++) {
            if (!Character.isDigit(num.charAt(i))) return null;
        }
        return "（已选 " + num + "）";
    }
}
