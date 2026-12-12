/*
 * sanr：使用教程（模块本体只放按钮，正文在 config/sanr/使用教程.txt）
 *
 * 为什么要做成模块：Meteor 的 addon 没法往侧栏塞自定义入口，而模块是
 * 玩家一定会去看的地方 —— 所以「使用教程」本身就是一个模块，设置界面就是菜单。
 *
 * 模块不需要启用也能点按钮（Meteor 的设置界面对未启用的模块同样可打开），
 * 所以它默认保持关闭，不会占一个「运行中」的名额。
 */
package com.xiaohe66.mc.meteor.lotus;

import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;

public class Tutorial extends Module {

    public final SettingGroup sg = this.settings.getDefaultGroup();

    public final Setting<Boolean> openBtn = new ButtonSetting(
        "打开教程",
        "在游戏里打开阅读界面（可滚动）。",
        "打开教程",
        SanrTutorial::open);

    public final Setting<Boolean> editBtn = new ButtonSetting(
        "用记事本编辑",
        "用系统默认程序（通常是记事本）打开 config/sanr/使用教程.txt。\n"
            + "改完记得回游戏点「重新载入」。",
        "用记事本编辑",
        SanrTutorial::openExternal);

    public final Setting<Boolean> folderBtn = new ButtonSetting(
        "打开所在文件夹",
        "打开 config/sanr/，方便自己找文件、备份或发给别人。",
        "打开文件夹",
        SanrTutorial::openFolder);

    public final Setting<Boolean> reloadBtn = new ButtonSetting(
        "重新载入",
        "文件改过之后点一下，重新读一遍（按修改时间判断，没改就零 IO）。",
        "重新载入",
        SanrTutorial::reload);

    public final Setting<Boolean> resetBtn = new ButtonSetting(
        "恢复默认模板",
        "把 config/sanr/使用教程.txt 覆盖成内置模板。\n"
            + "★ 会覆盖你自己写的内容，确定再点。",
        "恢复默认模板",
        SanrTutorial::resetToDefault);

    public Tutorial() {
        // ★ 名字不能叫「使用教程」：MikuMiku 那个 addon 的 UserGuide 模块也叫这个名，
        //   而 Meteor 的 Modules.add 遇到**同名**会把先注册的那个 removeIf 掉
        //   （一个模块直接消失，NBT 还会互相串）。加 sanr 前缀彻底避开。
        //   另外它那个「使用教程」进游戏会自动弹教程 GUI，容易和我们的混为一谈。
        super(Sanr.SANR, "sanr教程",
            "内置使用教程。点一下模块就会直接打开教程界面（打开后自动关闭）。\n"
            + "正文是 config/sanr/使用教程.txt，可以用记事本自己写，改完点「重新载入」。");

        // 首次运行就生成这份文件：别人下载 mod 后进游戏即自带，不用另外找
        SanrTutorial.ensure();

        this.sg.add((Setting) this.openBtn);
        this.sg.add((Setting) this.editBtn);
        this.sg.add((Setting) this.folderBtn);
        this.sg.add((Setting) this.reloadBtn);
        this.sg.add((Setting) this.resetBtn);
    }

    /**
     * 左键点模块 = 直接打开教程。
     *
     * <p>Meteor 里左键是「开/关模块」、右键才是「打开设置」，所以以前点它只会
     * 把模块开关拨一下，什么都不发生。这里在激活时打开教程界面，然后**立刻关掉自己**
     * —— 它只是个「点一下执行一次」的入口，不该长期占一个运行中的名额。
     *
     * <p>用 {@code mc.execute()} 把动作排到主线程队列：点击处理完、界面稳定后
     * 再切屏幕，避免在 toggle 过程中直接 setScreen 导致的界面状态错乱。
     */
    @Override
    public void onActivate() {
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        mc.execute(() -> {
            try {
                SanrTutorial.open();
            }
            catch (Throwable ignored) {
            }
            if (this.isActive()) this.disable();
        });
    }
}
