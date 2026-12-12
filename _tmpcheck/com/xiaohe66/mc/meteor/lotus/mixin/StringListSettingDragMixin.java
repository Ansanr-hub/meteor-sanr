/*
 * sanr：给 Meteor 的字符串列表设置加「拖动排序」
 *
 * ## 做了什么
 *
 * Meteor 的字符串列表设置（例如音乐播放器的「自定义列表」）由
 * {@code StringListSetting.fillTable(theme, table, setting)} 渲染，
 * 每行是「一个文本框 + 一个删除按钮」。顺序就是实际播放顺序，
 * 但原生只能靠「删掉再重加」来调整 —— 列表一长就没法用了。
 *
 * 这个 mixin 在 HEAD 拦下 fillTable，用**行为完全相同**的实现替掉它，
 * 只在每行最前面多加一个 {@link WDragHandle}（≡ 手柄）。
 *
 * ## 为什么整段重写，而不是在 TAIL 追加
 *
 * 表格是**按行顺序**构建的：{@code table.add(...)} 加到当前行，
 * {@code table.row()} 换行。TAIL 时所有行已成定局，新加的控件只会挤到最后一行，
 * 没法往已有的每一行里插东西。只能在构建过程中插 —— 所以必须重写。
 *
 * 原版行为逐条对齐（都是从字节码里读出来的，不是猜的）：
 * <pre>
 *   textBox.action            → list.set(index, textBox.get())
 *   textBox.actionOnUnfocused → setting.set(list)
 *   minus.action              → list.remove(index); setting.set(list); fillTable(...)
 *   add.action                → list.add(""); setting.set(list); fillTable(...)
 *   reset.action              → setting.reset(); fillTable(...)
 * </pre>
 *
 * ## 安全性
 *
 * 这个 mixin 放在**可选配置** sanr-gui.mixins.json 里
 * （{@code required=false} + {@code defaultRequire=0}）：
 * 万一 Meteor 改了这个方法的签名，注入失败只会记一条日志，
 * **不会让游戏起不来**，其余功能照常。
 */
package com.xiaohe66.mc.meteor.lotus.mixin;

import com.xiaohe66.mc.meteor.lotus.WDragHandle;
import meteordevelopment.meteorclient.gui.GuiTheme;
import meteordevelopment.meteorclient.gui.renderer.GuiRenderer;
import meteordevelopment.meteorclient.gui.utils.CharFilter;
import meteordevelopment.meteorclient.gui.widgets.containers.WTable;
import meteordevelopment.meteorclient.gui.widgets.input.WTextBox;
import meteordevelopment.meteorclient.gui.widgets.pressable.WButton;
import meteordevelopment.meteorclient.gui.widgets.pressable.WMinus;
import meteordevelopment.meteorclient.settings.StringListSetting;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;

@Mixin(value = {StringListSetting.class}, remap = false)
public abstract class StringListSettingDragMixin {

    @Inject(method = {"fillTable"}, at = {@At(value = "HEAD")}, cancellable = true, remap = false)
    private static void sanr$fillTableWithDrag(GuiTheme theme, WTable table,
                                               StringListSetting setting, CallbackInfo ci) {
        table.clear();

        // ★ 工作副本：编辑过程中的改动都落在这里，最后由 setting.set() 一次性提交。
        //   （和原版一致 —— 原版也是先拷一份 ArrayList）
        ArrayList<String> list = new ArrayList<>(setting.get());
        CharFilter filter = setting.filter == null ? (text, c) -> true : setting.filter;

        for (int i = 0; i < setting.get().size(); i++) {
            final int index = i;
            final String value = setting.get().get(i);

            // ---------- 我们加的：拖动手柄 ----------
            // 小贴士（javap 核对过，别凭印象）：WContainer.add() 内部会做
            //   widget.parent = this;  widget.theme = this.theme;  widget.init();
            // 所以主题是自动塞进来的，init() 在 WWidget 里是空实现。
            // 也就是说 —— 只需要 bind 数据，不必手动喂 theme。
            WDragHandle handle = (WDragHandle) table.add(new WDragHandle()).widget();
            handle.bind(table, setting, index);

            // ---------- 原版：内容文本框 ----------
            WTextBox textBox = (WTextBox) table.add(
                theme.textBox(value, filter, setting.renderer)).expandX().widget();
            textBox.action = () -> list.set(index, textBox.get());
            textBox.actionOnUnfocused = () -> setting.set(list);

            // ---------- 原版：删除按钮 ----------
            WMinus minus = (WMinus) table.add(theme.minus()).widget();
            minus.action = () -> {
                list.remove(index);
                setting.set(list);
                StringListSetting.fillTable(theme, table, setting);
            };

            table.row();
        }

        if (!setting.get().isEmpty()) {
            table.add(theme.horizontalSeparator()).expandX();
            table.row();
        }

        // ---------- 原版：Add ----------
        WButton add = (WButton) table.add(theme.button("Add")).expandX().widget();
        add.action = () -> {
            list.add("");
            setting.set(list);
            StringListSetting.fillTable(theme, table, setting);
        };

        // ---------- 原版：Reset ----------
        WButton reset = (WButton) table.add(theme.button(GuiRenderer.RESET)).widget();
        reset.action = () -> {
            setting.reset();
            StringListSetting.fillTable(theme, table, setting);
        };
        reset.tooltip = "Reset";

        ci.cancel();
    }
}
