/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import com.xiaohe66.mc.meteor.lotus.aw;
import com.xiaohe66.mc.meteor.lotus.ax;
import com.xiaohe66.mc.meteor.lotus.u_0;
import com.xiaohe66.mc.meteor.lotus.z_0;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;

/*
 * Renamed from com.xiaohe66.mc.meteor.lotus.bE
 */
public class be_0 {
    private be_0() {
    }

    public static void a(Modules modules) {
        modules.add((Module)new u_0());
        modules.add((Module)new z_0());
        modules.add((Module)new aw());
        modules.add((Module)new ax());
    }
}

