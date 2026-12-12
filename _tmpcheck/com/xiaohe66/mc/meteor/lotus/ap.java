/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import com.xiaohe66.mc.meteor.lotus.af;
import com.xiaohe66.mc.meteor.lotus.aj_0;
import com.xiaohe66.mc.meteor.lotus.am_0;
import com.xiaohe66.mc.meteor.lotus.an_0;
import com.xiaohe66.mc.meteor.lotus.aq_0;
import com.xiaohe66.mc.meteor.lotus.ar_0;
import com.xiaohe66.mc.meteor.lotus.b_0;
import com.xiaohe66.mc.meteor.lotus.f_0;
import com.xiaohe66.mc.meteor.lotus.h_0;
import com.xiaohe66.mc.meteor.lotus.i_0;
import com.xiaohe66.mc.meteor.lotus.l_0;
import com.xiaohe66.mc.meteor.lotus.q;
import com.xiaohe66.mc.meteor.lotus.s;
import com.xiaohe66.mc.meteor.lotus.x;
import com.xiaohe66.mc.meteor.lotus.z;
import java.util.List;
import meteordevelopment.meteorclient.events.entity.player.InteractBlockEvent;
import meteordevelopment.meteorclient.events.game.OpenScreenEvent;
import meteordevelopment.meteorclient.events.render.Render2DEvent;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.events.render.TooltipDataEvent;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.ColorSetting;
import meteordevelopment.meteorclient.settings.DoubleSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.KeybindSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.utils.misc.Keybind;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;

public class ap
extends af {
    public final SettingGroup f;
    public final Setting<Boolean> a;
    public final Setting<Double> g;
    public final Setting<Integer> h;
    public final Setting<Integer> i;
    public final SettingGroup l;
    public final Setting<Boolean> b;
    public final Setting<Keybind> m;
    public final SettingGroup n;
    public final Setting<Boolean> c;
    public final Setting<Double> o;
    public final Setting<Integer> p;
    public final Setting<Boolean> q;
    public final Setting<Boolean> r;
    public final Setting<Integer> s;
    public final Setting<SettingColor> d;
    public final Setting<Boolean> t;
    public final SettingGroup u;
    public final Setting<Boolean> e;
    public final Setting<Integer> v;
    public final Setting<Integer> w;
    public final Setting<Integer> x;
    public final Setting<Double> y;
    public final Setting<Boolean> z;
    public final Setting<Integer> A;
    public final aq_0 B;
    public final ar_0 C;
    public final aj_0 D;
    public final an_0 E;
    public final am_0 F;

    public ap() {
        super(b_0.a("\u0089\u985b\u8917\u56b7", 223), b_0.a("\u7681\u5b03\u5c5c\u56ad\u6854\u98d7\u899b\u3052\u7681\u5b03\u51d6\u5bea\u5e20\u94a9\u3052\u5bea\u563b\u6854\u8b95", 83));
        this.f = this.settings.createGroup(b_0.a("\u7637\u5bb5\u561b\u68e2", 229));
        this.a = this.f.add((Setting)((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)new BoolSetting.Builder().name(b_0.a("\u7658\u5bda\u5674\u688d", 138))).description(b_0.a("\u6626\u7922\u76ca\u5b48\u6568\u91d7\u6718\u5902\u769c\u7271\u54d90\u4efd\u7edc\u4e22\u534d\u4f551", 24))).defaultValue(true)).build());
        this.g = this.f.add((Setting)((DoubleSetting.Builder)((DoubleSetting.Builder)new DoubleSetting.Builder().name(b_0.a("\u5628\u68d1\u6b02\u4f5d", 214))).description(b_0.a("\u76c4\u5b46\u56e8\u6811\u6bc2\u4f9d", 22))).defaultValue(0.4).sliderRange(0.1, 1.0).build());
        this.h = this.f.add((Setting)((IntSetting.Builder)((IntSetting.Builder)((IntSetting.Builder)new IntSetting.Builder().name(b_0.a("\u5635\u68cc\u5084\u7930\u9104\u0093", 203))).description(b_0.a("\u5066\u79d2\u91e6", 41))).defaultValue(7)).sliderRange(-20, 20).build());
        this.i = this.f.add((Setting)((IntSetting.Builder)((IntSetting.Builder)((IntSetting.Builder)new IntSetting.Builder().name(b_0.a("\u564b\u68b2\u50fa\u794e\u917a\u00ec", 181))).description(b_0.a("\u5036\u7982\u91b6", 121))).defaultValue(7)).sliderRange(-20, 20).build());
        this.l = this.settings.createGroup(b_0.a("\u7603\u5b81\u9855\u8919", 209));
        this.b = this.l.add((Setting)((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)new BoolSetting.Builder().name(b_0.a("\u7651\u5bd3\u9807\u894b", 131))).description("\u9f20\u6807\u60ac\u505c\u5728\u76d2\u5b50/\u6536\u7eb3\u888b\u4e0a\u65f6\u663e\u793a\u5185\u5bb9\u9884\u89c8\uff0c\u6309\u4e00\u4e0b\u56fa\u5b9a\u952e\u53ef\u56fa\u5b9a\u9884\u89c8\uff1b\u56fa\u5b9a\u540e\u9f20\u6807\u653e\u5728\u9884\u89c8\u4e2d\u7684\u76d2\u5b50/\u6536\u7eb3\u888b\u4e0a\u518d\u6309\u56fa\u5b9a\u952e\uff0c\u53ef\u518d\u56fa\u5b9a\u4e00\u5c42\u9884\u89c8")).defaultValue(true)).build());
        this.m = this.l.add((Setting)((KeybindSetting.Builder)((KeybindSetting.Builder)((KeybindSetting.Builder)new KeybindSetting.Builder().name(b_0.a("\u5623\u5b43\u63d0\u95f7", 217))).description(b_0.a("\u568a\u5bea\u76a2\u5b20\u98f4\u89b8\u76f4\u6379\u955e", 112))).defaultValue(Keybind.fromKey((int)341))).build());
        this.n = this.settings.createGroup(b_0.a("\u5b3c\u56ed\u6882\u8b43", 133));
        this.c = this.n.add((Setting)((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)new BoolSetting.Builder().name(b_0.a("\u5b27\u56f6\u6899\u8b58", 158))).description(b_0.a("\u5cfb\u7994\u62fd\u5fae\u8f69\u762a\u5b17\u56c6\u4e83\u53ce\u6b7a\u67ae\u9a76\u762a\u72c7\u546f\uffa2\u5786\u5b17\u56c6\u67b3\u54bf\u7307\u5b18\u762a\u900d\u4eae\u97cc\u6690\u7994\u5650\u68a9", 174))).defaultValue(true)).build());
        this.o = this.n.add((Setting)((DoubleSetting.Builder)((DoubleSetting.Builder)new DoubleSetting.Builder().name(b_0.a("\u68d8\u8b19\u59f8\u5cd0", 223))).description(b_0.a("\u5b7f\u56ae\u68c1\u8b00\u5638\u68c1\u7642\u66f8\u79fc\u59e1\u5cc9", 198))).defaultValue(1.0).sliderRange(0.5, 2.0).build());
        this.p = this.n.add((Setting)((IntSetting.Builder)((IntSetting.Builder)((IntSetting.Builder)new IntSetting.Builder().name(b_0.a("\u6856\u8b97\u8d8c\u79ea", 81))).description(b_0.a("\u8df8\u8fba\u6b19\u8da0\u79c6\u4e70\u6643\u7947\u5bc4\u5615\u687a\u8bbb", 125))).defaultValue(32)).min(4).sliderMax(64).build());
        this.q = this.n.add((Setting)((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)new BoolSetting.Builder().name(b_0.a("\u9a51\u4e27\u7b38\u5bd9", 137))).description(b_0.a("\u9a15\u4e63\u66f3\u79f7\u53c8\u54e6\u5f26\u63ba\u68c2\u90c4\u4ee0\u72a4\u540c\u7649\u7b7c\u5b9d", 205))).defaultValue(true)).build());
        this.r = this.n.add((Setting)((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)new BoolSetting.Builder().name(b_0.a("\u9af2\u4e84\u5c7f\u7910\u686c", 42))).description(b_0.a("\u9ac5\u4eb3\u6623\u7927\u5318\u5436\u5ff6\u636a\u6812\u9014\u4e30\u7274\u54dc\u7699\u5c48\u7927\u685b", 29))).defaultValue(true)).build());
        this.s = this.n.add((Setting)((IntSetting.Builder)((IntSetting.Builder)((IntSetting.Builder)new IntSetting.Builder().name(b_0.a("\u9a0b\u4e7d\u8d0e\u7968", 211))).description(b_0.a("\u8d39\u8f7b\u6bd8\u8d61\u7907\u4eb1\u6682\u7986\u9a64\u4e12\u65f4\u6720", 188))).defaultValue(64)).min(4).sliderMax(128).build());
        this.d = this.j.add((Setting)((ColorSetting.Builder)new ColorSetting.Builder().name(b_0.a("\u9a6c\u4e1a\u9828\u82c6", 180))).defaultValue(new Color(255, 215, 0, 64)).build());
        this.t = this.n.add((Setting)((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)new BoolSetting.Builder().name(b_0.a("\u63ca\u4e8e\u53dd\u7fd8\u5b93", 203))).description("\u5c06\u5bb9\u5668\u6807\u8bc6\u7f13\u5b58\u4fdd\u5b58\u5230\u786c\u76d8\uff08Lotus/container-mark \u76ee\u5f55\u4e0b\uff09\uff0c\u91cd\u542f\u6e38\u620f\u540e\u6062\u590d")).defaultValue(false)).onChanged(this::a)).build());
        this.u = this.settings.createGroup(b_0.a("\u7615\u5b97\u5eb4\u943d", 199));
        this.e = this.u.add((Setting)((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)new BoolSetting.Builder().name(b_0.a("\u766c\u5bee\u5ecd\u9444", 190))).description(b_0.a("\u5c93\u00fe\u00fc\u00e1\u57bd\u75d9\u97f7\u4eb8\u5ee6\u946f\u66ab\u79af", 149))).defaultValue(true)).build());
        this.v = this.u.add((Setting)((IntSetting.Builder)((IntSetting.Builder)((IntSetting.Builder)new IntSetting.Builder().name(b_0.a("\u4e96\u8f25\u8d41", 156))).description(b_0.a("\u4e67\u8fd4\u8db0", 109))).defaultValue(6)).min(0).sliderMax(100).build());
        this.w = this.u.add((Setting)((IntSetting.Builder)((IntSetting.Builder)((IntSetting.Builder)new IntSetting.Builder().name(b_0.a("\u5dca\u8f95\u8df1", 44))).description(b_0.a("\u5dbc\u8fe3\u8d87", 90))).defaultValue(6)).min(0).sliderMax(500).build());
        this.x = this.u.add((Setting)((IntSetting.Builder)((IntSetting.Builder)((IntSetting.Builder)new IntSetting.Builder().name(b_0.a("\u95f2\u8ddb", 6))).description(b_0.a("\u957a\u8d53", 142))).defaultValue(4)).min(0).sliderMax(10).build());
        this.y = this.u.add((Setting)((DoubleSetting.Builder)((DoubleSetting.Builder)new DoubleSetting.Builder().name(b_0.a("\u7f80\u6597", 169))).description(b_0.a("\u5e4b\u94c2\u5302\u57e7\u76bc\u7f11\u6506\u6bec\u4fb3", 56))).defaultValue(1.0).sliderRange(0.5, 1.5).build());
        this.z = this.u.add((Setting)((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)new BoolSetting.Builder().name(b_0.a("\u7d21\u51d7\u6a27\u5f09", 6))).description(b_0.a("\u5cf7\u7609\u54fd\u7298\u5430\u54f9\u5e87\u66cf\u79cb\ufffd\u8273\u77f0\u7a8b\u9505", 241))).defaultValue(true)).build());
        this.A = this.u.add((Setting)((IntSetting.Builder)((IntSetting.Builder)((IntSetting.Builder)new IntSetting.Builder().name(b_0.a("\u8073\u66d0\u90b0\u66b1\u5e19", 191))).description(b_0.a("\u76ad\u5b2f\u80b3\u6610\u76fb\u4e72\u9070\u6671\u5ed9", 127))).defaultValue(30)).min(0).sliderMax(255).build());
        this.B = new aq_0(this.g, this.h, this.i);
        this.C = new ar_0(this.v, this.w, this.x, this.y, this.z, this.A);
        this.D = new aj_0(this.b, this.m);
        this.E = new an_0(this.o, this.p, this.t);
        this.F = new am_0(this.E, this.q, this.r, this.s, this.d, this.p);
    }

    public void a() {
        this.b();
        this.E.d();
    }

    @EventHandler
    private void onOpenScreen(i_0 i_02) {
        if (!((Boolean)this.e.get()).booleanValue() || !(this.mc.gui.screen() instanceof AbstractContainerScreen)) {
            return;
        }
        this.C.a(i_02);
    }

    @EventHandler
    private void onMouseScroll(f_0 f_02) {
        if (!((Boolean)this.e.get()).booleanValue() || !(this.mc.gui.screen() instanceof AbstractContainerScreen)) {
            return;
        }
        this.C.a(f_02);
    }

    @EventHandler
    private void onHandledScreenRenderEvent(x x2) {
        Screen class_4372 = this.mc.gui.screen();
        if (!(class_4372 instanceof AbstractContainerScreen)) {
            return;
        }
        AbstractContainerScreen class_4652 = (AbstractContainerScreen)class_4372;
        if (((Boolean)this.b.get()).booleanValue()) {
            this.D.a(x2.c(), x2.d(), x2.k());
        }
        AbstractContainerMenu class_4372m = class_4652.getMenu();
        this.E.a(class_4372m);
        if (((Boolean)this.a.get()).booleanValue()) {
            this.B.a(x2.a(), class_4372m.slots);
        }
    }

    @EventHandler
    private void onRender2D(Render2DEvent render2DEvent) {
        this.E.f();
        if (((Boolean)this.a.get()).booleanValue() && !(this.mc.gui.screen() instanceof AbstractContainerScreen)) {
            this.B.a(render2DEvent.graphics);
        }
    }

    @EventHandler
    private void onRender3D(Render3DEvent render3DEvent) {
        this.E.g();
        if (((Boolean)this.c.get()).booleanValue() && this.h()) {
            this.F.a(render3DEvent);
        }
    }

    @EventHandler
    private void onContainerTooltipText(q q2) {
        this.D.a(q2);
    }

    @EventHandler
    private void onTooltipData(TooltipDataEvent tooltipDataEvent) {
        this.D.a(tooltipDataEvent);
    }

    @EventHandler
    private void onScreenClose(h_0 h_02) {
        this.D.a();
    }

    @EventHandler
    private void onIsPointOverSlot(z z2) {
        this.D.a(z2);
    }

    @EventHandler
    private void onDrawMouseoverTooltip(s s2) {
        this.D.a(s2);
    }

    @EventHandler
    private void onInteractBlock(InteractBlockEvent interactBlockEvent) {
        this.E.a(interactBlockEvent);
    }

    @EventHandler
    private void onOpenScreen(OpenScreenEvent openScreenEvent) {
        this.E.a(openScreenEvent);
    }

    @EventHandler
    private void onWorldEntityRender(l_0 l_02) {
        if (((Boolean)this.c.get()).booleanValue() && this.h()) {
            this.E.a(l_02);
        }
    }

    private void a(Boolean bl2) {
        if (Boolean.FALSE.equals(bl2)) {
            this.E.e();
            this.b();
        }
    }

    private void b() {
        this.E.h();
        this.F.a();
        this.D.b();
    }

    public void onDeactivate() {
        this.E.c();
        this.b();
    }
}

