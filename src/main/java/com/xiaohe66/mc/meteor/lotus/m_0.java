/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.GpuFormat;
import com.xiaohe66.mc.meteor.lotus.n_0;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.List;
import meteordevelopment.meteorclient.renderer.MeshBuilder;
import meteordevelopment.meteorclient.renderer.Texture;
import meteordevelopment.meteorclient.utils.render.color.Color;
import org.lwjgl.BufferUtils;
import org.lwjgl.stb.STBTTFontinfo;
import org.lwjgl.stb.STBTTPackContext;
import org.lwjgl.stb.STBTTPackRange;
import org.lwjgl.stb.STBTTPackedchar;
import org.lwjgl.stb.STBTruetype;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.Struct;

/*
 * Renamed from com.xiaohe66.mc.meteor.lotus.M
 */
public class m_0 {
    public final Texture a;
    public final int b;
    public final float c;
    public final float d;
    public final Int2ObjectOpenHashMap<n_0> e = new Int2ObjectOpenHashMap();
    private static final int f = 2048;
    public final ByteBuffer g;
    public final STBTTFontinfo h;
    public final ByteBuffer i;
    public final STBTTPackContext j;
    public long k = 0L;
    public int l = 0;
    public final int m = 7;

    public m_0(ByteBuffer byteBuffer, int n2) {
        this.g = byteBuffer;
        this.b = n2;
        this.h = STBTTFontinfo.create();
        STBTruetype.stbtt_InitFont((STBTTFontinfo)this.h, (ByteBuffer)byteBuffer);
        this.i = BufferUtils.createByteBuffer((int)0x400000);
        this.j = STBTTPackContext.create();
        STBTruetype.stbtt_PackBegin((STBTTPackContext)this.j, (ByteBuffer)this.i, (int)2048, (int)2048, (int)0, (int)1);
        this.a = new Texture(2048, 2048, GpuFormat.R8_UNORM, FilterMode.LINEAR, FilterMode.LINEAR);
        this.c = STBTruetype.stbtt_ScaleForPixelHeight((STBTTFontinfo)this.h, (float)n2);
        try (MemoryStack memoryStack = MemoryStack.stackPush();){
            IntBuffer intBuffer = memoryStack.mallocInt(1);
            STBTruetype.stbtt_GetFontVMetrics((STBTTFontinfo)this.h, (IntBuffer)intBuffer, null, null);
            this.d = intBuffer.get(0);
        }
        this.b();
    }

    private void b() {
        STBTTPackedchar.Buffer buffer = STBTTPackedchar.create((int)128);
        STBTTPackRange.Buffer buffer2 = STBTTPackRange.create((int)1);
        buffer2.put(STBTTPackRange.create().set((float)this.b, 32, null, 128, buffer, (byte)2, (byte)2));
        buffer2.flip();
        STBTruetype.stbtt_PackFontRanges((STBTTPackContext)this.j, (ByteBuffer)this.g, (int)0, (STBTTPackRange.Buffer)buffer2);
        for (int i2 = 0; i2 < buffer.capacity(); ++i2) {
            STBTTPackedchar sTBTTPackedchar = (STBTTPackedchar)buffer.get(i2);
            this.a(i2 + 32, sTBTTPackedchar);
        }
        this.a.upload(this.i);
    }

    private void a(List<Integer> list) {
        if (System.currentTimeMillis() - this.k > 100L) {
            this.k = System.currentTimeMillis();
            this.l = 0;
        }
        if (this.l >= 7) {
            return;
        }
        for (Integer n2 : list) {
            this.a(n2);
        }
        this.a.upload(this.i);
        ++this.l;
    }

    private void a(int n2) {
        if (this.e.containsKey(n2)) {
            return;
        }
        STBTTPackedchar.Buffer buffer = STBTTPackedchar.create((int)1);
        STBTTPackRange.Buffer buffer2 = STBTTPackRange.create((int)1);
        buffer2.put(STBTTPackRange.create().set((float)this.b, n2, null, 1, buffer, (byte)2, (byte)2));
        buffer2.flip();
        STBTruetype.stbtt_PackFontRanges((STBTTPackContext)this.j, (ByteBuffer)this.g, (int)0, (STBTTPackRange.Buffer)buffer2);
        STBTTPackedchar sTBTTPackedchar = (STBTTPackedchar)buffer.get(0);
        this.a(n2, sTBTTPackedchar);
    }

    private void a(int n2, STBTTPackedchar sTBTTPackedchar) {
        float f2 = 4.8828125E-4f;
        float f3 = 4.8828125E-4f;
        this.e.put(n2, new n_0(sTBTTPackedchar.xoff(), sTBTTPackedchar.yoff(), sTBTTPackedchar.xoff2(), sTBTTPackedchar.yoff2(), (float)sTBTTPackedchar.x0() * f2, (float)sTBTTPackedchar.y0() * f3, (float)sTBTTPackedchar.x1() * f2, (float)sTBTTPackedchar.y1() * f3, sTBTTPackedchar.xadvance()));
    }

    public double a(String string, int n2) {
        double d2 = 0.0;
        if (this.a(string)) {
            return d2;
        }
        for (int i2 = 0; i2 < n2; ++i2) {
            char c2 = string.charAt(i2);
            n_0 n_02 = (n_0)this.e.get((int)c2);
            if (n_02 == null) continue;
            d2 += (double)n_02.i;
        }
        return d2;
    }

    public int a() {
        return this.b;
    }

    private boolean a(String string) {
        boolean bl2 = false;
        ArrayList<Integer> arrayList = null;
        for (int i2 = 0; i2 < string.length(); ++i2) {
            char c2 = string.charAt(i2);
            n_0 n_02 = (n_0)this.e.get((int)c2);
            if (n_02 != null) continue;
            if (arrayList == null) {
                arrayList = new ArrayList<Integer>();
            }
            arrayList.add(Integer.valueOf(c2));
            bl2 = true;
        }
        if (arrayList != null) {
            this.a(arrayList);
        }
        return bl2;
    }

    public double a(MeshBuilder meshBuilder, String string, double d2, double d3, Color color, double d4) {
        if (this.a(string)) {
            return d2;
        }
        d3 += (double)(this.d * this.c) * d4;
        int n2 = string.length();
        meshBuilder.ensureCapacity(n2 * 4, n2 * 6);
        for (int i2 = 0; i2 < n2; ++i2) {
            char c2 = string.charAt(i2);
            n_0 n_02 = (n_0)this.e.get((int)c2);
            if (n_02 == null) continue;
            meshBuilder.quad(meshBuilder.vec2(d2 + (double)n_02.a * d4, d3 + (double)n_02.b * d4).vec2((double)n_02.e, (double)n_02.f).color(color).next(), meshBuilder.vec2(d2 + (double)n_02.a * d4, d3 + (double)n_02.d * d4).vec2((double)n_02.e, (double)n_02.h).color(color).next(), meshBuilder.vec2(d2 + (double)n_02.c * d4, d3 + (double)n_02.d * d4).vec2((double)n_02.g, (double)n_02.h).color(color).next(), meshBuilder.vec2(d2 + (double)n_02.c * d4, d3 + (double)n_02.b * d4).vec2((double)n_02.g, (double)n_02.f).color(color).next());
            d2 += (double)n_02.i * d4;
        }
        return d2;
    }
}

