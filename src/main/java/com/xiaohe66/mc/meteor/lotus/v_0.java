/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import net.minecraft.world.item.DyeColor;

import com.xiaohe66.mc.meteor.lotus.af;
import com.xiaohe66.mc.meteor.lotus.b_0;
import com.xiaohe66.mc.meteor.lotus.bl;
import com.xiaohe66.mc.meteor.lotus.bm;
import com.xiaohe66.mc.meteor.lotus.w_0;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.EnumSetting;
import meteordevelopment.meteorclient.settings.ItemListSetting;
import meteordevelopment.meteorclient.settings.KeybindSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.utils.misc.Keybind;
import meteordevelopment.meteorclient.utils.misc.Names;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.RecipeDisplayEntry;
import net.minecraft.world.item.crafting.display.RecipeDisplayId;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.client.ClientRecipeBook;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.client.gui.screens.recipebook.RecipeCollection;
import net.minecraft.world.item.equipment.trim.ArmorTrim;
import net.minecraft.world.item.component.Fireworks;
import net.minecraft.core.component.DataComponents;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/*
 * Renamed from com.xiaohe66.mc.meteor.lotus.V
 */
public class v_0
extends af {
    private static final Logger a = LoggerFactory.getLogger(v_0.class);
    private static final Map<Item, Item> b;
    public final Setting<List<Item>> c;
    public final Setting<Keybind> d;
    public final Setting<Keybind> e;
    public final Setting<w_0> f;
    public final Setting<Boolean> g;
    private static final long h = 1000L;
    public Item i;
    public boolean l;
    public boolean m;
    public boolean n;
    public long o;
    public int p;
    public Item q;
    public Item r;
    public Item s;
    public ArmorTrim t;

    public v_0() {
        super(b_0.a("\u001c\u81a5\u52e7\u5447\u625f", 79), b_0.a("\u5f68\u98d6\u5785\u5d48\u4ff1\u535d\u62bb\u9596\u908d\u535d\u4fd2\u7585\u30af\u5d48\u4ff1\u535d\u5342\u8147\u5205\u8b6b\u5286\u91e0\u6514\u62bb\u62e6\u5205\u90a4\u6244\u54a5\u62bd\u72c4\u546c\uffb6\u9596\u908d\u535d\u5342\u8b6b\u5286\u5d5f\u6593\u7fc3\u7629\u91e0\u6514\u5edb\u5f07\u7302\u54a5\u62bd\u30af", 173), 3);
        this.c = this.j.add((Setting)((ItemListSetting.Builder)((ItemListSetting.Builder)((ItemListSetting.Builder)new ItemListSetting.Builder().name(b_0.a("\u54e8\u62f0\u7289\u5421", 224))).description(b_0.a("\u9744\u89c5\u544c\u6254\u76c0\u722d\u5485", 68))).defaultValue(List.of())).build());
        this.d = this.j.add((Setting)((KeybindSetting.Builder)((KeybindSetting.Builder)((KeybindSetting.Builder)new KeybindSetting.Builder().name(b_0.a("\u5476\u626e\u9550", 126))).description(b_0.a("\u54ab\u62b3\u958d", 163))).defaultValue(Keybind.fromKey((int)67))).action(() -> this.a(false)).build());
        this.e = this.j.add((Setting)((KeybindSetting.Builder)((KeybindSetting.Builder)((KeybindSetting.Builder)new KeybindSetting.Builder().name(b_0.a("\u4ed5\u510d\u54ff\u62e7\u95d9", 247))).description(b_0.a("\u4ead\u5175\u5487\u629f\u95a1", 143))).defaultValue(Keybind.fromKey((int)86))).action(() -> this.a(true)).build());
        this.f = this.j.add((Setting)((EnumSetting.Builder)((EnumSetting.Builder)((EnumSetting.Builder)new EnumSetting.Builder().name(b_0.a("\u709d\u82f3\u905d\u5ee4", 66))).description(b_0.a("\u544e\u6256\u7099\u82f7\u65b0\u4f39\u756e\u76c2\u702d\u8329\u6536\u9189\uff4e\u51f5\u5bdc\u9898\u880a\u9059\u5ee0\uff4f", 70))).defaultValue(w_0.c)).build());
        this.g = this.j.add((Setting)((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)new BoolSetting.Builder().name(b_0.a("\u5152\u95cc\u756d\u9743", 33))).description(b_0.a("\u57bd\u549d\u6285\u5b19\u6b40\u549b\u51e6\u9578\u75d9\u97f7", 149))).defaultValue(true)).build());
    }

    @EventHandler
    private void onTick(TickEvent.Pre pre) {
        if (!this.d()) {
            return;
        }
        if (!this.l) {
            return;
        }
        AbstractContainerMenu class_17032 = this.mc.player.containerMenu;
        if (class_17032 instanceof CraftingMenu) {
            CraftingMenu class_17142 = (CraftingMenu)class_17032;
            if (((List)this.c.get()).isEmpty()) {
                return;
            }
            this.a(class_17142);
        } else {
            class_17032 = this.mc.player.containerMenu;
            if (class_17032 instanceof SmithingMenu) {
                SmithingMenu class_48622 = (SmithingMenu)class_17032;
                if (this.q == null && this.r == null && this.s == null) {
                    this.b();
                    return;
                }
                this.a(class_48622);
            } else {
                this.b();
            }
        }
    }

    private void a(CraftingMenu class_17142) {
        if (this.i == Items.FIREWORK_ROCKET) {
            this.c(class_17142);
            return;
        }
        if (bm.a(this.i)) {
            this.b(class_17142);
            return;
        }
        Map<Item, RecipeDisplayId> map = this.c();
        if (map.containsKey(this.i)) {
            RecipeDisplayId class_102982 = map.get(this.i);
            this.mc.gameMode.handlePlaceRecipe(class_17142.containerId, class_102982, true);
            ContainerInput class_17132 = this.m ? ContainerInput.THROW : ContainerInput.QUICK_MOVE;
            this.mc.gameMode.handleContainerInput(class_17142.containerId, 0, 1, class_17132, (Player)this.mc.player);
            this.l();
            return;
        }
        this.b();
    }

    private void a(SmithingMenu class_48622) {
        ItemStack class_17993 = class_48622.getSlot(3).getItem();
        if (!class_17993.isEmpty()) {
            ArmorTrim class_80532 = (ArmorTrim)class_17993.get(DataComponents.TRIM);
            if (class_80532 != null) {
                this.t = class_80532;
            }
            if (this.m) {
                InvUtils.drop().slotId(3);
            } else {
                InvUtils.shiftClick().slotId(3);
            }
        } else if (class_48622.getSlot(0).getItem().isEmpty() && this.q != null && this.q != Items.AIR) {
            ItemStack class_17994 = this.a((ItemStack class_17992) -> class_17992.getItem() == this.q);
            if (class_17994.isEmpty()) {
                this.b();
                return;
            }
            InvUtils.shiftClick().slot(this.t());
        } else if (class_48622.getSlot(1).getItem().isEmpty() && this.r != null && this.r != Items.AIR) {
            ItemStack class_17995 = this.a((ItemStack class_17992) -> {
                if (class_17992.getItem() != this.r) {
                    return false;
                }
                if (this.t != null) {
                    ArmorTrim class_80532 = (ArmorTrim)class_17992.get(DataComponents.TRIM);
                    return !this.t.equals((Object)class_80532);
                }
                return true;
            });
            if (class_17995.isEmpty()) {
                this.b();
                return;
            }
            InvUtils.shiftClick().slot(this.t());
        } else if (class_48622.getSlot(2).getItem().isEmpty() && this.s != null && this.s != Items.AIR) {
            ItemStack class_17996 = this.a((ItemStack class_17992) -> class_17992.getItem() == this.s);
            if (class_17996.isEmpty()) {
                this.b();
                return;
            }
            InvUtils.shiftClick().slot(this.t());
        }
        this.l();
    }

    private void b(CraftingMenu class_17142) {
        ItemStack class_17993 = class_17142.getResultSlot().getItem();
        if (class_17993.getItem() == this.i) {
            this.n = false;
            if (this.m) {
                InvUtils.drop().slotId(0);
            } else {
                InvUtils.shiftClick().slotId(0);
            }
            this.l();
            return;
        }
        Item class_17922 = b.get(this.i);
        boolean bl2 = true;
        boolean bl3 = true;
        for (int i2 = 1; i2 <= 9; ++i2) {
            Item class_17923 = class_17142.getSlot(i2).getItem().getItem();
            if (bm.a(class_17923)) {
                bl2 = false;
            }
            if (class_17923 != class_17922) continue;
            bl3 = false;
        }
        if (bl2) {
            ItemStack class_17994;
            if (this.n) {
                if (System.currentTimeMillis() - this.o < 1000L) {
                    this.l();
                    return;
                }
                this.n = false;
            }
            if ((class_17994 = this.a((ItemStack class_17992) -> bm.a(class_17992.getItem()) && class_17992.getItem() != this.i)).isEmpty()) {
                this.b();
            } else {
                InvUtils.shiftClick().slot(this.t());
                this.n = true;
                this.o = System.currentTimeMillis();
                this.l();
            }
        } else if (bl3) {
            this.n = false;
            ItemStack class_17995 = this.a((ItemStack class_17992) -> class_17992.getItem() == class_17922);
            if (class_17995.isEmpty()) {
                this.b();
            } else {
                InvUtils.shiftClick().slot(this.t());
                this.l();
            }
        } else {
            this.l();
        }
    }

    private int a(ItemStack class_17992) {
        if (class_17992.getItem() != Items.FIREWORK_ROCKET) {
            return -1;
        }
        Fireworks class_92842 = (Fireworks)class_17992.get(DataComponents.FIREWORKS);
        if (class_92842 == null) {
            return -1;
        }
        return class_92842.flightDuration();
    }

    private void c(CraftingMenu class_17142) {
        int n2;
        int n3;
        ItemStack class_17993 = class_17142.getResultSlot().getItem();
        if (class_17993.getItem() == Items.FIREWORK_ROCKET && (n3 = this.a(class_17993)) == this.p) {
            if (this.m) {
                InvUtils.drop().slotId(0);
            } else {
                InvUtils.shiftClick().slotId(0);
            }
            this.l();
            return;
        }
        n3 = 0;
        int n4 = 0;
        for (n2 = 1; n2 <= 9; ++n2) {
            ItemStack class_17994 = class_17142.getSlot(n2).getItem();
            if (class_17994.getItem() == Items.PAPER) {
                ++n3;
                continue;
            }
            if (class_17994.getItem() == Items.GUNPOWDER) {
                ++n4;
                continue;
            }
            if (class_17994.isEmpty()) continue;
            this.warning(b_0.a("\u5de3\u4f5a\u53f6\u4e0c\u5b5e\u572e\u951f\u8be9\u7682\u6756\u659f", 6), new Object[0]);
            this.b();
            return;
        }
        if (n3 <= 0) {
            ItemStack class_17995 = this.a((ItemStack class_17992) -> class_17992.getItem() == Items.PAPER);
            if (class_17995.isEmpty()) {
                this.b();
            } else {
                InvUtils.shiftClick().slot(this.t());
                this.l();
            }
        } else if (n4 > this.p) {
            for (n2 = 1; n2 <= 9; ++n2) {
                if (class_17142.getSlot(n2).getItem().getItem() != Items.GUNPOWDER) continue;
                InvUtils.shiftClick().slotId(n2);
                this.l();
                return;
            }
        } else if (n4 < this.p) {
            ItemStack class_17996 = this.a((ItemStack class_17992) -> class_17992.getItem() == Items.GUNPOWDER);
            if (class_17996.isEmpty()) {
                this.b();
            } else {
                InvUtils.shiftClick().slot(this.t());
                this.l();
            }
        } else {
            this.l();
        }
    }

    private void a(boolean bl2) {
        if (!this.h()) {
            return;
        }
        AbstractContainerMenu class_17032 = this.mc.player.containerMenu;
        if (class_17032 instanceof CraftingMenu) {
            CraftingMenu class_17142 = (CraftingMenu)class_17032;
            if (!bl2 && !InvUtils.find(ItemStack::isEmpty, (int)0, (int)35).found()) {
                this.info(b_0.a("\u971e\u899f\u81ed\u5c0f\u7547\u4e1e\u4e34\u7a64\u4f53", 30), new Object[0]);
                return;
            }
            Item class_17032i = Items.AIR;
            Slot class_17352 = class_17142.getResultSlot();
            ItemStack class_17992 = class_17352.getItem();
            if (!class_17992.isEmpty()) {
                if (!((List)this.c.get()).contains(class_17992.getItem())) {
                    ((List)this.c.get()).add(class_17992.getItem());
                }
                class_17032i = class_17992.getItem();
            }
            if (class_17032i == Items.AIR) {
                Map<Item, RecipeDisplayId> map = this.c();
                for (Map.Entry<Item, RecipeDisplayId> entry : map.entrySet()) {
                    Item class_17922 = entry.getKey();
                    if (!((List)this.c.get()).contains(class_17922)) continue;
                    class_17032i = class_17922;
                    if (!b.containsKey(class_17922)) continue;
                    break;
                }
            }
            if (class_17032i == Items.AIR) {
                return;
            }
            if (class_17032i == Items.FIREWORK_ROCKET) {
                this.p = ((w_0)((Object)this.f.get())).a();
            }
            this.i = class_17032i;
            this.l = true;
            this.m = bl2;
            this.n = false;
            this.info("\u5408\u6210\u7269\u54c1: " + Names.get(class_17032i), new Object[0]);
        } else {
            class_17032 = this.mc.player.containerMenu;
            if (class_17032 instanceof SmithingMenu) {
                SmithingMenu class_48622 = (SmithingMenu)class_17032;
                if (!bl2 && !InvUtils.find(ItemStack::isEmpty, (int)0, (int)35).found()) {
                    this.info(b_0.a("\u9791\u8910\u8162\u5c80\u75c8\u4e91\u4ebb\u7aeb\u4fdc", 145), new Object[0]);
                    return;
                }
                ItemStack class_17032s = class_48622.getSlot(0).getItem();
                ItemStack class_17993 = class_48622.getSlot(1).getItem();
                ItemStack class_17994 = class_48622.getSlot(2).getItem();
                ItemStack class_17995 = class_48622.getSlot(3).getItem();
                if (class_17995.isEmpty() && (class_17032s.isEmpty() || class_17993.isEmpty() || class_17994.isEmpty())) {
                    return;
                }
                if (!class_17995.isEmpty()) {
                    this.t = (ArmorTrim)class_17995.get(DataComponents.TRIM);
                }
                this.q = class_17032s.isEmpty() ? null : class_17032s.getItem();
                this.r = class_17993.isEmpty() ? null : class_17993.getItem();
                this.s = class_17994.isEmpty() ? null : class_17994.getItem();
                this.i = class_17995.isEmpty() ? Items.AIR : class_17995.getItem();
                this.l = true;
                this.m = bl2;
                this.n = false;
                this.info("\u953b\u9020\u53f0\u5408\u6210: " + (this.i == Items.AIR ? b_0.a("\u5d36\u8b02\u52ef\u9189\u657d", 196) : Names.get((Item)this.i)), new Object[0]);
            } else {
                this.l = false;
            }
        }
    }

    private void a() {
        if (((Boolean)this.g.get()).booleanValue()) {
            bl.a();
        }
    }

    private void b() {
        this.info(b_0.a("\u5491\u6289\u7e4a\u67c6", 153), new Object[0]);
        this.l = false;
        this.q = null;
        this.r = null;
        this.s = null;
        this.t = null;
        this.a();
    }

    private Map<Item, RecipeDisplayId> c() {
        HashMap<Item, RecipeDisplayId> hashMap = new HashMap<Item, RecipeDisplayId>();
        ClientRecipeBook class_2992 = this.mc.player.getRecipeBook();
        for (RecipeCollection StructureTemplate$Palette : class_2992.getCollections()) {
            List<RecipeDisplayEntry> list = StructureTemplate$Palette.getSelectedRecipes(RecipeCollection.CraftableStatus.CRAFTABLE);
            for (RecipeDisplayEntry class_102972 : list) {
                RecipeDisplay class_102952 = class_102972.display();
                List<ItemStack> list2 = class_102952.result().resolveForStacks(SlotDisplayContext.fromLevel((Level)this.mc.level));
                for (ItemStack class_17992 : list2) {
                    Item class_17922 = class_17992.getItem();
                    if (!((List)this.c.get()).contains(class_17922)) continue;
                    hashMap.put(class_17922, class_102972.id());
                }
            }
        }
        return hashMap;
    }

    static {
        HashMap<Item, Item> hashMap = new HashMap<Item, Item>();
        hashMap.put(Items.DYED_SHULKER_BOX.pick(DyeColor.WHITE), Items.DYE.pick(DyeColor.WHITE));
        hashMap.put(Items.DYED_SHULKER_BOX.pick(DyeColor.ORANGE), Items.DYE.pick(DyeColor.ORANGE));
        hashMap.put(Items.DYED_SHULKER_BOX.pick(DyeColor.MAGENTA), Items.DYE.pick(DyeColor.MAGENTA));
        hashMap.put(Items.DYED_SHULKER_BOX.pick(DyeColor.LIGHT_BLUE), Items.DYE.pick(DyeColor.LIGHT_BLUE));
        hashMap.put(Items.DYED_SHULKER_BOX.pick(DyeColor.YELLOW), Items.DYE.pick(DyeColor.YELLOW));
        hashMap.put(Items.DYED_SHULKER_BOX.pick(DyeColor.LIME), Items.DYE.pick(DyeColor.LIME));
        hashMap.put(Items.DYED_SHULKER_BOX.pick(DyeColor.PINK), Items.DYE.pick(DyeColor.PINK));
        hashMap.put(Items.DYED_SHULKER_BOX.pick(DyeColor.GRAY), Items.DYE.pick(DyeColor.GRAY));
        hashMap.put(Items.DYED_SHULKER_BOX.pick(DyeColor.LIGHT_GRAY), Items.DYE.pick(DyeColor.LIGHT_GRAY));
        hashMap.put(Items.DYED_SHULKER_BOX.pick(DyeColor.CYAN), Items.DYE.pick(DyeColor.CYAN));
        hashMap.put(Items.DYED_SHULKER_BOX.pick(DyeColor.PURPLE), Items.DYE.pick(DyeColor.PURPLE));
        hashMap.put(Items.DYED_SHULKER_BOX.pick(DyeColor.BLUE), Items.DYE.pick(DyeColor.BLUE));
        hashMap.put(Items.DYED_SHULKER_BOX.pick(DyeColor.BROWN), Items.DYE.pick(DyeColor.BROWN));
        hashMap.put(Items.DYED_SHULKER_BOX.pick(DyeColor.GREEN), Items.DYE.pick(DyeColor.GREEN));
        hashMap.put(Items.DYED_SHULKER_BOX.pick(DyeColor.RED), Items.DYE.pick(DyeColor.RED));
        hashMap.put(Items.DYED_SHULKER_BOX.pick(DyeColor.BLACK), Items.DYE.pick(DyeColor.BLACK));
        b = Collections.unmodifiableMap(hashMap);
    }
}

