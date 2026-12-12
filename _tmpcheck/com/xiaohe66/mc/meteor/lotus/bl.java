/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import net.minecraft.world.item.DyeColor;

import com.xiaohe66.mc.meteor.lotus.bi;
import com.xiaohe66.mc.meteor.lotus.bm;
import com.xiaohe66.mc.meteor.lotus.g;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import meteordevelopment.meteorclient.utils.player.SlotUtils;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.core.NonNullList;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceKey;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.level.storage.loot.ContainerComponentManipulators;

public class bl {
    public static final Minecraft a = Minecraft.getInstance();
    public static final int b = 36;
    private static boolean c = false;

    public static void a() {
        if (!(bl.a.player.containerMenu instanceof InventoryMenu)) {
            bl.e();
            bl.a.player.closeContainer();
        }
    }

    public static Map<g, Integer> a(Set<Integer> set, Set<g> set2) {
        Inventory class_16612 = bl.a.player.getInventory();
        HashMap<g, Integer> hashMap = new HashMap<g, Integer>();
        for (int i2 = 0; i2 < 36; ++i2) {
            if (set.contains(i2)) continue;
            ItemStack class_17992 = class_16612.getItem(i2);
            g g2 = new g(class_17992);
            if (set2 != null && !set2.contains(g2)) continue;
            hashMap.merge(g2, class_17992.getCount(), Integer::sum);
        }
        return hashMap;
    }

    public static List<ItemStack> b() {
        List<ItemStack> list = bl.a.player.containerMenu.slots.stream().map(Slot::getItem).filter(Objects::nonNull).filter(class_17992 -> bm.a(class_17992.getItem())).toList();
        LinkedHashMap<String, ItemStack> linkedHashMap = new LinkedHashMap<String, ItemStack>();
        for (ItemStack class_17994 : list) {
            DataComponentMap class_93232 = class_17994.getComponents();
            java.util.List<ItemStack> class_23712 = ContainerComponentManipulators.CONTAINER
                .getContents(class_17994.get(DataComponents.CONTAINER)).toList();
            String string = class_23712.toString();
            if (linkedHashMap.containsKey(string)) {
                ItemStack class_17995 = (ItemStack)linkedHashMap.get(string);
                class_17995.setCount(class_17995.getCount() + 1);
                continue;
            }
            linkedHashMap.put(string, class_17994.copy());
        }
        ArrayList<ItemStack> arrayList = new ArrayList<ItemStack>(linkedHashMap.values());
        arrayList.sort((ItemStack class_17992, ItemStack class_17993) -> Integer.compare(class_17993.getCount(), class_17992.getCount()));
        return arrayList;
    }

    public static int a(ResourceKey<Enchantment> class_53212) {
        Inventory class_16612 = bl.a.player.getInventory();
        for (int i2 = 0; i2 < 36; ++i2) {
            Set<ResourceKey<Enchantment>> set;
            ItemStack class_17992 = class_16612.getItem(i2);
            if (class_17992 == null || class_17992.getItem() != Items.ENCHANTED_BOOK || !(set = bi.a(class_17992)).contains(class_53212)) continue;
            return i2;
        }
        return -1;
    }

    public static int a(Set<ResourceKey<Enchantment>> set) {
        Inventory class_16612 = bl.a.player.getInventory();
        for (int i2 = 0; i2 < 36; ++i2) {
            ItemStack class_17992 = class_16612.getItem(i2);
            if (class_17992 == null || class_17992.getItem() != Items.ENCHANTED_BOOK) continue;
            Set<ResourceKey<Enchantment>> set2 = bi.a(class_17992);
            boolean bl2 = true;
            for (ResourceKey<Enchantment> class_53212 : set) {
                if (set2.contains(class_53212)) continue;
                bl2 = false;
                break;
            }
            if (!bl2) continue;
            return i2;
        }
        return -1;
    }

    public static int a(Item class_17922) {
        if (class_17922 == Items.AIR) {
            return -1;
        }
        for (int i2 = 0; i2 < 45; ++i2) {
            Item class_17923 = bl.a.player.getInventory().getItem(i2).getItem();
            if (class_17923 != class_17922) continue;
            return i2;
        }
        return -1;
    }

    public static boolean b(Item class_17922) {
        return bl.a(class_17922) != -1;
    }

    public static void c() {
        if (!c && bl.a.player.isSprinting()) {
            bl.a.player.connection.send((Packet)new ServerboundPlayerCommandPacket((Entity)bl.a.player, ServerboundPlayerCommandPacket.Action.STOP_SPRINTING));
            c = true;
        }
    }

    public static void d() {
        if (c) {
            bl.a.player.connection.send((Packet)new ServerboundPlayerCommandPacket((Entity)bl.a.player, ServerboundPlayerCommandPacket.Action.START_SPRINTING));
            c = false;
        }
    }

    public static void a(int n2) {
        if (bl.d(n2)) {
            return;
        }
        bl.f(n2);
    }

    public static void c(Item class_17922) {
        int n2 = bl.a(class_17922);
        bl.a(n2);
    }

    public static void a(int n2, int n3) {
        if (bl.e(n2)) {
            bl.g(n2);
        } else {
            ItemStack class_17992 = bl.a.player.getInventory().getItem(n2);
            boolean bl2 = !class_17992.isEmpty();
            InvUtils.move().from(n2).to(n3);
            if (bl2) {
                InvUtils.click().to(n2);
            }
        }
    }

    public static void a(int n2, Runnable runnable) {
        bl.a(n2);
        runnable.run();
        bl.a(n2);
        bl.e();
    }

    public static void b(int n2) {
        if (bl.d(n2)) {
            return;
        }
        bl.g(n2);
    }

    public static void c(int n2) {
        if (bl.d(n2) || bl.e(n2)) {
            return;
        }
        bl.f(n2);
    }

    public static void e() {
        bl.a.player.connection.send((Packet)new ServerboundContainerClosePacket(bl.a.player.containerMenu.containerId));
    }

    private static void f(int n2) {
        int n3 = SlotUtils.indexToId((int)n2);
        bl.c();
        int n4 = bl.a.player.getInventory().getSelectedSlot();
        bl.a.gameMode.handleContainerInput(bl.a.player.containerMenu.containerId, n3, n4, ContainerInput.SWAP, (Player)MeteorClient.mc.player);
        bl.d();
    }

    private static void g(int n2) {
        bl.a.player.getInventory().setSelectedSlot(n2);
        a.getConnection().send((Packet)new ServerboundSetCarriedItemPacket(n2));
    }

    public static void b(int n2, int n3) {
        int n4 = SlotUtils.indexToId((int)n2);
        bl.d(n4, n3);
    }

    public static void c(int n2, int n3) {
        int n4 = SlotUtils.indexToId((int)n2);
        bl.e(n4, n3);
    }

    public static void d(int n2, int n3) {
        int n4 = bl.a.player.containerMenu.containerId;
        bl.a.gameMode.handleContainerInput(n4, n2, 0, ContainerInput.PICKUP, (Player)bl.a.player);
        bl.a.gameMode.handleContainerInput(n4, n3, 1, ContainerInput.PICKUP, (Player)bl.a.player);
        bl.a.gameMode.handleContainerInput(n4, n2, 0, ContainerInput.PICKUP, (Player)bl.a.player);
    }

    public static void e(int n2, int n3) {
        int n4 = bl.a.player.containerMenu.containerId;
        bl.a.gameMode.handleContainerInput(n4, n2, 1, ContainerInput.PICKUP, (Player)bl.a.player);
        bl.a.gameMode.handleContainerInput(n4, n3, 0, ContainerInput.PICKUP, (Player)bl.a.player);
    }

    public static boolean f() {
        return InvUtils.testInMainHand((Item[])new Item[]{Items.SHULKER_BOX, Items.DYED_SHULKER_BOX.pick(DyeColor.WHITE), Items.DYED_SHULKER_BOX.pick(DyeColor.ORANGE), Items.DYED_SHULKER_BOX.pick(DyeColor.MAGENTA), Items.DYED_SHULKER_BOX.pick(DyeColor.LIGHT_BLUE), Items.DYED_SHULKER_BOX.pick(DyeColor.YELLOW), Items.DYED_SHULKER_BOX.pick(DyeColor.LIME), Items.DYED_SHULKER_BOX.pick(DyeColor.PINK), Items.DYED_SHULKER_BOX.pick(DyeColor.GRAY), Items.DYED_SHULKER_BOX.pick(DyeColor.LIGHT_GRAY), Items.DYED_SHULKER_BOX.pick(DyeColor.CYAN), Items.DYED_SHULKER_BOX.pick(DyeColor.PURPLE), Items.DYED_SHULKER_BOX.pick(DyeColor.BLUE), Items.DYED_SHULKER_BOX.pick(DyeColor.BROWN), Items.DYED_SHULKER_BOX.pick(DyeColor.GREEN), Items.DYED_SHULKER_BOX.pick(DyeColor.RED), Items.DYED_SHULKER_BOX.pick(DyeColor.BLACK)});
    }

    public static int g() {
        return bl.a.player.getInventory().getSelectedSlot();
    }

    public static int h() {
        if (bl.a.player.containerMenu instanceof InventoryMenu) {
            return bl.a.player.containerMenu.slots.size() - bl.i() - 1;
        }
        return bl.a.player.containerMenu.slots.size() - bl.i();
    }

    public static int i() {
        return bl.a.player.getInventory().getNonEquipmentItems().size();
    }

    public static boolean d(int n2) {
        return bl.a.player.getInventory().getSelectedSlot() == n2;
    }

    public static boolean e(int n2) {
        return n2 >= 0 && n2 <= 8;
    }
}

