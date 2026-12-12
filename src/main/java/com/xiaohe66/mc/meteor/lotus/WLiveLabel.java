package com.xiaohe66.mc.meteor.lotus;

import meteordevelopment.meteorclient.gui.renderer.GuiRenderer;
import meteordevelopment.meteorclient.gui.widgets.WLabel;

import java.util.function.Supplier;

/**
 * 会自动刷新的文字标签。
 *
 * <h2>为什么需要它</h2>
 * Meteor 的设置界面是<b>打开时构建一次</b>的：{@code DefaultSettingsWidgetFactory.stringW}
 * 把 {@code setting.get()} 塞进文本框后就不管了。所以「播放进度」这种
 * <b>由模块每秒改一次值</b>的只读项，在界面里永远是打开那一刻的旧值 ——
 * 必须退出再进才刷新。
 *
 * <h2>怎么做的</h2>
 * 继承 {@link WLabel}，在 {@link #render} 里每帧问一次数据源，变了就 {@code set(...)}。
 * 不需要额外的 tick / 事件订阅，也不依赖设置界面知不知道这个控件的存在 ——
 * 界面开着就刷，关掉就没人调 {@code render}，自然停。
 *
 * <p>{@code WLabel.set()} 自己会比较新旧文本的像素宽度，宽度变了才 {@code invalidate()}
 * （触发重排），所以像「0:10 / 3:07 … 5.4%」这种等长更新几乎不会引起布局抖动。
 */
public class WLiveLabel extends WLabel {

    /** 每帧取一次的文字来源 */
    private final Supplier<String> source;

    /** 上一次显示的文字（避免每帧都 set） */
    private String shown;

    public WLiveLabel(String text, Supplier<String> source) {
        super(text, false);
        this.source = source;
        this.shown = text;
    }

    @Override
    public boolean render(GuiRenderer renderer, double dx, double dy, double delta) {
        String now = this.source.get();
        if (now != null && !now.equals(this.shown)) {
            this.shown = now;
            set(now);
        }
        return super.render(renderer, dx, dy, delta);
    }
}
