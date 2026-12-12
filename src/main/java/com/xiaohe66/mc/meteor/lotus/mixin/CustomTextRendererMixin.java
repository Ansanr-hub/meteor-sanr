/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus.mixin;

import com.xiaohe66.mc.meteor.lotus.m_0;
import java.io.IOException;
import java.nio.ByteBuffer;
import meteordevelopment.meteorclient.renderer.MeshBuilder;
import meteordevelopment.meteorclient.renderer.MeshRenderer;
import meteordevelopment.meteorclient.renderer.MeteorRenderPipelines;
import meteordevelopment.meteorclient.renderer.text.CustomTextRenderer;
import meteordevelopment.meteorclient.renderer.text.Font;
import meteordevelopment.meteorclient.renderer.text.FontFace;
import meteordevelopment.meteorclient.utils.render.color.Color;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value={CustomTextRenderer.class}, remap=false)
public abstract class CustomTextRendererMixin {
    @Shadow
    @Final
    public MeshBuilder mesh;
    @Shadow
    public boolean building;
    @Shadow
    public boolean scaleOnly;
    @Shadow
    public double fontScale;
    /** 26.2 的 begin() 需要 GuiGraphicsExtractor，render() 里没有，暂存一下。 */
    public net.minecraft.client.gui.GuiGraphicsExtractor lotus$graphics;
    /** 26.2：GUI 缩放搬进了 pose 矩阵，begin() 的 d2 已不再是 scale。 */
    public double lotus$poseScale = 1.0;
    @Shadow
    public double scale;
    @Shadow
    @Final
    public Font[] fonts;
    @Unique
    public m_0[] lotus$fixedFonts = new m_0[5];
    @Unique
    public m_0 lotus$fixedFont;

    @Inject(method={"<init>"}, at={@At(value="RETURN")})
    public void onInit(FontFace fontFace, CallbackInfo callbackInfo) throws IOException {
        ByteBuffer byteBuffer = fontFace.readToDirectByteBuffer();
        for (int i2 = 0; i2 < this.lotus$fixedFonts.length; ++i2) {
            this.lotus$fixedFonts[i2] = new m_0(byteBuffer, (int)Math.round(27.0 * ((double)i2 * 0.5 + 1.0)));
        }
    }

    @Overwrite
    public double getWidth(String string, int n2, boolean bl2) {
        if (string.isEmpty()) {
            return 0.0;
        }
        m_0 m_02 = this.building ? this.lotus$fixedFont : this.lotus$fixedFonts[0];
        return (m_02.a(string, n2) + (double)(bl2 ? 1 : 0)) * this.scale / 1.5;
    }

    @Overwrite
    public double getHeight(boolean bl2) {
        m_0 m_02 = this.building ? this.lotus$fixedFont : this.lotus$fixedFonts[0];
        return (double)(m_02.a() + 1 + (bl2 ? 1 : 0)) * this.scale / 1.5;
    }

    @Overwrite
    public void begin(net.minecraft.client.gui.GuiGraphicsExtractor gfx, double d2, boolean bl2, boolean bl3) {
        this.lotus$graphics = gfx;
        // 用形参 d2 —— 它是调用方传入的目标字号比例。
        // 不能拿 gfx.pose().m00()（GUI 矩阵缩放）代替：矩阵缩放随 guiScale 变化，
        // 会导致字号档位选错、HUD 文字忽大忽小。原版字节码此处就是 dload_2。
        this.lotus$poseScale = d2 > 0.05 ? d2 : 1.0;
        if (this.building) {
            throw new RuntimeException("CustomTextRenderer.begin() called twice");
        }
        if (!bl2) {
            this.mesh.begin();
        }
        if (bl3) {
            this.lotus$fixedFont = this.lotus$fixedFonts[this.lotus$fixedFonts.length - 1];
        } else {
            double d3 = Math.floor(this.lotus$poseScale * 10.0) / 10.0;
            int n2 = d3 >= 3.0 ? 5 : (d3 >= 2.5 ? 4 : (d3 >= 2.0 ? 3 : (d3 >= 1.5 ? 2 : 1)));
            this.lotus$fixedFont = this.lotus$fixedFonts[n2 - 1];
        }
        this.building = true;
        this.scaleOnly = bl2;
        this.fontScale = (double)this.lotus$fixedFont.a() / 27.0;
        this.scale = 1.0 + (d2 - this.fontScale) / this.fontScale;
    }

    @Overwrite
    public void end() {
        if (!this.building) {
            throw new RuntimeException("CustomTextRenderer.end() called without calling begin()");
        }
        if (!this.scaleOnly) {
            this.mesh.end();
            MeshRenderer.begin().pipeline(MeteorRenderPipelines.UI_TEXT).mesh(this.mesh).sampler("u_Texture", this.lotus$fixedFont.a.getTextureView(), this.lotus$fixedFont.a.getSampler()).end();
        }
        this.building = false;
        this.scale = 1.0;
    }

    @Overwrite
    public double render(String string, double d2, double d3, Color color, boolean bl2) {
        double d4;
        boolean bl3 = this.building;
        if (!bl3) {
            this.begin(this.lotus$graphics, 1.0, false, false);
        }
        if (bl2) {
            int n2 = CustomTextRenderer.SHADOW_COLOR.a;
            CustomTextRenderer.SHADOW_COLOR.a = (int)((double)color.a / 255.0 * (double)n2);
            d4 = this.lotus$fixedFont.a(this.mesh, string, d2 + this.fontScale * this.scale / 1.5, d3 + this.fontScale * this.scale / 1.5, CustomTextRenderer.SHADOW_COLOR, this.scale / 1.5);
            this.lotus$fixedFont.a(this.mesh, string, d2, d3, color, this.scale / 1.5);
            CustomTextRenderer.SHADOW_COLOR.a = n2;
        } else {
            d4 = this.lotus$fixedFont.a(this.mesh, string, d2, d3, color, this.scale / 1.5);
        }
        if (!bl3) {
            this.end();
        }
        return d4;
    }

    @Overwrite
    public void destroy() {
        for (Font font : this.fonts) {
            if (font == null) continue;
            font.texture.close();
        }
        for (m_0 m_02 : this.lotus$fixedFonts) {
            if (m_02 == null) continue;
            m_02.a.close();
        }
    }
}

