/*
 * 26.2 新增：显示区块边界
 */
package com.xiaohe66.mc.meteor.lotus;

import meteordevelopment.meteorclient.events.render.Render2DEvent;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.ColorSetting;
import meteordevelopment.meteorclient.settings.EnumSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.StringListSetting;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.ArrayList;
import java.util.List;

/**
 * 「显示区块边界」模块
 *
 * <p>画出区块网格（每 16 格一条线），方便对齐建筑。
 *
 * <p><b>贴合地形</b>：网格跟着地形起伏。为了不糊成一团，采样间隔由「贴地精度」控制，
 * 默认 16 —— 即每条区块边线只是一条直线，台阶只出现在区块转角处。
 *
 * <p><b>显示范围</b>：跟随玩家（半径）/ 固定区域（区块矩形）/ 指定区块（逐条列出）。
 */
public class ChunkBorders extends Module {

    /** 显示范围怎么定 */
    public enum Mode {
        FOLLOW("跟随玩家"),
        AREA("固定区域"),
        LIST("指定区块");

        private final String label;

        Mode(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return this.label;
        }
    }

    public final SettingGroup sgMain;
    public final SettingGroup sgArea;
    public final SettingGroup sgInfo;

    // ---------------------------------------------------------------- 范围

    public final Setting<Mode> mode = new EnumSetting.Builder<Mode>()
        .name("显示范围")
        .description("跟随玩家：以你为中心；固定区域：指定区块矩形；指定区块：逐条列出。")
        .defaultValue(Mode.FOLLOW)
        .build();

    public final Setting<Integer> radius = new IntSetting.Builder()
        .name("半径")
        .description("「跟随玩家」模式下，以你为中心显示多少个区块。")
        .defaultValue(4)
        .min(1)
        .max(16)
        .visible(() -> this.mode.get() == Mode.FOLLOW)
        .build();

    public final Setting<Integer> areaX1 = new IntSetting.Builder()
        .name("区域X1")
        .description("区域起始区块 X（含）。")
        .defaultValue(0)
        .visible(() -> this.mode.get() == Mode.AREA)
        .build();

    public final Setting<Integer> areaZ1 = new IntSetting.Builder()
        .name("区域Z1")
        .description("区域起始区块 Z（含）。")
        .defaultValue(0)
        .visible(() -> this.mode.get() == Mode.AREA)
        .build();

    public final Setting<Integer> areaX2 = new IntSetting.Builder()
        .name("区域X2")
        .description("区域结束区块 X（含）。")
        .defaultValue(3)
        .visible(() -> this.mode.get() == Mode.AREA)
        .build();

    public final Setting<Integer> areaZ2 = new IntSetting.Builder()
        .name("区域Z2")
        .description("区域结束区块 Z（含）。")
        .defaultValue(3)
        .visible(() -> this.mode.get() == Mode.AREA)
        .build();

    public final Setting<List<String>> chunkList = new StringListSetting.Builder()
        .name("区块列表")
        .description("每行一个区块，格式 x,z（区块坐标）。也支持 x1,z1:x2,z2 表示一片区域。")
        .defaultValue("0,0")
        .visible(() -> this.mode.get() == Mode.LIST)
        .build();

    // ---------------------------------------------------------------- 高度

    public final Setting<Boolean> followTerrain = new BoolSetting.Builder()
        .name("贴合地形")
        .description("网格跟着地形起伏，贴着地面画。关闭则在固定高度画平网格。")
        .defaultValue(true)
        .build();

    public final Setting<Integer> heightOffset = new IntSetting.Builder()
        .name("高度偏移")
        .description("在基准高度上加减多少格。想高 1 格就填 1。")
        .defaultValue(0)
        .min(-64)
        .max(64)
        .build();

    public final Setting<Integer> terrainStep = new IntSetting.Builder()
        .name("贴地精度")
        .description("每隔几格采样一次地形高度。16 = 每条区块边线只画一条直线（最干净）；数值越小越贴合地形细节，但线会变碎。")
        .defaultValue(16)
        .min(1)
        .max(16)
        .visible(this.followTerrain::get)
        .build();

    public final Setting<Boolean> lockY = new BoolSetting.Builder()
        .name("锁定高度")
        .description("关闭「贴合地形」时，网格固定在这个高度上，不跟着玩家上下移动。")
        .defaultValue(true)
        .visible(() -> !this.followTerrain.get())
        .build();

    public final Setting<Integer> fixedY = new IntSetting.Builder()
        .name("高度(Y)")
        .description("固定高度模式下，网格画在这个 Y 上。")
        .defaultValue(63)
        .min(-64)
        .max(320)
        .visible(() -> !this.followTerrain.get() && this.lockY.get())
        .build();

    // ---------------------------------------------------------------- 外观

    public final Setting<SettingColor> lineColor = new ColorSetting.Builder()
        .name("线颜色")
        .description("网格线的颜色。")
        .defaultValue(new SettingColor(255, 255, 255, 120))
        .build();

    /** 只画视野内的（背后的线不画） */
    public final Setting<Boolean> cull = new BoolSetting.Builder()
        .name("只显示可见")
        .description("视野外的线不画（背后/超出渲染距离），省性能。")
        .defaultValue(true)
        .build();

    /** 被方块挡住时不画（每帧限制射线数量） */
    public final Setting<Boolean> occlude = new BoolSetting.Builder()
        .name("被方块遮挡时不显示")
        .description("从眼睛往线条打射线，被方块挡住就不画。会多一点 CPU 开销。")
        .defaultValue(false)
        .build();

    /** 线宽（1~4，靠叠加平行线） */
    public final Setting<Integer> lineWidth = new IntSetting.Builder()
        .name("线宽")
        .description("网格线粗细，1 = 细线。")
        .defaultValue(1)
        .min(1)
        .max(4)
        .build();

    public final Setting<Boolean> every1 = new BoolSetting.Builder()
        .name("每格细线")
        .description("把网格细化到每 1 格。线会非常多，一般不要开。")
        .defaultValue(false)
        .build();

    public final Setting<Boolean> showInfo = new BoolSetting.Builder()
        .name("显示距离")
        .description("显示区块坐标、距边界距离与当前绘制参数。")
        .defaultValue(true)
        .build();

    public final Setting<Integer> infoX = new IntSetting.Builder()
        .name("信息X偏移")
        .description("信息框距离屏幕左边的像素。和别的 HUD 重叠时往右挪。")
        .defaultValue(4)
        .min(0)
        .max(2000)
        .visible(this.showInfo::get)
        .build();

    public final Setting<Integer> infoY = new IntSetting.Builder()
        .name("信息Y偏移")
        .description("信息框距离屏幕上边的像素。和别的 HUD 重叠时往下挪。")
        .defaultValue(4)
        .min(0)
        .max(2000)
        .visible(this.showInfo::get)
        .build();

    public ChunkBorders() {
        super(Sanr.SANR, "显示区块边界", "在指定范围画出区块网格，可贴合地形。");

        this.sgMain = this.settings.getDefaultGroup();
        this.sgArea = this.settings.getDefaultGroup();
        this.sgInfo = this.settings.getDefaultGroup();

        this.sgMain.add((Setting)this.mode);
        this.sgMain.add((Setting)this.radius);

        this.sgArea.add((Setting)this.areaX1);
        this.sgArea.add((Setting)this.areaZ1);
        this.sgArea.add((Setting)this.areaX2);
        this.sgArea.add((Setting)this.areaZ2);
        this.sgArea.add((Setting)this.chunkList);

        this.sgMain.add((Setting)this.followTerrain);
        this.sgMain.add((Setting)this.terrainStep);
        this.sgMain.add((Setting)this.heightOffset);
        this.sgMain.add((Setting)this.lockY);
        this.sgMain.add((Setting)this.fixedY);

        this.sgMain.add((Setting)this.lineColor);
        this.sgMain.add((Setting)this.every1);
        this.sgMain.add((Setting)this.cull);
        this.sgMain.add((Setting)this.occlude);
        this.sgMain.add((Setting)this.lineWidth);
        this.sgInfo.add((Setting)this.showInfo);
        this.sgInfo.add((Setting)this.infoX);
        this.sgInfo.add((Setting)this.infoY);
    }

    // ------------------------------------------------------------ 画线

    /** 每帧射线预算（避免几千条线每条都打射线） */
    private int rayBudget = 0;

    @EventHandler
    private void onRender3D(Render3DEvent event) {
        this.rayBudget = 240;
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null) return;

        int grid = this.every1.get() ? 1 : 16;
        Color c = this.lineColor.get();
        boolean terrain = this.followTerrain.get();
        int off = this.heightOffset.get();
        int tStep = Math.max(1, this.terrainStep.get());

        int flatY = (this.lockY.get() ? this.fixedY.get()
                     : (int)Math.floor(player.getY())) + off;

        int pcx = Math.floorDiv((int)Math.floor(player.getX()), 16);
        int pcz = Math.floorDiv((int)Math.floor(player.getZ()), 16);

        Mode m = this.mode.get();
        if (m == Mode.FOLLOW) {
            int r = this.radius.get();
            drawRegion(event, pcx - r, pcz - r, pcx + r, pcz + r,
                terrain, flatY, off, grid, tStep, c);
        }
        else if (m == Mode.AREA) {
            drawRegion(event,
                Math.min(this.areaX1.get(), this.areaX2.get()),
                Math.min(this.areaZ1.get(), this.areaZ2.get()),
                Math.max(this.areaX1.get(), this.areaX2.get()),
                Math.max(this.areaZ1.get(), this.areaZ2.get()),
                terrain, flatY, off, grid, tStep, c);
        }
        else {
            for (int[] b : parseList()) {
                drawRegion(event, b[0], b[1], b[2], b[3],
                    terrain, flatY, off, grid, tStep, c);
            }
        }
    }

    /** 画一片区块区域（区块坐标，含两端） */
    private void drawRegion(Render3DEvent event, int cx1, int cz1, int cx2, int cz2,
                            boolean terrain, int flatY, int off,
                            int grid, int tStep, Color c) {
        double wx1 = cx1 * 16.0;
        double wz1 = cz1 * 16.0;
        double wx2 = (cx2 + 1) * 16.0;
        double wz2 = (cz2 + 1) * 16.0;

        // 沿 X 方向排布的线（每条沿 Z 拉通）
        for (double x = wx1; x <= wx2; x += grid) {
            seg(event, x, wz1, x, wz2, terrain, flatY, off, tStep, c);
        }
        // 沿 Z 方向排布的线
        for (double z = wz1; z <= wz2; z += grid) {
            seg(event, wx1, z, wx2, z, terrain, flatY, off, tStep, c);
        }
    }

    /**
     * 画一段网格线。
     *
     * <p>贴合地形时按「贴地精度」采样：两个采样点之间**只画水平段**，
     * 高度差用**竖线**补（阶梯状）。
     * 不能用斜线把两点直连 —— 爬坡时那样画出来是斜的，视觉上像「弯的」。
     */
    private void seg(Render3DEvent event, double x1, double z1, double x2, double z2,
                     boolean terrain, int flatY, int off, int tStep, Color c) {
        // 视野剔除：背后 / 超距不画
        if (this.cull.get() && mc.player != null) {
            double mx = (x1 + x2) * 0.5 - mc.player.getX();
            double mz = (z1 + z2) * 0.5 - mc.player.getZ();
            var look = mc.player.getLookAngle();
            if (mx * look.x + mz * look.z < 0) return;
            double maxD = Math.max(64, mc.options.renderDistance().get() * 16.0);
            if (mx * mx + mz * mz > maxD * maxD) return;
        }

        // 被方块挡住的线段不画（射线检测，带每帧预算）
        if (this.occlude.get() && mc.player != null && mc.level != null && this.rayBudget > 0) {
            double mx = (x1 + x2) * 0.5;
            double mz = (z1 + z2) * 0.5;
            double my = terrain ? heightAt(mx, mz, flatY, off) + 0.2 : flatY + 0.05;
            var eye = mc.player.getEyePosition();
            if (eye.distanceToSqr(mx, my, mz) > 36) {          // 近处不用测
                this.rayBudget--;
                var hit = mc.level.clip(new net.minecraft.world.level.ClipContext(
                    eye, new net.minecraft.world.phys.Vec3(mx, my, mz),
                    net.minecraft.world.level.ClipContext.Block.COLLIDER,
                    net.minecraft.world.level.ClipContext.Fluid.NONE, mc.player));
                if (hit.getType() != net.minecraft.world.phys.HitResult.Type.MISS) return;
            }
        }

        int lw = Math.max(1, this.lineWidth.get());
        // 线宽：沿「垂直于线条的水平方向」偏移，视觉上才看得出粗细
        double vx = x2 - x1, vz = z2 - z1;
        double vlen = Math.sqrt(vx * vx + vz * vz);
        double pox = 0, poz = 0;
        if (vlen > 1.0e-6) { pox = -vz / vlen; poz = vx / vlen; }
        if (!terrain) {
            for (int k = 0; k < lw; k++) {
                double o = (k - (lw - 1) * 0.5) * 0.18;
                event.renderer.line(x1 + pox * o, flatY, z1 + poz * o,
                                    x2 + pox * o, flatY, z2 + poz * o, c);
            }
            return;
        }

        double dx = x2 - x1;
        double dz = z2 - z1;
        int raw = (int)Math.max(Math.abs(dx), Math.abs(dz));
        if (raw <= 0) {
            int y = heightAt(x1, z1, flatY, off);
            event.renderer.line(x1, y, z1, x2, y, z2, c);
            return;
        }

        int steps = Math.max(1, raw / tStep);
        double sx = dx / steps;
        double sz = dz / steps;

        double px = x1;
        double pz = z1;
        int ph = heightAt(px, pz, flatY, off);

        for (int i = 1; i <= steps; i++) {
            double nx = x1 + sx * i;
            double nz = z1 + sz * i;
            int nh = heightAt(nx, nz, flatY, off);

            // 水平段：保持当前高度
            event.renderer.line(px, ph, pz, nx, ph, nz, c);
            // 高度变了就补一段竖线
            if (nh != ph) {
                event.renderer.line(nx, ph, nz, nx, nh, nz, c);
            }

            px = nx;
            pz = nz;
            ph = nh;
        }
    }

    /** 取某个 XZ 处的网格高度 */
    private int heightAt(double x, double z, int flatY, int off) {
        try {
            // getHeight 返回「地面之上第一个空气方块」的 Y，线画在这里正好贴地
            return mc.level.getHeight(Heightmap.Types.WORLD_SURFACE,
                (int)Math.floor(x), (int)Math.floor(z)) + off;
        }
        catch (Throwable t) {
            return flatY;
        }
    }

    /** 解析「区块列表」，返回 [x1,z1,x2,z2]（区块坐标） */
    private List<int[]> parseList() {
        List<int[]> out = new ArrayList<>();
        List<String> lines = this.chunkList.get();
        if (lines == null) return out;

        for (String raw : lines) {
            if (raw == null) continue;
            String s = raw.trim();
            if (s.isEmpty() || s.startsWith("#")) continue;
            try {
                if (s.contains(":")) {
                    String[] halves = s.split(":");
                    int[] a = parseInt2(halves[0]);
                    int[] b = parseInt2(halves[1]);
                    if (a == null || b == null) continue;
                    out.add(new int[]{
                        Math.min(a[0], b[0]), Math.min(a[1], b[1]),
                        Math.max(a[0], b[0]), Math.max(a[1], b[1])});
                }
                else {
                    int[] a = parseInt2(s);
                    if (a == null) continue;
                    out.add(new int[]{a[0], a[1], a[0], a[1]});
                }
            }
            catch (Throwable ignored) {
            }
        }
        return out;
    }

    private int[] parseInt2(String s) {
        String[] p = s.trim().split("[,\\s]+");
        if (p.length < 2) return null;
        return new int[]{Integer.parseInt(p[0].trim()), Integer.parseInt(p[1].trim())};
    }

    // ------------------------------------------------------------ 距离提示

    /**
     * 信息文本的缓存。
     *
     * <p>原来每帧 4 次 {@code String.format} + 4 次 {@code font.width}（中文逐字形），
     * 实测光这块就十几微秒 —— 而它只是个坐标读数，20Hz 刷新肉眼都看不出差别。
     */
    private static final int INFO_REBUILD_FRAMES = 12;

    private final String[] infoLines = new String[4];
    private boolean infoDanger = false;
    private int infoW = 0;
    private int infoTick = Integer.MIN_VALUE;

    @EventHandler
    private void onRender2D(Render2DEvent event) {
        if (!this.showInfo.get()) return;
        LocalPlayer player = mc.player;
        if (player == null) return;

        if (--this.infoTick <= 0 || this.infoLines[0] == null) {
            this.infoTick = INFO_REBUILD_FRAMES;
            rebuildInfo(player);
        }

        int x = this.infoX.get();
        int y = this.infoY.get();
        int lineH = mc.font.lineHeight + 1;

        event.graphics.fill(x - 2, y - 2, x + this.infoW, y + lineH * 4, 0x90000000);

        event.graphics.text(mc.font, HudText.of(this.infoLines[0]), x, y, 0xFFFFFF);
        event.graphics.text(mc.font, HudText.of(this.infoLines[1]), x, y + lineH,
            this.infoDanger ? 0xFF55FF : 0xFFFF55);
        event.graphics.text(mc.font, HudText.of(this.infoLines[2]), x, y + lineH * 2, 0xAAAAAA);
        event.graphics.text(mc.font, HudText.of(this.infoLines[3]), x, y + lineH * 3,
            this.every1.get() ? 0xFF5555 : 0x88FF88);
    }

    private void rebuildInfo(LocalPlayer player) {
        double px = player.getX();
        double pz = player.getZ();

        int cx = Math.floorDiv((int) Math.floor(px), 16);
        int cz = Math.floorDiv((int) Math.floor(pz), 16);

        double lx = px - cx * 16.0;
        double lz = pz - cz * 16.0;

        double dxMin = Math.min(lx, 16.0 - lx);
        double dzMin = Math.min(lz, 16.0 - lz);
        double near = Math.min(dxMin, dzMin);

        String axis = dxMin <= dzMin ? "X" : "Z";
        double onAxis = dxMin <= dzMin ? lx : lz;
        String side = onAxis < 8.0 ? "西/北" : "东/南";

        this.infoLines[0] = String.format("[%s] 区块 (%d, %d)", this.mode.get(), cx, cz);
        this.infoLines[1] = String.format("距 %s 边界 %.2f 格 (%s)", axis, near, side);
        this.infoLines[2] = String.format("局部坐标 %.1f, %.1f", lx, lz);

        int grid = this.every1.get() ? 1 : 16;
        this.infoLines[3] = String.format("网格 %d 格%s | 贴地%s(%d) | %s%s",
            grid,
            this.every1.get() ? " ←细线已开" : "",
            this.followTerrain.get() ? "开" : "关",
            this.terrainStep.get(),
            this.mode.get(),
            this.mode.get() == Mode.FOLLOW ? " r=" + this.radius.get() : "");

        this.infoDanger = near < 2.0;
        int w = 0;
        for (String t : this.infoLines) w = Math.max(w, mc.font.width(t));
        this.infoW = w + 6;
    }
}
