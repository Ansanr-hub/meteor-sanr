/*
 * sanr：手部常显（不被方块遮挡/穿模）
 */
package com.xiaohe66.mc.meteor.lotus;

import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.pipeline.BindGroupLayout;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import com.xiaohe66.mc.meteor.lotus.mixin.RenderTypeAccessor;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;
import net.minecraft.client.renderer.ShaderDefines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

/**
 * 「手部常显」模块
 *
 * <p>第一人称的两只手遇到方块会「穿模」（深度测试输给方块就被挡掉/插进方块）。
 * 本模块把渲染手部用的 {@link RenderType} 换成「深度测试永远通过」的版本，
 * 让手始终画在最上层，不再被方块遮挡。
 *
 * <p>实现见 {@code AvatarRendererMixin}（在 {@code renderHand} 里替换 RenderType）。
 */
public class HandOverlay extends Module {

    private static final String SAMPLER = "Sampler0";

    public final SettingGroup sgMain;

    /** 模块是否生效（mixin 里每帧查询，用静态标记避免查 Modules） */
    private static volatile boolean active = false;

    /** 贴图 -> 无深度 RenderType 的缓存（皮肤贴图就那么几种） */
    private static final Map<Identifier, RenderType> CACHE = new ConcurrentHashMap<>();

    /** 预留：是否也覆盖手持物（本次实现只覆盖手臂） */
    public final Setting<Boolean> coverItems = new BoolSetting.Builder()
        .name("含手持物")
        .description("同时让手持物品也不被方块遮挡。（当前版本尚未生效，手臂已覆盖）")
        .defaultValue(true)
        .build();

    public HandOverlay() {
        super(Sanr.SANR, "手部常显", "手部模型始终显示在最上层，遇到方块不再穿模/被遮挡。");

        this.sgMain = this.settings.getDefaultGroup();
        this.sgMain.add((Setting)this.coverItems);
    }

    @Override
    public void onActivate() {
        active = true;
    }

    @Override
    public void onDeactivate() {
        active = false;
    }

    /** mixin 每帧查询，必须便宜（不能叫 isActive —— Module 里已有该方法） */
    public static boolean running() {
        return active;
    }

    /** 取（或建）一个「深度永远通过」的 RenderType，用于指定皮肤贴图 */
    public static RenderType noDepthTranslucent(Identifier texture) {
        return CACHE.computeIfAbsent(texture, HandOverlay::buildNoDepth);
    }

    /** 克隆 entityTranslucent 的管线，只把深度测试改成 ALWAYS_PASS */
    private static RenderType buildNoDepth(Identifier texture) {
        RenderType base = RenderTypes.entityTranslucent(texture);
        try {
            RenderPipeline src = base.pipeline();

            RenderPipeline.Builder b = RenderPipeline.builder()
                .withLocation(Identifier.fromNamespaceAndPath("sanr", "hand_nodepth"))
                .withVertexShader(src.getVertexShader())
                .withFragmentShader(src.getFragmentShader())
                .withPrimitiveTopology(src.getPrimitiveTopology())
                .withCull(src.isCull())
                .withColorTargetState(src.getColorTargetState())
                .withDepthStencilState(new DepthStencilState(CompareOp.ALWAYS_PASS, false));

            VertexFormat[] fmts = src.getVertexFormatBindings();
            if (fmts != null) {
                for (int i = 0; i < fmts.length; i++) {
                    if (fmts[i] != null) {
                        b.withVertexBinding(i, fmts[i]);
                    }
                }
            }
            for (BindGroupLayout l : src.getBindGroupLayouts()) {
                b.withBindGroupLayout(l);
            }
            ShaderDefines def = src.getShaderDefines();
            if (def != null && !def.isEmpty()) {
                for (Map.Entry<String, String> e : def.values().entrySet()) {
                    String v = e.getValue();
                    if (v == null || v.isEmpty()) {
                        b.withShaderDefine(e.getKey());
                    } else {
                        try {
                            b.withShaderDefine(e.getKey(), Integer.parseInt(v));
                        } catch (NumberFormatException n1) {
                            try {
                                b.withShaderDefine(e.getKey(), Float.parseFloat(v));
                            } catch (NumberFormatException n2) {
                                b.withShaderDefine(e.getKey());
                            }
                        }
                    }
                }
            }

            RenderSetup setup = RenderSetup.builder(b.build())
                .withTexture(SAMPLER, texture)
                .useLightmap()
                .useOverlay()
                .createRenderSetup();
            return RenderTypeAccessor.sanr$create("sanr_hand_nodepth", setup);
        } catch (Throwable t) {
            // 兜底：任何一步失败就退回原样，至少不崩
            return base;
        }
    }
}
