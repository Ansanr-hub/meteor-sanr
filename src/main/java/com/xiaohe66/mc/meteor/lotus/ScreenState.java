/*
 * sanr：「当前是否有 GUI 屏幕打开」的全局状态。
 *
 * 放在普通类而不是 mixin 类里 —— Mixin 规范要求 mixin 类的字段必须 private
 * （public static 字段会直接触发 InvalidMixinException，游戏启动即崩，
 *  2026-10-17 踩过），而 GlassService 要跨类读这个状态。
 */
package com.xiaohe66.mc.meteor.lotus;

public final class ScreenState {
    private ScreenState() {}

    /** 当前是否有 GUI 屏幕打开（原版背包 / Meteor 菜单 / 聊天框…）。 */
    public static boolean screenOpen = false;
}
