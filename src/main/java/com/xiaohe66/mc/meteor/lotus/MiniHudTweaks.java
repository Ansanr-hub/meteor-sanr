/*
 * sanr：MiniHUD 调整
 */
package com.xiaohe66.mc.meteor.lotus;

import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.DoubleSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.StringListSetting;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * 调整 MiniHUD 的字体缩放与位置。
 *
 * <p>MiniHUD 自带设置里**没有行距**这一项，只有 {@code fontScale}；
 * 而它放大字形时行距不变，于是文字互相重叠。
 * 本模块把「行距」换算成「字体缩放」来管 ——
 * {@code fontScale ≤ 1.0} 就不会重叠。
 *
 * <p>用反射改配置，不把 MiniHUD / MaLiLib 变成编译依赖。
 */
public class MiniHudTweaks extends Module {

    private static final String GENERIC =
        "fi.dy.masa.minihud.config.Configs$Generic";

    /** 模块启动时记下的原始值，「还原」用 */
    private Double origFontScale = null;
    private Integer origPosX = null;
    private Integer origPosY = null;
    private String lastError = null;

    // ---------------------------------------------------------------- 设置

    public final SettingGroup sgMain = this.settings.getDefaultGroup();

    /** 按钮回调用（ButtonSetting 的 lambda 在静态上下文） */
    public static MiniHudTweaks INSTANCE;

    /** 最近一次 updateLines 的 RenderHandler 实例（mixin 写入，「抓取当前文本」用） */
    public static volatile Object LAST_HANDLER;

    public final Setting<Boolean> applyFontScale = new BoolSetting.Builder()
        .name("接管字体缩放")
        .description("开启后用下面的值覆盖 MiniHUD 的 fontScale。")
        .defaultValue(true)
        .build();

    public final Setting<Double> fontScale = new DoubleSetting.Builder()
        .name("字体缩放")
        .description("1.0 = 原版大小。MiniHUD 没有行距设置，"
            + "字放大后行距不变会互相重叠，所以建议不超过 1.0。")
        .defaultValue(1.0)
        .min(0.4).max(2.0)
        .sliderRange(0.5, 1.5)
        .visible(this.applyFontScale::get)
        .build();

    public final Setting<Boolean> applyPos = new BoolSetting.Builder()
        .name("接管文字位置")
        .defaultValue(false)
        .build();

    public final Setting<Integer> posX = new IntSetting.Builder()
        .name("文字 X")
        .defaultValue(1)
        .min(-200).max(1000)
        .visible(this.applyPos::get)
        .build();

    public final Setting<Integer> posY = new IntSetting.Builder()
        .name("文字 Y")
        .defaultValue(1)
        .min(-200).max(1000)
        .visible(this.applyPos::get)
        .build();

    /** 接管 Xaero 小地图位置 */
    public final Setting<Boolean> xaeroOffset = new BoolSetting.Builder()
        .name("接管小地图位置")
        .description("用下面的 X/Y **相对默认位置**偏移 Xaero 小地图（正数向右/向下，负数向左/向上）。")
        .defaultValue(false)
        .build();

    public final Setting<Integer> xaeroX = new IntSetting.Builder()
        .name("小地图 X")
        .description("水平偏移（像素）。正数往右，负数往左。")
        .defaultValue(0)
        .min(-4000).max(4000)
        .sliderRange(-500, 500)
        .visible(this.xaeroOffset::get)
        .build();

    public final Setting<Integer> xaeroY = new IntSetting.Builder()
        .name("小地图 Y")
        .description("垂直偏移（像素）。正数往下，负数往上。")
        .defaultValue(0)
        .min(-4000).max(4000)
        .sliderRange(-500, 500)
        .visible(this.xaeroOffset::get)
        .build();

    public final Setting<Boolean> debug = new BoolSetting.Builder()
        .name("调试")
        .description("在屏幕上显示当前读到的 MiniHUD 配置值。")
        .defaultValue(false)
        .build();

    // ---------------------------------------------------------------- 文本降频 / 替换

    /** 每几帧真正重建一次 MiniHUD 文本（1 = 不降频）。mixin 直接读。 */
    public static volatile int MINIHUD_INTERVAL = 1;
    /** 用户设的间隔（开关关掉时保持记住） */
    private static volatile int LAST_INTERVAL = 3;
    /** 文本替换规则（"原文=替换"，替换为空 = 删除）；mixin 读 */
    public static volatile java.util.List<String> MINIHUD_FILTERS = java.util.List.of();
    /** 要删的文字（出现就删掉，不用写等号）；mixin 读 */
    public static volatile java.util.List<String> MINIHUD_HIDE_PREFIXES = java.util.List.of();

    public final Setting<java.util.List<String>> hidePrefixes = new StringListSetting.Builder()
        .name("要删的文字")
        .description("最简单的用法：填进去的文字，MiniHUD 里出现就删掉（不用写等号）。\n"
            + "例：MC time:  /  (day 181)  /  XYZ:\n"
            + "点「抓取当前文本」会自动把每行的固定前缀填进来，不要的删掉即可。")
        .defaultValue(java.util.List.of())
        .onChanged(v -> MINIHUD_HIDE_PREFIXES = (v == null || v.isEmpty())
            ? java.util.List.of() : new java.util.ArrayList<>(v))
        .build();

    public final Setting<Boolean> throttle = new BoolSetting.Builder()
        .name("文本降频")
        .description("MiniHUD 默认每帧都重建一遍 HUD 文本（清空、排序、逐行格式化，60 次/秒）。\n"
            + "开着时跳帧更新，其余帧复用缓存，明显减少 HUD 卡顿。")
        .defaultValue(true)
        .onChanged(v -> MINIHUD_INTERVAL = v ? LAST_INTERVAL : 1)
        .build();

    public final Setting<Integer> interval = new IntSetting.Builder()
        .name("降频间隔（帧）")
        .description("每几帧更新一次 MiniHUD 文本。3 ≈ 每秒 20 次；越大越省，数字跳动越迟钝。")
        .defaultValue(3)
        .range(1, 20)
        .sliderRange(1, 10)
        .onChanged(v -> {
            LAST_INTERVAL = Math.max(1, v);
            if (isActive()) MINIHUD_INTERVAL = LAST_INTERVAL;
        })
        .build();

    public final Setting<java.util.List<String>> filters = new StringListSetting.Builder()
        .name("文本替换")
        .description("每行一条「原文=替换」，按包含匹配，替换留空 = 删除。改完立刻生效。\n"
            + "例：\n"
            + "  MC time: =        （删掉这个前缀）\n"
            + "  (day 181)=        （删掉括号里的天数）\n"
            + "  帧/秒=FPS          （换符号）\n"
            + "  延迟：=Ping:        （换文案）")
        .defaultValue(java.util.List.of())
        .onChanged(v -> MINIHUD_FILTERS = (v == null || v.isEmpty())
            ? java.util.List.of() : new java.util.ArrayList<>(v))
        .build();

    /** 一键抓取：把 MiniHUD 当前显示的所有行发到聊天栏，并在「文本替换」里生成模板 */
    public final Setting<Boolean> btnDumpLines = new ButtonSetting(
        "抓取当前文本",
        "把 MiniHUD 现在显示的所有行发到聊天栏，并在「文本替换」里追加规则模板（行内容=）。\n"
            + "模板是起点：把里面会变的数字删掉，只留固定文字。",
        "抓取",
        () -> {
            if (INSTANCE != null) INSTANCE.dumpMiniHudLines();
        });

    /** 打开可视化的文本列表（像歌单，点一行就隐藏） */
    public final Setting<Boolean> btnOpenLines = new ButtonSetting(
        "打开文本列表",
        "像歌单一样列出 MiniHUD 当前显示的所有行，点一行就隐藏它。",
        "打开",
        () -> {
            try {
                meteordevelopment.meteorclient.MeteorClient.mc.gui
                    .setScreen(new MiniHudLinesScreen());
            }
            catch (Throwable t) {
                if (INSTANCE != null) INSTANCE.info("§7[MiniHUD] §c打开失败: %s", t);
            }
        });

    public MiniHudTweaks() {
        super(Sanr.SANR, "HUD调整", "调整 MiniHUD 字体/文字位置，以及 Xaero 小地图的 X/Y 偏移。");
        INSTANCE = this;
        this.sgMain.add((Setting)this.applyFontScale);
        this.sgMain.add((Setting)this.fontScale);
        this.sgMain.add((Setting)this.applyPos);
        this.sgMain.add((Setting)this.posX);
        this.sgMain.add((Setting)this.posY);
        this.sgMain.add((Setting)this.xaeroOffset);
        this.sgMain.add((Setting)this.xaeroX);
        this.sgMain.add((Setting)this.xaeroY);
        this.sgMain.add((Setting)this.debug);
        this.sgMain.add((Setting)this.throttle);
        this.sgMain.add((Setting)this.interval);
        this.sgMain.add((Setting)this.hidePrefixes);
        this.sgMain.add((Setting)this.filters);
        this.sgMain.add((Setting)this.btnDumpLines);
        this.sgMain.add((Setting)this.btnOpenLines);
    }

    // ---------------------------------------------------------------- 反射工具

    private static Object field(String name) {
        try {
            Class<?> c = Class.forName(GENERIC);
            Field f = c.getField(name);
            return f.get(null);
        }
        catch (Throwable t) {
            return null;
        }
    }

    private static Double readDouble(String name) {
        Object o = field(name);
        if (o == null) return null;
        for (String mn : new String[]{"getDoubleValue", "getValue"}) {
            try {
                Method m = o.getClass().getMethod(mn);
                Object v = m.invoke(o);
                if (v instanceof Number n) return n.doubleValue();
            }
            catch (Throwable ignored) {
            }
        }
        return null;
    }

    private static Integer readInt(String name) {
        Object o = field(name);
        if (o == null) return null;
        for (String mn : new String[]{"getIntegerValue", "getIntValue", "getValue"}) {
            try {
                Method m = o.getClass().getMethod(mn);
                Object v = m.invoke(o);
                if (v instanceof Number n) return n.intValue();
            }
            catch (Throwable ignored) {
            }
        }
        return null;
    }

    private static boolean write(String name, double value) {
        Object o = field(name);
        if (o == null) return false;
        // ★ 真实方法名是 setDoubleValue / setIntegerValue，不是 setValue
        try {
            Method m = o.getClass().getMethod("setDoubleValue", double.class);
            m.invoke(o, value);
            return true;
        }
        catch (Throwable ignored) {
        }
        try {
            Method m = o.getClass().getMethod("setIntegerValue", int.class);
            m.invoke(o, (int) Math.round(value));
            return true;
        }
        catch (Throwable ignored) {
        }
        return false;
    }

    // ---------------------------------------------------------------- 生命周期

    // ---------------- Xaero 小地图位置 ----------------
    private int lastXaeroX = Integer.MIN_VALUE;
    private int lastXaeroY = Integer.MIN_VALUE;
    private boolean xaeroWarned = false;
    private boolean xaeroBaseCaptured = false;
    private int xaeroBaseX, xaeroBaseY;
    private boolean xaeroFromRight, xaeroFromBottom;

    @EventHandler
    private void onTickXaero(TickEvent.Pre event) {
        if (!this.xaeroOffset.get()) return;
        int nx = this.xaeroX.get();
        int ny = this.xaeroY.get();
        if (nx == this.lastXaeroX && ny == this.lastXaeroY) return;
        if (applyXaeroOffset(nx, ny)) {
            this.lastXaeroX = nx;
            this.lastXaeroY = ny;
        }
    }

    /** 反射改 Xaero 小地图的 ModuleTransform（x/y 是 public int 字段） */
    private boolean applyXaeroOffset(int x, int y) {
        try {
            Object hudMod = Class.forName("xaero.common.HudMod").getField("INSTANCE").get(null);
            if (hudMod == null) return false;
            Object hud = hudMod.getClass().getMethod("getHud").invoke(hudMod);
            Object mgr = hud.getClass().getMethod("getModuleManager").invoke(hud);
            Method getModules = mgr.getClass().getMethod("getModules");
            Object target = null;
            for (Object m : (Iterable<?>) getModules.invoke(mgr)) {
                Object id = m.getClass().getMethod("getId").invoke(m);
                if (String.valueOf(id).contains("minimap")) { target = m; break; }
            }
            if (target == null) return false;

            Method getTf = target.getClass().getMethod("getConfirmedTransform");
            Object tf = getTf.invoke(target);
            if (tf == null) return false;

            Field fx = tf.getClass().getField("x");
            Field fy = tf.getClass().getField("y");

            // ★ 语义改成「相对偏移」：Xaero 的 x/y 是绝对坐标且不能为负（会被钳到 0），
            //   所以第一次先记下基准，之后 newX = baseX + 偏移（fromRight 时方向相反）。
            if (!this.xaeroBaseCaptured) {
                this.xaeroBaseX = fx.getInt(tf);
                this.xaeroBaseY = fy.getInt(tf);
                this.xaeroFromRight = tf.getClass().getField("fromRight").getBoolean(tf);
                this.xaeroFromBottom = tf.getClass().getField("fromBottom").getBoolean(tf);
                this.xaeroBaseCaptured = true;
            }

            int nx = this.xaeroBaseX + (this.xaeroFromRight ? -x : x);
            int ny = this.xaeroBaseY + (this.xaeroFromBottom ? -y : y);
            if (nx < 0) nx = 0;
            if (ny < 0) ny = 0;

            fx.setInt(tf, nx);
            fy.setInt(tf, ny);

            Class<?> tfCls = tf.getClass();
            target.getClass().getMethod("setTransform", tfCls).invoke(target, tf);
            target.getClass().getMethod("confirmTransform").invoke(target);

            // ★ 回读：Xaero 可能会把越界位置钳回去，这里把「请求值 → 实际值」打出来
            try {
                Object after = target.getClass().getMethod("getConfirmedTransform").invoke(target);
                Field ax = after.getClass().getField("x");
                Field ay = after.getClass().getField("y");
                System.out.println("[sanr HUD调整] 小地图 base=(" + this.xaeroBaseX + ","
                    + this.xaeroBaseY + ") 偏移=(" + x + "," + y + ") 请求=(" + nx + "," + ny
                    + ") 实际=(" + ax.getInt(after) + "," + ay.getInt(after)
                    + ") fromRight=" + this.xaeroFromRight
                    + " fromBottom=" + this.xaeroFromBottom);
            }
            catch (Throwable ignored) {
            }
            return true;
        }
        catch (Throwable t) {
            if (!this.xaeroWarned) {
                this.xaeroWarned = true;
                System.out.println("[sanr HUD调整] 改 Xaero 小地图位置失败: " + t);
            }
            return false;
        }
    }

    @Override
    public void onActivate() {
        // 记下原始值，供「还原」用
        this.origFontScale = readDouble("FONT_SCALE");
        this.origPosX = readInt("TEXT_POS_X");
        this.origPosY = readInt("TEXT_POS_Y");
        this.lastError = null;
        if (this.origFontScale == null) {
            this.lastError = "读不到 MiniHUD 配置（类没找到或版本不同）";
        }

        // 文本降频 / 替换
        LAST_INTERVAL = Math.max(1, this.interval.get());
        MINIHUD_INTERVAL = this.throttle.get() ? LAST_INTERVAL : 1;
        MINIHUD_FILTERS = this.filters.get().isEmpty()
            ? java.util.List.of() : new java.util.ArrayList<>(this.filters.get());
        MINIHUD_HIDE_PREFIXES = this.hidePrefixes.get().isEmpty()
            ? java.util.List.of() : new java.util.ArrayList<>(this.hidePrefixes.get());
    }

    @Override
    public void onDeactivate() {
        // 还原 MiniHUD 自己的值，别把别人的模组留在改过的状态
        restore();
        // 降频/替换停掉
        MINIHUD_INTERVAL = 1;
        MINIHUD_FILTERS = java.util.List.of();
        MINIHUD_HIDE_PREFIXES = java.util.List.of();
    }

    private void restore() {
        if (this.origFontScale != null) write("FONT_SCALE", this.origFontScale);
        if (this.origPosX != null) write("TEXT_POS_X", this.origPosX);
        if (this.origPosY != null) write("TEXT_POS_Y", this.origPosY);
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (this.applyFontScale.get()) {
            Double want = this.fontScale.get();
            Double before = readDouble("FONT_SCALE");
            if (!write("FONT_SCALE", want)) {
                this.lastError = "写不进 FONT_SCALE（MiniHUD 版本可能变了）";
            }
            else {
                Double after = readDouble("FONT_SCALE");
                this.lastError = (after == null || Math.abs(after - want) > 0.001)
                    ? "写完读回是 " + after + "（可能被它覆盖）"
                    : null;
            }
        }
        if (this.applyPos.get()) {
            write("TEXT_POS_X", this.posX.get());
            write("TEXT_POS_Y", this.posY.get());
        }
    }

    /** 反射缓存：MiniHUD RenderHandler 的 lines 字段 */
    private static java.lang.reflect.Field SANR_DUMP_FIELD;

    /** 取第一个数字之前的固定前缀（去掉尾部空格、保留冒号）——给模板用 */
    private static String prefixBeforeDigit(String s) {
        int i = 0;
        while (i < s.length() && !Character.isDigit(s.charAt(i))) i++;
        while (i > 0 && s.charAt(i - 1) == ' ') i--;
        return s.substring(0, i);
    }

    /** 读 MiniHUD 当前显示的所有行（文本列表窗口用）；读不到返回 null */    @SuppressWarnings("unchecked")
    public static java.util.List<String> peekLines() {
        try {
            Object h = LAST_HANDLER;
            if (h == null) return null;
            if (SANR_DUMP_FIELD == null) {
                for (var f : h.getClass().getDeclaredFields()) {
                    if ("lines".equals(f.getName())
                        && java.util.List.class.isAssignableFrom(f.getType())) {
                        f.setAccessible(true);
                        SANR_DUMP_FIELD = f;
                        break;
                    }
                }
            }
            if (SANR_DUMP_FIELD == null) return null;
            var ls = (java.util.List<String>) SANR_DUMP_FIELD.get(h);
            return ls == null ? null : new java.util.ArrayList<>(ls);
        }
        catch (Throwable t) {
            return null;
        }
    }

    /** 文本列表窗口里点某一行：把它的固定前缀加进「要删的文字」 */
    public void hideLine(String line) {
        if (line == null || line.isEmpty()) return;
        String tpl = prefixBeforeDigit(line);
        if (tpl.isEmpty()) tpl = line;
        var cur = new java.util.ArrayList<>(this.hidePrefixes.get());
        if (!cur.contains(tpl)) {
            cur.add(tpl);
            this.hidePrefixes.set(cur);
        }
    }

    /** 公开：取一行的固定前缀（编辑窗口用；行以数字开头时整行做前缀） */
    public static String prefixOf(String s) {
        if (s == null) return "";
        String tpl = prefixBeforeDigit(s);
        return tpl.isEmpty() ? s : tpl;
    }

    /**
     * 一行里「可改的文字段」= 从第一个非数字字符开始、到下一个数字之前的连续文字，
     * 去掉首尾空格和尾部孤立的减号。
     * <p>例：{@code "229 帧/秒" → "帧/秒"}；{@code "x: -2194.2" → "x:"}；
     * {@code "MC time: (day 182)" → "MC time: (day"}。
     */
    public static String editablePart(String s) {
        if (s == null || s.isEmpty()) return "";
        int start = 0;
        while (start < s.length() && Character.isDigit(s.charAt(start))) start++;
        if (start >= s.length()) return "";
        int end = start;
        while (end < s.length() && !Character.isDigit(s.charAt(end))) end++;
        String seg = s.substring(start, end).strip();
        while (!seg.isEmpty() && seg.charAt(seg.length() - 1) == '-') {
            seg = seg.substring(0, seg.length() - 1).stripTrailing();
        }
        return seg;
    }

    /**
     * 编辑窗口确认：把前缀替换成 text。
     * text 留空 = 隐藏整行；否则显示「text + 原来的数值部分」。
     */
    public void applyEdit(String prefix, String text) {
        if (prefix == null || prefix.isEmpty()) return;
        var hp = new java.util.ArrayList<>(this.hidePrefixes.get());
        hp.remove(prefix);
        var fl = new java.util.ArrayList<>(this.filters.get());
        String find = prefix + "=";
        fl.removeIf(r -> r != null && r.startsWith(find));
        if (text == null || text.trim().isEmpty()) {
            hp.add(prefix);
            this.hidePrefixes.set(hp);
            this.filters.set(fl);
        }
        else {
            fl.add(prefix + "=" + text);
            this.filters.set(fl);
            this.hidePrefixes.set(hp);
        }
    }

    /** 「抓取当前文本」：聊天栏列出现有行，并把每行生成一条规则模板（行内容=） */
    private void dumpMiniHudLines() {
        try {
            Object h = MiniHudTweaks.LAST_HANDLER;
            if (h == null) {
                info("§7[MiniHUD] §c还没抓到（先在游戏里让 MiniHUD 显示一帧）");
                return;
            }
            if (SANR_DUMP_FIELD == null) {
                for (var f : h.getClass().getDeclaredFields()) {
                    if ("lines".equals(f.getName())
                        && java.util.List.class.isAssignableFrom(f.getType())) {
                        f.setAccessible(true);
                        SANR_DUMP_FIELD = f;
                        break;
                    }
                }
            }
            if (SANR_DUMP_FIELD == null) {
                info("§7[MiniHUD] §c找不到 lines 字段（MiniHUD 版本变了？）");
                return;
            }
            @SuppressWarnings("unchecked")
            var ls = (java.util.List<String>) SANR_DUMP_FIELD.get(h);
            if (ls == null || ls.isEmpty()) {
                info("§7[MiniHUD] §c当前没有文本");
                return;
            }
            info("§7[MiniHUD] §a当前显示 §e%d§a 行：", ls.size());
            var existing = this.hidePrefixes.get();
            var newList = new java.util.ArrayList<String>(existing);
            int added = 0;
            for (int i = 0; i < ls.size(); i++) {
                String s = ls.get(i);
                info("§7  %d. §f%s", i + 1, s);
                if (s != null && !s.isEmpty()) {
                    // ★ 模板 = 每行的固定前缀（第一个数字之前）——填进「要删的文字」，
                    //   拿到手就是能用的；不想删那行就把对应条目移除。
                    String tpl = prefixBeforeDigit(s);
                    if (tpl.isEmpty()) tpl = s;      // 行以数字开头：整行做模板
                    if (!newList.contains(tpl)) {
                        newList.add(tpl);
                        added++;
                    }
                }
            }
            if (added > 0) {
                this.hidePrefixes.set(newList);
                info("§7[MiniHUD] §a已把 §e%d§a 条前缀填进「要删的文字」—— 不要的删掉即可", added);
            }
            else {
                info("§7[MiniHUD] §7没有新条目（已存在）");
            }
        }
        catch (Throwable t) {
            info("§7[MiniHUD] §c抓取失败: %s", t);
        }
    }

    @EventHandler
    private void onRender(meteordevelopment.meteorclient.events.render.Render2DEvent event) {
        if (!this.debug.get()) return;
        Double fs = readDouble("FONT_SCALE");
        Integer px = readInt("TEXT_POS_X");
        Integer py = readInt("TEXT_POS_Y");
        int c = this.lastError == null ? 0x55FF55 : 0xFF5555;
        event.graphics.text(mc.font,
            "MiniHUD fontScale=" + fs + " pos=(" + px + "," + py + ")", 2, 2, c);
        if (this.lastError != null) {
            event.graphics.text(mc.font, "MiniHUD 调整: " + this.lastError, 2, 13, 0xFF5555);
        }
    }
}
