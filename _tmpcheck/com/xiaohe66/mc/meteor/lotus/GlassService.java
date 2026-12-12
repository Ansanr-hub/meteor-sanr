/*
 * sanr：毛玻璃共享服务
 */
package com.xiaohe66.mc.meteor.lotus;

import com.mojang.blaze3d.GpuFormat;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.resource.GraphicsResourceAllocator;
import com.mojang.blaze3d.resource.ResourceDescriptor;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTextureView;
import meteordevelopment.meteorclient.systems.modules.Modules;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.resources.Identifier;

/**
 * 毛玻璃的共享服务 —— 「抓世界画面 → 模糊」这一段。
 *
 * <h2>为什么要抽成服务</h2>
 * 目前的使用者是 {@link ItemDisplay}（背包背景的真毛玻璃模式）。
 * 原有的测试模块 BlurGlassTest 已删除，职责并入这里。
 *
 * <h2>调用时序（非常重要）</h2>
 * <pre>
 *   ① mixin（{@code BlurCaptureMixin}）在 {@code GuiRenderer.render()} 之前
 *      → {@link #capture(RenderTarget)} ：复制 + 模糊，每帧一次
 *   ② 各模块在 {@code Render2DEvent} 里
 *      → {@link #blurredTexture()} ：取用（没准备好会返回 null）
 * </pre>
 * 抓取必须在这个时机 —— 那时主画面已定稿、还没被 GUI 占用。
 * 早了/晚了都会导致 GPU 资源状态冲突（实测会直接崩）。
 *
 * <h2>关键 API 说明</h2>
 * <ul>
 *   <li>复制用 {@code CommandEncoder.copyTextureToTexture} ——
 *       <b>纯 GPU 搬运</b>，不做 render pass 状态转换；
 *       参数顺序是 {@code (src, dst, mipLevel, dstX, dstY, srcX, srcY, w, h)}，
 *       从 Vulkan 实现的字节码反推得到。</li>
 *   <li>模糊复用原版 {@code minecraft:blur} 后处理，不用自己写 shader。
 *       <b>每帧只能调用一次</b> —— 见下面 capture() 里的说明。</li>
 * </ul>
 */
public final class GlassService {

    private GlassService() {
    }

    /** 抓下来的画面（先复制、再原地模糊） */
    private static TextureTarget target;
    private static int width = -1;
    private static int height = -1;

    /** 本帧是否已经准备好可用的模糊画面 */
    private static boolean ready = false;
    /** 连续失败次数（熔断用） */
    private static int failCount = 0;
    private static boolean broken = false;
    private static boolean loggedOnce = false;

    /**
     * 是否有模块需要这份模糊画面。
     *
     * <p>由本方法决定"要不要干活" —— 没有使用者时连复制都不做，
     * 避免白白吃掉每帧一次全屏复制的开销。
     */
    public static boolean isWanted() {
        try {
            if (Modules.get() == null) return false;

            ItemDisplay d = Modules.get().get(ItemDisplay.class);
            if (d != null && d.isActive() && d.isRealGlass()) return true;
        }
        catch (Throwable ignored) {
        }
        return false;
    }

    /**
     * 每帧一次：把主画面复制过来并模糊。
     *
     * <p>由 {@code BlurCaptureMixin} 在 {@code GuiRenderer.render()} 之前调用。
     *
     * @return 本帧是否产出了可用的模糊画面
     */
    public static boolean capture(RenderTarget main) {
        ready = false;
        if (broken || main == null) return false;
        if (!isWanted()) return false;

        try {
            int w = main.width;
            int h = main.height;
            if (w <= 0 || h <= 0) return false;

            if (target == null || width != w || height != h) {
                release();
                target = new TextureTarget("sanr_glass", w, h, false, GpuFormat.RGBA8_UNORM);
                width = w;
                height = h;
                System.out.println("[sanr 毛玻璃] 离屏 target " + w + "x" + h);
            }

            // ---- 1) 纯 GPU 复制：主画面 → 离屏 ----
            CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
            encoder.copyTextureToTexture(
                main.getColorTexture(),
                target.getColorTexture(),
                0,          // mipLevel
                0, 0,       // dstX, dstY
                0, 0,       // srcX, srcY
                w, h);      // width, height
            encoder.submit();

            // ---- 2) 模糊（原版 blur 后处理，就地处理离屏）----
            //
            // ★★ 每帧只能跑一次！
            //
            //   PostChain.process 内部走 framegraph + MappableRingBuffer（环形缓冲），
            //   每次调用都会轮转缓冲区并等待 GPU 栅栏。同一帧连续调用多次会撞上
            //   「正在提交的那一帧」→
            //       IllegalStateException: Cannot wait on a fence for the current submit
            //   （2026-10-15 19:35 实测崩溃 —— 别试图用循环来加强模糊！）
            //
            //   想加强模糊要换别的方式（改后处理半径、或自己写多 pass 链）。
            PostChain chain = main2ShaderManager().getPostChain(
                Identifier.fromNamespaceAndPath("minecraft", "blur"),
                java.util.Set.of(Identifier.fromNamespaceAndPath("minecraft", "main")));
            if (chain != null) {
                chain.process(target, new SimpleAllocator());
            }

            ready = true;
            if (!loggedOnce) {
                loggedOnce = true;
                System.out.println("[sanr 毛玻璃] 首次抓取+模糊成功");
            }
            return true;
        }
        catch (Throwable t) {
            failCount++;
            System.out.println("[sanr 毛玻璃] 抓取失败(" + failCount + "): " + t);
            if (failCount >= 5) {
                broken = true;
                System.out.println("[sanr 毛玻璃] 连续失败过多，已熔断");
                release();
            }
            return false;
        }
    }

    private static net.minecraft.client.renderer.ShaderManager main2ShaderManager() {
        return net.minecraft.client.Minecraft.getInstance().getShaderManager();
    }

    /** 取用模糊后的画面；没准备好返回 null。 */
    public static GpuTextureView blurredTexture() {
        return (ready && target != null) ? target.getColorTextureView() : null;
    }

    public static int width() {
        return width;
    }

    public static int height() {
        return height;
    }

    /** 每帧用完后调用，避免下一帧还没抓就误用旧数据。 */
    public static void consume() {
        ready = false;
    }

    /** 模块全部关掉时释放显存。 */
    public static void release() {
        try {
            if (target != null) {
                target.destroyBuffers();
                target = null;
            }
        }
        catch (Throwable ignored) {
        }
        width = -1;
        height = -1;
        ready = false;
    }

    /** 不做池化的最小资源分配器（原型够用）。 */
    private static final class SimpleAllocator implements GraphicsResourceAllocator {
        @Override
        public <T> T acquire(ResourceDescriptor<T> descriptor) {
            T v = descriptor.allocate();
            descriptor.prepare(v);
            return v;
        }

        @Override
        public <T> void release(ResourceDescriptor<T> descriptor, T value) {
            descriptor.free(value);
        }
    }
}