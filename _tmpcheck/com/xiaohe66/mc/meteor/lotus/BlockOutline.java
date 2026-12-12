/*
 * sanr：方块轮廓
 */
package com.xiaohe66.mc.meteor.lotus;

import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.settings.BlockPosSetting;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.DoubleSetting;
import meteordevelopment.meteorclient.settings.ColorSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.meteorclient.utils.render.color.RainbowColor;
import meteordevelopment.meteorclient.utils.world.Dir;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * 「方块轮廓」模块 —— 自定义准星指向方块的轮廓颜色与粗细。
 *
 * <h2>做法：接管原版轮廓，自己画</h2>
 * 26.2 的原版轮廓由 {@code LevelRenderer.submitBlockOutline} 提交，
 * 颜色是<b>硬编码常量</b>（普通 {@code 0xFF57FFE1} / 高对比度 {@code 0xFF000000}），
 * 大小也不可调。所以本模块：
 * <ol>
 *   <li>{@code mixin/BlockOutlineMixin} 在模块激活时<b>取消</b>原版轮廓；</li>
 *   <li>这里用 {@link Render3DEvent} 自己画一个 —— 颜色与粗细完全可控。</li>
 * </ol>
 * 这样不会出现「原版 1px + 自定义」两条轮廓重叠的问题。
 *
 * <h2>★ 关于「粗细」的实现方式</h2>
 * <b>Vulkan 后端不支持真正的线宽</b> —— 实测
 * {@code com.mojang.blaze3d.vulkan.VulkanRenderPipeline} 把
 * {@code VkPipelineRasterizationStateCreateInfo.lineWidth} <b>硬编码为 1.0</b>，
 * 所以即使 MC 自己往 {@code submitHitOutline} 传了 7.0f（高对比度模式），
 * 在 Vulkan 上也画不出粗线。
 *
 * <p>因此这里用<b>多层略微外扩的线框叠加</b>来模拟粗细：
 * 每多一层就向外扩一点，视觉上就是一条更粗的轮廓。
 * 层数越大越粗（可到 12 层），代价是绘制调用数线性增加。
 */
public class BlockOutline extends Module {

    /** 供 mixin 读取的静态引用。 */
    private static BlockOutline INSTANCE;

    public static BlockOutline get() {
        return INSTANCE;
    }

    public final SettingGroup sgMain;
    public final SettingGroup sgArea;

    /** 轮廓颜色 */
    public final Setting<SettingColor> lineColor = new ColorSetting.Builder()
        .name("轮廓颜色")
        .description("准星指向方块的轮廓颜色（含透明度）。")
        .defaultValue(new SettingColor(120, 230, 255, 255))
        .build();

    /** 粗细（叠加层数） */
    public final Setting<Integer> thickness = new IntSetting.Builder()
        .name("粗细")
        .description("轮廓的粗细。Vulkan 不支持真线宽，这里是多层外扩叠加 —— "
            + "数值越大越粗，1 = 最细（单层）。")
        .defaultValue(3)
        .range(1, 16)
        .sliderRange(1, 10)
        .build();

    /** ★ 彩虹模式：轮廓颜色随时间循环变化 */
    public final Setting<Boolean> rainbow = new BoolSetting.Builder()
        .name("彩虹模式")
        .description("轮廓颜色绕色轮循环变化。开启后忽略上面的固定颜色。")
        .defaultValue(false)
        .build();

    /** 彩虹速度：每秒绕色轮转过的比例 */
    public final Setting<Double> rainbowSpeed = new DoubleSetting.Builder()
        .name("彩虹速度")
        .description("每秒绕色轮转过的比例。0.3 ≈ 3.3 秒一圈，数值越大变色越快。")
        .defaultValue(0.3)
        .range(0.05, 3.0)
        .sliderRange(0.05, 1.0)
        .visible(rainbow::get)
        .build();

    // ---------------------------------------------------------- 区域变色

    /** ★ 区域变色：指定坐标范围内用另一种颜色 */
    public final Setting<Boolean> areaMode = new BoolSetting.Builder()
        .name("区域变色")
        .description("指定一个坐标范围，范围内的方块轮廓改用下面的颜色。")
        .defaultValue(false)
        .build();

    /** 区域内的颜色 */
    public final Setting<SettingColor> areaColor = new ColorSetting.Builder()
        .name("区域内颜色")
        .description("落在指定范围内的方块，轮廓用这个颜色。")
        .defaultValue(new SettingColor(255, 80, 80, 255))
        .visible(areaMode::get)
        .build();

    /** 区域的两个角 */
    public final Setting<BlockPos> areaFrom = new BlockPosSetting.Builder()
        .name("区域起点")
        .description("范围的一个角（任意一个角都可以）。")
        .defaultValue(new BlockPos(0, 0, 0))
        .visible(areaMode::get)
        .build();

    public final Setting<BlockPos> areaTo = new BlockPosSetting.Builder()
        .name("区域终点")
        .description("范围的另一个角。不必大于起点 —— 会自动取两端的 min/max。")
        .defaultValue(new BlockPos(0, 0, 0))
        .visible(areaMode::get)
        .build();

    /** 快捷按钮：把区域角设成当前位置 */
    public final Setting<Boolean> areaFromHere = new ButtonSetting(
        "起点设为当前位置", "把「区域起点」设成你当前站的位置。",
        "设为当前位置", () -> {
            if (mc.player != null) areaFrom.set(mc.player.blockPosition());
        });

    public final Setting<Boolean> areaToHere = new ButtonSetting(
        "终点设为当前位置", "把「区域终点」设成你当前站的位置。",
        "设为当前位置", () -> {
            if (mc.player != null) areaTo.set(mc.player.blockPosition());
        });

    /** 彩虹色实例 —— 复用同一个对象，避免每帧 new 造成 GC 压力。 */
    private final RainbowColor rainbowColor = new RainbowColor();

    /** 上一帧的时间戳（算帧间 delta，让变色速度与帧率无关）。 */
    private long lastRainbowMs = 0L;

    /** 诊断日志节流用 */
    private long lastDebugMs = 0L;


    public BlockOutline() {
        super(Sanr.SANR, "方块轮廓", "自定义准星指向方块的轮廓颜色与粗细。");

        INSTANCE = this;

        sgMain = this.settings.getDefaultGroup();
        sgMain.add((Setting) lineColor);
        sgMain.add((Setting) thickness);
        sgMain.add((Setting) rainbow);
        sgMain.add((Setting) rainbowSpeed);

        sgArea = this.settings.createGroup("区域变色");
        sgArea.add((Setting) areaMode);
        sgArea.add((Setting) areaColor);
        sgArea.add((Setting) areaFrom);
        sgArea.add((Setting) areaTo);
        sgArea.add((Setting) areaFromHere);
        sgArea.add((Setting) areaToHere);
    }

    @EventHandler
    private void onRender(Render3DEvent event) {
        if (mc.hitResult == null) return;
        if (mc.hitResult.getType() == HitResult.Type.MISS) return;
        if (!(mc.hitResult instanceof BlockHitResult bhr)) return;
        if (mc.level == null) return;

        BlockPos pos = bhr.getBlockPos();
        BlockState state = mc.level.getBlockState(pos);
        VoxelShape shape = state.getShape(mc.level, pos);
        if (shape.isEmpty()) return;                 // 空气/无碰撞箱的方块不画

        AABB box = shape.bounds();

        // ---- 选颜色：区域 > 彩虹 > 固定颜色 ----

        // 区域判断：是否落在指定坐标范围内
        boolean inArea = false;
        if (this.areaMode.get()) {
            BlockPos a = this.areaFrom.get();
            BlockPos b = this.areaTo.get();
            int minX = Math.min(a.getX(), b.getX());
            int minY = Math.min(a.getY(), b.getY());
            int minZ = Math.min(a.getZ(), b.getZ());
            int maxX = Math.max(a.getX(), b.getX());
            int maxY = Math.max(a.getY(), b.getY());
            int maxZ = Math.max(a.getZ(), b.getZ());
            inArea = pos.getX() >= minX && pos.getX() <= maxX
                  && pos.getY() >= minY && pos.getY() <= maxY
                  && pos.getZ() >= minZ && pos.getZ() <= maxZ;
        }

        Color color;
        if (inArea) {
            color = this.areaColor.get();
        }
        else if (this.rainbow.get()) {
            long now = System.currentTimeMillis();
            if (this.lastRainbowMs == 0L) this.lastRainbowMs = now;
            double dt = (now - this.lastRainbowMs) / 1000.0;
            this.lastRainbowMs = now;
            if (dt < 0.0) dt = 0.0;
            if (dt > 0.5) dt = 0.5;          // 卡顿时别跳色

            this.rainbowColor.a = 255;
            this.rainbowColor.setSpeed(this.rainbowSpeed.get());
            // ★ 一帧只推进一次 —— 下面画多层用的是同一个颜色，
            //   否则每层都 getNext 会让变色速度随粗细翻倍。
            this.rainbowColor.getNext(dt);
            color = this.rainbowColor;
        }
        else {
            color = this.lineColor.get();
        }

        int layers = Math.max(1, this.thickness.get());

        // 绝对世界坐标（Meteor 的 renderer 内部处理相机偏移）
        double x1 = pos.getX() + box.minX;
        double y1 = pos.getY() + box.minY;
        double z1 = pos.getZ() + box.minZ;
        double x2 = pos.getX() + box.maxX;
        double y2 = pos.getY() + box.maxY;
        double z2 = pos.getZ() + box.maxZ;

        // ---- 自己画 12 条边 ----
        //
        // ★ 为什么不用 Meteor 的 boxLines：它的 excludeDir 只作用于
        //   【后 12 条】线，前 12 条无条件画（反编译确认：
        //   ensureCapacity(8, 24)，24 次 line 调用，前后两组顶点索引完全相同）。
        //   两者叠加出来的结果不可预测 —— 实测出现「只剩 3 条线、外轮廓全丢」。
        //   这里改成自己画：12 条边 + 自己判定可见性，行为完全可预测。

        // 8 个顶点（v0..v7）：索引的 bit0=X、bit1=Y、bit2=Z，0=min、1=max
        final double[] vx = { x1, x2, x1, x2, x1, x2, x1, x2 };
        final double[] vy = { y1, y1, y2, y2, y1, y1, y2, y2 };
        final double[] vz = { z1, z1, z1, z1, z2, z2, z2, z2 };

        // 每个顶点朝「外」的方向符号 —— 用于多层外扩
        final double[] sx = { -1, +1, -1, +1, -1, +1, -1, +1 };
        final double[] sy = { -1, -1, +1, +1, -1, -1, +1, +1 };
        final double[] sz = { -1, -1, -1, -1, +1, +1, +1, +1 };

        // 12 条边（顶点索引对）
        final int[][] EDGES = {
            {0, 1}, {2, 3}, {4, 5}, {6, 7},   // 沿 X 轴的四条
            {0, 2}, {1, 3}, {4, 6}, {5, 7},   // 沿 Y 轴的四条
            {0, 4}, {1, 5}, {2, 6}, {3, 7},   // 沿 Z 轴的四条
        };

        // 诊断探针：每 3 秒报一次实际绘制情况
        int drawnEdges = 0;
        long nowMs = System.currentTimeMillis();
        boolean wantDebug = (nowMs - this.lastDebugMs) > 3000L;
        if (wantDebug) this.lastDebugMs = nowMs;

        // ★ 多层外扩叠加 —— 第 0 层是原始大小，之后每层向外扩一点。
        //
        //   间距从 0.01 缩到 0.0028：0.01 格在正常视距下约合 2 像素，
        //   两层之间会**明显看出是两条分开的线**（用户实测反馈）。
        //   0.0028 格约合 0.5 像素 —— 层与层互相咬合，视觉上合并成一条
        //   更粗的线；层数越多越粗，直到 10 层约 0.028 格（≈5 像素）。
        //
        //   ⚠️ 这终究是「轮廓向外膨胀」而非真正的线宽（Vulkan 不支持），
        //   贴脸极近距离仍可能看出层与层之间的缝。
        final double step = 0.0028;
        for (int i = 0; i < layers; i++) {
            double d = i * step;
            for (int e = 0; e < 12; e++) {
                drawnEdges++;
                int a = EDGES[e][0];
                int b = EDGES[e][1];
                // ★ 用 depthRenderer 而不是 renderer ——
                //   反编译 GameRendererMixin 确认：
                //     renderer      -> MeteorRenderPipelines.WORLD_COLORED_LINES
                //     depthRenderer -> MeteorRenderPipelines.WORLD_COLORED_LINES_DEPTH
                //   后者带深度测试，绘制会被方块遮挡（和原版轮廓一样）；
                //   前者会穿透显示，隔着墙也能看到轮廓。
                event.depthRenderer.line(
                    vx[a] + sx[a] * d, vy[a] + sy[a] * d, vz[a] + sz[a] * d,
                    vx[b] + sx[b] * d, vy[b] + sy[b] * d, vz[b] + sz[b] * d,
                    color);
            }
        }

        if (wantDebug) {
            System.out.println("[sanr 轮廓] 层数=" + layers
                + " 每层边数=" + (layers > 0 ? drawnEdges / layers : 0));
        }
    }
}