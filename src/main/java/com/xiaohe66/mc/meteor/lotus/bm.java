/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import net.minecraft.world.item.DyeColor;

import java.util.Arrays;
import java.util.List;
import meteordevelopment.meteorclient.MeteorClient;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;

public class bm {
    public static final List<Item> a = Arrays.asList(Items.CARPET.pick(DyeColor.WHITE), Items.CARPET.pick(DyeColor.ORANGE), Items.CARPET.pick(DyeColor.MAGENTA), Items.CARPET.pick(DyeColor.LIGHT_BLUE), Items.CARPET.pick(DyeColor.YELLOW), Items.CARPET.pick(DyeColor.LIME), Items.CARPET.pick(DyeColor.PINK), Items.CARPET.pick(DyeColor.GRAY), Items.CARPET.pick(DyeColor.LIGHT_GRAY), Items.CARPET.pick(DyeColor.CYAN), Items.CARPET.pick(DyeColor.PURPLE), Items.CARPET.pick(DyeColor.BLUE), Items.CARPET.pick(DyeColor.BROWN), Items.CARPET.pick(DyeColor.GREEN), Items.CARPET.pick(DyeColor.RED), Items.CARPET.pick(DyeColor.BLACK));

    public static boolean a(Item class_17922) {
        return class_17922 == Items.SHULKER_BOX || class_17922 == Items.DYED_SHULKER_BOX.pick(DyeColor.WHITE) || class_17922 == Items.DYED_SHULKER_BOX.pick(DyeColor.ORANGE) || class_17922 == Items.DYED_SHULKER_BOX.pick(DyeColor.MAGENTA) || class_17922 == Items.DYED_SHULKER_BOX.pick(DyeColor.LIGHT_BLUE) || class_17922 == Items.DYED_SHULKER_BOX.pick(DyeColor.YELLOW) || class_17922 == Items.DYED_SHULKER_BOX.pick(DyeColor.LIME) || class_17922 == Items.DYED_SHULKER_BOX.pick(DyeColor.PINK) || class_17922 == Items.DYED_SHULKER_BOX.pick(DyeColor.GRAY) || class_17922 == Items.DYED_SHULKER_BOX.pick(DyeColor.LIGHT_GRAY) || class_17922 == Items.DYED_SHULKER_BOX.pick(DyeColor.CYAN) || class_17922 == Items.DYED_SHULKER_BOX.pick(DyeColor.PURPLE) || class_17922 == Items.DYED_SHULKER_BOX.pick(DyeColor.BLUE) || class_17922 == Items.DYED_SHULKER_BOX.pick(DyeColor.BROWN) || class_17922 == Items.DYED_SHULKER_BOX.pick(DyeColor.GREEN) || class_17922 == Items.DYED_SHULKER_BOX.pick(DyeColor.RED) || class_17922 == Items.DYED_SHULKER_BOX.pick(DyeColor.BLACK);
    }

    public static boolean b(Item class_17922) {
        return a.contains(class_17922);
    }

    public static boolean c(Item class_17922) {
        return class_17922 == Items.BUNDLE || class_17922 == Items.DYED_BUNDLE.pick(DyeColor.WHITE) || class_17922 == Items.DYED_BUNDLE.pick(DyeColor.ORANGE) || class_17922 == Items.DYED_BUNDLE.pick(DyeColor.MAGENTA) || class_17922 == Items.DYED_BUNDLE.pick(DyeColor.LIGHT_BLUE) || class_17922 == Items.DYED_BUNDLE.pick(DyeColor.YELLOW) || class_17922 == Items.DYED_BUNDLE.pick(DyeColor.LIME) || class_17922 == Items.DYED_BUNDLE.pick(DyeColor.PINK) || class_17922 == Items.DYED_BUNDLE.pick(DyeColor.GRAY) || class_17922 == Items.DYED_BUNDLE.pick(DyeColor.LIGHT_GRAY) || class_17922 == Items.DYED_BUNDLE.pick(DyeColor.CYAN) || class_17922 == Items.DYED_BUNDLE.pick(DyeColor.PURPLE) || class_17922 == Items.DYED_BUNDLE.pick(DyeColor.BLUE) || class_17922 == Items.DYED_BUNDLE.pick(DyeColor.BROWN) || class_17922 == Items.DYED_BUNDLE.pick(DyeColor.GREEN) || class_17922 == Items.DYED_BUNDLE.pick(DyeColor.RED) || class_17922 == Items.DYED_BUNDLE.pick(DyeColor.BLACK);
    }

    public static boolean a(ItemStack class_17992, boolean bl2) {
        if (class_17992.getItem() != Items.FILLED_MAP) {
            return false;
        }
        MapItemSavedData class_222 = MapItem.getSavedData((ItemStack)class_17992, (Level)MeteorClient.mc.level);
        return class_222.locked == bl2;
    }

    public static boolean a(Item ... class_1792Array) {
        for (Item class_17922 : class_1792Array) {
            if (class_17922 == Items.AIR) continue;
            return false;
        }
        return true;
    }

    public static boolean d(Item class_17922) {
        return class_17922 == Items.NETHERITE_HELMET || class_17922 == Items.NETHERITE_CHESTPLATE || class_17922 == Items.NETHERITE_LEGGINGS || class_17922 == Items.NETHERITE_BOOTS;
    }

    public static boolean e(Item class_17922) {
        return class_17922 == Items.DIAMOND_HELMET || class_17922 == Items.DIAMOND_CHESTPLATE || class_17922 == Items.DIAMOND_LEGGINGS || class_17922 == Items.DIAMOND_BOOTS;
    }
}

