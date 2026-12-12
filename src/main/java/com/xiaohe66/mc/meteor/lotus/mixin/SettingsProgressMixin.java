package com.xiaohe66.mc.meteor.lotus.mixin;

import com.xiaohe66.mc.meteor.lotus.WLiveLabel;
import meteordevelopment.meteorclient.gui.DefaultSettingsWidgetFactory;
import meteordevelopment.meteorclient.gui.widgets.containers.WTable;
import meteordevelopment.meteorclient.settings.StringSetting;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 让「播放进度」这一行在设置界面里自己刷新（替代「退出再进」）。
 *
 * <h2>背景</h2>
 * Meteor 的设置界面是打开时构建一次的，{@code stringW} 拿到 {@code setting.get()}
 * 塞进文本框就完事。播放进度由模块每秒改一次，界面里的值就一直是旧的。
 *
 * <h2>做法</h2>
 * 在这个只读项上<b>不建文本框</b>，改用自己的 {@link WLiveLabel}（每帧回读 {@code setting.get()}）。
 * 只认名字「播放进度」—— 它是本 mod 自己定义的字符串设置，不会和别人的重名。
 *
 * <h2>安全性</h2>
 * 这个 mixin 放在可选配置 sanr-gui.mixins.json（required=false、defaultRequire=0）：
 * Meteor 哪天把这个私有方法改名，注入失败只记一条日志，界面退回原样，不会崩。
 * 即便注入成功，拦截失败（名字对不上）也只是走原版逻辑。
 */
@Mixin(value = DefaultSettingsWidgetFactory.class, remap = false)
public abstract class SettingsProgressMixin {

    @Inject(method = "stringW", at = @At("HEAD"), cancellable = true, remap = false)
    private void sanr$liveProgress(WTable table, StringSetting setting, CallbackInfo ci) {
        if (setting == null || !"播放进度".equals(setting.name)) return;

        // ★ 用 table.add(...) 而不是 theme.label(...)：
        //   WContainer.add 内部会补 parent / theme / init()，
        //   和原版这个格子里的文本框走的是同一条路（尺寸、expandX 都一致）。
        table.add(new WLiveLabel(setting.get(), setting::get)).expandX();

        // 原版这一格会再挂一个 Reset 按钮 —— 只读显示项没有「重置」的意义，一起去掉。
        ci.cancel();
    }
}
