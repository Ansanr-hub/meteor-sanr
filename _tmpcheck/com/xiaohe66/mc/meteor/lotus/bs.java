/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import com.xiaohe66.mc.meteor.lotus.b_0;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class bs {
    private static final Logger a = LoggerFactory.getLogger(bs.class);
    private static Boolean b;
    private static Boolean c;
    private static Boolean d;

    public static boolean a() {
        if (b == null) {
            try {
                Class.forName("fi.dy.masa.litematica.world.SchematicWorldHandler");
                b = true;
            }
            catch (ClassNotFoundException classNotFoundException) {
                a.warn(b_0.a("\u7fbb\u5c90\u00bd\u6214\u5ff0\u00bf", 129));
                b = false;
            }
        }
        return b;
    }

    public static boolean b() {
        if (c == null) {
            try {
                Class.forName("baritone.api.BaritoneAPI");
                c = true;
            }
            catch (ClassNotFoundException classNotFoundException) {
                a.warn(b_0.a("\u7f04\u5c2f\u0002\u7509\u4e13\u97cd\u0000", 62));
                c = false;
            }
        }
        return c;
    }

    public static boolean c() {
        if (d == null) {
            try {
                Class.forName("com.github.benmanes.caffeine.cache.Caffeine");
                d = true;
            }
            catch (ClassNotFoundException classNotFoundException) {
                a.warn(b_0.a("\u7f31\u5c1a7\u573b\u56f5\u4e02\u4efd\u595c5", 11));
                d = false;
            }
        }
        return d;
    }
}

