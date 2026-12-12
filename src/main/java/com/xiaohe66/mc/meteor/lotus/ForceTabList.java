/*
 * sanr：强制 Tab 列表（单人也能按 Tab 看玩家列表）+ 顶部信息行（自绘，位置/字号可调）
 */
package com.xiaohe66.mc.meteor.lotus;

import meteordevelopment.meteorclient.events.game.ReceiveMessageEvent;
import meteordevelopment.meteorclient.events.packets.PacketEvent;
import meteordevelopment.meteorclient.events.render.Render2DEvent;
import net.minecraft.util.FormattedCharSequence;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.ColorSetting;
import meteordevelopment.meteorclient.settings.DoubleSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.protocol.game.ClientboundTickingStatePacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.NaturalSpawner;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 「强制 Tab 列表」—— 单人游戏按 Tab 也显示玩家列表。
 *
 * <p>{@code mixin/ForceTabMixin} 在 {@code Hud.extractTabList} 头部接管，
 * 复制原版逻辑但去掉「单人不显示」那一段。
 *
 * <h2>顶部信息行</h2>
 * 早期版本把文字拼进 Tab 的 header（位置由列表决定，动不了）。
 * 现在改成 <b>自己画</b>：按住 Tab 时用 {@link Render2DEvent} 在屏幕上方画一行，
 * X / Y / 字号 / 颜色全部可调，不受列表布局约束。
 *
 * <p>TPS 算法：客户端 {@code level.getGameTime()} 由服务端时间包推进，
 * 「gameTime 增量 / 真实时间」就是服务端 tick 速率。
 * 单人/局域网主机还能直接读 {@code MinecraftServer.tickTimesNanos} 拿到真实 MSPT。
 */
public class ForceTabList extends Module {

    /** 供 mixin 读取的静态引用。 */
    private static ForceTabList INSTANCE;

    private final SettingGroup sg = this.settings.getDefaultGroup();

    // ---- 显示内容 ----
    public final Setting<Boolean> showTps = new BoolSetting.Builder()
        .name("显示 TPS")
        .description("按住 Tab 时在屏幕上方显示服务端 tick 速率（20 = 满速）。")
        .defaultValue(true)
        .build();

    public final Setting<Boolean> showMspt = new BoolSetting.Builder()
        .name("显示 MSPT")
        .description("每 tick 平均毫秒数。单人直接读服务端真实值，多人由 1000/TPS 推算（带 ~ 前缀）。")
        .defaultValue(true)
        .build();

    public final Setting<Boolean> showPing = new BoolSetting.Builder()
        .name("显示延迟")
        .description("自己的网络延迟（ms），来自服务端下发的玩家信息（约每秒更新一次）。")
        .defaultValue(true)
        .build();

    public final Setting<Boolean> showHealth = new BoolSetting.Builder()
        .name("显示血量")
        .description("显示自己的当前血量，保留一位小数（例如 20.0）。")
        .defaultValue(true)
        .build();

    public final Setting<Boolean> showMobCaps = new BoolSetting.Builder()
        .name("显示刷怪上限")
        .description("显示主世界已刷出的怪 / 上限（只在单人/局域网主机可用，需要服务端数据）。")
        .defaultValue(true)
        .build();

    public final Setting<Integer> msptLimit = new IntSetting.Builder()
        .name("MSPT 标红阈值")
        .description("超过这个毫秒数就标红。原版单 tick 预算 50ms；加速服（/tick rate 200）应该是 5。")
        .defaultValue(50).min(1).max(1000).sliderRange(1, 100)
        .build();

    public final Setting<Integer> tpsLimit = new IntSetting.Builder()
        .name("TPS 标红阈值")
        .description("低于这个 TPS 就标红。原版是 20；加速服要相应调高（例如 200 的目标可以设 180）。")
        .defaultValue(20).min(1).max(4000).sliderRange(1, 200)
        .build();

    // ---- 外观 ----

    /**
     * 竖线两侧各留多少像素。
     *
     * <p>原来是写死的字符串 {@code "  |  "}（两侧各两个空格 = 各 8px，加上线本身共 17px），
     * 一行下来特别散。现在改成像素间距，默认 4，比原来窄一半多，还能自己再调。
     */
    public final Setting<Integer> sepGap = new IntSetting.Builder()
        .name("分隔间距(像素)")
        .description("每段之间那根竖线两侧各留多少像素。0 = 紧贴文字，越大越松。默认 4（原来是 8）。")
        .defaultValue(4).min(0).max(20).sliderRange(0, 12)
        .build();

    public final Setting<Integer> posX = new IntSetting.Builder()
        .name("X 位置")
        .description("-1 = 屏幕水平居中；其它值 = 从左边开始的像素。")
        .defaultValue(-1).min(-1).max(4000).sliderRange(-1, 2000)
        .build();

    public final Setting<Integer> posY = new IntSetting.Builder()
        .name("Y 位置")
        .description("从屏幕上边往下多少像素。想更靠上就调小。")
        .defaultValue(2).min(0).max(2000).sliderRange(0, 200)
        .build();

    public final Setting<Double> scale = new DoubleSetting.Builder()
        .name("字号缩放")
        .description("1.0 = 原版字体大小，1.5 = 放大一半，0.75 = 缩小。")
        .defaultValue(1.0).min(0.25).max(3.0).sliderRange(0.5, 2.0)
        .build();

    public final Setting<SettingColor> color = new ColorSetting.Builder()
        .name("颜色")
        .description("正常状态下的文字颜色。")
        .defaultValue(new SettingColor(85, 255, 85))
        .build();

    // ---- 单人真实 MSPT 的反射入口 ----
    private static java.lang.reflect.Field fTickTimes = null;
    private static java.lang.reflect.Field fSmoothedMs = null;
    private static boolean spanProbed = false;

    // Carpet：Tab footer 文本由 TabRef 捕获（mixin 侧）

    private boolean msptExact = false;
    /** /tick query 拿到的值有效期（毫秒时间戳），0 = 没有 */
    private long queryUntilMs = 0L;

    /** 服务端目标 TPS（来自 ClientboundTickingStatePacket），0 = 未知（按原版 20 算） */
    private float serverTargetTps = 0f;
    private double serverMspt = -1.0;

    // ---- TPS 估算 ----
    private long lastNs = 0L;
    private long lastGt = 0L;
    private double tps = 20.0;

    private static final int RED = 0xFFFF5555;
    private static final int GRAY = 0xFF9A9A9A;
    private static final String SEP = "|";

    /** /tick query 的返回（中文 / 英文） */
    private static final java.util.regex.Pattern P_Q_MS_CN =
        java.util.regex.Pattern.compile("每刻平均时间[：:]\\s*([0-9]+[.,][0-9]+|[0-9]+)\\s*毫秒");
    private static final java.util.regex.Pattern P_Q_RATE_CN =
        java.util.regex.Pattern.compile("目标速率[：:]\\s*([0-9]+[.,][0-9]+|[0-9]+)\\s*刻每秒");
    private static final java.util.regex.Pattern P_Q_MS_EN =
        java.util.regex.Pattern.compile("Average time per tick[:：]\\s*([0-9]+[.,][0-9]+)\\s*ms");
    private static final java.util.regex.Pattern P_Q_RATE_EN =
        java.util.regex.Pattern.compile("Target tick rate[:：]\\s*([0-9]+[.,][0-9]+)");

    /** Carpet 放在 Tab footer 里的 TPS / MSPT */
    private static final java.util.regex.Pattern P_TPS =
        java.util.regex.Pattern.compile("TPS:\\s*([0-9]+[.,][0-9]+)");
    private static final java.util.regex.Pattern P_MSPT =
        java.util.regex.Pattern.compile("MSPT:\\s*([0-9]+[.,][0-9]+)");

    public ForceTabList() {
        super(Sanr.SANR, "强制 Tab 列表", "单人游戏按 Tab 也显示玩家列表（原版单人不显示），上方可显示 TPS/MSPT/延迟。");

        INSTANCE = this;

        sg.add((Setting) showTps);
        sg.add((Setting) showMspt);
        sg.add((Setting) showPing);
        sg.add((Setting) showHealth);
        sg.add((Setting) showMobCaps);
        sg.add((Setting) tpsLimit);
        sg.add((Setting) msptLimit);
        sg.add((Setting) sepGap);
        sg.add((Setting) posX);
        sg.add((Setting) posY);
        sg.add((Setting) scale);
        sg.add((Setting) color);
    }

    public static ForceTabList get() {
        return INSTANCE;
    }

    @Override
    public void onActivate() {
        lastNs = 0L;
        lastGt = 0L;
        tps = 20.0;
        msptExact = false;
        serverMspt = -1.0;
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (!isActive()) return;
        if (mc.level == null) return;

        // 1) 单人 / 局域网主机：服务端就在本进程里，直接读真实每 tick 耗时
        if (readServerMspt()) return;

        // 2) 手动执行 /tick query 后缓存的服务端真实值（默认 2 分钟内有效）
        if (queryUntilMs > 0L && System.currentTimeMillis() < queryUntilMs) return;
        queryUntilMs = 0L;

        // 3) 远程服务器：如果装了 Carpet，会把 TPS/MSPT 明文写进 Tab footer
        if (readCarpetFooter()) return;

        // 4) 兜底：用 gameTime 推进速度估算
        msptExact = false;
        long now = System.nanoTime();
        long gt = mc.level.getGameTime();
        if (lastNs == 0L) {
            lastNs = now;
            lastGt = gt;
            return;
        }
        double dt = (now - lastNs) / 1.0e9;
        if (dt < 0.5) return;

        double dg = gt - lastGt;
        double inst = dg / dt;
        if (inst < 0) inst = 0;
        // ★ 不夹 20：服务器可能用 /tick rate 加速（实测有 200 TPS 的服），
        //   夹住会让 TPS 永远显示 20、MSPT 反推成 50 —— 之前就是这么错的。
        if (inst > 4000.0) inst = 4000.0;  // 只防异常值

        tps = tps * 0.6 + inst * 0.4;      // 平滑，避免数字乱跳
        lastNs = now;
        lastGt = gt;
    }

    // ------------------------------------------------------------------
    // 绘制
    // ------------------------------------------------------------------

    // ------------------------------------------------------------------
    // 分段文本缓存
    //
    // 这些字每秒最多变一两次（TPS/MSPT/延迟都是每秒采样），原来却每帧
    // 重新拼 5~6 个字符串 + 每段量一次宽（中文逐字形），纯浪费。
    // 现在每 6 帧重建一次（10Hz），肉眼看不出差别。
    // ------------------------------------------------------------------
    private static final int SEG_REBUILD_FRAMES = 6;

    private final List<String> segText = new ArrayList<>(5);
    private final List<Integer> segCol = new ArrayList<>(5);
    private final List<Integer> segW = new ArrayList<>(5);
    private int segTick = Integer.MIN_VALUE;

    @EventHandler
    private void onRender2D(Render2DEvent event) {
        if (!isActive()) return;
        if (mc.font == null || mc.player == null) return;
        if (!mc.options.keyPlayerList.isDown()) return;   // 只在 Tab 列表显示时画

        if (--this.segTick <= 0 || this.segText.isEmpty()) {
            this.segTick = SEG_REBUILD_FRAMES;
            rebuildSegments();
        }
        if (this.segText.isEmpty()) return;

        double s = scale.get();
        int guiW = event.graphics.guiWidth();
        // ★ 段间间距改成像素（原来是字符串 "  |  "，两侧各两个空格 = 各 8px，太散）
        int gap = Math.max(0, this.sepGap.get());
        int barW = TextWidthCache.of(mc.font, SEP);

        int totalW = 0;
        for (int i = 0; i < this.segText.size(); i++) {
            if (i > 0) totalW += gap * 2 + barW;
            totalW += this.segW.get(i);
        }
        totalW = (int) Math.round(totalW * s);

        int px = posX.get();
        int x = (px < 0) ? Math.max(0, (guiW - totalW) / 2) : px;
        int y = posY.get();
        int gapPx = (int) Math.round(gap * s);

        for (int i = 0; i < this.segText.size(); i++) {
            if (i > 0) {
                x += gapPx;
                x = drawSeg(event, SEP, barW, x, y, GRAY, s);
                x += gapPx;
            }
            x = drawSeg(event, this.segText.get(i), this.segW.get(i), x, y,
                this.segCol.get(i), s);
        }
    }

    /** 重建分段文本（低频：10Hz）。数值采集全部在这，绘制路径只读缓存 */
    private void rebuildSegments() {
        this.segText.clear();
        this.segCol.clear();
        this.segW.clear();

        int base = this.color.get().getPacked();
        // 阈值：有服务端目标速率就按它的 95% / 105% 算，否则用手动设置
        double tpsTh = (serverTargetTps > 0.1f) ? serverTargetTps * 0.95 : tpsLimit.get();
        double msptTh = (serverTargetTps > 0.1f) ? (1000.0 / serverTargetTps) * 1.05 : msptLimit.get();

        if (showTps.get()) {
            addSeg("TPS " + fmt(tps), tps < tpsTh - 0.05 ? RED : base);
        }
        if (showMspt.get()) {
            double mspt;
            String mark;
            if (msptExact && serverMspt > 0) {
                mspt = serverMspt;
                mark = "";
            } else {
                mspt = tps > 0.05 ? 1000.0 / tps : 0.0;
                mark = "~";
            }
            addSeg("MSPT " + mark + fmt2(mspt), mspt > msptTh ? RED : base);
        }
        if (showPing.get()) {
            addSeg("延迟 " + ping() + "ms", base);
        }
        if (showHealth.get() && mc.player != null) {
            float hp = mc.player.getHealth();
            addSeg("血量 " + fmt(hp), hp < 6.0f ? RED : base);
        }
        if (showMobCaps.get()) {
            String caps = mobCapsText();
            if (caps != null) {
                // ★ 不要再加 "怪 " 前缀：mobCapsText() 返回的串本身已经是
                //   「怪 0/70 动物 …」（见 appendCap），以前又拼一次 → 显示成「怪怪」。
                addSeg(caps, base);
            }
        }
    }

    private void addSeg(String text, int color) {
        this.segText.add(text);
        this.segCol.add(color);
        this.segW.add(mc.font.width(text));
    }

    /**
     * 画一段。
     *
     * <p>{@code w} 是**未缩放**的宽度，由调用方从缓存里给 —— 原来这里每帧每段
     * 都要 {@code mc.font.width(str)} 走一遍字形，现在一段一次都不用。
     * 文本走 {@link HudText} 的序列缓存，省掉每次 bidi 转换。
     */
    private int drawSeg(Render2DEvent event, String str, int w, int x, int y, int argb, double s) {
        FormattedCharSequence seq = HudText.of(str);
        if (s == 1.0) {
            event.graphics.text(mc.font, seq, x, y, argb);
        } else {
            var pose = event.graphics.pose();
            pose.pushMatrix();
            pose.translate((float) x, (float) y);
            pose.scale((float) s, (float) s);
            event.graphics.text(mc.font, seq, 0, 0, argb);
            pose.popMatrix();
        }
        return x + (int) Math.round(w * s);
    }

    // ------------------------------------------------------------------
    // 数据
    // ------------------------------------------------------------------

    /**
     * 单人/局域网主机时从 IntegratedServer 读真实的每 tick 毫秒数，成功返回 true。
     *
     * <p>来源：{@code MinecraftServer.smoothedTickTimeMillis}（原版已做 EMA 平滑），
     * 兜底 {@code tickTimesNanos}（100 tick 环形数组）。这就是 MiniHUD 在
     * 「集成服务器」情况下的取法 —— 比 1000/TPS 反推准。
     */
    private boolean readServerMspt() {
        try {
            MinecraftServer srv = mc.getSingleplayerServer();
            if (srv == null) return false;

            ensureSpanProbe();
            double mspt = -1;

            if (fSmoothedMs != null) {
                float v = fSmoothedMs.getFloat(srv);
                if (v > 0.0f) mspt = v;
            }
            if (mspt < 0 && fTickTimes != null) {
                long[] arr = (long[]) fTickTimes.get(srv);
                long sum = 0L;
                int n = 0;
                for (long t : arr) {
                    if (t > 0L) { sum += t; n++; }
                }
                if (n > 0) mspt = (sum / (double) n) / 1.0e6;
            }

            if (mspt <= 0) return false;

            serverMspt = mspt;
            tps = 1000.0 / mspt;      // 不封顶：加速服可能是 100+ TPS
            msptExact = true;
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    /**
     * 解析 Carpet 放在 Tab footer 里的 {@code TPS: 20.0 / MSPT: 1.23}。
     *
     * <p>这是纯客户端唯一能拿到「服务端真实 TPS/MSPT」的途径（MiniHUD 的第 3 优先级来源）：
     * Carpet 会把这些数字当普通文本塞进玩家列表底部，客户端读 {@code PlayerTabOverlay.footer}
     * 就能拿到，不需要任何协议支持。没装 Carpet 的服务器返回 false。
     */
    private boolean readCarpetFooter() {
        try {
            // 文本由 ForceTabMixin 在渲染 Tab 列表时抓进 TabRef（Hud.tabList 只能从 mixin 侧拿）
            String text = TabRef.footerText;
            if (text == null || text.isEmpty()) return false;

            java.util.regex.Matcher mt = P_TPS.matcher(text);
            java.util.regex.Matcher mm = P_MSPT.matcher(text);
            boolean hasTps = mt.find();
            boolean hasMspt = mm.find();
            if (!hasTps && !hasMspt) return false;

            if (hasTps) tps = Math.max(0.0, parseNum(mt.group(1), 20.0));
            if (hasMspt) {
                serverMspt = parseNum(mm.group(1), 50.0);
                msptExact = true;          // Carpet 给的是服务端真实值
            } else {
                serverMspt = 1000.0 / Math.max(0.05, tps);
                msptExact = false;
            }
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static double parseNum(String s, double fallback) {
        try {
            return Double.parseDouble(s.replace(',', '.'));
        } catch (Throwable ignored) {
            return fallback;
        }
    }

    private static void ensureSpanProbe() {
        if (spanProbed) return;
        spanProbed = true;
        try {
            Class<?> c = MinecraftServer.class;
            fTickTimes = c.getDeclaredField("tickTimesNanos");
            fTickTimes.setAccessible(true);
            fSmoothedMs = c.getDeclaredField("smoothedTickTimeMillis");
            fSmoothedMs.setAccessible(true);
        } catch (Throwable ignored) {
            fTickTimes = null;
            fSmoothedMs = null;
        }
    }

    /**
     * 主世界的「已刷怪数 / 刷怪上限」。
     *
     * <p>数据来自服务端 {@code ServerChunkCache.getLastSpawnState()}，
     * 上限公式和原版 {@code NaturalSpawner.canSpawnForCategoryGlobal} 一致：
     * {@code maxInstancesPerChunk * spawnableChunkCount / 289}（289 = 17x17 刷怪区块）。
     *
     * <p>只有单人 / 局域网主机拿得到（服务端在本进程），远程服务器返回 null。
     */
    private String mobCapsText() {
        try {
            MinecraftServer srv = mc.getSingleplayerServer();
            if (srv == null) return null;
            ServerLevel level = srv.overworld();
            if (level == null) return null;

            ServerChunkCache chunkCache = level.getChunkSource();
            NaturalSpawner.SpawnState spawnState = chunkCache.getLastSpawnState();
            if (spawnState == null) return null;

            int chunks = spawnState.getSpawnableChunkCount();
            StringBuilder sb = new StringBuilder();
            appendCap(sb, "怪", spawnState, chunks, MobCategory.MONSTER);
            appendCap(sb, "动物", spawnState, chunks, MobCategory.CREATURE);
            appendCap(sb, "鱼", spawnState, chunks, MobCategory.WATER_CREATURE);
            appendCap(sb, "水生", spawnState, chunks, MobCategory.WATER_AMBIENT);
            return sb.toString();
        } catch (Throwable ignored) {
            return null;
        }
    }

    /** 追加一类：「名字 已刷/上限」；上限公式同原版 canSpawnForCategoryGlobal */
    private static void appendCap(StringBuilder sb, String name,
                                  NaturalSpawner.SpawnState st, int chunks, MobCategory cat) {
        int have = st.getMobCategoryCounts().getInt(cat);
        int cap = cat.getMaxInstancesPerChunk() * chunks / 289;
        // ★ 各类之间原来用两个空格，太散；改成一个
        if (sb.length() > 0) sb.append(' ');
        sb.append(name).append(' ').append(have).append('/').append(cap);
    }

    /**
     * 解析 {@code /tick query} 的聊天返回，拿服务端真实 MSPT。
     *
     * <p>客户端拿不到服务端 tick 耗时，但这条命令的返回是普通聊天文本，能读到。
     * 命中后缓存 2 分钟（这期间 Tab 上不带 ~），过期自动回到估算。
     */
    @EventHandler
    private void onChat(ReceiveMessageEvent event) {
        if (!isActive()) return;
        try {
            String s = event.getMessage().getString();
            if (s == null || s.isEmpty()) return;
            if (!s.contains("毫秒") && !s.contains("刻每秒")
                && !s.contains("Average time per tick") && !s.contains("Target tick rate")) {
                return;
            }

            double ms = -1;
            java.util.regex.Matcher m1 = P_Q_MS_CN.matcher(s);
            if (m1.find()) ms = parseNum(m1.group(1), -1);
            if (ms < 0) {
                java.util.regex.Matcher m2 = P_Q_MS_EN.matcher(s);
                if (m2.find()) ms = parseNum(m2.group(1), -1);
            }

            if (ms <= 0) return;      // 目标速率那行不单独处理，等「平均时间」那行

            serverMspt = ms;
            tps = 1000.0 / ms;
            msptExact = true;
            queryUntilMs = System.currentTimeMillis() + 120_000L;

            // 顺手把「目标速率」那行也抓一下（同一批消息里的另一条）
            java.util.regex.Matcher mr = P_Q_RATE_CN.matcher(s);
            if (mr.find()) serverTargetTps = (float) parseNum(mr.group(1), 20);
            else {
                java.util.regex.Matcher mr2 = P_Q_RATE_EN.matcher(s);
                if (mr2.find()) serverTargetTps = (float) parseNum(mr2.group(1), 20);
            }
        } catch (Throwable ignored) {
        }
    }

    /**
     * 服务端改 tick 速率（/tick rate）时会下发 {@code ClientboundTickingStatePacket}，
     * 里面有目标 tickRate。拿到后标红阈值自动跟着走 —— 200 TPS 的服不能用 20 判断。
     */
    @EventHandler
    private void onPacket(PacketEvent.Receive event) {
        try {
            if (event.packet instanceof ClientboundTickingStatePacket p) {
                serverTargetTps = p.tickRate();
            }
        } catch (Throwable ignored) {
        }
    }

    private int ping() {
        try {
            if (mc.getConnection() == null || mc.player == null) return -1;
            PlayerInfo info = mc.getConnection().getPlayerInfo(mc.player.getUUID());
            return info == null ? -1 : info.getLatency();
        } catch (Throwable ignored) {
            return -1;
        }
    }

    private static String fmt(double v) {
        return String.format(Locale.ROOT, "%.1f", v);
    }

    private static String fmt2(double v) {
        return String.format(Locale.ROOT, "%.2f", v);
    }
}
