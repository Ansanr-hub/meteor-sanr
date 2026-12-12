/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import com.xiaohe66.mc.meteor.lotus.an;
import com.xiaohe66.mc.meteor.lotus.b_0;
import com.xiaohe66.mc.meteor.lotus.bh;
import java.util.LinkedHashSet;
import java.util.Set;
import meteordevelopment.meteorclient.settings.EnumSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.StringSetting;
import meteordevelopment.meteorclient.systems.modules.Module;

public class am
extends Module {
    public final SettingGroup c;
    public final Setting<an> a;
    public final Setting<String> b;
    public final Set<Integer> d;

    public am() {
        super(bh.d, b_0.a("\u00ad\u008e\u0095\u0094\u0092\u5248\u62aa", 225), b_0.a(":\u0019\u0002\u0003\u0005\u63a4\u4e80\u76f2\u8ff3\u52df\u52e9\u808b", 118));
        this.c = this.settings.getDefaultGroup();
        this.a = this.c.add((Setting)((EnumSetting.Builder)((EnumSetting.Builder)((EnumSetting.Builder)new EnumSetting.Builder().name(b_0.a("\u6771\u52dd\u5614\u687b\u8bba\u65c5\u5f73", 124))).description(b_0.a("\u4fb2\u5b37\u651f\u6301\u6599CO\u65e8\u4e99\u5956\u76eb\u5412\u5462\u65d6\u5f60", 111))).defaultValue(an.a)).build());
        this.b = this.c.add((Setting)((StringSetting.Builder)((StringSetting.Builder)((StringSetting.Builder)((StringSetting.Builder)new StringSetting.Builder().name(b_0.a("\u956a\u5bf1\u7202\u54aa\u6864", 107))).description(b_0.a("\u95cb\u5b50\u764e\u72a3\u540b\u68c5\u00e6\u00ea\u4e19\u5e59\u7b6b\u74cc\u653c\u4ec7\u6407\u4f96\u8b2f\u68c5\u4f87\u764e\u72a3\u540b", 202))).onChanged(this::a)).defaultValue(b_0.a("7+6+5+?", 7))).build());
        this.d = new LinkedHashSet<Integer>();
    }

    public void a(String string) {
        String[] stringArray;
        if (string == null || string.isBlank()) {
            return;
        }
        this.d.clear();
        for (String string2 : stringArray = string.trim().split(",")) {
            try {
                int n2 = Integer.parseInt(string2);
                if (n2 < 0 || n2 >= 36) continue;
                this.d.add(n2);
            }
            catch (NumberFormatException numberFormatException) {
                // empty catch block
            }
        }
        this.warning(b_0.a("\u65fc\u76c8\u954d\u5bd6\u4f01vl71", 76), new Object[]{this.d});
    }

    public Set<Integer> a() {
        return this.d;
    }
}

