/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import com.xiaohe66.mc.meteor.lotus.MeteorLotus;
import com.xiaohe66.mc.meteor.lotus.o_0;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.orbit.EventHandler;

class a {
    public int a = 0;

    a(MeteorLotus meteorLotus) {
    }

    @EventHandler
    private void onTick(TickEvent.Post post) {
        if (++this.a >= 200) {
            o_0.a.b();
            MeteorClient.EVENT_BUS.unsubscribe((Object)this);
        }
    }
}

