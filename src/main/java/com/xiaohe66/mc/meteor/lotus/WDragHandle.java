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
 *
 * ## 拖动动画（2026-11-14 加）
 *
 * 原来是「拖动中什么都不变、松手瞬间跳位」，很生硬。现在：
 *   1. 按下：手柄变亮变粗（grab 0→1），该行铺一层淡蓝底 + 上下描边；
 *   2. 拖动：被拖的那一行（≡ + 文本框 + 删除键）整体跟着鼠标上下走；
 *   3. 让位：被跨过的行平滑上下滑一格，给被拖行腾位置；
 *   4. 松手：数据重排 + 重建表格 —— 因为视觉上已经落到位，重建不会跳。
 *
 * ### ★ 偏移为什么用「锚定法」而不是直接 +=
 *
 * Meteor 的 GUI 布局是**缓存**的（`WFullScreenRoot.valid` + `invalidate()`），
 * 不是每帧重算：`WWidget.render()` 里根本没有 `calculateSize/calculateWidgetPositions`。
 * 所以直接 `widget.y += 偏移` 会**逐帧累积**，几秒内整行飞出屏幕。
 *
 * 这里给每行记一份 `baseY`（布局算出来的原始 y）和 `applied`（上次写进去的偏移），
 * 每帧写 `y = baseY + off`。若发现 `y != baseY + applied`，说明布局被重算过
 * （窗口缩放 / 列表滚动 / 表格重建），就地把 baseY 重新锚定到新基准。
 */
package com.xiaohe66.mc.meteor.lotus;

import meteordevelopment.meteorclient.gui.renderer.GuiRenderer;
import meteordevelopment.meteorclient.gui.utils.Cell;
import meteordevelopment.meteorclient.gui.widgets.WWidget;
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

    /** 被拖行的底色 / 上下描边（alpha 每帧按 grab 写，别在别处复用这两个实例） */
    private static final Color C_ROW_BG = new Color(70, 140, 220, 0);
    private static final Color C_ROW_EDGE = new Color(150, 210, 255, 0);

    /** 手柄的悬停提示（拖动期间临时置空，免得跟着鼠标挡视线） */
    private static final String TIP = "按住左键上下拖动，可调整顺序";

    /** 缓动速率（1/秒）：越大越快。被拖行要跟手，比让位快得多 */
    private static final double EASE_DRAG = 45.0;
    private static final double EASE_ROW = 18.0;
    private static final double EASE_GRAB = 16.0;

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
    /**
     * 行距，**按下时缓存一次**。
     *
     * <p>不能在拖动过程中实时算：那时候本行（以及相邻行）的 y 已经被动画
     * 改写了，`相邻两行 y 差` 会漂移，换算出来的目标行号会乱跳。
     */
    private double pitch = 18.0;

    // ---------------------------------------------------------------- 动画状态
    // 每个手柄 = 每一行一份，天然按行隔离。

    /** 本行当前的视觉纵向偏移 */
    private double animOff = 0.0;
    /** 上一次已经写进 widget.y 的偏移，用来识别「布局被重算过」 */
    private double applied = 0.0;
    /** 同行各控件的布局基准 y（≡ / 文本框 / 删除键，最多 3 个） */
    private final double[] baseY = new double[3];
    private boolean baseReady = false;
    /** 抓起强度 0..1：控制底色淡入、手柄变粗变亮 */
    private double grab = 0.0;

    public WDragHandle() {
        // 悬停提示 —— 光有三条横杠没人知道能拖
        this.tooltip = TIP;
    }

    /** 由 fillTable 建完一行后调用 */
    public void bind(WTable table, StringListSetting setting, int index) {
        this.table = table;
        this.setting = setting;
        this.index = index;
        this.baseReady = false;   // 可能是复用的旧行号，重新锚定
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
            List<Cell<?>> a = this.table.getRow(this.index);
            List<Cell<?>> b = this.table.getRow(this.index + 1);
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
        int moved = (int) Math.round((this.dragY - this.pressY) / this.pitch);
        int t = this.index + moved;
        if (t < 0) t = 0;
        if (t > count - 1) t = count - 1;
        return t;
    }

    // ---------------------------------------------------------------- 动画

    /**
     * 本行这一帧应该偏移多少像素。
     *
     * <ul>
     *   <li>被拖的那行：跟着鼠标走；</li>
     *   <li>被跨过的行：让开一格（拖到上方就往下一格，反之往上一格）；</li>
     *   <li>其余行：0。</li>
     * </ul>
     */
    private double targetOffset() {
        WDragHandle d = dragging;
        if (d == this) return this.dragY - this.pressY;
        if (d == null || d.index < 0 || d.target < 0) return 0.0;

        int from = d.index;
        int to = d.target;
        if (from < to && this.index > from && this.index <= to) return -d.pitch;
        if (from > to && this.index >= to && this.index < from) return d.pitch;
        return 0.0;
    }

    /**
     * 把本行（≡ / 文本框 / 删除键）整体上下挪 {@code off} 像素。
     *
     * <p>见类注释「锚定法」：绝不能用 {@code y += off}，布局是缓存的，
     * 那样会逐帧累积。这里每帧写绝对值 {@code baseY + off}。
     */
    private void applyOffset(double off) {
        if (this.table == null || this.index < 0) return;

        List<Cell<?>> row;
        try {
            row = this.table.getRow(this.index);
        }
        catch (Throwable ignored) {
            return;
        }
        if (row == null || row.isEmpty()) return;

        int n = Math.min(row.size(), baseY.length);
        if (!this.baseReady) {
            for (int i = 0; i < n; i++) {
                WWidget w = row.get(i).widget();
                if (w != null) baseY[i] = w.y;
            }
            this.baseReady = true;
            this.applied = 0.0;
        }

        for (int i = 0; i < n; i++) {
            WWidget w = row.get(i).widget();
            if (w == null) continue;
            // 布局被重算过（缩放 / 滚动 / 重建）→ 就地把基准改成新值
            if (Math.abs(w.y - (baseY[i] + this.applied)) > 1.0) {
                baseY[i] = w.y - this.applied;
            }
            w.y = baseY[i] + off;
        }
        this.applied = off;
    }

    /** 本行最右边界（画整行底色用） */
    private double rowRight() {
        if (this.table == null) return this.x + this.width;
        try {
            List<Cell<?>> row = this.table.getRow(this.index);
            if (row != null && !row.isEmpty()) {
                WWidget last = row.get(row.size() - 1).widget();
                if (last != null) return last.x + last.width;
            }
        }
        catch (Throwable ignored) {
        }
        return this.x + this.width;
    }

    // ---------------------------------------------------------------- 交互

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
        this.pitch = Math.max(4.0, rowPitch());   // ★ 只在按下时算一次
        this.tooltip = null;                      // 拖动中别让提示框跟着鼠标挡视线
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
        this.tooltip = TIP;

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
                // 重建表格，让界面上的顺序跟数据一致。
                // ★ 这时被拖行视觉上已经在目标位置、其他行也已经让位，
                //   重建后的布局与之一致，所以看不到跳变。
                StringListSetting.fillTable(this.theme, this.table, this.setting);
            }
        }
        this.target = -1;
        return true;
    }

    // ---------------------------------------------------------------- 渲染

    @Override
    protected void onRender(GuiRenderer renderer, double mouseX, double mouseY, double delta) {
        boolean isDrag = (dragging == this);

        // 掉帧时 delta 可能很大，限一下，免得缓动一步冲到终点
        double dt = delta;
        if (!(dt > 0.0)) dt = 0.016;
        if (dt > 0.1) dt = 0.1;

        // 抓起强度（下拉/淡入）
        double grabTarget = isDrag ? 1.0 : 0.0;
        this.grab += (grabTarget - this.grab) * (1.0 - Math.exp(-EASE_GRAB * dt));
        if (this.grab < 0.002) this.grab = 0.0;

        // 本行纵向偏移：被拖行跟手（快），让位行跟随（慢一点，看着更顺）
        double want = targetOffset();
        double speed = isDrag ? EASE_DRAG : EASE_ROW;
        this.animOff += (want - this.animOff) * (1.0 - Math.exp(-speed * dt));
        if (Math.abs(want - this.animOff) < 0.05) this.animOff = want;

        applyOffset(this.animOff);

        // ---- 被拖行：整行底色 + 上下描边（画在文字之前，不会盖住内容）----
        if (isDrag && this.grab > 0.01) {
            double left = this.x - 1.0;
            double right = rowRight() + 1.0;
            double top = this.y - 1.0;
            double h = this.height + 2.0;
            double a = Math.min(1.0, this.grab);

            C_ROW_BG.a = (int) (a * 140);
            renderer.quad(left, top, right - left, h, C_ROW_BG);

            C_ROW_EDGE.a = (int) (a * 220);
            renderer.quad(left, top, right - left, 1.0, C_ROW_EDGE);
            renderer.quad(left, top + h - 1.0, right - left, 1.0, C_ROW_EDGE);
        }

        // ---- 三条横杠（≡）：拖动时变亮、变粗、变长 ----
        Color c = isDrag ? C_DRAG : (this.mouseOver ? C_HOT : C_IDLE);
        double g = Math.min(1.0, this.grab);

        double w = this.width * (0.52 + 0.10 * g);
        double barH = Math.max(1.0, Math.round(this.height * (0.09 + 0.03 * g)));
        double x0 = this.x + (this.width - w) / 2.0;
        double gap = barH * 1.6;
        double y0 = this.y + this.height / 2.0 - gap - barH / 2.0;
        for (int i = 0; i < 3; i++) {
            renderer.quad(x0, y0 + i * (gap + barH), w, barH, c);
        }
    }
}
