/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import com.xiaohe66.mc.meteor.lotus.b_0;
import com.xiaohe66.mc.meteor.lotus.bh;
import com.xiaohe66.mc.meteor.lotus.bq;
import com.xiaohe66.mc.meteor.lotus.o_0;
import meteordevelopment.meteorclient.gui.GuiTheme;
import meteordevelopment.meteorclient.gui.GuiThemes;
import meteordevelopment.meteorclient.gui.widgets.WWidget;
import meteordevelopment.meteorclient.gui.widgets.containers.WVerticalList;
import meteordevelopment.meteorclient.gui.widgets.pressable.WButton;
import meteordevelopment.meteorclient.pathing.PathManagers;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.ProvidedStringSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.Settings;
import meteordevelopment.meteorclient.systems.config.Config;
import meteordevelopment.meteorclient.systems.hud.Hud;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.utils.PostInit;

public class ak
extends Module {
    public final SettingGroup b;
    public final Setting<String> a;
    public final Setting<Boolean> c;

    public ak() {
        super(bh.d, b_0.a("\u00a1\u5610\u96a8\u53fb", 237), b_0.a("\u0090\u00b3\u00a8\u00a9\u00af\u5621\u9699\u53ca\u00f0\u00fc\u65f3\u63dd\u5621\u9699\u53ca\u51aa\u4e0a\u630e\u4e2a\u30de\u00f4\u6628\u656c\u8b31\u8adc\u54d2\u97dc\u895d\u9111\u656c\u628f\u5fdc\u009b\u0089\u0095\u00f5", 220));
        this.b = this.settings.getDefaultGroup();
        this.a = this.b.add((Setting)((ProvidedStringSetting.Builder)((ProvidedStringSetting.Builder)((ProvidedStringSetting.Builder)((ProvidedStringSetting.Builder)new ProvidedStringSetting.Builder().name(b_0.a("\u8bbe\u8a53", 83))).description(b_0.a("\u902b\u62cb\u89a3\u5282\u8f5f\u76a6\u8bcf\u8a22\u65a5\u4ed4\uff2e\u4fcc\u651b\u542c\u81c8\u528a\u91ef\u8f5f", 34))).defaultValue(b_0.a("\u00cd\u00d0\u00cb\u00c5\u00cb\u00cc", 162))).supplier(o_0.a::c).onChanged(o_0.a::b)).build());
        this.c = this.b.add((Setting)((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)new BoolSetting.Builder().name(b_0.a("\u53fa\u6da4\u81c6\u5bb6\u4e65\u5b7b\u4f7f", 44))).description(b_0.a("\u5235\u90c2\u54c5\u00e7\u00eb\u57e3\u54e4\u5263\u6ef3\u62c4\u54c5\u8121\u5263\u531d\u6d43\u8121\u5b51\u4e82\u5b9c\u4f98", 203))).defaultValue(true)).build());
    }

    @PostInit
    public static void a() {
        o_0.a.a();
        Modules modules = Modules.get();
        for (Module module2f : modules.getAll()) {
            o_0.a.a(module2f);
        }
        o_0.a.a(b_0.a("\u0085\u0089\u0088\u0080\u008f\u0081", 230), Config.get().settings);
        o_0.a.a(b_0.a("\u009f\u008d\u0091", 248), GuiThemes.get().settings);
        o_0.a.a(b_0.a("\u00df\u00f5\u00e4", 128), Hud.get().settings);
        Settings settings = PathManagers.get().getSettings().get();
        o_0.a.a(b_0.a("OL_DYBCH", 45), settings);
        ak module2 = (ak)modules.get(ak.class);
        if (module2 != null && ((Boolean)module2.c.get()).booleanValue()) {
            Config.get().customFont.set(false);
        }
    }

    public WWidget getWidget(GuiTheme guiTheme) {
        WVerticalList wVerticalList = guiTheme.verticalList();
        WButton wButton = (WButton)wVerticalList.add((WWidget)guiTheme.button(b_0.a("\u9117\u656a\u527a\u8fa7\u9197\u7fb4", 218))).expandX().widget();
        wButton.action = () -> o_0.a.a((String)this.a.get());
        WButton wButton2 = (WButton)wVerticalList.add((WWidget)guiTheme.button(b_0.a("\u62b0\u5fe3\u91ae\u7f8d\u6564\u4e15\u59da", 227))).expandX().widget();
        wButton2.action = () -> bq.a(o_0.a.d().toFile());
        return wVerticalList;
    }

    public void onActivate() {
        this.toggle();
    }
}

