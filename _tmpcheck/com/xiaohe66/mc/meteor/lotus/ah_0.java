/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import com.xiaohe66.mc.meteor.lotus.ao;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;

/*
 * Renamed from com.xiaohe66.mc.meteor.lotus.aH
 */
public class ah_0 {
    private static final double a = 1.5;
    private static final double b = 8.0;
    private static final double c = 0.5;
    private static final double d = 3.0;
    private static final int e = 192;
    private static final double f = 0.8;
    private static final int g = 3;
    private static final double h = 1.0E-4;
    private static final double i = 0.25;
    public final Minecraft j = Minecraft.getInstance();
    public final ao k;
    public double l;
    public double m;
    public double n;
    public boolean o;
    public double p;

    public ah_0(ao ao2) {
        this.k = ao2;
    }

    public void a(double d2, double d3, double d4, boolean bl2) {
        this.l = d2;
        this.m = d3;
        this.p = d4;
        this.o = bl2;
        this.n = 0.0;
    }

    public double a(double d2, double d3) {
        double d4 = this.p / (Math.PI * 2);
        double d5 = this.o ? 1.0 : -1.0;
        double d6 = d2 - this.l;
        double d7 = d3 - this.m;
        double d8 = Math.sqrt(d6 * d6 + d7 * d7);
        double d9 = Math.max(d8 / d4, Math.abs(this.n)) + Math.PI * 4;
        d9 = Math.min(d9, 5000.0);
        double d10 = 0.0;
        double d11 = Double.MAX_VALUE;
        double d12 = 0.5;
        int n2 = (int)(d9 / d12) + 100;
        for (int i2 = 0; i2 <= n2; ++i2) {
            double d13 = d5 * (double)i2 * d12;
            double d14 = ah_0.a(d13, d4, this.l, this.m, d2, d3, this.o);
            if (!(d14 < d11)) continue;
            d11 = d14;
            d10 = d13;
        }
        double[] dArray = this.a(d10, d4, this.l, this.m, d2, d3, this.o, d12 * 2.0, 192, 3);
        return dArray[0];
    }

    public void a() {
        double d2 = this.j.player.getX();
        double d3 = this.j.player.getZ();
        double d4 = this.p / (Math.PI * 2);
        boolean bl2 = this.o;
        double d5 = (Double)this.k.l.get();
        double d6 = bl2 ? this.n : -this.n;
        double d7 = Math.max(0.0, d4 * d6);
        double d8 = 1.5 / Math.max(1.0E-6, Math.sqrt(d7 * d7 + d4 * d4));
        d8 = ah_0.a(d8, 1.0E-4, 0.25);
        double d9 = bl2 ? d8 : -d8;
        double[] dArray = this.a(this.n, d4, this.l, this.m, d2, d3, bl2, 0.8, 192, 3);
        double d10 = dArray[0];
        double d11 = dArray[1];
        double d12 = 3.0 * Math.abs(d9);
        double d13 = this.n = ah_0.c(this.n, d10, d12, bl2);
        if (d11 <= 8.0) {
            d13 += (bl2 ? 1.0 : -1.0) * Math.abs(d9) * 0.5;
        }
        double d14 = ah_0.b(d13, d5, d4, bl2);
        double[] dArray2 = ah_0.a(d14, d4, this.l, this.m, bl2);
        double d15 = Math.toDegrees(Math.atan2(dArray2[1] - d3, dArray2[0] - d2)) - 90.0;
        this.a((float)d15, ((Double)this.k.i.get()).floatValue());
    }

    private void a(float f2, float f3) {
        float f4 = this.j.player.getYRot();
        float f5 = ah_0.b(f2 - f4);
        if (f3 <= 0.0f) {
            this.j.player.setYRot(f4 + f5);
            return;
        }
        float f6 = Mth.clamp((float)f5, (float)(-f3), (float)f3);
        this.j.player.setYRot(f4 + f6);
    }

    private static float b(double d2) {
        float f2;
        for (f2 = (float)d2; f2 <= -180.0f; f2 += 360.0f) {
        }
        while (f2 > 180.0f) {
            f2 -= 360.0f;
        }
        return f2;
    }

    private static double b(double d2, double d3, double d4, boolean bl2) {
        double d5 = 0.0;
        double d6 = d2;
        int n2 = 0;
        while (d5 < d3 && n2++ < 4096) {
            double d7 = bl2 ? d6 : -d6;
            double d8 = Math.max(0.0, d4 * d7);
            double d9 = 1.5 / Math.max(1.0E-6, Math.sqrt(d8 * d8 + d4 * d4));
            d9 = ah_0.a(d9, 1.0E-4, 0.25);
            double d10 = bl2 ? d9 : -d9;
            d5 += 1.5;
            d6 += d10;
        }
        return d6;
    }

    private double[] a(double d2, double d3, double d4, double d5, double d6, double d7, boolean bl2, double d8, int n2, int n3) {
        double d9 = d2;
        double d10 = Double.MAX_VALUE;
        for (int i2 = 0; i2 < n2; ++i2) {
            double d11 = d2 + ((double)i2 / (double)(n2 - 1) - 0.5) * 2.0 * d8;
            double d12 = ah_0.a(d11, d3, d4, d5, d6, d7, bl2);
            if (!(d12 < d10)) continue;
            d10 = d12;
            d9 = d11;
        }
        double d13 = d9 - d8 / 6.0;
        double d14 = d9 + d8 / 6.0;
        for (int i3 = 0; i3 < n3; ++i3) {
            double d15;
            double d16 = d13 + (d14 - d13) / 3.0;
            double d17 = d14 - (d14 - d13) / 3.0;
            double d18 = ah_0.a(d16, d3, d4, d5, d6, d7, bl2);
            if (d18 < (d15 = ah_0.a(d17, d3, d4, d5, d6, d7, bl2))) {
                d14 = d17;
                d9 = d16;
                d10 = d18;
                continue;
            }
            d13 = d16;
            d9 = d17;
            d10 = d15;
        }
        return new double[]{d9, Math.sqrt(d10)};
    }

    private static double a(double d2, double d3, double d4, double d5, double d6, double d7, boolean bl2) {
        double[] dArray = ah_0.a(d2, d3, d4, d5, bl2);
        double d8 = dArray[0] - d6;
        double d9 = dArray[1] - d7;
        return d8 * d8 + d9 * d9;
    }

    private static double c(double d2, double d3, double d4, boolean bl2) {
        double d5;
        if (bl2) {
            double d6;
            if (d3 < d2) {
                d3 = d2;
            }
            if ((d6 = Math.min(d3 - d2, d4)) < 0.0) {
                d6 = 0.0;
            }
            return d2 + d6;
        }
        if (d3 > d2) {
            d3 = d2;
        }
        if ((d5 = Math.min(d2 - d3, d4)) < 0.0) {
            d5 = 0.0;
        }
        return d2 - d5;
    }

    public static double[] a(double d2, double d3, double d4, double d5, boolean bl2) {
        double d6 = bl2 ? d2 : -d2;
        double d7 = Math.max(0.0, d3 * d6);
        double d8 = d4 + d7 * Math.cos(d2);
        double d9 = d5 + d7 * Math.sin(d2);
        return new double[]{d8, d9};
    }

    private static double a(double d2, double d3, double d4) {
        double d5 = Math.signum(d2 == 0.0 ? 1.0 : d2);
        double d6 = Math.abs(d2);
        if (d6 < d3) {
            d6 = d3;
        }
        if (d6 > d4) {
            d6 = d4;
        }
        return d5 * d6;
    }

    public double b() {
        return this.n;
    }

    public void a(double d2) {
        this.n = d2;
    }

    public double c() {
        return this.l;
    }

    public double d() {
        return this.m;
    }

    public boolean e() {
        return this.o;
    }

    public double f() {
        return this.p;
    }
}

