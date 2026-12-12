/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import com.xiaohe66.mc.meteor.lotus.b_0;
import java.nio.file.Path;
import meteordevelopment.meteorclient.systems.modules.Category;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;

public class bh {
    public static final String a = "lotus";
    public static final String b = "meteor";
    public static final String c = "other";
    public static final Category d = new Category(b_0.a("\u0085\u00a6\u00bd\u00bc\u00ba", 201), () -> new ItemStack((ItemLike)Items.LILY_PAD));
    public static final Path e = FabricLoader.getInstance().getGameDir().resolve(b_0.a("\u00a8\u008b\u0090\u0091\u0097", 228));
}

