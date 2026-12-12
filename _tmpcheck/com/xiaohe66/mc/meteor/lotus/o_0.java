/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import com.xiaohe66.mc.meteor.lotus.ak;
import com.xiaohe66.mc.meteor.lotus.b_0;
import com.xiaohe66.mc.meteor.lotus.bh;
import com.xiaohe66.mc.meteor.lotus.br;
import com.xiaohe66.mc.meteor.lotus.mixin.ModuleAccessor;
import com.xiaohe66.mc.meteor.lotus.mixin.SettingAccessor;
import com.xiaohe66.mc.meteor.lotus.p_0;
import com.xiaohe66.mc.meteor.lotus.q_0;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.attribute.FileAttribute;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.stream.Stream;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.Settings;
import meteordevelopment.meteorclient.systems.hud.Hud;
import meteordevelopment.meteorclient.systems.hud.HudElement;
import meteordevelopment.meteorclient.systems.hud.HudElementInfo;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.utils.player.ChatUtils;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/*
 * Renamed from com.xiaohe66.mc.meteor.lotus.O
 */
public class o_0 {
    private static final Logger b = LoggerFactory.getLogger(o_0.class);
    public static final o_0 a = new o_0();
    private static final String c = "Lotus-i18n-origin.properties";
    private static final String d = "Lotus-i18n-";
    private static final String e = "Lotus-i18n-missing.properties";
    private static final String f = "Lotus-i18n-missing_lotus.properties";
    public final Properties g = new Properties();
    public final Properties h = new Properties();
    public final List<p_0> i = new ArrayList<p_0>();
    public final Map<Setting<?>, q_0> j = new HashMap();
    public String k;

    public o_0() {
        this.e();
    }

    public void a() {
        ak ak2 = (ak)Modules.get().get(ak.class);
        this.k = (String)ak2.a.get();
        this.a(this.k);
    }

    public void a(HudElement hudElement) {
        HudElementInfo hudElementInfo = hudElement.info;
        if (hudElementInfo.group == Hud.GROUP) {
            String string = "hud-" + hudElementInfo.name;
            a.a(string, hudElement.settings);
        }
    }

    public void a(Module module) {
        if (StringUtils.isBlank((CharSequence)module.name)) {
            return;
        }
        String string = br.a(module.addon);
        String string2 = this.a(string, module.name);
        String string3 = this.b(string, module.name);
        String string4 = module.title == null ? "" : module.title;
        String string5 = module.description == null ? "" : module.description;
        this.g.setProperty(string2, string4);
        this.g.setProperty(string3, string5);
        this.i.add(new p_0(module, string4, string5, string2, string3));
        this.a(module, string2, string3, string4, string5);
        this.a(string2, module.settings);
    }

    public void a(String string, Settings settings) {
        for (SettingGroup settingGroup : settings) {
            for (Setting setting : settingGroup) {
                this.a(string, setting);
            }
        }
    }

    public void a(String string, Setting<?> setting) {
        if (StringUtils.isBlank((CharSequence)setting.name)) {
            return;
        }
        String string2 = this.a(string, setting.name);
        String string3 = this.b(string, setting.name);
        String string4 = setting.title == null ? "" : setting.title;
        String string5 = setting.description == null ? "" : setting.description;
        this.g.setProperty(string2, string4);
        this.g.setProperty(string3, string5);
        this.j.put(setting, new q_0(setting, string4, string5, string2, string3));
        this.a(setting, string2, string3, string4, string5);
    }

    public void a(Settings settings) {
        for (SettingGroup settingGroup : settings) {
            for (Setting setting : settingGroup) {
                this.j.remove(setting);
            }
        }
    }

    private void a(Module module, String string, String string2, String string3, String string4) {
        String string5 = this.c(string, string3);
        String string6 = this.c(string2, string4);
        ((ModuleAccessor)module).setTitle(string5);
        ((ModuleAccessor)module).setDescription(string6);
    }

    private void a(Setting<?> setting, String string, String string2, String string3, String string4) {
        String string5 = this.c(string, string3);
        String string6 = this.c(string2, string4);
        ((SettingAccessor)setting).setTitle(string5);
        ((SettingAccessor)setting).setDescription(string6);
    }

    private String c(String string, String string2) {
        if (b_0.a("_BYWY^", 48).equals(this.k)) {
            return string2;
        }
        return this.h.getProperty(string, string2);
    }

    public void a(String string) {
        this.d(string);
        this.b(string);
    }

    public void b(String string) {
        this.k = string;
        for (p_0 record : this.i) {
            this.a(record.a, record.d, record.e, record.b, record.c);
        }
        for (q_0 q_02 : this.j.values()) {
            this.a(q_02.a, q_02.d, q_02.e, q_02.b, q_02.c);
        }
        ChatUtils.info((String)("\u91cd\u8f7d[" + string + "]\u7ed3\u675f, \u8bf7\u5173\u95ed\u754c\u9762\u91cd\u65b0\u6253\u5f00"), (Object[])new Object[0]);
        this.c(string);
    }

    private void d(String string) {
        this.h.clear();
        if (b_0.a("\u00d3\u00ce\u00d5\u00db\u00d5\u00d2", 188).equals(string)) {
            this.h.putAll((Map<?, ?>)this.g);
            return;
        }
        int n2 = 0;
        try (Stream<Path> stream = Files.list(this.d());){
            List<Path> list = stream.filter(path -> {
                String string2 = path.getFileName().toString();
                return !c.equals(string2) && !e.equals(string2) && string2.startsWith(b_0.a("\u00ab\u0088\u0093\u0092\u0094\u00ca\u008e\u00d6\u00df\u0089\u00ca", 231)) && string2.endsWith("-" + string + ".properties");
            }).sorted().toList();
            for (Path path2 : list) {
                try {
                    BufferedReader bufferedReader = Files.newBufferedReader(path2, StandardCharsets.UTF_8);
                    try {
                        Properties properties = new Properties();
                        properties.load(bufferedReader);
                        this.h.putAll((Map<?, ?>)properties);
                        ++n2;
                        b.info(b_0.a("vU[^_^\u001aNH[TIV[NSUTI\u001a\\HUW\u001aAG", 58), (Object)path2.getFileName());
                    }
                    finally {
                        if (bufferedReader == null) continue;
                        bufferedReader.close();
                    }
                }
                catch (IOException iOException) {
                    b.error(b_0.a("\u00b3\u0094\u009c\u0099\u0090\u0091\u00d5\u0081\u009a\u00d5\u0099\u009a\u0094\u0091\u00d5\u0099\u0094\u009b\u0092\u0080\u0094\u0092\u0090\u00d5\u0093\u009c\u0099\u0090\u00cf\u00d5\u008e\u0088", 245), (Object)path2, (Object)iOException);
                }
            }
        }
        catch (IOException iOException) {
            b.error(b_0.a("\u00a1\u0086\u008e\u008b\u0082\u0083\u00c7\u0093\u0088\u00c7\u0094\u0084\u0086\u0089\u00c7\u008b\u0086\u0089\u0080\u0092\u0086\u0080\u0082\u00c7\u0081\u008e\u008b\u0082\u0094", 231), (Throwable)iOException);
        }
        if (n2 == 0) {
            ChatUtils.warning((String)("\u8bed\u8a00\u6587\u4ef6\u4e0d\u5b58\u5728,[" + string + "]"), (Object[])new Object[0]);
        }
    }

    public void b() {
        Path path = this.d().resolve(c);
        try (BufferedWriter bufferedWriter = Files.newBufferedWriter(path, StandardCharsets.UTF_8, new OpenOption[0]);){
            this.g.store(bufferedWriter, b_0.a("\b5. .)&+g3\"?34", 71));
            b.info(b_0.a("\u00da\u00e7\u00ef\u00f0\u00ed\u00eb\u00fa\u00fb\u00bf\u00f0\u00ed\u00f6\u00f8\u00f6\u00f1\u00bf\u00f9\u00f6\u00f3\u00fa\u00a5\u00bf\u00e4\u00e2", 159), (Object)path.getFileName());
        }
        catch (IOException iOException) {
            b.error(b_0.a("\u00b5\u0092\u009a\u009f\u0096\u0097\u00d3\u0087\u009c\u00d3\u0096\u008b\u0083\u009c\u0081\u0087\u00d3\u009c\u0081\u009a\u0094\u009a\u009d\u00d3\u0095\u009a\u009f\u0096\u00c9\u00d3\u0088\u008e", 243), (Object)path, (Object)iOException);
        }
        this.c(this.k);
    }

    public void c(String string) {
        if (b_0.a("\u0019\u0004\u001f\u0011\u001f\u0018", 118).equals(string)) {
            return;
        }
        Properties properties = new Properties();
        Properties properties2 = new Properties();
        for (String object2 : this.g.stringPropertyNames()) {
            if (this.h.containsKey(object2)) continue;
            if (object2.startsWith(b_0.a("olwvp", 3))) {
                properties2.setProperty(object2, this.g.getProperty(object2));
                continue;
            }
            properties.setProperty(object2, this.g.getProperty(object2));
        }
        Path path = this.d().resolve(e);
        try (BufferedWriter iOException = Files.newBufferedWriter(path, StandardCharsets.UTF_8, new OpenOption[0]);){
            properties.store(iOException, "Missing translations for " + string);
            b.info(b_0.a("9\u0004\f\u0013\u000e\b\u0019\u0018\\\u0011\u0015\u000f\u000f\u0015\u0012\u001b\\\u001a\u0015\u0010\u0019F\\\u0007\u0001P\\\u001f\u0013\t\u0012\bF\\\u0007\u0001", 124), (Object)path.getFileName(), (Object)properties.size());
        }
        catch (IOException iOException2) {
            b.error(b_0.a("/\b\u0000\u0005\f\rI\u001d\u0006I\f\u0011\u0019\u0006\u001b\u001dI\u0004\u0000\u001a\u001a\u0000\u0007\u000eI\u000f\u0000\u0005\fSI\u0012\u0014", 105), (Object)path, (Object)iOException2);
        }
        Path path2 = this.d().resolve(f);
        try (BufferedWriter bufferedWriter = Files.newBufferedWriter(path2, StandardCharsets.UTF_8, new OpenOption[0]);){
            properties2.store(bufferedWriter, "Missing Lotus translations for " + string);
            b.info(b_0.a("]`hwjl}|8uqkkqv\u007f8Twlmk8~qt}\"8ce48{wmvl\"8ce", 24), (Object)path2.getFileName(), (Object)properties2.size());
        }
        catch (IOException iOException) {
            b.error(b_0.a("\u00c3\u00e4\u00ec\u00e9\u00e0\u00e1\u00a5\u00f1\u00ea\u00a5\u00e0\u00fd\u00f5\u00ea\u00f7\u00f1\u00a5\u00e8\u00ec\u00f6\u00f6\u00ec\u00eb\u00e2\u00a5\u00c9\u00ea\u00f1\u00f0\u00f6\u00a5\u00e3\u00ec\u00e9\u00e0\u00bf\u00a5\u00fe\u00f8", 133), (Object)path2, (Object)iOException);
        }
    }

    public String[] c() {
        ArrayList<String> arrayList = new ArrayList<String>();
        try (Stream<Path> stream = Files.list(this.d());){
            stream.forEach(path -> {
                String string;
                String string2;
                String string3;
                int n2;
                String string4 = path.getFileName().toString();
                if (string4.startsWith(b_0.a("\u00ba\u0099\u0082\u0083\u0085\u00db\u009f\u00c7\u00ce\u0098\u00db", 246)) && string4.endsWith(".properties") && !string4.equals(c) && (n2 = (string3 = (string2 = string4.substring(b_0.a("\u009b\u00b8\u00a3\u00a2\u00a4\u00fa\u00be\u00e6\u00ef\u00b9\u00fa", 215).length())).substring(0, string2.length() - 11)).lastIndexOf(45)) > 0 && !arrayList.contains(string = string3.substring(n2 + 1))) {
                    arrayList.add(string);
                }
            });
        }
        catch (IOException iOException) {
            b.error(b_0.a("Jme`ih,xc,\u007fomb,`mbkymki,je`i\u007f", 12), (Throwable)iOException);
        }
        if (!arrayList.contains(b_0.a("EXCMCD", 42))) {
            arrayList.add(b_0.a("\u00f2\u00ef\u00f4\u00fa\u00f4\u00f3", 157));
        }
        return arrayList.toArray(new String[0]);
    }

    public String a(String string, String string2) {
        return string + "_" + string2;
    }

    public String b(String string, String string2) {
        return string + "_" + string2 + "_d";
    }

    public Path d() {
        return bh.e.resolve(b_0.a("\u001cDM\u001b", 117));
    }

    private void e() {
        try {
            Files.createDirectories(this.d(), new FileAttribute[0]);
        }
        catch (IOException iOException) {
            b.error(b_0.a("\u00ca\u00ed\u00e5\u00e0\u00e9\u00e8\u00ac\u00f8\u00e3\u00ac\u00ef\u00fe\u00e9\u00ed\u00f8\u00e9\u00ac\u00c0\u00e3\u00f8\u00f9\u00ff\u00ac\u00e8\u00e5\u00fe\u00e9\u00ef\u00f8\u00e3\u00fe\u00f5", 140), (Throwable)iOException);
        }
    }
}

