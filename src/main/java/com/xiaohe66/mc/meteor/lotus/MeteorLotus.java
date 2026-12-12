/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import com.xiaohe66.mc.meteor.lotus.a;
import com.xiaohe66.mc.meteor.lotus.aa;
import com.xiaohe66.mc.meteor.lotus.ab;
import com.xiaohe66.mc.meteor.lotus.ad;
import com.xiaohe66.mc.meteor.lotus.ag;
import com.xiaohe66.mc.meteor.lotus.ah;
import com.xiaohe66.mc.meteor.lotus.ak;
import com.xiaohe66.mc.meteor.lotus.al;
import com.xiaohe66.mc.meteor.lotus.am;
import com.xiaohe66.mc.meteor.lotus.an;
import com.xiaohe66.mc.meteor.lotus.ao;
import com.xiaohe66.mc.meteor.lotus.ap;
import com.xiaohe66.mc.meteor.lotus.ar;
import com.xiaohe66.mc.meteor.lotus.as;
import com.xiaohe66.mc.meteor.lotus.av;
import com.xiaohe66.mc.meteor.lotus.be_0;
import com.xiaohe66.mc.meteor.lotus.bf_0;
import com.xiaohe66.mc.meteor.lotus.bg_0;
import com.xiaohe66.mc.meteor.lotus.bh;
import com.xiaohe66.mc.meteor.lotus.bq;
import com.xiaohe66.mc.meteor.lotus.bs;
import com.xiaohe66.mc.meteor.lotus.r_0;
import com.xiaohe66.mc.meteor.lotus.v_0;
import com.xiaohe66.mc.meteor.lotus.x_0;
import com.xiaohe66.mc.meteor.lotus.y_0;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.addons.MeteorAddon;
import meteordevelopment.meteorclient.events.game.GameJoinedEvent;
import meteordevelopment.meteorclient.events.game.GameLeftEvent;
import meteordevelopment.meteorclient.systems.modules.Category;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.utils.player.ChatUtils;
import meteordevelopment.orbit.EventHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MeteorLotus
extends MeteorAddon {
    private static final Logger log = LoggerFactory.getLogger(MeteorLotus.class);

    public void onInitialize() {
        log.info("Initializing Lotus");
        Modules modules = Modules.get();
        modules.add((Module)new r_0());
        modules.add((Module)new v_0());
        modules.add((Module)new x_0());
        modules.add((Module)new y_0());
        modules.add((Module)new aa());
        modules.add((Module)new ab());
        modules.add((Module)new ad());
        modules.add((Module)new ag());
        modules.add((Module)new ah());
        modules.add((Module)new as());
        modules.add((Module)new ak());
        modules.add((Module)new al());
        modules.add((Module)new am());
        modules.add((Module)new ao());
        modules.add((Module)new ap());
        modules.add((Module)new ar());
        modules.add((Module)new av());
        if (bs.b()) {
            be_0.a(modules);
        }
        if (bs.a()) {
            bg_0.a(modules);
        }
        if (bs.b() && bs.a()) {
            bf_0.a(modules);
        }
        MeteorClient.EVENT_BUS.subscribe((Object)this);
        MeteorClient.EVENT_BUS.subscribe((Object)new a(this));
    }

    @EventHandler
    private void onGameJoinedEvent(GameJoinedEvent gameJoinedEvent) {
        ap ap2;
        am am2;
        ao ao2;
        Modules modules;
        ah ah2;
        ChatUtils.warning((String)"\u5df2\u52a0\u8f7d\u3010\u514d\u8d39\u3011\u5f57\u661f\u63d2\u4ef6Lotus, xiaohe66\u51fa\u54c1", (Object[])new Object[0]);
        if (!bs.b()) {
            ChatUtils.warning((String)"\u7f3a\u5c11\u7537\u4e2d\u97f3", (Object[])new Object[0]);
        }
        if ((ah2 = (ah)(modules = Modules.get()).get(ah.class)) != null && ah2.a() && !ah2.isActive()) {
            ah2.toggle();
        }
        if ((ao2 = (ao)modules.get(ao.class)) != null) {
            ao2.w();
        }
        if ((am2 = (am)modules.get(am.class)) != null) {
            boolean bl2 = am2.a.get() == an.b;
            bq.a(bl2);
        }
        if ((ap2 = (ap)modules.get(ap.class)) != null) {
            ap2.a();
        }
    }

    @EventHandler
    private void onGameLeftEvent(GameLeftEvent gameLeftEvent) {
        Modules modules = Modules.get();
        ao ao2 = (ao)modules.get(ao.class);
        if (ao2 != null) {
            ao2.x();
        }
    }

    public void onRegisterCategories() {
        Modules.registerCategory((Category)bh.d);
    }

    public String getPackage() {
        return "com.xiaohe66.mc.meteor.lotus";
    }
}

