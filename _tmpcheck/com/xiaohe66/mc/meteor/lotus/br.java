/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import com.xiaohe66.mc.meteor.lotus.b_0;
import java.util.HashMap;
import java.util.Map;
import meteordevelopment.meteorclient.addons.MeteorAddon;
import meteordevelopment.meteorclient.systems.modules.Module;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.entrypoint.EntrypointContainer;
import net.fabricmc.loader.api.metadata.ModMetadata;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class br {
    private static final Logger a = LoggerFactory.getLogger(br.class);
    private static final Map<String, String> b = new HashMap<String, String>();
    private static final Map<Class<?>, String> c = new HashMap();

    public static String a(Module module) {
        if (module == null) {
            return b_0.a("\u0006\u000e\u001f\u000e\u0004\u0019", 107);
        }
        return br.a(module.addon);
    }

    public static String a(MeteorAddon meteorAddon) {
        if (meteorAddon == null) {
            return b_0.a("\u00a8\u00a0\u00b1\u00a0\u00aa\u00b7", 197);
        }
        return br.a(meteorAddon.getPackage());
    }

    public static String a(String string) {
        if (b.isEmpty()) {
            br.a();
        }
        return b.getOrDefault(string, b_0.a("LDUDNS", 33));
    }

    public static String a(Class<?> clazz) {
        return c.computeIfAbsent(clazz, clazz2 -> {
            for (EntrypointContainer entrypointContainer : FabricLoader.getInstance().getEntrypointContainers(b_0.a("\u00fe\u00f6\u00e7\u00f6\u00fc\u00e1", 147), clazz)) {
                try {
                    return entrypointContainer.getProvider().getMetadata().getId();
                }
                catch (Exception exception) {
                    a.warn(b_0.a("5\u0012\u001a\u001f\u0016\u0017S\u0007\u001cS\u001e\u0012\u0003S\u0012\u0017\u0017\u001c\u001dS\u0007\u001cS\u001e\u001c\u0017S\u001a\u0017", 115), (Throwable)exception);
                }
            }
            return b_0.a("\u0006\u001d\u0001\f\u001b", 105);
        });
    }

    private static void a() {
        for (EntrypointContainer entrypointContainer : FabricLoader.getInstance().getEntrypointContainers(b_0.a("}udu\u007fb", 16), MeteorAddon.class)) {
            try {
                MeteorAddon meteorAddon = (MeteorAddon)entrypointContainer.getEntrypoint();
                if ("meteordevelopment.meteorclient".equals(meteorAddon.getPackage())) continue;
                ModMetadata modMetadata = entrypointContainer.getProvider().getMetadata();
                b.put(meteorAddon.getPackage(), modMetadata.getId());
            }
            catch (Exception exception) {
                a.warn(b_0.a("\u00e0\u00c7\u00cf\u00ca\u00c3\u00c2\u0086\u00d2\u00c9\u0086\u00cb\u00c7\u00d6\u0086\u00c7\u00c2\u00c2\u00c9\u00c8\u0086\u00d2\u00c9\u0086\u00cb\u00c9\u00c2\u0086\u00cf\u00c2", 166), (Throwable)exception);
            }
        }
    }
}

