/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import com.xiaohe66.mc.meteor.lotus.am;
import com.xiaohe66.mc.meteor.lotus.aq;
import com.xiaohe66.mc.meteor.lotus.b_0;
import com.xiaohe66.mc.meteor.lotus.mixin.KillAuraAccessor;
import java.io.File;
import java.io.IOException;
import java.util.Locale;
import java.util.Set;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.systems.modules.combat.KillAura;
import meteordevelopment.meteorclient.systems.modules.render.FreeLook;
import meteordevelopment.meteorclient.utils.player.ChatUtils;
import net.minecraft.client.multiplayer.ServerData;

public class bq {
    private static String a = b_0.a("\u00ad\u00ac\u00ad\u00a6", 195);
    private static String b = b_0.a("\u0012\u0013\u0012\u0019", 124);
    private static Set<Integer> c;

    public bq() {
    }

    public static String a() {
        if (MeteorClient.mc.level != null) {
            b = MeteorClient.mc.level.dimension().identifier().toString();
        }
        return b;
    }

    public static String b() {
        return a;
    }

    public static void a(boolean bl2) {
        ServerData class_6422 = MeteorClient.mc.getCurrentServer();
        if (class_6422 != null) {
            if (bl2) {
                String string = "[\\\\/:*?\"<>|]";
                a = class_6422.ip.replaceAll(string, "_");
            } else {
                a = class_6422.name;
            }
        } else {
            a = MeteorClient.mc.getSingleplayerServer() != null ? MeteorClient.mc.getSingleplayerServer().getWorldData().getLevelName() : b_0.a("\r\u0016\n\u0007\u0010", 98);
        }
    }

    public static void a(File file) {
        String string = System.getProperty("os.name").toLowerCase(Locale.ROOT);
        try {
            if (string.contains(b_0.a("/16", 88))) {
                Runtime.getRuntime().exec(new String[]{"explorer.exe", file.getAbsolutePath()});
            } else if (string.contains(b_0.a("\u0011\u001d\u001f", 124))) {
                Runtime.getRuntime().exec(new String[]{b_0.a("wh}v", 24), file.getAbsolutePath()});
            } else {
                Runtime.getRuntime().exec(new String[]{b_0.a("\u00de\u00c2\u00c1\u008b\u00c9\u00d6\u00c3\u00c8", 166), file.getAbsolutePath()});
            }
        }
        catch (IOException iOException) {
            ChatUtils.error((String)b_0.a("\u6203\u5f50\u65d7\u4ea6\u5969\u5961\u8d75pjpu#", 80), (Object[])new Object[]{iOException.getMessage()});
        }
    }

    public static Set<Integer> c() {
        if (c == null) {
            am am2 = (am)Modules.get().get(am.class);
            c = am2.a();
        }
        return c;
    }

    public static boolean a(int n2) {
        return bq.c().contains(n2);
    }

    public static void d() {
        KillAura killAura = (KillAura)Modules.get().get(KillAura.class);
        if (!killAura.isActive()) {
            ChatUtils.info((String)b_0.a("\u5fe8\u54c7\u67a8\u62c6", 232), (Object[])new Object[0]);
            KillAuraAccessor killAuraAccessor = (KillAuraAccessor)killAura;
            killAuraAccessor.getAutoSwitch().set(true);
            killAuraAccessor.getSwapBack().set(false);
            killAura.toggle();
        }
    }

    public static void e() {
        KillAura killAura = (KillAura)Modules.get().get(KillAura.class);
        if (killAura.isActive()) {
            ChatUtils.info((String)b_0.a("\u51d4\u954a\u67e7\u6289", 167), (Object[])new Object[0]);
            killAura.toggle();
        }
    }

    public static void f() {
        FreeLook freeLook = (FreeLook)Modules.get().get(FreeLook.class);
        if (!freeLook.isActive()) {
            if (freeLook.mode.get() != FreeLook.Mode.Camera) {
                freeLook.mode.set(FreeLook.Mode.Camera);
            }
            freeLook.toggle();
        }
    }

    public static void g() {
        FreeLook freeLook = (FreeLook)Modules.get().get(FreeLook.class);
        if (freeLook.isActive()) {
            freeLook.toggle();
        }
    }

    public static void h() {
        aq aq2 = (aq)Modules.get().get(aq.class);
        aq2.a();
    }

    public static void i() {
        aq aq2 = (aq)Modules.get().get(aq.class);
        if (aq2.isActive()) {
            aq2.toggle();
        }
    }
}

