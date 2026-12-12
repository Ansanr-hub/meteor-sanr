/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import com.xiaohe66.mc.meteor.lotus.b_0;
import com.xiaohe66.mc.meteor.lotus.bh;
import java.util.Random;
import meteordevelopment.meteorclient.events.game.ReceiveMessageEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.StringSetting;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.player.ChatUtils;
import meteordevelopment.orbit.EventHandler;
import net.fabricmc.loader.api.FabricLoader;
import org.apache.commons.lang3.RandomUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ah
extends Module {
    private static final Logger a = LoggerFactory.getLogger(ah.class);
    private static final String b = "{version}";
    private static final String c = "{random}";
    private static final String d = "{random} Lotus-{version}";
    private static final String e;
    private static final String[] f;
    public final Random g = new Random();
    public final SettingGroup h = this.settings.getDefaultGroup();
    public final Setting<Integer> i = this.h.add((Setting)((IntSetting.Builder)((IntSetting.Builder)((IntSetting.Builder)new IntSetting.Builder().name(b_0.a("\u535f\u908f\u957a\u961a", 142))).description(b_0.a("\u89f9\u53ce\u5411\u53ce\u901e\u6d97\u6070\u769b\u51a8\u536b\u65e9\u95eb\uff17\u5219\u9480\uff16", 31))).min(1).sliderMax(60).defaultValue(5)).build());
    public final Setting<String> j = this.h.add((Setting)((StringSetting.Builder)((StringSetting.Builder)((StringSetting.Builder)new StringSetting.Builder().name(b_0.a("\u7698\u5465\u513a\u9567\u5b1e", 73))).description(b_0.a("\u51d3\u5cf0\u6d37\u60d0\u53ba\u5494\u6bdb\u51cc\u9591\u5be8\u6549\u8155\u5217\u536e\u90be\u6d37\u60d0", 191))).defaultValue(b_0.a("\u6322\u7515\u96e6\u7ef3", 32))).build());
    public final Setting<String> k = this.h.add((Setting)((StringSetting.Builder)((StringSetting.Builder)((StringSetting.Builder)new StringSetting.Builder().name(b_0.a("\u53fc\u902c\u6da5\u6042", 45))).description(b_0.a("\u891b\u532c\u54f3\u8117\u5255\u532c\u90fc\u7679\u5178\u5b44\ufff1\u65d2\u63fc\u0086\u008f\u009c\u0093\u0099\u0092\u0090\u0080\u00dd\u5471\u00dd\u0086\u008b\u0098\u008f\u008e\u0094\u0092\u0093\u0080\u00dd\u539d\u4fb0\u7bdb", 253))).defaultValue(b_0.a("5</ *!#3n\u0002!:;=c58+<='! 3", 78))).build());
    public final Setting<Boolean> l = this.h.add((Setting)((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)new BoolSetting.Builder().name(b_0.a("\u8174\u5236\u54b1\u5236", 158))).description(b_0.a("\u525e\u90a9\u54ae\uffac\u9666\u7e73\u4e44\u523f\u805d\u5ca6\u814a\u5208\u5fa0\u548f", 160))).defaultValue(true)).build());
    public long m = 0L;
    public long n = 0L;

    public ah() {
        super(bh.d, b_0.a("\u00f0\u967a\u7e6f\u4e58", 188), b_0.a("\u763e\u54c3\u5183\u5ca0\u80a5\u59c6\uffe3\u5115\u735f\u7bc9\u54e7\u519c\u95c1\u5bb8\u6519\u8105\u5247\u533e\u90ee\u8105\u5b75\u4ea6\u6d67\u6080", 239));
    }

    public void onActivate() {
        this.m = 0L;
        this.n = 0L;
    }

    public void onDeactivate() {
        this.n = 0L;
    }

    @EventHandler
    private void onReceiveMessage(ReceiveMessageEvent receiveMessageEvent) {
        if (!this.isActive()) {
            return;
        }
        String string = receiveMessageEvent.getMessage().getString();
        String string2 = (String)this.j.get();
        if (string2.isBlank()) {
            return;
        }
        if (string.contains(string2)) {
            long l2 = (long)((Integer)this.i.get()).intValue() * 60L * 1000L;
            long l3 = System.currentTimeMillis();
            if (l3 - this.m < l2) {
                return;
            }
            this.m = l3;
            this.n = l3 + (long)RandomUtils.insecure().randomInt(0, 2000);
        }
    }

    @EventHandler
    private void onTick(TickEvent.Post post) {
        if (this.n == 0L || System.currentTimeMillis() < this.n) {
            return;
        }
        this.n = 0L;
        if (this.mc.player == null) {
            return;
        }
        String string = this.b();
        if (string.isBlank()) {
            return;
        }
        ChatUtils.sendPlayerMsg((String)string);
    }

    private String b() {
        Object object = (String)this.k.get();
        if (((String)object).contains(b_0.a("\u00dc\u00d5\u00c6\u00c9\u00c3\u00c8\u00ca\u00da", 167))) {
            int n2 = this.g.nextInt(f.length);
            object = ((String)object).replace(b_0.a("\u00b6\u00bf\u00ac\u00a3\u00a9\u00a2\u00a0\u00b0", 205), f[n2]);
        }
        if (((String)object).contains(b_0.a("\u00e2\u00ef\u00fc\u00eb\u00ea\u00f0\u00f6\u00f7\u00e4", 153))) {
            object = ((String)object).replace(b_0.a("CN]JKQWVE", 56), e);
        }
        object = (String)object + "   " + System.currentTimeMillis() % 1000L;
        return (String)object;
    }

    public boolean a() {
        return (Boolean)this.l.get();
    }

    static {
        f = new String[]{b_0.a("\u7cf4\u8ed6\u78f3\u9ad5\u6d2c\u4e70\u6068\uff71\u89fc\u7524\u6e78\u7600\u5755\u4ec7\u9589\u307f", 125), b_0.a("\u54f5\u5bc3\u970b\u5c28\u4e54\u6567\u6727\uff55\u7a92\u6860\u53c6\u5771\u786d\u5cf0\u4e74\u305b", 89), b_0.a("\u51d3\u6dcd\u6ccc\u8025\u4e24\u67fa\uff25\u6fc6\u6e2c\u6db6\u8025\u4e24\u59bf\u302b", 41), b_0.a("\u4e12\u899e\u4ea5\u5927\u5962\u9883\u826d\uff13\u53f5\u7546\u6e1a\u6c0b\u6efe\u4e61\u577b\u301d", 31), b_0.a("\u6e09\u98c2\u4e28\u889a\u6711\u5925\u53b7\uff00\u4e01\u5e2a\u6c53\u535b\u4e0c\u5bf4\u68c5\u300e", 12), b_0.a("\u5bdb\u53b5\u67c7\u596e\u62eb\u99c3\u6b21\uff56\u4f0f\u66a4\u5463\u8467\u534d\u9894\u4e77\u3058", 90), b_0.a("\u6d8d\u517f\u5ba2\u771f\u5d0b\ufff6\u59d3\u6d55\u821f\u6b2e\u9041\u30f8", 250), b_0.a("\u662a\u6715\u5959\u6b42\u969a\uff7c\u808d\u991e\u4e70\u671f\u6590\uff6f", 112), b_0.a("\u8376\u61dc\u5290\u8d32\u653d\u7738\u5d2c\uffd1\u59f4\u4ed6\u8cdc\u4e67\u4ed0\u8b1b\u54c6\u30df", 221), b_0.a("\u6d73\u4e8c\u6e25\u5b4d\u6112\uff11\u8420\u65f8\u6558\u4ea7\u60d8\u301f", 29), b_0.a("\u62bf\u623b\u4ecf\u6702\u74f6\uff26\u628f\u4e61\u4ecf\u7416\u7430\u3028", 42), b_0.a("\u6238\u62bc\u4e48\u68ee\uffa1\u6208\u4ee6\u4e48\u67e3\u30af", 173), b_0.a("\u8439\u5734\u4e3e\u5140\u5f1b\uff08\u4f51\u5fc1\u9aac\u808d\u4eb6\u3006", 4), b_0.a("\u4e1c\u7503\u593b\u7b0d\u80e1\u51fc\u56c2\uff10\u658b\u914e\u76e4\u903e\u9867\u9195\u500e\u301e", 28), b_0.a("\u76c7\u77da\u65df\u8fe3\u8fee\uff33\u4e38\u91f3\u5c25\u4e05\u9084\u303d", 63), b_0.a("\u4ef4\u7551\u81a4\u53aa\u8c4f\u65ae\u6b35\uff42\u7517\u5398\u4e77\u5f8d\u7129\u6c19\u971c\u304c", 78), b_0.a("\u758c\u5fc0\u4fcf\u4e29\u67e3\uff9f\u6be8\u4e35\u4ea9\u9baf\u9657\u3091", 147), b_0.a("\u8105\u530b\u9a9e\u6cfe\u57c7\u4f0e\u8b35\uffe3\u4eef\u8aef\u4ed5\u9122\u7691\u913e\u8f94\u30ed", 239), b_0.a("\u4ec9\u67af\u54d0\u71f6\u8b3a\uffcc\u4e54\u5c73\u50d2\u4efa\u8fbb\u30c2", 192), b_0.a("\u91a3\u90d3\u7714\u5d00\u53b2\u679e\u5ce0\ufffd\u8b2c\u4efc\u6264\u67cb\u53bb\u5314\u59eb\u30f3", 241), b_0.a("\u954e\u98ff\u7805\u6d5b\u4f2b\u6738\u65c7\uff3d\u76c5\u6333\u4ea0\u5e37\u6d7f\u6c96\u6d46\u3033", 49), b_0.a("\u54e8\u66cb\u59cd\u6d4b\u6c42\u84d9\u4e5e\uffe8\u761c\u90c6\u4fb1\u5f21\u661a\u761c\u8b22\u30e6", 228), b_0.a("\u5cf6\u5809\u4eea\u524d\u527c\uffeb\u80e6\u59c0\u5f75\u4fc3\u6055\u30e5", 231), b_0.a("\u8341\u7ba3\u9518\uffe6\u7697\u4e6c\u5cfb\u5e9e\u59de\uffe6\u7a90\u6058\u52ed\uffeb", 234)};
        e = FabricLoader.getInstance().getModContainer(b_0.a("\u00ff\u00fc\u00e7\u00e6\u00e0", 147)).map(modContainer -> modContainer.getMetadata().getVersion().getFriendlyString()).map(string -> {
            int n2 = string.lastIndexOf("-");
            return n2 >= 0 ? string.substring(0, n2) : string;
        }).orElse("");
    }
}

