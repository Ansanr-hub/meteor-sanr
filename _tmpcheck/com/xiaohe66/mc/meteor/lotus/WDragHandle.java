/*
 * sanr：字符串列表的「拖动排序」手柄
 *
 * ★ 为什么需要它：
 *   Meteor 的字符串列表设置（比如音乐播放器的「自定义列表」）里，
 *   条目顺序就是实际播放顺序，但原生只能靠「删掉再重加」来调整顺序 ——
 *   列表一长就根本没法用。
 *
 *   这里给每一行最前面加一个 ≡ 手柄：按住它上下拖，松手就换位置。
 *   手柄挂在 {@code StringListSettingDragMixin} 里，见那个类。
 */
package com.xiaohe66.mc.meteor.lotus;

import meteordevelopment.meteorclient.gui.renderer.GuiRenderer;
import meteordevelopment.meteorclient.gui.widgets.containers.WTable;
import meteordevelopment.meteorclient.gui.widgets.pressable.WPressable;
import meteordevelopment.meteorclient.settings.StringListSetting;
import meteordevelopment.meteorclient.utils.render.color.Color;
import net.minecraft.client.input.MouseButtonEvent;

import java.util.ArrayList;
import java.util.List;

public class WDragHandle extends WPressable {

    /** 同一时刻只允许一个手柄处于拖拽态 */
    private static WDragHandle dragging = null;

    private static final Color C_IDLE = new Color(150, 150, 150, 160);
    private static final Color C_HOT = new Color(255, 255, 255, 230);
    private static final Color C_DRAG = new Color(120, 190, 255, 255);

    /** 手柄所属的表格（重排后要重建它） */
    private WTable table;
    /** 手柄所属的设置 */
    private StringListSetting setting;
    /** 手柄所在的行号 */
    private int index;

    /** 按下时的鼠标 Y */
    private double pressY;
    /** 当前鼠标 Y */
    private double dragY;
    /** 松手时会落到哪一行（-1 = 没在拖） */
    private int target = -1;

    public WDragHandle() {
        // 悬停提示 —— 光有三条横杠没人知道能拖
        this.tooltip = "按住左键上下拖动，可调整顺序";
    }

    /** 由 fillTable 建完一行后调用 */
    public void bind(WTable table, StringListSetting setting, int index) {
        this.table = table;
        this.setting = setting;
        this.index = index;
    }

    /** 正在被拖的手柄（没在拖时返回 null） */
    public static WDragHandle dragging() {
        return dragging;
    }

    @Override
    protected void onCalculateSize() {
        double pad = pad();
        double h = theme.textHeight();
        this.width = pad + h * 0.8 + pad;
        this.height = pad + h + pad;
    }

    /**
     * 一行的「节距」（行高 + 行间距），单位是像素。
     *
     * <p>拖拽时靠它把「鼠标移动了多少像素」换算成「跨过了几行」，
     * 算错就会多跳或少跳一行。
     *
     * <p><b>优先用相邻两行的实际 y 差</b> —— 这是唯一准确的做法。
     * 不要去读 {@code WTable.verticalSpacing} 那个字段：它是<b>未缩放</b>的原始值，
     * 真正生效的是 {@code theme.scale(字段)}（javap 核对过，
     * {@code WTable.verticalSpacing()} 方法里就是 `theme.scale(verticalSpacing)`），
     * 直接拿字段会算少一截。
     */
    private double rowPitch() {
        if (this.table != null && this.index >= 0) {
            java.util.List<meteordevelopment.meteorclient.gui.utils.Cell<?>> a =
                this.table.getRow(this.index);
            java.util.List<meteordevelopment.meteorclient.gui.utils.Cell<?>> b =
                this.table.getRow(this.index + 1);
            if (a != null && !a.isEmpty() && b != null && !b.isEmpty()) {
                double y0 = a.get(0).widget().y;
                double y1 = b.get(0).widget().y;
                double d = y1 - y0;
                if (d > 0.5) return d;
            }
        }
        // 兜底（最后一行没有下一行可参照）：行高 + 缩放后的行间距
        double spacing = 0.0;
        if (this.table != null && this.theme != null) {
            spacing = this.theme.scale(this.table.verticalSpacing);
        }
        return Math.max(4.0, this.height + spacing);
    }

    /** 按当前鼠标位置算出应该落到第几行 */
    private int computeTarget() {
        if (this.setting == null) return this.index;
        int count = this.setting.get().size();
        if (count <= 0) return 0;
        int moved = (int) Math.round((this.dragY - this.pressY) / rowPitch());
        int t = this.index + moved;
        if (t < 0) t = 0;
        if (t > count - 1) t = count - 1;
        return t;
    }

    @Override
    public boolean onMouseClicked(MouseButtonEvent e, boolean doubleClick) {
        // 只认左键，且鼠标必须在本手柄上（鼠标悬停状态由父容器每帧更新）
        if (!this.mouseOver) return false;
        if (e.button() != 0) return false;
        if (this.setting == null) return false;

        this.pressed = true;
        dragging = this;
        this.pressY = e.y();
        this.dragY = e.y();
        this.target = this.index;
        return true;
    }

    /**
     * ★★ 注意：覆写的是 {@code onMouseMoved}，**不是 {@code mouseMoved}**！
     *
     * <p>Meteor 的 {@code WWidget} 把鼠标移动拆成了两层：
     * <pre>
     *   public void mouseMoved(x, y, dx, dy) {        // 分发器
     *       this.mouseOver = isOver(x, y);            //   ← 只有它会更新 mouseOver
     *       onMouseMoved(x, y, dx, dy);               //   ← 转给子类钩子
     *   }
     *   public void onMouseMoved(x, y, dx, dy) { }    // 子类该覆写这个
     * </pre>
     *
     * <p><b>这里踩过一次坑</b>：第一版覆写的是 {@code mouseMoved}，
     * 等于把「更新 mouseOver」那一行整个顶掉了 —— 于是
     * {@link #onMouseClicked} 里那句 {@code if (!this.mouseOver) return false;}
     * 永远命中，手柄变成完全点不动（渲染正常、就是拖不起来）。
     * <p>同理 {@code mouseClicked/mouseReleased} 也有对应的
     * {@code onMouseClicked/onMouseReleased}，那两处当初就写对了。
     *
     * <p>另一个前提：容器会把鼠标移动【无条件】转发给每个子控件
     * （{@code WContainer.mouseMoved} 对每个 cell 都调一遍，不判 mouseOver），
     * 所以拖出自己那一行之后依然收得到事件 —— 跨行拖拽才做得成。
     */
    @Override
    public void onMouseMoved(double mouseX, double mouseY, double deltaX, double deltaY) {
        if (dragging != this) return;
        this.dragY = mouseY;
        this.target = computeTarget();
    }

    @Override
    public boolean onMouseReleased(MouseButtonEvent e) {
        if (dragging != this) return false;
        // ★ 先清静态引用：下面会重建表格，重建过程中会 new 出新的手柄，
        //   不清的话新手柄会看到「已经有个手柄在拖」的脏状态。
        dragging = null;
        this.pressed = false;

        int to = (this.target < 0) ? this.index : this.target;
        if (to != this.index && this.setting != null) {
            List<String> list = new ArrayList<>(this.setting.get());
            if (this.index >= 0 && this.index < list.size()) {
                String moved = list.remove(this.index);
                if (to > list.size()) to = list.size();
                list.add(to, moved);
                // set() 内部会 onChanged() —— 播放器的 applyFilter() 就在那儿，
                // 所以新顺序立刻生效。
                this.setting.set(list);
                // 重建表格，让界面上的顺序跟数据一致
                StringListSetting.fillTable(this.theme, this.table, this.setting);
            }
        }
        this.target = -1;
        return true;
    }

    @Override
    protected void onRender(GuiRenderer renderer, double mouseX, double mouseY, double delta) {
        boolean isDrag = (dragging == this);
        Color c = isDrag ? C_DRAG : (this.mouseOver ? C_HOT : C_IDLE);

        // 画三条横杠（≡）
        double w = this.width * 0.52;
        double barH = Math.max(1.0, Math.round(this.height * 0.09));
        double x0 = this.x + (this.width - w) / 2.0;
        double gap = barH * 1.6;
        double y0 = this.y + this.height / 2.0 - gap - barH / 2.0;
        for (int i = 0; i < 3; i++) {
            renderer.quad(x0, y0 + i * (gap + barH), w, barH, c);
        }
    }
}
