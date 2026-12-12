/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import com.xiaohe66.mc.meteor.lotus.af;
import com.xiaohe66.mc.meteor.lotus.b_0;
import com.xiaohe66.mc.meteor.lotus.y;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.Queue;
import meteordevelopment.meteorclient.events.game.OpenScreenEvent;
import meteordevelopment.meteorclient.events.packets.PacketEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.mixin.AbstractSignEditScreenAccessor;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.StringSetting;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.world.item.DyeColor;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.network.protocol.game.ServerboundSignUpdatePacket;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.client.gui.screens.inventory.AbstractSignEditScreen;
import net.minecraft.world.level.block.entity.SignText;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ad
extends af {
    private static final Logger a = LoggerFactory.getLogger(ad.class);
    private static final String b = "${name}";
    private static final String c = "$time{";
    private static final String d = "}";
    private static final DateTimeFormatter e = DateTimeFormatter.ofPattern("yyyy.MM.dd HH:mm");
    public final Setting<String> f;
    public final Setting<String> g;
    public final Setting<String> h;
    public final Setting<String> i;
    public final Setting<Boolean> l;
    public final Setting<Boolean> m;
    public final Setting<Boolean> n;
    public final Queue<ServerboundSignUpdatePacket> o;

    public ad() {
        super(b_0.a("/\u8189\u52cb\u7b1d\u546e", 99), "\u81ea\u52a8\u5199\u724c\u5b50\u3002${name}:\u73a9\u5bb6ID; $time{yyyy.MM.dd HH:mm}:\u65f6\u95f4\u53ef\u81ea\u5b9a\u4e49\u8868\u8fbe\u5f0f", 10);
        this.f = this.j.add((Setting)((StringSetting.Builder)((StringSetting.Builder)new StringSetting.Builder().name(b_0.a("\u7b6aw\u880a", 70))).defaultValue(b_0.a("\u000bTANBJR", 47))).build());
        this.g = this.j.add((Setting)((StringSetting.Builder)((StringSetting.Builder)new StringSetting.Builder().name(b_0.a("\u7bcd\u00d3\u88ad", 225))).defaultValue(b_0.a("\u0016\u0000\u0012A\t\u0004\u0013\u0004M\u5251\u6b05\u4e61\u6e59", 97))).build());
        this.h = this.j.add((Setting)((StringSetting.Builder)((StringSetting.Builder)new StringSetting.Builder().name(b_0.a("\u7be8\u00f7\u8888", 196))).defaultValue(b_0.a("\u0090\u0093\u0088\u0089\u008f\u00dc\u009e\u0085\u00dc\u0084\u0095\u009d\u0093\u0094\u0099\u00ca\u00ca", 252))).build());
        this.i = this.j.add((Setting)((StringSetting.Builder)((StringSetting.Builder)new StringSetting.Builder().name(b_0.a("\u7ba2\u00ba\u88c2", 142))).defaultValue("$time{yyyy.MM.dd HH:mm}")).build());
        this.l = this.j.add((Setting)((BoolSetting.Builder)((BoolSetting.Builder)new BoolSetting.Builder().name(b_0.a("\u53e6\u5867\u5195\u7a76\u7671\u7240\u5b5c", 12))).defaultValue(true)).build());
        this.m = this.j.add((Setting)((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)new BoolSetting.Builder().name(b_0.a("\u818b\u52c9\u63b1\u4ec5", 97))).description(b_0.a("\u81e3\u52a1\u63d9\u4ead\u5443\u7933\u7245\u658e\u6725\uff05\u4e04\u9709\u8988\u6242\u52a1\u70b0\u51f2\u7867\u5b93", 9))).defaultValue(true)).build());
        this.n = this.j.add((Setting)((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)new BoolSetting.Builder().name(b_0.a("\u5496\u6bff\u8b24\u7ff4", 154))).description(b_0.a("\u62ee\u520d\u7fb3\u8f34\u54ef\u799f\u72e9\u6553\uffa9\u54a9\u6bc0\u6651\u6515\u88e9\u6522\u6789\u8b1b\u7fcb", 165))).defaultValue(false)).build());
        this.o = new ArrayDeque<ServerboundSignUpdatePacket>();
    }

    public void onDeactivate() {
        this.o.clear();
    }

    @EventHandler
    private void onOpenScreen(OpenScreenEvent openScreenEvent) {
        if (!((Boolean)this.m.get()).booleanValue()) {
            return;
        }
        Screen class_4372 = openScreenEvent.screen;
        if (!(class_4372 instanceof AbstractSignEditScreen)) {
            return;
        }
        AbstractSignEditScreen class_77432 = (AbstractSignEditScreen)class_4372;
        SignBlockEntity class_4372s = ((AbstractSignEditScreenAccessor)class_77432).meteor$getSign();
        if (((Boolean)this.l.get()).booleanValue()) {
            SignText class_82422 = class_4372s.getFrontText();
            for (Component class_25612 : class_82422.getMessages(false)) {
                if (!StringUtils.isNotBlank((CharSequence)class_25612.getString())) continue;
                return;
            }
        }
        this.o.add(new ServerboundSignUpdatePacket(class_4372s.getBlockPos(), true, this.b((String)this.f.get()), this.b((String)this.g.get()), this.b((String)this.h.get()), this.b((String)this.i.get())));
        openScreenEvent.cancel();
    }

    @EventHandler
    private void onTick(TickEvent.Post post) {
        if (this.mc.player == null || this.o.isEmpty()) {
            return;
        }
        if (!this.d()) {
            return;
        }
        this.mc.player.connection.send((Packet)this.o.poll());
        this.l();
    }

    @EventHandler
    private void onSendPacket(PacketEvent.Send send) {
        if (!((Boolean)this.n.get()).booleanValue()) {
            return;
        }
        Packet<?> stringArrayp = send.packet;
        if (stringArrayp instanceof ServerboundSignUpdatePacket) {
            ServerboundSignUpdatePacket class_28772 = (ServerboundSignUpdatePacket)stringArrayp;
            a.info(b_0.a(" \u0005\u0011\u0014\u0001\u0010&\u001c\u0012\u001b6G&%\u0014\u0016\u001e\u0010\u0001UOU\u000e\b", 117), (Object)class_28772);
            if (class_28772.isFrontText()) {
                String[] stringArray = class_28772.getLines();
                this.a(this.f, stringArray, 0);
                this.a(this.g, stringArray, 1);
                this.a(this.h, stringArray, 2);
                this.a(this.i, stringArray, 3);
            }
        }
    }

    private void a(Setting<String> setting, String[] stringArray, int n2) {
        String string = (String)setting.get();
        String string2 = stringArray[n2];
        if (!(string.contains(b_0.a("\fSFIEMU", 40)) || string.startsWith(b_0.a("\u0011A\\XPN", 53)) && string.endsWith(d))) {
            setting.set(string2);
        }
    }

    @EventHandler
    private void onHeOpenScreenEvent(y y2) {
        if (((Boolean)this.m.get()).booleanValue()) {
            return;
        }
        a.info(b_0.a("\u00e8\u00e9\u00cf\u00e2\u00c8\u00f7\u00e2\u00e9\u00d4\u00e4\u00f5\u00e2\u00e2\u00e9\u00c2\u00f1\u00e2\u00e9\u00f3\u00a7\u00bd\u00a7\u00fc\u00fa", 135), (Object)y2.a);
        Screen class_4372 = y2.a;
        if (class_4372 instanceof AbstractSignEditScreen) {
            AbstractSignEditScreen class_77432 = (AbstractSignEditScreen)class_4372;
            this.a(y2, class_77432);
        }
    }

    private void a(y y2, AbstractSignEditScreen class_77432) {
        Component[] class_2561Array;
        SignBlockEntity class_26252 = ((AbstractSignEditScreenAccessor)class_77432).meteor$getSign();
        boolean bl2 = true;
        SignText class_82422 = class_26252.getFrontText();
        for (Component class_25612 : class_2561Array = class_82422.getMessages(false)) {
            String string = class_25612.getString();
            if (!StringUtils.isNotBlank((CharSequence)string)) continue;
            bl2 = false;
        }
        if (((Boolean)this.l.get()).booleanValue() && !bl2) {
            return;
        }
        Component[] class_2561Array2 = new Component[]{this.a((String)this.f.get()), this.a((String)this.g.get()), this.a((String)this.h.get()), this.a((String)this.i.get())};
        SignText class_82423 = new SignText(class_2561Array2, class_2561Array2, DyeColor.BLACK, false);
        y2.a(class_82423);
    }

    private MutableComponent a(String string) {
        return Component.literal((String)this.b(string));
    }

    private String b(String string) {
        if (string.startsWith(b_0.a("\"rokc}", 6)) && string.endsWith(d)) {
            String string2 = string.substring(b_0.a("\u00fe\u00a1\u00b4\u00bb\u00b7\u00bf\u00a7", 218).length(), string.length() - 1);
            try {
                DateTimeFormatter dateTimeFormatter = DateTimeFormatter.ofPattern(string2);
                return dateTimeFormatter.format(LocalDateTime.now());
            }
            catch (Exception exception) {
                this.warning(b_0.a("\u65af\u95ad\u8831\u8fe7\u5f56\u9540\u8bb6", 89), new Object[0]);
                return e.format(LocalDateTime.now());
            }
        }
        return string.replace(b_0.a("\u00c2\u009d\u0088\u0087\u008b\u0083\u009b", 230), this.mc.player.getName().getString());
    }
}

