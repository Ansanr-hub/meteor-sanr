/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import com.xiaohe66.mc.meteor.lotus.ae_0;
import com.xiaohe66.mc.meteor.lotus.af_0;
import com.xiaohe66.mc.meteor.lotus.ag_0;
import com.xiaohe66.mc.meteor.lotus.ah_0;
import com.xiaohe66.mc.meteor.lotus.au;
import com.xiaohe66.mc.meteor.lotus.b_0;
import com.xiaohe66.mc.meteor.lotus.bb;
import com.xiaohe66.mc.meteor.lotus.bq;
import com.xiaohe66.mc.meteor.lotus.bx;
import java.util.concurrent.TimeUnit;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.settings.BlockPosSetting;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.DoubleSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;

public class ao
extends au {
    public final SettingGroup v;
    public final Setting<BlockPos> a;
    public final Setting<Integer> b;
    public final Setting<Integer> c;
    public final Setting<Integer> d;
    public final Setting<Boolean> e;
    public final Setting<Boolean> f;
    public final Setting<Boolean> g;
    public final Setting<Integer> h;
    public final SettingGroup w;
    public final Setting<Double> i;
    public final Setting<Double> l;
    private static final int x = 2;
    public final ah_0 y;
    public final ag_0 z;
    public ae_0 A;
    public boolean B;
    public long C;
    public long D;
    public long E;

    public ao() {
        super(b_0.a("\u00fc\u870e\u657f\u62df\u564a", 180), b_0.a("\u4eb3\u9669\u57ac\u7c25\u5fe1\u87ec\u659d\u7ee9\u65ef\u5f59\u81bc\u52fe\u4f29\u757e\u0006?\"5>bf\u97ce\u7f93\u9888\u881a\u623d\u6399\u5766\u56a8\u3054\u686e\u5f95\u7bc1\u6c83\u6ec6\u4ed8j\u00017823:?98h\u76d2v\u001b?:=/\u00172298v\u4e7b\u76d2v\u0005&?$7:\u0010:?1>\"\u3054\u5488(", 86));
        this.v = this.settings.getDefaultGroup();
        this.a = this.v.add((Setting)((BlockPosSetting.Builder)((BlockPosSetting.Builder)((BlockPosSetting.Builder)new BlockPosSetting.Builder().name(b_0.a("\u4eb8\u5f56\u57c5\u6892", 149))).description(b_0.a("\u8711\u6560\u7e14\u4e86\u5f68\u7012\uffa7\u4e6e\u4fd4\u7583\u008b\u00f3\u008b\u5427\u008b\u00f1\u008b\u57fb\u68ac\uffa7\u00f2\u008b\u57fb\u68ac\u654b\u65e3", 171))).defaultValue(new BlockPos(0, 0, 0))).build());
        this.b = this.v.add((Setting)((IntSetting.Builder)((IntSetting.Builder)((IntSetting.Builder)new IntSetting.Builder().name(b_0.a("\u876e\u8d09", 212))).description(b_0.a("\u6b75\u5b36\u65ce\u6571\u8fd6\u4eba\u57b2\u53f0\u5f3e\u5824\u521a\u763e\u9175\uffb2\u5380\u57ed\uffb3", 186))).defaultValue(64)).min(10).sliderMax(640).build());
        this.c = this.v.add((Setting)((IntSetting.Builder)((IntSetting.Builder)((IntSetting.Builder)new IntSetting.Builder().name(b_0.a("\u9a7e\u5e00\u83a5\u5652", 166))).description(b_0.a("\u9807\u8895\u9a01\u5e7f\u83da\u562d\uffd1\u4ed3\u9689\u00f9\u00f4\u00f9\u83da\u562d\u00f9\u00e4\u00f9\u4ed2\u9689\uffd0", 217))).defaultValue(40)).min(40).sliderMax(80).build());
        this.d = this.v.add((Setting)((IntSetting.Builder)((IntSetting.Builder)((IntSetting.Builder)new IntSetting.Builder().name(b_0.a("\u9a7e\u5e00\u4ead\u96f6", 166))).description(b_0.a("\u51d8\u8b21\u4e92\u96d4\u761d\u6799\u4fd7\u9a41\u5e3f\uff95\u4fd7\u4e17\u6bfd\u656f\u4f83\u75b1\u7046\u8228\u60fb\u5994\u9a41\u5e3f", 153))).defaultValue(320)).min(1).sliderMax(1024).build());
        this.e = this.v.add((Setting)((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)new BoolSetting.Builder().name(b_0.a("\u98a8\u6524\u945a", 210))).description(b_0.a("\u0094\u0092\u0095\u0085\u00dd\u989a\u6516\u9468\uffec\u0086\u0081\u008c\u0093\u0085\u00dd\u90e6\u6516\u9468", 224))).defaultValue(true)).build());
        this.f = this.v.add((Setting)((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)new BoolSetting.Builder().name(b_0.a("\u81e5\u52a7\u66fb\u636d\u9797\u7fca", 15))).description(b_0.a("\u9776\u7f2b\u80fe\u4eab\u8f29\u4fa0\u6518\u8104\u5246\u4e20\u8022\u53eb\u661a\u638c", 238))).defaultValue(true)).build());
        this.g = this.v.add((Setting)((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)new BoolSetting.Builder().name(b_0.a("\u81b0\u52f2\u9884\u8816", 90))).description(b_0.a("\u5fee\u54c1\u54e0\u62a3\u4ff4\u6289\u88a2\u00ce\u00be\u0087\u009a\u008d\u0086\u00da\u00de\u00ce\u8104\u5246\u9830\u88a2\u6349\u52d8", 238))).defaultValue(true)).build());
        this.h = this.v.add((Setting)((IntSetting.Builder)((IntSetting.Builder)((IntSetting.Builder)new IntSetting.Builder().name(b_0.a("\u6748\u596f\u6e7a\u679b\u9537\u5eee", 72))).description(b_0.a("\u87e4\u6595\u7ee1\u675e\u5944\u6e6c\u678d\u5944\u5c4f\u9521\u5ef8\uff56\u5709\uff57\uff52nc\u65be\u960e\u5268\u305c\u8ddb\u51a4\u5450\u53b4\u4f83\u7507\u5f0d\u5213\u4f13\u7f30\u961a\u8f8f", 94))).defaultValue(2048)).min(512).sliderMax(4096).build());
        this.w = this.settings.createGroup(b_0.a("\u6373\u52e2", 212));
        this.i = this.w.add((Setting)((DoubleSetting.Builder)((DoubleSetting.Builder)new DoubleSetting.Builder().name(b_0.a("\u8f85\u54f8\u709c\u65a6\u5e4f", 233))).description("\u6bcf tick \u6700\u5927\u8f6c\u5411\u89d2\u5ea6\uff0c\u503c\u8d8a\u5927\u8f6c\u5f2f\u8d8a\u7075\u654f\uff08\u00b0/tick\uff09")).defaultValue(10.0).min(0.0).sliderMax(180.0).build());
        this.l = this.w.add((Setting)((DoubleSetting.Builder)((DoubleSetting.Builder)new DoubleSetting.Builder().name(b_0.a("\u5281\u7777\u8d11\u7977", 204))).description(b_0.a("\u98a3\u8831\u8d92\u5ff9\u8da2\u8e57\u76f9\u63ad\u5230\u8da0\u79c6\uff75\u572a\uff74\uff71\u5041\u8df7\u595a\u98a3\u8831\u8df7\u5e0e\u6eac", 125))).defaultValue(6.0).min(1.0).sliderMax(32.0).build());
        this.E = 0L;
        this.y = new ah_0(this);
        this.z = new ag_0(this);
        this.a(bb.h, this::C);
        this.a(bb.i, this::E);
    }

    public void onActivate() {
        if (!this.h()) {
            return;
        }
        bq.f();
        this.a_();
    }

    @Override
    protected void a_() {
        this.A();
        GameType class_19342 = this.mc.gameMode.getPlayerMode();
        if (class_19342 == GameType.SPECTATOR || class_19342 == GameType.ADVENTURE) {
            return;
        }
        this.t = bx.a(() -> {
            this.t = null;
            if (this.B) {
                this.warning(b_0.a("\u5471\u52f6", 94), new Object[0]);
                this.m = bb.h;
            } else {
                this.warning(b_0.a("\u5e38\u8f11\u54e1\u5266", 206), new Object[0]);
                this.a_();
            }
        }, 1000L, TimeUnit.MILLISECONDS);
    }

    private void C() {
        boolean bl2;
        if (!((Boolean)this.g.get()).booleanValue()) {
            this.warning(b_0.a("\u5d05\u5ff7\u54d8\u6517\u525f\u526c\u6ad6\u5ff8", 247), new Object[0]);
            this.D();
            return;
        }
        ItemStack class_17992 = this.mc.player.getItemBySlot(EquipmentSlot.CHEST);
        if (class_17992.getItem() != Items.ELYTRA) {
            return;
        }
        if (this.mc.player.onGround()) {
            this.mc.options.keyJump.setDown(true);
            return;
        }
        this.mc.options.keyJump.setDown(false);
        if (!this.mc.player.isFallFlying()) {
            if (this.mc.player.fallDistance <= 0.0) {
                return;
            }
            long l2 = System.currentTimeMillis();
            if (l2 - this.D > 500L) {
                this.D = l2;
                this.mc.getConnection().send((Packet)new ServerboundPlayerCommandPacket((Entity)this.mc.player, ServerboundPlayerCommandPacket.Action.START_FALL_FLYING));
            }
            return;
        }
        this.mc.player.setXRot(-80.0f);
        boolean bl3 = bl2 = this.mc.player.getDeltaMovement().y < 1.0;
        if (bl2) {
            if (this.mc.player.getY() < (double)((Integer)this.d.get() + (Integer)this.c.get())) {
                this.z.c();
            } else {
                this.E = System.currentTimeMillis();
                if (this.mc.player.isFallFlying()) {
                    this.D();
                    this.warning(b_0.a("\u8d45\u98ec\u5bbe\u6be7", 50), new Object[0]);
                }
            }
        }
    }

    private void D() {
        BlockPos class_23382;
        this.y.a(((BlockPos)this.a.get()).getX(), ((BlockPos)this.a.get()).getZ(), (Integer)this.b.get() * 16, (Boolean)this.e.get());
        if (this.A != null && this.A.a == (class_23382 = (BlockPos)this.a.get()).getX() && this.A.b == class_23382.getZ()) {
            double d2 = this.y.a(this.mc.player.getX(), this.mc.player.getZ());
            this.y.a(d2);
            this.warning("\u6062\u590d\u4e0a\u6b21\u626b\u56fe\u8fdb\u5ea6\uff08\u03b8=%.2f\uff0c\u4e0a\u6b21\u8fdb\u5ea6 \u03b8=%.2f\uff09", new Object[]{d2, this.A.c});
        }
        this.z.a();
        this.m = bb.i;
    }

    private void E() {
        if (((Boolean)this.g.get()).booleanValue()) {
            if (!this.mc.player.isFallFlying()) {
                this.m = bb.h;
                return;
            }
            this.z.b();
            this.a(true);
            this.G();
        }
        this.y.a();
        this.H();
    }

    private void F() {
        String string;
        String string2 = bq.b();
        ae_0 ae_02 = af_0.a(string2, string = bq.a());
        if (ae_02 != null) {
            this.a.set(new BlockPos(ae_02.a, 0, ae_02.b));
        }
        this.A = ae_02;
    }

    public void w() {
        this.F();
        this.B = true;
    }

    public void x() {
        this.B = false;
        if (this.isActive()) {
            this.I();
        }
    }

    private boolean G() {
        ItemStack class_17993 = this.mc.player.getItemBySlot(EquipmentSlot.CHEST);
        boolean bl2 = class_17993.getItem() != Items.ELYTRA || class_17993.getMaxDamage() - class_17993.getDamageValue() <= 2;
        long l2 = System.currentTimeMillis();
        if (bl2 && l2 - this.C > 1000L) {
            ItemStack class_17994 = this.a((ItemStack class_17992) -> class_17992.getItem() == Items.ELYTRA && class_17992.getMaxDamage() - class_17992.getDamageValue() > 2);
            if (class_17994.isEmpty()) {
                this.warning(b_0.a("\u807b\u53b2\u4e9a\u7633\u972f\u7f72\u80a7\u4ef2\u759f\u51fe\u4e31\uffb6", 183), new Object[0]);
            } else if (((Boolean)this.f.get()).booleanValue()) {
                InvUtils.move().from(this.t()).toArmor(2);
                this.C = l2;
                return false;
            }
        }
        return true;
    }

    @EventHandler
    private void onRender3D(Render3DEvent render3DEvent) {
        double d2;
        double d3;
        double d4;
        if (!this.h()) {
            return;
        }
        double d5 = (double)((Integer)this.b.get() * 16) / (Math.PI * 2);
        boolean bl2 = (Boolean)this.e.get();
        double d6 = this.y.c();
        double d7 = this.y.d();
        double d8 = this.z.e() - (double)((Integer)this.c.get()).intValue() / 2.0;
        double d9 = this.y.b();
        double d10 = 0.05;
        double d11 = d4 = bl2 ? d10 : -d10;
        if ((Integer)this.h.get() > 0) {
            double d12 = ((Integer)this.h.get()).intValue();
            double d13 = d12 * 0.25;
            double d14 = d12 * 0.75;
            int n2 = bl2 ? -1 : 1;
            d3 = this.a(d9, n2, d13, d5, d6, d7, bl2);
            d3 = bl2 ? Math.max(0.0, d3) : Math.min(0.0, d3);
            int n3 = bl2 ? 1 : -1;
            d2 = this.a(d9, n3, d14, d5, d6, d7, bl2);
        } else {
            d2 = d9 + (bl2 ? Math.PI * 4 : Math.PI * -4);
            d3 = 0.0;
        }
        double[] dArray = ah_0.a(d3, d5, d6, d7, bl2);
        double d15 = dArray[0];
        double d16 = dArray[1];
        double d17 = d3 + d4;
        while (bl2 ? d17 <= d2 : d17 >= d2) {
            double[] dArray2 = ah_0.a(d17, d5, d6, d7, bl2);
            double d18 = dArray2[0];
            double d19 = dArray2[1];
            boolean bl3 = bl2 ? d17 <= d9 : d17 >= d9;
            Color color = bl3 ? new Color(0, 255, 0, 180) : new Color(255, 255, 255, 180);
            render3DEvent.renderer.line(d15, d8, d16, d18, d8, d19, color);
            d15 = d18;
            d16 = d19;
            d17 += d4;
        }
    }

    @Override
    public void onDeactivate() {
        super.onDeactivate();
        this.a(false);
        bq.g();
        this.I();
    }

    private void a(boolean bl2) {
        if (this.mc.options != null && this.mc.options.keyUp != null) {
            this.mc.options.keyUp.setDown(bl2);
        }
    }

    private double a(double d2, int n2, double d3, double d4, double d5, double d6, boolean bl2) {
        double d7;
        double d8;
        if (d3 <= 0.0) {
            return d2;
        }
        double d9 = 0.05;
        double d10 = d2;
        double[] dArray = ah_0.a(d10, d4, d5, d6, bl2);
        for (double d11 = 0.0; d11 < d3; d11 += Math.sqrt(d8 * d8 + d7 * d7)) {
            d10 += (double)n2 * d9;
            if (bl2 && d10 < 0.0) {
                return 0.0;
            }
            if (!bl2 && d10 > 0.0) {
                return 0.0;
            }
            double[] dArray2 = ah_0.a(d10, d4, d5, d6, bl2);
            d8 = dArray2[0] - dArray[0];
            d7 = dArray2[1] - dArray[1];
            dArray = dArray2;
        }
        return d10;
    }

    private void H() {
        long l2 = System.currentTimeMillis();
        if (l2 - this.E >= 300000L) {
            this.I();
            this.E = l2;
        }
    }

    private void I() {
        String string = bq.b();
        String string2 = bq.a();
        if (this.A == null) {
            this.A = new ae_0();
        }
        this.A.a = ((BlockPos)this.a.get()).getX();
        this.A.b = ((BlockPos)this.a.get()).getZ();
        this.A.c = this.y.b();
        this.A.d = System.currentTimeMillis();
        this.A.e = string2;
        af_0.a(string, string2, this.A);
    }
}

