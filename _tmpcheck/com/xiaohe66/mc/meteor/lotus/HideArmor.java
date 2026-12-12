/*
 * sanr：隐藏盔甲值
 */
package com.xiaohe66.mc.meteor.lotus;

import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;

/**
 * 「隐藏盔甲值」模块 —— 隐藏 HUD 上那条护甲值图标条（血量上方那排小盾牌）。
 *
 * <h2>★ 隐藏的是【HUD 数值条】，不是身上的盔甲模型</h2>
 * 血量（红心）和饥饿（鸡腿）还留着，只把护甲值那一条去掉。
 * 身上实际穿的盔甲、以及其他玩家身上的盔甲，都照常渲染。
 *
 * <h2>26.2 的实现方式</h2>
 * 26.2 把 HUD 绘制搬到了 {@code GuiGraphicsExtractor}（新架构），
 * 护甲条由 {@code Hud.extractArmor(GuiGraphicsExtractor, Player, int, int, int, int)}
 * 单独绘制 —— 只让这个方法不画任何东西即可，见 {@code mixin/HudArmorMixin}。
 *
 * <h2>跟随音乐模块（联动）</h2>
 * 方向是<b>单向的：音乐 → 本模块</b>。
 * <pre>
 *   音乐模块 开启  →  本模块 开启
 *   音乐模块 关闭  →  本模块 关闭
 *   音乐      暂停  →  本模块 关闭   （可由设置关掉）
 * </pre>
 *
 * <p>★ 真正的同步逻辑在 {@link HideArmorSync}（全局订阅者）里，
 * 不在这里 —— 因为 Meteor 的模块事件处理器<b>只在模块激活时才注册</b>，
 * 放在本类里就永远无法把「未激活的自己」打开。
 *
 * <p>★ 也<b>不会反向影响音乐</b>：手动开关本模块不会去动音乐播放器。
 */
public class HideArmor extends Module {

    /** 供 {@link HideArmorSync} 与 mixin 读取的静态引用。 */
    private static HideArmor INSTANCE;

    /** 拿模块实例；还没构造完时返回 null（调用方需判空）。 */
    public static HideArmor get() {
        return INSTANCE;
    }

    public final SettingGroup sgMain;
    public final SettingGroup sgLink;

    /** 连空槽也不显示（默认只隐藏有值的，空槽保留） */
    public final Setting<Boolean> alsoHideEmpty = new BoolSetting.Builder()
        .name("也隐藏空槽")
        .description("护甲值为 0 时原版会画一排空盾牌图标。开启后连空槽一起隐藏，界面更干净。")
        .defaultValue(false)
        .build();

    /**
     * ★ 跟随音乐模块（本模块的主用法）
     */
    public final Setting<Boolean> followMusic = new BoolSetting.Builder()
        .name("跟随音乐模块")
        .description("音乐播放器开启时自动开启本模块；关闭时自动关闭。")
        .defaultValue(true)
        .build();

    /**
     * 暂停时也视为「关闭」。
     */
    public final Setting<Boolean> closeWhenPaused = new BoolSetting.Builder()
        .name("暂停时也关闭")
        .description("音乐暂停播放时，本模块一并关闭（恢复播放会自动开回来）。")
        .defaultValue(true)
        .visible(followMusic::get)
        .build();

    public HideArmor() {
        // ★ super() 必须是第一句 —— Java 规定构造器里 super() 之前
        //   不能用 this、也不能给实例字段赋值。
        super(Sanr.SANR, "隐藏盔甲值",
            "隐藏 HUD 上的护甲值条（血量上方那排小盾牌）。可跟随音乐播放器自动开关。");

        INSTANCE = this;

        // SettingGroup 不能 new —— 从模块自己的 settings 里取/建。
        sgMain = this.settings.getDefaultGroup();
        sgMain.add((Setting) alsoHideEmpty);

        sgLink = this.settings.createGroup("跟随音乐");
        sgLink.add((Setting) followMusic);
        sgLink.add((Setting) closeWhenPaused);
    }
}