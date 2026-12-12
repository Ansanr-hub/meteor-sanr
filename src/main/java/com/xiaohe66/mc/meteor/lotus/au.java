/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import net.minecraft.world.phys.Vec3;

import com.xiaohe66.mc.meteor.lotus.af;
import com.xiaohe66.mc.meteor.lotus.b_0;
import com.xiaohe66.mc.meteor.lotus.ba;
import com.xiaohe66.mc.meteor.lotus.bb;
import com.xiaohe66.mc.meteor.lotus.bl;
import com.xiaohe66.mc.meteor.lotus.bx;
import com.xiaohe66.mc.meteor.lotus.m;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.KeybindSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.utils.misc.Keybind;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.world.level.GameType;
import net.minecraft.core.BlockPos;

public class au
extends af {
    protected ba m = bb.a;
    protected ba n;
    protected ba o = bb.a;
    protected int p;
    protected BooleanSupplier q = () -> true;
    protected Map<ba, Runnable> r = new HashMap<ba, Runnable>();
    protected final Setting<Keybind> s;
    protected ScheduledFuture<?> t;
    protected final Setting<Integer> u;

    public au(String string, String string2) {
        super(string, string2);
        this.u = this.j.add((Setting)((IntSetting.Builder)((IntSetting.Builder)((IntSetting.Builder)new IntSetting.Builder().name(b_0.a("\u91b4\u5456\u5e8f\u658f", 121))).description(b_0.a("\u910c\u54ee\u5e37\u6537\uffc9\u7913\uffc8", 193))).min(1).sliderMax(200).defaultValue(2)).build());
        this.w();
        this.s = this.x();
    }

    public au(String string, String string2, int n2) {
        super(string, string2, n2);
        this.u = this.j.add((Setting)((IntSetting.Builder)((IntSetting.Builder)((IntSetting.Builder)new IntSetting.Builder().name(b_0.a("\u91ae\u544c\u5e95\u6595", 99))).description(b_0.a("\u9154\u54b6\u5e6f\u656f\uff91\u794b\uff90", 153))).min(1).sliderMax(200).defaultValue(2)).build());
        this.w();
        this.s = this.x();
    }

    public au(String string, String string2, int n2, int n3) {
        super(string, string2, n2, n3);
        this.u = this.j.add((Setting)((IntSetting.Builder)((IntSetting.Builder)((IntSetting.Builder)new IntSetting.Builder().name(b_0.a("\u9165\u5487\u5e5e\u655e", 168))).description(b_0.a("\u912c\u54ce\u5e17\u6517\uffe9\u7933\uffe8", 225))).min(1).sliderMax(200).defaultValue(2)).build());
        this.w();
        this.s = this.x();
    }

    private void w() {
        this.a(bb.a, this::z);
        this.a(bb.c, this::y);
    }

    private Setting<Keybind> x() {
        if (!this.a()) {
            return null;
        }
        return this.j.add((Setting)((KeybindSetting.Builder)((KeybindSetting.Builder)((KeybindSetting.Builder)((KeybindSetting.Builder)new KeybindSetting.Builder().name(b_0.a("\u5f67\u9093\u50d0\u6bee\u95a2", 140))).description(b_0.a("\u6346\u4e44\u5441\u513c\u95a2\u5f1c\u5202\u6a6e\u5718", 79))).defaultValue(Keybind.fromKey((int)256))).visible(this::a)).action(this::C).build());
    }

    protected boolean a() {
        return false;
    }

    protected boolean b() {
        return true;
    }

    private void C() {
        if (this.isActive() && this.b()) {
            this.toggle();
            this.warning(b_0.a("\u5dbd\u5fa4\u9050\u513c\u95a2", 79), new Object[0]);
        }
    }

    @EventHandler
    protected void onTick(TickEvent.Pre pre) {
        if (!this.h() || !this.isActive()) {
            return;
        }
        if (!this.d()) {
            return;
        }
        Runnable runnable = this.r.get(this.m);
        if (runnable != null) {
            try {
                runnable.run();
            }
            catch (Throwable throwable) {
                throwable.printStackTrace();
                this.error("\u53d1\u751f\u672a\u77e5\u5f02\u5e38 : " + throwable.getMessage(), new Object[0]);
                this.toggle();
            }
        } else {
            this.warning("\u672a\u5904\u7406\u72b6\u6001 : " + this.m.a(), new Object[0]);
            this.toggle();
        }
    }

    protected void a(ba ba2) {
        this.o = ba2;
        this.m = bb.c;
    }

    protected void y() {
        if (!this.q.getAsBoolean()) {
            this.l();
            return;
        }
        bl.a();
        if (this.o != null) {
            this.m = this.o;
        }
        if (this.p > 0) {
            this.c(this.p);
            this.p = 0;
        } else {
            this.l();
        }
    }

    protected void e(int n2) {
        this.p = n2;
    }

    protected void b(ba ba2) {
        this.a(ba2, () -> true);
    }

    protected void a(ba ba2, BooleanSupplier booleanSupplier) {
        this.q = booleanSupplier;
        this.a(ba2);
        this.l();
    }

    protected void c(ba ba2) {
        this.m = ba2;
        this.l();
    }

    protected void z() {
    }

    protected void a(String string) {
        this.warning(string, new Object[0]);
        this.m = bb.a;
        this.o = bb.a;
    }

    protected void a(ba ba2, Runnable runnable) {
        this.r.put(ba2, runnable);
    }

    protected void A() {
        if (this.t != null) {
            this.t.cancel(false);
            this.t = null;
        }
    }

    protected void a_() {
        this.d(bb.h);
    }

    protected void d(ba ba2) {
        this.A();
        GameType class_19342 = this.mc.gameMode.getPlayerMode();
        if (class_19342 == GameType.SPECTATOR || class_19342 == GameType.ADVENTURE) {
            return;
        }
        this.t = bx.a(() -> {
            this.info(b_0.a("\u542b\u52ac", 4), new Object[0]);
            this.m = ba2;
            this.t = null;
        }, ((Integer)this.u.get()).intValue(), TimeUnit.SECONDS);
    }

    protected void B() {
        this.m = bb.a;
        this.A();
    }

    public void onDeactivate() {
        this.B();
    }

    protected boolean a(m m2) {
        return this.mc.player.position().distanceTo(Vec3.atCenterOf(m2.f())) > 1.0;
    }

    protected boolean a(BlockPos class_23382, double d2) {
        return this.mc.player.position().distanceTo(Vec3.atCenterOf(class_23382)) > d2;
    }

    protected boolean b(BlockPos class_23382, double d2) {
        return this.mc.player.getEyePosition().distanceTo(Vec3.atCenterOf(class_23382)) > d2;
    }
}

