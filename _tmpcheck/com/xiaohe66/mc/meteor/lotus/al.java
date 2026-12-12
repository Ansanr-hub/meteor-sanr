/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import com.xiaohe66.mc.meteor.lotus.af;
import com.xiaohe66.mc.meteor.lotus.b_0;
import com.xiaohe66.mc.meteor.lotus.bl;
import com.xiaohe66.mc.meteor.lotus.bm;
import com.xiaohe66.mc.meteor.lotus.bq;
import com.xiaohe66.mc.meteor.lotus.bu;
import com.xiaohe66.mc.meteor.lotus.c_0;
import com.xiaohe66.mc.meteor.lotus.d_0;
import com.xiaohe66.mc.meteor.lotus.e_0;
import com.xiaohe66.mc.meteor.lotus.f_0;
import com.xiaohe66.mc.meteor.lotus.g;
import com.xiaohe66.mc.meteor.lotus.h_0;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.KeybindSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.utils.misc.Keybind;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.core.component.DataComponents;
import org.lwjgl.glfw.GLFW;

public class al
extends af {
    private static final Comparator<ItemStack> a = Comparator.comparingInt((ItemStack class_17992) -> BuiltInRegistries.ITEM.getId(class_17992.getItem()));
    private static final Comparator<ItemStack> b = (class_17992, class_17993) -> Integer.compare(class_17993.getCount(), class_17992.getCount());
    private static final Comparator<ItemStack> c = a.thenComparing(b);
    public final SettingGroup d;
    public final Setting<Boolean> e;
    public final Setting<Keybind> f;
    public final Setting<Boolean> g;
    public final Setting<Keybind> h;
    public final Setting<Boolean> i;
    public final Setting<Keybind> l;
    public final Setting<Boolean> m;
    public final Setting<Boolean> n;
    public final LinkedHashSet<Integer> o;
    public final List<Integer> p;
    public Item q;
    public boolean r;
    public boolean s;

    public al() {
        super(b_0.a("\u00a2\u5f05\u6399\u7287\u542f\u6423\u4fb2", 238), "\u5feb\u6377\u7269\u54c1\u64cd\u4f5c\uff1ashift \u62d6\u62fd\u79fb\u52a8\u3001alt \u540c\u7c7b\u79fb\u52a8/\u4e22\u5f03\u3001R \u6392\u5e8f", 0);
        this.d = this.settings.getDefaultGroup();
        this.e = this.d.add((Setting)((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)new BoolSetting.Builder().name(b_0.a("\u6212\u6239\u6409\u4f98", 196))).description(b_0.a("\u6301\u4f47\u7ed9\u5b92\u768c(\u9526\u4f45(\u62de\u62f5\u9f28\u680f\uff04\u657c\u7ecc\u79f3\u52a0\u7ec7\u8fcf\u768c\u7261\u54c9", 8))).defaultValue(true)).build());
        this.f = this.d.add((Setting)((KeybindSetting.Builder)((KeybindSetting.Builder)((KeybindSetting.Builder)((KeybindSetting.Builder)new KeybindSetting.Builder().name(b_0.a("\u62d0\u62fb\u64cb\u4f5a+\u9528\u4f4b", 6))).description(b_0.a("\u6306\u4f40\u7ede\u5b95\u768b/\u9521\u4f42/\u62d9\u62f2\u9f2f\u6808\uff03\u657b\u7ecb\u79f4\u52a7\u7ec0\u8fc8\u768b\u7266\u54ce", 15))).defaultValue(Keybind.fromKey((int)340))).visible(() -> this.e.get())).build());
        this.g = this.d.add((Setting)((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)new BoolSetting.Builder().name(b_0.a("\u54a3\u7cd4\u6462\u4ff3", 175))).description(b_0.a("\u63af\u4fe9\u7e77\u5b3c\u7622\u0086\u9588\u4feb\u0086\u701f\u515d\u72cf\u5467\u795d\u520e\u54aa\u7cdd\u572d\uffaa\u6270\u625b\u5296\u75ea\u97c4\u59b0\u4e84\u5fa5\u54aa\u7cdd\u572d", 166))).defaultValue(true)).build());
        this.h = this.d.add((Setting)((KeybindSetting.Builder)((KeybindSetting.Builder)((KeybindSetting.Builder)new KeybindSetting.Builder().name(b_0.a("\u5458\u7c2f\u6499\u4f08y\u957a\u4f19", 84))).description(b_0.a("\u63b2\u4ff4\u7e6a\u5b21\u763f\u009b\u9595\u4ff6\u009b\u7002\u5140\u72d2\u547a\u7940\u5213\u54b7\u7cc0\u5730\uffb7\u626d\u6246\u528b\u75f7\u97d9\u59ad\u4e99\u5fb8\u54b7\u7cc0\u5730", 187))).defaultValue(Keybind.fromKey((int)342))).build());
        this.i = this.d.add((Setting)((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)new BoolSetting.Builder().name(b_0.a("\u72bf\u5417\u6344\u5e59", 214))).description(b_0.a("\u63e8\u4eea\u7e30\u5b7b\u95cf\u4fac\u5b18\u5fb2\u52ac\u53db\u573e\u7288\u5420\u8f3a\u88ad\u6373\u5e6e", 225))).defaultValue(true)).build());
        this.l = this.d.add((Setting)((KeybindSetting.Builder)((KeybindSetting.Builder)((KeybindSetting.Builder)((KeybindSetting.Builder)new KeybindSetting.Builder().name(b_0.a("\u6398\u5e85\u9524\u4f47", 10))).description("\u6309\u4e0b\u540e\u5bf9\u5f53\u524d\u533a\u57df\u7269\u54c1\u8fdb\u884c\u6392\u5e8f\uff08\u5bb9\u5668/\u80cc\u5305\uff09")).defaultValue(Keybind.fromKey((int)82))).visible(() -> this.i.get())).action(() -> {
            if (((Boolean)this.i.get()).booleanValue()) {
                this.a();
            }
        }).build());
        this.m = this.d.add((Setting)((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)new BoolSetting.Builder().name(b_0.a("\u638c\u5e91\u5ff5\u6369\u6811", 30))).description(b_0.a("\u6378\u5e65\u8026\u53ef\u651c\u66c5\u54cc\u53ef\u54c1\u5f01\u639d\u68e5", 234))).defaultValue(false)).visible(() -> this.i.get())).build());
        this.n = this.d.add((Setting)((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)new BoolSetting.Builder().name(b_0.a("\u6ec0\u8f74\u79e1\u52b2", 26))).description("\u542f\u7528\u540e\uff0c\u5728\u80cc\u5305/\u5bb9\u5668\u754c\u9762\u4e2d\u6eda\u52a8\u9f20\u6807\u6eda\u8f6e\u53ef\u5feb\u901f\u8f6c\u79fb\u5355\u4e2a\u7269\u54c1")).defaultValue(true)).build());
        this.o = new LinkedHashSet();
        this.p = new ArrayList<Integer>();
    }

    @EventHandler
    private void onTick(TickEvent.Post post) {
        if (!this.d()) {
            return;
        }
        if (!this.p.isEmpty()) {
            Integer n2 = this.p.removeFirst();
            InvUtils.click().slotId(n2.intValue());
            this.l();
            return;
        }
        if (this.o.isEmpty()) {
            return;
        }
        Integer n3 = this.o.removeFirst();
        ItemStack class_17992 = this.b(n3);
        if (class_17992.isEmpty()) {
            this.warning("\u60f3\u79fb\u52a8, \u4f46\u683c\u5b50\u7a7a\u4e86 : " + n3, new Object[0]);
            return;
        }
        if (this.d(n3)) {
            if (this.r()) {
                this.warning(b_0.a("\u80a4\u536d\u6e89\u4eee", 104), new Object[0]);
                this.x();
                return;
            }
        } else if (this.q()) {
            this.warning(b_0.a("\u5b1b\u56ca\u6e43\u4e24", 162), new Object[0]);
            this.x();
            return;
        }
        if (this.s) {
            InvUtils.drop().slotId(n3.intValue());
        } else {
            InvUtils.shiftClick().slotId(n3.intValue());
        }
        this.l();
    }

    /*
     * WARNING - void declaration
     */
    public void a() {
        List<Integer> var8_12 = null;
        ArrayList<ItemStack> arrayList;
        if (!(this.mc.gui.screen() instanceof AbstractContainerScreen)) {
            return;
        }
        AbstractContainerMenu class_17032 = this.mc.player.containerMenu;
        List<Integer> list = this.c();
        if (list.isEmpty()) {
            return;
        }
        int n2 = list.size();
        ArrayList<ItemStack> arrayList2 = new ArrayList<ItemStack>(n2);
        for (Integer serializable2 : list) {
            arrayList2.add(class_17032.getSlot(serializable2.intValue()).getItem().copy());
        }
        this.x();
        ArrayList<ItemStack> arrayList3 = new ArrayList<ItemStack>();
        ArrayList<ItemStack> arrayList4 = new ArrayList<ItemStack>(n2);
        for (ItemStack class_17992 : arrayList2) {
            if (!class_17992.isEmpty() && bm.c(class_17992.getItem())) {
                arrayList3.add(class_17992.copy());
                continue;
            }
            arrayList4.add(class_17992);
        }
        List<ItemStack> list2 = this.a(arrayList4);
        if (!arrayList3.isEmpty()) {
            arrayList3.sort(c);
            this.a(list, arrayList2, arrayList3, list2.size());
        }
        if (arrayList3.isEmpty()) {
            List<Integer> list3 = list;
            arrayList = arrayList2;
        } else {
            ArrayList<Integer> arrayList5 = new ArrayList<Integer>(n2);
            arrayList = new ArrayList(n2);
            for (int i2 = 0; i2 < n2; ++i2) {
                ItemStack class_17993 = (ItemStack)arrayList2.get(i2);
                if (!class_17993.isEmpty() && bm.c(class_17993.getItem())) continue;
                arrayList5.add(list.get(i2));
                arrayList.add(class_17993);
            }
        }
        this.a(var8_12, arrayList, list2);
    }

    private void a(List<Integer> list, List<ItemStack> list2, List<ItemStack> list3, int n2) {
        int n3 = list.size();
        for (int i2 = 0; i2 < list3.size(); ++i2) {
            int n4;
            int n5 = n2 + i2;
            ItemStack class_17992 = list3.get(i2);
            ItemStack class_17993 = list2.get(n5);
            if (al.a(class_17993, class_17992)) continue;
            int n6 = -1;
            for (n4 = 0; n4 < n2; ++n4) {
                if (!al.a(list2.get(n4), class_17992)) continue;
                n6 = n4;
                break;
            }
            if (n6 < 0) {
                for (n4 = n3 - 1; n4 > n5; --n4) {
                    if (!al.a(list2.get(n4), class_17992)) continue;
                    n6 = n4;
                    break;
                }
            }
            if (n6 < 0) {
                this.warning(b_0.a("\u95f1\u8b07\u766c\u725e\u60e9\u00db", 232), new Object[0]);
                return;
            }
            n4 = list.get(n6);
            int n7 = list.get(n5);
            ItemStack class_17994 = list2.get(n6);
            if (class_17993.isEmpty()) {
                this.p.add(n4);
                this.p.add(n7);
                list2.set(n6, ItemStack.EMPTY);
                list2.set(n5, class_17994);
                continue;
            }
            int n8 = this.a(list, list2);
            if (n8 < 0) {
                this.warning(b_0.a("\u6ca2\u670a\u7a79\u683f\uff0f\u8df0\u8fc4\u6535\u7eb0\u8888\u6391\u5e8c", 3), new Object[0]);
                return;
            }
            this.p.add(n7);
            this.p.add(n8);
            this.p.add(n4);
            this.p.add(n7);
            this.p.add(n8);
            this.p.add(n4);
            list2.set(n6, class_17993);
            list2.set(n5, class_17994);
        }
    }

    private int a(List<Integer> list, List<ItemStack> list2) {
        int n2;
        int var4_5;
        for (int i2 = 0; i2 < list2.size(); ++i2) {
            if (!list2.get(i2).isEmpty()) continue;
            return list.get(i2);
        }
        AbstractContainerMenu class_17032 = this.mc.player.containerMenu;
        if (class_17032 instanceof InventoryMenu) {
            var4_5 = 9;
            n2 = 45;
        } else {
            var4_5 = 0;
            n2 = class_17032.slots.size();
        }
        for (int i3 = var4_5; i3 < n2; ++i3) {
            if (!class_17032.getSlot(i3).getItem().isEmpty()) continue;
            return i3;
        }
        return -1;
    }

    /*
     * Enabled aggressive block sorting
     */
    private void a(List<Integer> list, List<ItemStack> list2, List<ItemStack> list3) {
        int n2 = list.size();
        int n3 = 0;
        while (true) {
            block7: {
                ItemStack class_17992;
                int n4;
                ItemStack class_17993;
                block10: {
                    ItemStack class_17994;
                    ItemStack class_17995;
                    block8: {
                        block9: {
                            int n5;
                            if (n3 >= list3.size()) {
                                return;
                            }
                            ItemStack class_17996 = list3.get(n3);
                            class_17995 = list2.get(n3);
                            if (al.b(class_17995, class_17996)) break block7;
                            for (n5 = n2 - 1; n5 >= 0 && (!al.a(class_17994 = list2.get(n5), class_17996) || n5 < list3.size() && al.a(class_17994, class_17993 = list3.get(n5))); --n5) {
                            }
                            if (n5 < 0 || n5 == n3) break block7;
                            this.p.add(list.get(n5));
                            this.p.add(list.get(n3));
                            class_17994 = list2.get(n5);
                            list2.set(n5, ItemStack.EMPTY);
                            if (!al.c(class_17995, class_17994)) break block8;
                            n4 = class_17995.getMaxStackSize() - class_17995.getCount() - class_17994.getCount();
                            if (n4 >= 0) break block9;
                            class_17993 = class_17994.copyWithCount(-n4);
                            class_17992 = list2.get(n3);
                            class_17992.setCount(class_17992.getMaxStackSize());
                            break block10;
                        }
                        class_17992 = list2.get(n3);
                        class_17992.grow(class_17994.getCount());
                        --n3;
                        break block7;
                    }
                    class_17993 = class_17995;
                    list2.set(n3, class_17994);
                    --n3;
                }
                while (!class_17993.isEmpty()) {
                    for (n4 = n3 + 1; n4 < list3.size(); ++n4) {
                        class_17992 = list3.get(n4);
                        if (class_17992.getItem() != class_17993.getItem()) continue;
                        ItemStack class_17997 = list2.get(n4);
                        if (class_17997.getItem() != class_17992.getItem()) {
                            this.p.add(list.get(n4));
                            list2.set(n4, class_17993);
                            class_17993 = class_17997;
                            break;
                        }
                        if (!al.c(class_17997, class_17993)) continue;
                        this.p.add(list.get(n4));
                        int n6 = class_17997.getMaxStackSize() - class_17997.getCount() - class_17993.getCount();
                        if (n6 < 0) {
                            class_17997.setCount(class_17997.getMaxStackSize());
                            class_17993.setCount(-n6);
                            break;
                        }
                        class_17997.grow(class_17993.getCount());
                        class_17993 = ItemStack.EMPTY;
                        --n3;
                        break;
                    }
                    if (n4 < list3.size()) continue;
                    this.warning(b_0.a("\u95d3\u8b25\u764e\u727c\u60cb\u00f8", 202), new Object[0]);
                    break;
                }
            }
            ++n3;
        }
    }

    private List<Integer> c() {
        int n2;
        int n3;
        int n4;
        boolean bl2;
        if (this.w()) {
            bl2 = false;
            n4 = 0;
            n2 = n3 = this.o();
        } else {
            bl2 = true;
            n4 = 9;
            n3 = 36;
            n2 = 45;
        }
        Set<Integer> set = bq.c();
        ArrayList<Integer> arrayList = new ArrayList<Integer>();
        int n5 = 0;
        int n6 = n4;
        while (n6 < n3) {
            if (!set.contains(n5)) {
                arrayList.add(n6);
            }
            ++n6;
            ++n5;
        }
        if (bl2 && ((Boolean)this.m.get()).booleanValue()) {
            n6 = n3;
            while (n6 < n2) {
                if (!set.contains(n5)) {
                    arrayList.add(n6);
                }
                ++n6;
                ++n5;
            }
        }
        return arrayList;
    }

    private List<ItemStack> a(List<ItemStack> list) {
        int n2;
        ItemStack class_17992;
        HashMap<g, ItemStack> hashMap = new HashMap<g, ItemStack>();
        for (ItemStack object : list) {
            if (object.isEmpty()) continue;
            g g2 = new g(object, true);
            class_17992 = (ItemStack)hashMap.get(g2);
            if (class_17992 == null) {
                hashMap.put(g2, object.copy());
                continue;
            }
            n2 = class_17992.getCount() + object.getCount();
            class_17992.setCount(n2);
        }
        ArrayList arrayList = new ArrayList();
        for (Map.Entry entry : hashMap.entrySet()) {
            ItemStack class_17993;
            int n3;
            class_17992 = (ItemStack)entry.getValue();
            n2 = class_17992.getMaxStackSize();
            for (n3 = class_17992.getCount(); n3 >= n2; n3 -= n2) {
                class_17993 = class_17992.copyWithCount(n2);
                arrayList.add(class_17993);
            }
            if (n3 <= 0) continue;
            class_17993 = class_17992.copyWithCount(n3);
            arrayList.add(class_17993);
        }
        arrayList.sort(c);
        return arrayList;
    }

    @EventHandler
    private void onMouseClick(c_0 c_02) {
        if (!(this.mc.gui.screen() instanceof AbstractContainerScreen)) {
            return;
        }
        if (c_02.c != 0) {
            return;
        }
        Slot class_17352 = this.a(c_02.a, c_02.b, c_02.e, c_02.f);
        if (class_17352 == null || !class_17352.hasItem()) {
            return;
        }
        boolean bl2 = this.z();
        boolean bl3 = this.y();
        if (!bl2 && !bl3) {
            this.q = class_17352.getItem().getItem();
            this.r = this.d(class_17352.index);
            return;
        }
        if (bl2) {
            boolean bl4 = this.d(class_17352.index);
            this.a(bl4, class_17352.getItem());
            c_02.cancel();
        } else if (bl3) {
            // empty if block
        }
    }

    private void a(boolean bl2, ItemStack class_17992) {
        int n2;
        int var4_4;
        NonNullList class_23712 = this.mc.player.containerMenu.slots;
        if (bl2) {
            var4_4 = 0;
            n2 = this.o();
        } else {
            var4_4 = this.o();
            n2 = var4_4 + this.n();
        }
        Item class_17922 = class_17992.getItem();
        if (bm.a(class_17922)) {
            bu bu2 = new bu(class_17992);
            Set<Item> set = bu2.f();
            for (int i2 = var4_4; i2 < n2; ++i2) {
                bu bu3;
                Set<Item> set2;
                Slot class_17352 = (Slot)class_23712.get(i2);
                ItemStack class_17993 = class_17352.getItem();
                if (!bm.a(class_17993.getItem()) || !set.equals(set2 = (bu3 = new bu(class_17993)).f())) continue;
                this.a(class_17352);
            }
            return;
        }
        for (int i3 = var4_4; i3 < n2; ++i3) {
            Slot class_17353 = (Slot)class_23712.get(i3);
            ItemStack class_17994 = class_17353.getItem();
            if (class_17994.getItem() != class_17922) continue;
            this.a(class_17353);
        }
    }

    @EventHandler
    private void onMouseDrag(d_0 d_02) {
        if (!((Boolean)this.e.get()).booleanValue() || !(this.mc.gui.screen() instanceof AbstractContainerScreen)) {
            return;
        }
        if (!this.y()) {
            return;
        }
        Slot class_17352 = this.a(d_02.a, d_02.b, d_02.f, d_02.g);
        if (class_17352 == null || !class_17352.hasItem()) {
            return;
        }
        this.a(class_17352);
        d_02.cancel();
    }

    @EventHandler
    private void onMouseRelease(e_0 e_02) {
        Slot class_17352;
        if (e_02.c != 0) {
            return;
        }
        if (this.z() && (class_17352 = this.a(e_02.a, e_02.b, e_02.d, e_02.e)) == null && this.q != null) {
            Item class_17922 = this.q;
            boolean bl2 = this.r;
            this.x();
            this.s = true;
            ItemStack class_17992 = class_17922.getDefaultInstance();
            if (!this.w()) {
                this.a(false, class_17992);
            } else {
                this.a(bl2, class_17992);
            }
            return;
        }
        this.s = false;
    }

    @EventHandler
    private void onMouseScroll(f_0 f_02) {
        if (!((Boolean)this.n.get()).booleanValue()) {
            return;
        }
        if (!(this.mc.gui.screen() instanceof AbstractContainerScreen)) {
            return;
        }
        Slot class_17352 = this.a(f_02.b(), f_02.c(), f_02.d(), f_02.e());
        if (class_17352 == null || !class_17352.hasItem()) {
            return;
        }
        double d2 = f_02.a();
        if (d2 == 0.0) {
            return;
        }
        boolean bl2 = d2 > 0.0;
        boolean bl3 = this.e(class_17352.index);
        boolean bl4 = this.f(class_17352.index);
        ItemStack class_17992 = class_17352.getItem();
        int n2 = -1;
        int n3 = -1;
        if (bl2) {
            if (bl3) {
                n2 = this.b(class_17992, false);
                if (this.a(class_17352, class_17992)) {
                    n3 = class_17352.index;
                }
            } else if (bl4) {
                n2 = class_17352.index;
                n3 = this.a(class_17992, true);
            }
        } else if (bl3) {
            n2 = class_17352.index;
            n3 = this.a(class_17992, false);
        } else if (bl4) {
            n2 = this.b(class_17992, true);
            if (this.a(class_17352, class_17992)) {
                n3 = class_17352.index;
            }
        }
        if (n2 != -1 && n3 != -1) {
            bl.d(n2, n3);
            f_02.cancel();
        }
    }

    @EventHandler
    private void onScreenClose(h_0 h_02) {
        this.x();
    }

    private boolean w() {
        if (this.mc.gui.screen() instanceof AbstractContainerScreen) {
            return !(this.mc.player.containerMenu instanceof InventoryMenu);
        }
        return false;
    }

    private Slot a(double d2, double d3, int n2, int n3) {
        AbstractContainerMenu class_17032 = this.mc.player.containerMenu;
        for (Slot class_17352 : class_17032.slots) {
            int n4 = class_17352.x + n2;
            int n5 = class_17352.y + n3;
            boolean bl2 = d2 >= (double)n4 && d2 < (double)(n4 + 18) && d3 >= (double)n5 && d3 < (double)(n5 + 18);
            if (!bl2) continue;
            return class_17352;
        }
        return null;
    }

    private void a(Slot class_17352) {
        this.o.add(class_17352.index);
    }

    private void x() {
        this.s = false;
        this.q = null;
        this.r = false;
        this.o.clear();
        this.p.clear();
    }

    private boolean a(Slot class_17352, ItemStack class_17992) {
        if (!class_17352.hasItem()) {
            return true;
        }
        return al.c(class_17352.getItem(), class_17992);
    }

    private boolean e(int n2) {
        if (this.mc.player.containerMenu instanceof InventoryMenu) {
            return n2 >= 9 && n2 < 36;
        }
        return this.d(n2);
    }

    private boolean f(int n2) {
        if (this.mc.player.containerMenu instanceof InventoryMenu) {
            return n2 >= 36 && n2 < 45;
        }
        return !this.d(n2);
    }

    private int a(ItemStack class_17992, boolean bl2) {
        AbstractContainerMenu class_17032 = this.mc.player.containerMenu;
        for (Slot class_17352 : class_17032.slots) {
            if (bl2 && !this.e(class_17352.index) || !bl2 && !this.f(class_17352.index) || !class_17352.hasItem() || !al.c(class_17352.getItem(), class_17992)) continue;
            return class_17352.index;
        }
        for (Slot class_17352 : class_17032.slots) {
            if (bl2 && !this.e(class_17352.index) || !bl2 && !this.f(class_17352.index) || class_17352.hasItem()) continue;
            return class_17352.index;
        }
        return -1;
    }

    private int b(ItemStack class_17992, boolean bl2) {
        AbstractContainerMenu class_17032 = this.mc.player.containerMenu;
        for (Slot class_17352 : class_17032.slots) {
            if (bl2 && !this.e(class_17352.index) || !bl2 && !this.f(class_17352.index) || !class_17352.hasItem() || !al.a(class_17352.getItem(), class_17992)) continue;
            return class_17352.index;
        }
        return -1;
    }

    private boolean y() {
        long l2 = this.mc.getWindow().handle();
        return (Boolean)this.e.get() != false && GLFW.glfwGetKey((long)l2, (int)((Keybind)this.f.get()).getValue()) == 1;
    }

    private boolean z() {
        long l2 = this.mc.getWindow().handle();
        return (Boolean)this.g.get() != false && GLFW.glfwGetKey((long)l2, (int)((Keybind)this.h.get()).getValue()) == 1;
    }

    public static boolean a(ItemStack class_17992, ItemStack class_17993) {
        if (class_17992.getItem() != class_17993.getItem()) {
            return false;
        }
        return al.d(class_17992, class_17993);
    }

    public static boolean b(ItemStack class_17992, ItemStack class_17993) {
        if (class_17992.getItem() != class_17993.getItem()) {
            return false;
        }
        if (class_17992.getCount() != class_17993.getCount()) {
            return false;
        }
        return al.d(class_17992, class_17993);
    }

    public static boolean c(ItemStack class_17992, ItemStack class_17993) {
        Item class_17922 = class_17992.getItem();
        if (class_17922 != class_17993.getItem()) {
            return false;
        }
        if (class_17992.getCount() >= class_17992.getMaxStackSize()) {
            return false;
        }
        if (class_17922 == Items.FILLED_MAP) {
            MapId class_92092 = (MapId)class_17992.get(DataComponents.MAP_ID);
            MapId class_92093 = (MapId)class_17993.get(DataComponents.MAP_ID);
            if (class_92092 == null || class_92093 == null || class_92092.id() != class_92093.id()) {
                return false;
            }
        }
        return al.d(class_17992, class_17993);
    }

    private static boolean d(ItemStack class_17992, ItemStack class_17993) {
        Component class_25612 = class_17992.getCustomName();
        Component class_25613 = class_17993.getCustomName();
        if (class_25612 == null && class_25613 == null) {
            return true;
        }
        if (class_25612 == null || class_25613 == null) {
            return false;
        }
        return class_25612.getString().equals(class_25613.getString());
    }

    public boolean b() {
        return !this.p.isEmpty();
    }

    public void onDeactivate() {
        this.x();
    }
}

