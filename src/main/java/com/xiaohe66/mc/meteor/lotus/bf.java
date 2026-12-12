/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import net.minecraft.world.item.DyeColor;

import java.util.List;
import java.util.Set;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.resources.ResourceKey;
import net.minecraft.core.Holder;

public enum bf {
    a(Items.BLAST_FURNACE, (ResourceKey<VillagerProfession>)VillagerProfession.ARMORER, Set.of(Items.DIAMOND_HELMET, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_LEGGINGS, Items.DIAMOND_BOOTS), List.of(Items.DIAMOND_HELMET, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_LEGGINGS, Items.DIAMOND_BOOTS)),
    b(Items.SMOKER, (ResourceKey<VillagerProfession>)VillagerProfession.BUTCHER, Set.of(Items.RABBIT_STEW, Items.COOKED_CHICKEN, Items.COOKED_PORKCHOP), List.of(Items.COOKED_PORKCHOP)),
    c(Items.CARTOGRAPHY_TABLE, (ResourceKey<VillagerProfession>)VillagerProfession.CARTOGRAPHER, Set.of(Items.MAP, Items.ITEM_FRAME, Items.BANNER.pick(DyeColor.WHITE), Items.BANNER.pick(DyeColor.ORANGE), Items.BANNER.pick(DyeColor.YELLOW), Items.BANNER.pick(DyeColor.LIGHT_GRAY), Items.BANNER.pick(DyeColor.RED), Items.BANNER.pick(DyeColor.BROWN), Items.BANNER.pick(DyeColor.MAGENTA), Items.BANNER.pick(DyeColor.LIGHT_BLUE), Items.BANNER.pick(DyeColor.LIME), Items.BANNER.pick(DyeColor.PINK), Items.BANNER.pick(DyeColor.GRAY), Items.BANNER.pick(DyeColor.CYAN), Items.BANNER.pick(DyeColor.PURPLE), Items.BANNER.pick(DyeColor.BLUE), Items.BANNER.pick(DyeColor.GREEN), Items.BANNER.pick(DyeColor.BLACK)), List.of(Items.MAP)),
    d(Items.BREWING_STAND, (ResourceKey<VillagerProfession>)VillagerProfession.CLERIC, Set.of(Items.REDSTONE, Items.LAPIS_LAZULI, Items.GLOWSTONE, Items.ENDER_PEARL, Items.EXPERIENCE_BOTTLE), List.of(Items.EXPERIENCE_BOTTLE, Items.ENDER_PEARL)),
    e(Items.COMPOSTER, (ResourceKey<VillagerProfession>)VillagerProfession.FARMER, Set.of(Items.BREAD, Items.PUMPKIN_PIE, Items.APPLE, Items.COOKIE, Items.GOLDEN_CARROT), List.of(Items.GOLDEN_CARROT)),
    f(Items.LECTERN, (ResourceKey<VillagerProfession>)VillagerProfession.LIBRARIAN, Set.of(Items.BOOKSHELF, Items.LANTERN, Items.GLASS, Items.COMPASS, Items.NAME_TAG), List.of(Items.GLASS)),
    g(Items.STONECUTTER, (ResourceKey<VillagerProfession>)VillagerProfession.MASON, Set.of(Items.BRICK, Items.CHISELED_STONE_BRICKS, Items.DRIPSTONE_BLOCK, Items.POLISHED_ANDESITE, Items.POLISHED_DIORITE, Items.POLISHED_GRANITE, Items.TERRACOTTA, Items.DYED_TERRACOTTA.pick(DyeColor.WHITE), Items.DYED_TERRACOTTA.pick(DyeColor.ORANGE), Items.DYED_TERRACOTTA.pick(DyeColor.YELLOW), Items.DYED_TERRACOTTA.pick(DyeColor.LIGHT_GRAY), Items.DYED_TERRACOTTA.pick(DyeColor.RED), Items.DYED_TERRACOTTA.pick(DyeColor.BROWN), Items.DYED_TERRACOTTA.pick(DyeColor.MAGENTA), Items.DYED_TERRACOTTA.pick(DyeColor.LIGHT_BLUE), Items.DYED_TERRACOTTA.pick(DyeColor.LIME), Items.DYED_TERRACOTTA.pick(DyeColor.PINK), Items.DYED_TERRACOTTA.pick(DyeColor.GRAY), Items.DYED_TERRACOTTA.pick(DyeColor.CYAN), Items.DYED_TERRACOTTA.pick(DyeColor.PURPLE), Items.DYED_TERRACOTTA.pick(DyeColor.BLUE), Items.DYED_TERRACOTTA.pick(DyeColor.GREEN), Items.DYED_TERRACOTTA.pick(DyeColor.BLACK), Items.GLAZED_TERRACOTTA.pick(DyeColor.WHITE), Items.GLAZED_TERRACOTTA.pick(DyeColor.ORANGE), Items.GLAZED_TERRACOTTA.pick(DyeColor.YELLOW), Items.GLAZED_TERRACOTTA.pick(DyeColor.LIGHT_GRAY), Items.GLAZED_TERRACOTTA.pick(DyeColor.RED), Items.GLAZED_TERRACOTTA.pick(DyeColor.BROWN), Items.GLAZED_TERRACOTTA.pick(DyeColor.MAGENTA), Items.GLAZED_TERRACOTTA.pick(DyeColor.LIGHT_BLUE), Items.GLAZED_TERRACOTTA.pick(DyeColor.LIME), Items.GLAZED_TERRACOTTA.pick(DyeColor.PINK), Items.GLAZED_TERRACOTTA.pick(DyeColor.GRAY), Items.GLAZED_TERRACOTTA.pick(DyeColor.CYAN), Items.GLAZED_TERRACOTTA.pick(DyeColor.PURPLE), Items.GLAZED_TERRACOTTA.pick(DyeColor.BLUE), Items.GLAZED_TERRACOTTA.pick(DyeColor.GREEN), Items.GLAZED_TERRACOTTA.pick(DyeColor.BLACK), Items.QUARTZ_PILLAR, Items.QUARTZ_BLOCK), List.of()),
    h(Items.LOOM, (ResourceKey<VillagerProfession>)VillagerProfession.SHEPHERD, Set.of(Items.SHEARS, Items.WOOL.pick(DyeColor.WHITE), Items.WOOL.pick(DyeColor.ORANGE), Items.WOOL.pick(DyeColor.MAGENTA), Items.WOOL.pick(DyeColor.LIGHT_BLUE), Items.WOOL.pick(DyeColor.YELLOW), Items.WOOL.pick(DyeColor.LIME), Items.WOOL.pick(DyeColor.PINK), Items.WOOL.pick(DyeColor.GRAY), Items.WOOL.pick(DyeColor.LIGHT_GRAY), Items.WOOL.pick(DyeColor.CYAN), Items.WOOL.pick(DyeColor.PURPLE), Items.WOOL.pick(DyeColor.BLUE), Items.WOOL.pick(DyeColor.BROWN), Items.WOOL.pick(DyeColor.GREEN), Items.WOOL.pick(DyeColor.RED), Items.WOOL.pick(DyeColor.BLACK), Items.CARPET.pick(DyeColor.WHITE), Items.CARPET.pick(DyeColor.ORANGE), Items.CARPET.pick(DyeColor.MAGENTA), Items.CARPET.pick(DyeColor.LIGHT_BLUE), Items.CARPET.pick(DyeColor.YELLOW), Items.CARPET.pick(DyeColor.LIME), Items.CARPET.pick(DyeColor.PINK), Items.CARPET.pick(DyeColor.GRAY), Items.CARPET.pick(DyeColor.LIGHT_GRAY), Items.CARPET.pick(DyeColor.CYAN), Items.CARPET.pick(DyeColor.PURPLE), Items.CARPET.pick(DyeColor.BLUE), Items.CARPET.pick(DyeColor.BROWN), Items.CARPET.pick(DyeColor.GREEN), Items.CARPET.pick(DyeColor.RED), Items.CARPET.pick(DyeColor.BLACK), Items.BED.pick(DyeColor.WHITE), Items.BED.pick(DyeColor.ORANGE), Items.BED.pick(DyeColor.MAGENTA), Items.BED.pick(DyeColor.LIGHT_BLUE), Items.BED.pick(DyeColor.YELLOW), Items.BED.pick(DyeColor.LIME), Items.BED.pick(DyeColor.PINK), Items.BED.pick(DyeColor.GRAY), Items.BED.pick(DyeColor.LIGHT_GRAY), Items.BED.pick(DyeColor.CYAN), Items.BED.pick(DyeColor.PURPLE), Items.BED.pick(DyeColor.BLUE), Items.BED.pick(DyeColor.BROWN), Items.BED.pick(DyeColor.GREEN), Items.BED.pick(DyeColor.RED), Items.BED.pick(DyeColor.BLACK), Items.BANNER.pick(DyeColor.WHITE), Items.BANNER.pick(DyeColor.ORANGE), Items.BANNER.pick(DyeColor.YELLOW), Items.BANNER.pick(DyeColor.LIGHT_GRAY), Items.BANNER.pick(DyeColor.RED), Items.BANNER.pick(DyeColor.BROWN), Items.BANNER.pick(DyeColor.MAGENTA), Items.BANNER.pick(DyeColor.LIGHT_BLUE), Items.BANNER.pick(DyeColor.LIME), Items.BANNER.pick(DyeColor.PINK), Items.BANNER.pick(DyeColor.GRAY), Items.BANNER.pick(DyeColor.CYAN), Items.BANNER.pick(DyeColor.PURPLE), Items.BANNER.pick(DyeColor.BLUE), Items.BANNER.pick(DyeColor.GREEN), Items.BANNER.pick(DyeColor.BLACK), Items.PAINTING), List.of(Items.WOOL.pick(DyeColor.WHITE))),
    i(Items.SMITHING_TABLE, (ResourceKey<VillagerProfession>)VillagerProfession.TOOLSMITH, Set.of(Items.DIAMOND_AXE, Items.DIAMOND_SHOVEL, Items.DIAMOND_PICKAXE), List.of(Items.DIAMOND_AXE, Items.DIAMOND_SHOVEL, Items.DIAMOND_PICKAXE)),
    j(Items.GRINDSTONE, (ResourceKey<VillagerProfession>)VillagerProfession.WEAPONSMITH, Set.of(Items.DIAMOND_AXE, Items.DIAMOND_SWORD), List.of(Items.DIAMOND_AXE, Items.DIAMOND_SWORD));

    public final Item k;
    public final ResourceKey<VillagerProfession> l;
    public final Set<Item> m;
    public final List<Item> n;
    private bf(Item class_17922, ResourceKey<VillagerProfession> class_53212, Set<Item> set, List<Item> list) {
        this.k = class_17922;
        this.l = class_53212;
        this.m = set;
        this.n = list;
    }

    public Item a() {
        return this.k;
    }

    public ResourceKey<VillagerProfession> b() {
        return this.l;
    }

    public Set<Item> c() {
        return this.m;
    }

    public List<Item> d() {
        return this.n;
    }

    public static bf a(Holder<VillagerProfession> class_68802) {
        for (bf bf2 : bf.values()) {
            if (!class_68802.is(bf2.b())) continue;
            return bf2;
        }
        return null;
    }
}
