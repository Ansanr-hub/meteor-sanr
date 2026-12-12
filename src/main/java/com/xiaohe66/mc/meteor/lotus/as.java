/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import com.xiaohe66.mc.meteor.lotus.ax_0;
import com.xiaohe66.mc.meteor.lotus.ay_0;
import com.xiaohe66.mc.meteor.lotus.az_0;
import com.xiaohe66.mc.meteor.lotus.b_0;
import com.xiaohe66.mc.meteor.lotus.bh;
import com.xiaohe66.mc.meteor.lotus.bj;
import com.xiaohe66.mc.meteor.lotus.bn;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.gui.GuiTheme;
import meteordevelopment.meteorclient.gui.renderer.GuiRenderer;
import meteordevelopment.meteorclient.gui.widgets.WWidget;
import meteordevelopment.meteorclient.gui.widgets.containers.WSection;
import meteordevelopment.meteorclient.gui.widgets.containers.WTable;
import meteordevelopment.meteorclient.gui.widgets.containers.WVerticalList;
import meteordevelopment.meteorclient.gui.widgets.pressable.WButton;
import meteordevelopment.meteorclient.gui.widgets.pressable.WCheckbox;
import meteordevelopment.meteorclient.gui.widgets.pressable.WMinus;
import meteordevelopment.meteorclient.renderer.Renderer3D;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.ColorSetting;
import meteordevelopment.meteorclient.settings.DoubleSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.systems.modules.render.Freecam;
import meteordevelopment.meteorclient.utils.misc.Pool;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.meteorclient.utils.world.BlockUtils;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LightLayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Position;
import net.minecraft.world.phys.Vec3;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.client.gui.screens.Screen;

public class as
extends Module {
    public final SettingGroup a;
    public final SettingGroup b;
    public final BoolSetting c;
    public final Setting<Integer> d;
    public final Setting<Integer> e;
    public final Setting<Boolean> f;
    public final Setting<Integer> g;
    public final Setting<Boolean> h;
    public final Setting<Boolean> i;
    public final Setting<Double> j;
    public final Setting<SettingColor> k;
    public final Setting<SettingColor> l;
    public final Setting<Boolean> m;
    public final List<ay_0> n;
    public final Map<ay_0, List<BlockPos>> o;
    public final Map<ay_0, Integer> p;
    public final Pool<ax_0> q;
    public final List<ax_0> r;
    private static final boolean[][] s = new boolean[][]{{true, true, true, false, true, true, true}, {false, false, true, false, false, true, false}, {true, false, true, true, true, false, true}, {true, false, true, true, false, true, true}, {false, true, true, true, false, true, false}, {true, true, false, true, false, true, true}, {true, true, false, true, true, true, true}, {true, false, true, false, false, true, false}, {true, true, true, true, true, true, true}, {true, true, true, true, false, true, true}};
    private static final double[][][] t = new double[10][7][4];
    public final double[] u;

    public as() {
        super(bh.d, b_0.a("\u00fa\u75b3\u7599\u8f29\u5205", 172), b_0.a("\u66a0\u79a4\u6527\u57c9\u4e30\u5e38\u7bd7\u7e39\u5412\u52a9\u60b4\u9850\u96f7\u53a4\u5741", 158));
        this.a = this.settings.getDefaultGroup();
        this.b = this.settings.createGroup(b_0.a("\u4e42\u5e4a\u66d2\u79d6", 236));
        this.c = (BoolSetting)this.b.add((Setting)((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)new BoolSetting.Builder().name(b_0.a("\u4eaa\u5ea2\u663a\u793e", 4))).description(b_0.a("\u6ea3\u6742\u4e3f\u5e37\u65e1\u50ad", 145))).defaultValue(true)).onChanged(this::a)).build());
        this.d = this.b.add((Setting)((IntSetting.Builder)((IntSetting.Builder)((IntSetting.Builder)new IntSetting.Builder().name(b_0.a("\u6cda\u5e9d\u83ed\u561a", 238))).description(b_0.a("\u6c5c\u5e1b\u6203\u63a7\u836b\u569c\uff60\u6854\uff61", 104))).defaultValue(32)).min(1).sliderMax(64).build());
        this.e = this.b.add((Setting)((IntSetting.Builder)((IntSetting.Builder)((IntSetting.Builder)new IntSetting.Builder().name(b_0.a("\u57a0\u76d6\u8321\u56d6", 34))).description(b_0.a("\u5764\u7612\u628d\u6329\u83e5\u5612\uffee\u68da\uffef", 230))).defaultValue(24)).min(1).sliderMax(64).build());
        this.f = this.b.add((Setting)((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)new BoolSetting.Builder().name(b_0.a("\u90d8\u8911\u66e9\u79ed", 215))).description(b_0.a("\u5146\u8bbf\u9008\u8fc0\u65be\u5750\u770c\u5237\u6639\u793d", 7))).defaultValue(false)).build());
        this.g = this.b.add((Setting)((IntSetting.Builder)((IntSetting.Builder)((IntSetting.Builder)new IntSetting.Builder().name(b_0.a("\u5211\u600c\u962e\u501a", 38))).description("\u4f4e\u4e8e\u6b64\u4eae\u5ea6\u53ef\u80fd\u5237\u602a\uff08\u539f\u72481.21\u4e3a0, \u65e7\u7248\u4e3a7, \u4e0b\u754c\u732a\u4eba\u4e3a11\uff09")).defaultValue(0)).min(0).sliderMax(15).build());
        this.h = this.b.add((Setting)((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)new BoolSetting.Builder().name(b_0.a("\u661d\u7919\u659a\u6865", 35))).description(b_0.a("\u539c\u9684\u53d7\u5732\u66d3\u79d7\u6554\u68ab", 237))).defaultValue(true)).build());
        this.i = this.b.add((Setting)((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)new BoolSetting.Builder().name(b_0.a("\u66a5\u79a1\u65eb\u5bcc", 155))).description(b_0.a("\u66eb\u79ef\u4e7b\u5e73\u65a5\u50e9", 213))).defaultValue(true)).build());
        this.j = this.b.add((Setting)((DoubleSetting.Builder)((DoubleSetting.Builder)new DoubleSetting.Builder().name(b_0.a("\u65c3\u5be4\u5994\u5cbc", 179))).description(b_0.a("\u6591\u5bb6\u66df\u79db\u59c6\u5cee", 225))).defaultValue(0.1).min(0.01).sliderMax(0.2).decimalPlaces(2).build());
        this.k = this.b.add((Setting)((ColorSetting.Builder)((ColorSetting.Builder)new ColorSetting.Builder().name(b_0.a("\u52c4\u60d9\u986f\u8281", 243))).description(b_0.a("\u5339\u802b\u52e1\u60fc\u6520\u7652\u66e8\u79ec\u984a\u82a4", 214))).defaultValue(new SettingColor(200, 0, 0)).build());
        this.l = this.b.add((Setting)((ColorSetting.Builder)((ColorSetting.Builder)new ColorSetting.Builder().name(b_0.a("\u5b90\u5171\u9885\u826b", 25))).description(b_0.a("\u4e53\u5e5b\u5b74\u5195\u650b\u7679\u66c3\u79c7\u9861\u828f", 253))).defaultValue(new SettingColor(0, 200, 0)).build());
        this.m = this.b.add((Setting)((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)new BoolSetting.Builder().name(b_0.a("\u5406\u77c3\u5c22\u7532\u7244", 45))).description("\u5bf9\u4ec5\u67091\u683c\u51c0\u7a7a\u7684\u4f4d\u7f6e(\u8718\u86db/\u6d1e\u7a74\u8718\u86db/\u8839\u866b/\u672b\u5f71\u87a8)\u4e5f\u663e\u793a\u4e3a\u53ef\u5237\u602a")).defaultValue(false)).build());
        this.n = new ArrayList<ay_0>();
        this.o = new HashMap<ay_0, List<BlockPos>>();
        this.p = new HashMap<ay_0, Integer>();
        this.q = new Pool(ax_0::new);
        this.r = new ArrayList<ax_0>();
        this.u = new double[8];
    }

    @EventHandler
    private void onTick(TickEvent.Pre pre) {
        if (((Boolean)this.c.get()).booleanValue()) {
            this.q.freeAll(this.r);
            this.r.clear();
            Vec3 class_2432 = bn.a();
            int n2 = (int)Math.floor(class_2432.x);
            int n3 = (int)Math.floor(class_2432.y);
            int n4 = (int)Math.floor(class_2432.z);
            int n5 = (Integer)this.d.get();
            int n6 = (Integer)this.e.get();
            BlockPos.MutableBlockPos class_23392 = new BlockPos.MutableBlockPos();
            for (int i2 = n2 - n5; i2 <= n2 + n5; ++i2) {
                for (int i3 = n4 - n5; i3 <= n4 + n5; ++i3) {
                    for (int i4 = Math.max(this.mc.level.getMinY(), n3 - n6); i4 <= n3 + n6 && i4 <= this.mc.level.getHeight(); ++i4) {
                        BlockPos class_23382;
                        class_23392.set(i2, i4, i3);
                        BlockState class_26802 = this.mc.level.getBlockState((BlockPos)class_23392);
                        if (!class_26802.isAir() && bj.c(class_26802)) continue;
                        BlockUtils.MobSpawn mobSpawn = this.a((BlockPos)class_23392, class_26802, (Integer)this.g.get());
                        if (mobSpawn == BlockUtils.MobSpawn.Always || mobSpawn == BlockUtils.MobSpawn.Potential) {
                            if (!bj.e((BlockPos)class_23392) && !((Boolean)this.m.get()).booleanValue()) continue;
                            int n7 = this.a((BlockPos)class_23392);
                            this.r.add(((ax_0)this.q.get()).a((BlockPos)class_23392, false, n7));
                            continue;
                        }
                        if (!bj.a(class_26802, (BlockPos)class_23392) || !this.b(class_23382 = class_23392.below()) || !bj.e((BlockPos)class_23392) && !((Boolean)this.m.get()).booleanValue()) continue;
                        int n8 = this.a((BlockPos)class_23392);
                        this.r.add(((ax_0)this.q.get()).a((BlockPos)class_23392, true, n8));
                    }
                }
            }
        }
        this.a();
    }

    private void a() {
        for (ay_0 ay_02 : this.n) {
            if (!((Boolean)ay_02.c.get()).booleanValue() || !((Boolean)ay_02.h.get()).booleanValue()) continue;
            Integer n2 = this.p.getOrDefault(ay_02, 0);
            if (n2 > 0) {
                this.p.put(ay_02, n2 - 1);
                continue;
            }
            this.p.put(ay_02, (Integer)ay_02.i.get());
            BlockPos class_23382 = (BlockPos)ay_02.d.get();
            int n3 = (Integer)ay_02.e.get();
            double d2 = (double)class_23382.getX() + 0.5;
            double d3 = (double)class_23382.getY() + 0.5;
            double d4 = (double)class_23382.getZ() + 0.5;
            double d5 = (double)n3 * (double)n3;
            ArrayList<BlockPos> arrayList = new ArrayList<BlockPos>();
            BlockPos.MutableBlockPos class_23392 = new BlockPos.MutableBlockPos();
            int n4 = class_23382.getX() - n3;
            int n5 = class_23382.getX() + n3;
            int n6 = Math.max(this.mc.level.getMinY(), class_23382.getY() - n3);
            int n7 = Math.min(this.mc.level.getHeight(), class_23382.getY() + n3);
            int n8 = class_23382.getZ() - n3;
            int n9 = class_23382.getZ() + n3;
            for (int i2 = n4; i2 <= n5; ++i2) {
                for (int i3 = n8; i3 <= n9; ++i3) {
                    for (int i4 = n6; i4 <= n7; ++i4) {
                        double d6 = (double)i2 + 0.5 - d2;
                        double d7 = (double)i4 + 0.5 - d3;
                        double d8 = (double)i3 + 0.5 - d4;
                        if (d6 * d6 + d7 * d7 + d8 * d8 > d5) continue;
                        class_23392.set(i2, i4, i3);
                        BlockState class_26802 = this.mc.level.getBlockState((BlockPos)class_23392);
                        if (!this.a(class_26802, (BlockPos)class_23392)) continue;
                        class_23392.set(i2, i4 + 1, i3);
                        BlockState class_26803 = this.mc.level.getBlockState((BlockPos)class_23392);
                        if (!bj.a(class_26803, (BlockPos)class_23392) || bj.c(class_26803) || !bj.e((BlockPos)class_23392) && !((Boolean)ay_02.m.get()).booleanValue()) continue;
                        arrayList.add(new BlockPos(i2, i4, i3));
                    }
                }
            }
            this.o.put(ay_02, arrayList);
        }
    }

    @EventHandler
    private void onRender(Render3DEvent render3DEvent) {
        Renderer3D renderer3D = (Boolean)this.f.get() != false ? render3DEvent.renderer : render3DEvent.depthRenderer;
        Direction class_23502 = this.b();
        for (ax_0 object : this.r) {
            this.a(renderer3D, object, class_23502);
        }
        for (ay_0 ay_02 : this.n) {
            if (!((Boolean)ay_02.c.get()).booleanValue()) continue;
            this.b(renderer3D, ay_02);
            if (!((Boolean)ay_02.h.get()).booleanValue()) continue;
            Renderer3D renderer3D2 = (Boolean)ay_02.l.get() != false ? render3DEvent.renderer : render3DEvent.depthRenderer;
            this.a(renderer3D2, ay_02);
        }
    }

    private void a(Renderer3D renderer3D, ax_0 ax_02, Direction class_23502) {
        Color color = ax_02.d ? (Color)this.l.get() : (Color)this.k.get();
        double d2 = ax_02.b + 0.01;
        if (((Boolean)this.h.get()).booleanValue() && !ax_02.d) {
            this.a(renderer3D, ax_02, color, d2);
        }
        if (((Boolean)this.i.get()).booleanValue()) {
            this.a(renderer3D, ax_02, color, d2, class_23502);
        }
    }

    private void a(Renderer3D renderer3D, ax_0 ax_02, Color color, double d2) {
        double d3 = 0.05;
        renderer3D.line(ax_02.a + d3, d2, ax_02.c + d3, ax_02.a + 1.0 - d3, d2, ax_02.c + d3, color);
        renderer3D.line(ax_02.a + 1.0 - d3, d2, ax_02.c + d3, ax_02.a + 1.0 - d3, d2, ax_02.c + 1.0 - d3, color);
        renderer3D.line(ax_02.a + 1.0 - d3, d2, ax_02.c + 1.0 - d3, ax_02.a + d3, d2, ax_02.c + 1.0 - d3, color);
        renderer3D.line(ax_02.a + d3, d2, ax_02.c + 1.0 - d3, ax_02.a + d3, d2, ax_02.c + d3, color);
    }

    private void a(Renderer3D renderer3D, ax_0 ax_02, Color color, double d2, Direction class_23502) {
        double d3 = ax_02.a + 0.5;
        double d4 = ax_02.c + 0.5;
        double d5 = (Double)this.j.get();
        if (ax_02.e >= 0 && ax_02.e <= 9) {
            this.a(d3, d4, d5, class_23502, this.u);
            this.a(renderer3D, color, this.u, d2, ax_02.e);
        } else if (ax_02.e >= 10 && ax_02.e <= 15) {
            double d6;
            double d7;
            double d8;
            double d9 = 0.05;
            double d10 = d5 * 0.9;
            double d11 = d10 + d9;
            double d12 = switch (class_23502) {
                case Direction.NORTH -> {
                    d8 = d3 - d11 - 0.1;
                    d7 = d4;
                    d6 = d3 + d11 - 0.1;
                    yield d4;
                }
                case Direction.SOUTH -> {
                    d8 = d3 - d11 + 0.1;
                    d7 = d4;
                    d6 = d3 + d11 + 0.1;
                    yield d4;
                }
                case Direction.WEST -> {
                    d8 = d3;
                    d7 = d4 - d11 + 0.1;
                    d6 = d3;
                    yield d4 + d11 + 0.1;
                }
                case Direction.EAST -> {
                    d8 = d3;
                    d7 = d4 - d11 - 0.1;
                    d6 = d3;
                    yield d4 + d11 - 0.1;
                }
                default -> {
                    d8 = d3 - d11;
                    d7 = d4;
                    d6 = d3 + d11;
                    yield d4;
                }
            };
            if (class_23502 == Direction.NORTH || class_23502 == Direction.EAST) {
                this.a(d6, d12, d10, class_23502, this.u);
                this.a(renderer3D, color, this.u, d2, ax_02.e % 10);
                this.a(d8, d7, d10, class_23502, this.u);
                this.a(renderer3D, color, this.u, d2, ax_02.e / 10);
            } else {
                this.a(d6, d12, d10, class_23502, this.u);
                this.a(renderer3D, color, this.u, d2, ax_02.e / 10);
                this.a(d8, d7, d10, class_23502, this.u);
                this.a(renderer3D, color, this.u, d2, ax_02.e % 10);
            }
        }
    }

    private void a(double d2, double d3, double d4, Direction class_23502, double[] dArray) {
        double d5 = d4 * 2.0;
        switch (class_23502) {
            case NORTH: {
                dArray[0] = d2 - d4;
                dArray[1] = d3 - d5;
                dArray[2] = d2 + d4;
                dArray[3] = d3 - d5;
                dArray[4] = d2 + d4;
                dArray[5] = d3 + d5;
                dArray[6] = d2 - d4;
                dArray[7] = d3 + d5;
                break;
            }
            case SOUTH: {
                dArray[0] = d2 + d4;
                dArray[1] = d3 + d5;
                dArray[2] = d2 - d4;
                dArray[3] = d3 + d5;
                dArray[4] = d2 - d4;
                dArray[5] = d3 - d5;
                dArray[6] = d2 + d4;
                dArray[7] = d3 - d5;
                break;
            }
            case WEST: {
                dArray[0] = d2 - d5;
                dArray[1] = d3 + d4;
                dArray[2] = d2 - d5;
                dArray[3] = d3 - d4;
                dArray[4] = d2 + d5;
                dArray[5] = d3 - d4;
                dArray[6] = d2 + d5;
                dArray[7] = d3 + d4;
                break;
            }
            case EAST: {
                dArray[0] = d2 + d5;
                dArray[1] = d3 - d4;
                dArray[2] = d2 + d5;
                dArray[3] = d3 + d4;
                dArray[4] = d2 - d5;
                dArray[5] = d3 + d4;
                dArray[6] = d2 - d5;
                dArray[7] = d3 - d4;
                break;
            }
            default: {
                dArray[0] = d2 - d4;
                dArray[1] = d3 - d5;
                dArray[2] = d2 + d4;
                dArray[3] = d3 - d5;
                dArray[4] = d2 + d4;
                dArray[5] = d3 + d5;
                dArray[6] = d2 - d4;
                dArray[7] = d3 + d5;
            }
        }
    }

    private void a(Renderer3D renderer3D, Color color, double[] dArray, double d2, int n2) {
        double d3 = dArray[0];
        double d4 = dArray[1];
        double d5 = dArray[2];
        double d6 = dArray[3];
        double d7 = dArray[6];
        double d8 = dArray[7];
        double d9 = d5 - d3;
        double d10 = d6 - d4;
        double d11 = (d7 - d3) * 0.5;
        double d12 = (d8 - d4) * 0.5;
        boolean[] blArray = s[n2];
        double[][] dArray2 = t[n2];
        for (int i2 = 0; i2 < 7; ++i2) {
            if (!blArray[i2]) continue;
            double[] dArray3 = dArray2[i2];
            double d13 = d3 + dArray3[0] * d9 + dArray3[1] * d11;
            double d14 = d4 + dArray3[0] * d10 + dArray3[1] * d12;
            double d15 = d3 + dArray3[2] * d9 + dArray3[3] * d11;
            double d16 = d4 + dArray3[2] * d10 + dArray3[3] * d12;
            this.a(renderer3D, color, d13, d2, d14, d15, d2, d16);
        }
    }

    private void a(Renderer3D renderer3D, Color color, double d2, double d3, double d4, double d5, double d6, double d7) {
        double d8 = d5 - d2;
        double d9 = d7 - d4;
        double d10 = Math.sqrt(d8 * d8 + d9 * d9);
        if (d10 < 1.0E-4) {
            return;
        }
        double d11 = d8 / d10;
        double d12 = d9 / d10;
        double d13 = -d12 * 0.025;
        double d14 = d11 * 0.025;
        double d15 = d2 + d13;
        double d16 = d4 + d14;
        double d17 = d2 - d13;
        double d18 = d4 - d14;
        double d19 = d5 - d13;
        double d20 = d7 - d14;
        double d21 = d5 + d13;
        double d22 = d7 + d14;
        renderer3D.quad(d15, d3, d16, d17, d3, d18, d19, d6, d20, d21, d6, d22, color);
    }

    private void a(Renderer3D renderer3D, ay_0 ay_02) {
        List<BlockPos> list = this.o.get(ay_02);
        if (list == null || list.isEmpty()) {
            return;
        }
        Color color = (Color)ay_02.j.get();
        Color color2 = new Color(color.r, color.g, color.b, Math.min(255, color.a + 100));
        Vec3 class_2432 = bn.a();
        double d2 = class_2432.x;
        double d3 = class_2432.y;
        double d4 = class_2432.z;
        int n2 = Math.min(list.size(), (Integer)ay_02.k.get());
        ArrayList<BlockPos> arrayList = new ArrayList<BlockPos>(list);
        arrayList.sort((class_23382, class_23383) -> {
            double d5 = class_23382.distToLowCornerSqr(d2, d3, d4);
            double d6 = class_23383.distToLowCornerSqr(d2, d3, d4);
            return Double.compare(d5, d6);
        });
        for (int i2 = 0; i2 < n2; ++i2) {
            BlockPos class_23384 = (BlockPos)arrayList.get(i2);
            double d5 = class_23384.getX();
            double d6 = class_23384.getY();
            double d7 = class_23384.getZ();
            double d8 = d6 + 1.005;
            renderer3D.quad(d5, d8, d7, d5, d8, d7 + 1.0, d5 + 1.0, d8, d7 + 1.0, d5 + 1.0, d8, d7, color);
            renderer3D.line(d5, d8, d7, d5 + 1.0, d8, d7, color2);
            renderer3D.line(d5 + 1.0, d8, d7, d5 + 1.0, d8, d7 + 1.0, color2);
            renderer3D.line(d5 + 1.0, d8, d7 + 1.0, d5, d8, d7 + 1.0, color2);
            renderer3D.line(d5, d8, d7 + 1.0, d5, d8, d7, color2);
        }
    }

    private void b(Renderer3D renderer3D, ay_0 ay_02) {
        double d2;
        double d3;
        double d4;
        double d5;
        double d6;
        double d7;
        double d8;
        int n2;
        BlockPos class_23382 = (BlockPos)ay_02.d.get();
        double d9 = (double)class_23382.getX() + 0.5;
        double d10 = (double)class_23382.getY() + 0.5;
        double d11 = (double)class_23382.getZ() + 0.5;
        double d12 = ((Integer)ay_02.e.get()).intValue();
        int n3 = (Integer)ay_02.f.get();
        Color color = (Color)ay_02.g.get();
        int n4 = Math.max(2, n3 / 2);
        for (n2 = 1; n2 < n4; ++n2) {
            d8 = Math.PI * (double)n2 / (double)n4;
            double d13 = d10 + d12 * Math.cos(d8);
            double d14 = d12 * Math.sin(d8);
            for (int i2 = 0; i2 < n3; ++i2) {
                d7 = Math.PI * 2 * (double)i2 / (double)n3;
                d6 = Math.PI * 2 * (double)((i2 + 1) % n3) / (double)n3;
                d5 = d9 + d14 * Math.cos(d7);
                d4 = d11 + d14 * Math.sin(d7);
                d3 = d9 + d14 * Math.cos(d6);
                d2 = d11 + d14 * Math.sin(d6);
                renderer3D.line(d5, d13, d4, d3, d13, d2, color);
            }
        }
        for (n2 = 0; n2 < n3; ++n2) {
            d8 = Math.PI * 2 * (double)n2 / (double)n3;
            for (int i3 = 0; i3 < n4; ++i3) {
                double d15 = Math.PI * (double)i3 / (double)n4;
                double d16 = Math.PI * (double)(i3 + 1) / (double)n4;
                d7 = d9 + d12 * Math.sin(d15) * Math.cos(d8);
                d6 = d10 + d12 * Math.cos(d15);
                d5 = d11 + d12 * Math.sin(d15) * Math.sin(d8);
                d4 = d9 + d12 * Math.sin(d16) * Math.cos(d8);
                d3 = d10 + d12 * Math.cos(d16);
                d2 = d11 + d12 * Math.sin(d16) * Math.sin(d8);
                renderer3D.line(d7, d6, d5, d4, d3, d2, color);
            }
        }
    }

    private int a(BlockPos class_23382) {
        return this.mc.level.getBrightness(LightLayer.BLOCK, class_23382);
    }

    private BlockUtils.MobSpawn a(BlockPos class_23382, BlockState class_26802, int n2) {
        boolean bl2;
        boolean bl3 = bl2 = class_26802.getBlock() instanceof SnowLayerBlock && (Integer)class_26802.getValue((Property)SnowLayerBlock.LAYERS) == 1;
        if (!bj.a(class_26802, class_23382) && !bl2) {
            return BlockUtils.MobSpawn.Never;
        }
        if (!BlockUtils.isValidSpawnBlock((BlockState)this.mc.level.getBlockState(class_23382.below()))) {
            return BlockUtils.MobSpawn.Never;
        }
        if (this.mc.level.getBrightness(LightLayer.BLOCK, class_23382) > n2) {
            return BlockUtils.MobSpawn.Never;
        }
        if (this.mc.level.getBrightness(LightLayer.SKY, class_23382) > n2) {
            return BlockUtils.MobSpawn.Potential;
        }
        return BlockUtils.MobSpawn.Always;
    }

    private boolean b(BlockPos class_23382) {
        BlockState class_26802 = this.mc.level.getBlockState(class_23382);
        return class_26802.isRedstoneConductor((BlockGetter)this.mc.level, class_23382);
    }

    private boolean a(BlockState class_26802, BlockPos class_23382) {
        return class_26802.isRedstoneConductor((BlockGetter)this.mc.level, class_23382) && class_26802.canOcclude() && class_26802.isCollisionShapeFullBlock((BlockGetter)this.mc.level, class_23382);
    }

    private Direction b() {
        Freecam freecam = (Freecam)Modules.get().get(Freecam.class);
        if (freecam != null && freecam.isActive()) {
            return Direction.fromYRot((double)freecam.yaw);
        }
        return this.mc.player.getDirection();
    }

    public WWidget getWidget(GuiTheme guiTheme) {
        WVerticalList wVerticalList = guiTheme.verticalList();
        this.a(guiTheme, wVerticalList);
        return wVerticalList;
    }

    private void a(GuiTheme guiTheme, WVerticalList wVerticalList) {
        ay_0 ay_022;
        WSection wSection = (WSection)wVerticalList.add((WWidget)guiTheme.section("\u7403\u4f53\u6e32\u67d3 (" + this.n.size() + ")")).expandX().widget();
        WTable wTable = (WTable)wSection.add((WWidget)guiTheme.table()).expandX().widget();
        for (ay_0 ay_022f : this.n) {
            WCheckbox wCheckbox = (WCheckbox)wTable.add((WWidget)guiTheme.checkbox(((Boolean)ay_022f.c.get()).booleanValue())).widget();
            wCheckbox.action = () -> ay_022f.c.set(wCheckbox.checked);
            String string = (String)ay_022f.b.get() + " \u534a\u5f84=" + String.valueOf(ay_022f.e.get());
            wTable.add((WWidget)guiTheme.label(string)).expandX().widget();
            WButton wButton = (WButton)wTable.add((WWidget)guiTheme.button(GuiRenderer.EDIT)).widget();
            wButton.action = () -> this.mc.gui.setScreen((Screen)new az_0(guiTheme, ay_022f));
            WButton wButton2 = (WButton)wTable.add((WWidget)guiTheme.button(b_0.a("\u5b02\u4fd5\u52a8\u7331\u5b2e", 152))).widget();
            wButton2.action = () -> {
                Vec3 class_2432 = bn.a();
                ay_022f.d.set(BlockPos.containing((Position)class_2432));
            };
            WMinus wMinus = (WMinus)wTable.add((WWidget)guiTheme.minus()).widget();
            wMinus.action = () -> {
                this.n.remove(ay_022f);
                this.o.remove(ay_022f);
                this.p.remove(ay_022f);
                wVerticalList.clear();
                this.a(guiTheme, wVerticalList);
            };
            wTable.row();
        }
        WTable wTable2 = (WTable)wVerticalList.add((WWidget)guiTheme.table()).expandX().widget();
        WButton ay_022b = (WButton)wTable2.add((WWidget)guiTheme.button(b_0.a("\u6dd4\u528f\u742c\u4f7c", 47))).expandX().widget();
        ay_022b.action = () -> {
            Vec3 class_2432 = bn.a();
            BlockPos class_23382 = BlockPos.containing((Position)class_2432);
            this.n.add(new ay_0("\u7403\u4f53" + (this.n.size() + 1), class_23382));
            wVerticalList.clear();
            this.a(guiTheme, wVerticalList);
        };
        wTable2.row();
    }

    public CompoundTag toTag() {
        CompoundTag class_24872 = super.toTag();
        ListTag class_24992 = new ListTag();
        for (ay_0 ay_02 : this.n) {
            class_24992.add(ay_02.a.toTag());
        }
        class_24872.put(b_0.a(";8 -:-;", 72), (Tag)class_24992);
        return class_24872;
    }

    public Module fromTag(CompoundTag class_24872) {
        super.fromTag(class_24872);
        this.n.clear();
        this.o.clear();
        this.p.clear();
        if (class_24872.contains(b_0.a("\u00e2\u00e1\u00f9\u00f4\u00e3\u00f4\u00e2", 145))) {
            ListTag class_24992 = class_24872.getListOrEmpty(b_0.a("\u00ea\u00e9\u00f1\u00fc\u00eb\u00fc\u00ea", 153));
            for (Tag class_25202 : class_24992) {
                if (class_25202.getId() != 10) continue;
                ay_0 ay_02 = new ay_0("", BlockPos.ZERO);
                ay_02.a.fromTag((CompoundTag)class_25202);
                this.n.add(ay_02);
            }
        }
        return this;
    }

    private void a(boolean bl2) {
        if (!bl2) {
            this.q.freeAll(this.r);
            this.r.clear();
        }
    }

    public void onDeactivate() {
        super.onDeactivate();
        this.a(false);
        this.o.clear();
        this.p.clear();
    }

    public /* synthetic */ Object a(CompoundTag class_24872) {
        return this.fromTag(class_24872);
    }

    static {
        for (int i2 = 0; i2 <= 9; ++i2) {
            boolean[] blArray = s[i2];
            double[][] dArray = t[i2];
            if (blArray[0]) {
                dArray[0][0] = 0.0;
                dArray[0][1] = 0.0;
                dArray[0][2] = 1.0;
                dArray[0][3] = 0.0;
            }
            if (blArray[1]) {
                dArray[1][0] = 0.0;
                dArray[1][1] = 0.0;
                dArray[1][2] = 0.0;
                dArray[1][3] = 1.0;
            }
            if (blArray[2]) {
                dArray[2][0] = 1.0;
                dArray[2][1] = 0.0;
                dArray[2][2] = 1.0;
                dArray[2][3] = 1.0;
            }
            if (blArray[3]) {
                dArray[3][0] = 0.0;
                dArray[3][1] = 1.0;
                dArray[3][2] = 1.0;
                dArray[3][3] = 1.0;
            }
            if (blArray[4]) {
                dArray[4][0] = 0.0;
                dArray[4][1] = 1.0;
                dArray[4][2] = 0.0;
                dArray[4][3] = 2.0;
            }
            if (blArray[5]) {
                dArray[5][0] = 1.0;
                dArray[5][1] = 1.0;
                dArray[5][2] = 1.0;
                dArray[5][3] = 2.0;
            }
            if (!blArray[6]) continue;
            dArray[6][0] = 0.0;
            dArray[6][1] = 2.0;
            dArray[6][2] = 1.0;
            dArray[6][3] = 2.0;
        }
    }
}

