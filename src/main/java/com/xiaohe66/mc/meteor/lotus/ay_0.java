/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import com.xiaohe66.mc.meteor.lotus.b_0;
import meteordevelopment.meteorclient.settings.BlockPosSetting;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.ColorSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.Settings;
import meteordevelopment.meteorclient.settings.StringSetting;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import net.minecraft.core.BlockPos;

/*
 * Renamed from com.xiaohe66.mc.meteor.lotus.aY
 */
public class ay_0 {
    public final Settings a = new Settings();
    public final Setting<String> b;
    public final Setting<Boolean> c;
    public final Setting<BlockPos> d;
    public final Setting<Integer> e;
    public final Setting<Integer> f;
    public final Setting<SettingColor> g;
    public final Setting<Boolean> h;
    public final Setting<Integer> i;
    public final Setting<SettingColor> j;
    public final Setting<Integer> k;
    public final Setting<Boolean> l;
    public final Setting<Boolean> m;

    public ay_0(String string, BlockPos class_23382) {
        SettingGroup settingGroup = this.a.getDefaultGroup();
        this.b = settingGroup.add((Setting)((StringSetting.Builder)((StringSetting.Builder)((StringSetting.Builder)new StringSetting.Builder().name(b_0.a("\u5455\u79a8", 88))).description(b_0.a("\u744e\u4f1e\u5440\u79bd", 77))).defaultValue(string)).build());
        this.c = settingGroup.add((Setting)((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)new BoolSetting.Builder().name(b_0.a("\u5418\u751f", 55))).description(b_0.a("\u66e4\u54ed\u6ef9\u6718\u6baf\u74c8\u4f98", 203))).defaultValue(true)).build());
        this.d = settingGroup.add((Setting)((BlockPosSetting.Builder)((BlockPosSetting.Builder)((BlockPosSetting.Builder)new BlockPosSetting.Builder().name(b_0.a("\u7463\u5fa3\u5730\u6867", 96))).description(b_0.a("\u74d2\u4f82\u4efc\u5f12\u4f9c\u7fbf", 209))).defaultValue(class_23382)).build());
        this.e = settingGroup.add((Setting)((IntSetting.Builder)((IntSetting.Builder)((IntSetting.Builder)new IntSetting.Builder().name(b_0.a("\u5380\u5f4e", 202))).description(b_0.a("\u74f4\u4fa4\u53bd\u5f73\u00df\u68cb\u00de", 247))).defaultValue(128)).min(1).sliderMax(128).build());
        this.f = settingGroup.add((Setting)((IntSetting.Builder)((IntSetting.Builder)((IntSetting.Builder)new IntSetting.Builder().name(b_0.a("\u52e3\u6b50\u6595", 229))).description(b_0.a("\u74ab\u4ffb\u7e67\u7e04\u7e17\u762c\u52ae\u6b1d\u65d8\u9167\uffa4\u65d8\u5094\u8d22\u598f\u7e17\u68ee\u8d22\u5edb\u6e79", 168))).defaultValue(128)).min(4).sliderMax(256).build());
        this.g = settingGroup.add((Setting)((ColorSetting.Builder)((ColorSetting.Builder)new ColorSetting.Builder().name(b_0.a("\u7e85\u687c\u98a6\u8248", 58))).description(b_0.a("\u7424\u4f74\u7e98\u6861\u76a3\u98bb\u8255", 39))).defaultValue(new SettingColor(51, 153, 255)).build());
        this.h = settingGroup.add((Setting)((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)new BoolSetting.Builder().name(b_0.a("\u66f9\u79fd\u5328\u52f0\u60ed\u657e\u5790", 199))).description(b_0.a("\u575b\u7470\u4f20\u51f6\u664d\u7949\u539c\u5244\u6059\u65ca\u5724\u76f7\u9aab\u4edd", 115))).defaultValue(false)).build());
        this.i = settingGroup.add((Setting)((IntSetting.Builder)((IntSetting.Builder)((IntSetting.Builder)new IntSetting.Builder().name(b_0.a("\u62e3\u6347\u957c\u961c", 136))).description(b_0.a("\u621b\u63bf\u539f\u5247\u605a\u65c9\u5727\u76f4\u9584\u96e4\uff78\u0004\u0019\u0013\u001b\uff79\uff7cB@P\u0004\u0019\u0013\u001bPMPA\u79a2", 112))).defaultValue(40)).min(1).sliderMax(100).build());
        this.j = settingGroup.add((Setting)((ColorSetting.Builder)((ColorSetting.Builder)new ColorSetting.Builder().name(b_0.a("\u5365\u52bd\u60a0\u6533\u57dd\u9816\u82f8", 138))).description(b_0.a("\u53d3\u520b\u6016\u6585\u576b\u9ae4\u4e92\u76b8\u6e0e\u67ef\u98a0\u824e", 60))).defaultValue(new SettingColor(255, 0, 255, 100)).build());
        this.k = settingGroup.add((Setting)((IntSetting.Builder)((IntSetting.Builder)((IntSetting.Builder)new IntSetting.Builder().name(b_0.a("\u6e90\u6771\u4ea8\u96f2", 162))).description(b_0.a("\u678f\u5995\u6ebd\u675c\u760b\u5360\u52b8\u60a5\u6536\u57d8\u65ff\u9140\uff83\u4f97\u51c7\u6ebd\u675c\u7934\u7326\u5b39\u8f5e\u760b", 143))).defaultValue(6666)).min(1).sliderMax(66666).build());
        this.l = settingGroup.add((Setting)((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)new BoolSetting.Builder().name(b_0.a("\u90e4\u892d\u6ed9\u6738", 235))).description(b_0.a("\u534e\u5296\u608b\u6518\u57f6\u9a79\u4e0f\u668e\u5487\u90ae\u8967\u669f\u799b", 161))).defaultValue(true)).build());
        this.m = settingGroup.add((Setting)((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)new BoolSetting.Builder().name(b_0.a("\u5494\u7751\u5cb0\u75a0\u72d6", 191))).description("\u5bf9\u4ec5\u67091\u683c\u51c0\u7a7a\u7684\u4f4d\u7f6e(\u8718\u86db/\u6d1e\u7a74\u8718\u86db/\u8839\u866b/\u672b\u5f71\u87a8)\u4e5f\u663e\u793a\u4e3a\u53ef\u5237\u602a\u65b9\u5757")).defaultValue(false)).build());
    }
}

