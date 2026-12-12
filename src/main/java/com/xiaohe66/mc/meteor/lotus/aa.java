/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import com.xiaohe66.mc.meteor.lotus.au;
import com.xiaohe66.mc.meteor.lotus.b_0;
import com.xiaohe66.mc.meteor.lotus.bb;
import com.xiaohe66.mc.meteor.lotus.bl;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
import meteordevelopment.meteorclient.utils.misc.Names;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import meteordevelopment.meteorclient.utils.player.SlotUtils;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.network.chat.Component;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.item.BundleItem;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.core.component.DataComponents;

public class aa
extends au {
    private static final int a = 0;
    private static final int b = 1;
    private static final int c = 2;
    public int d;
    public int e;
    public int f;

    public aa() {
        super(b_0.a("\f\u5771\u56bf\u757a\u594c\u5277", 65), b_0.a("\u5941\u527a\u657a\u7eff\u88c7\u4e61\u76c8\u577c\u56b2\u7577\u304e\u89cd\u6c0evl\u8080\u5349\u6745\u007f\u4e66\u657a\u7eff\u88c7d}\u4e66\u5fc9\u5941\u527a\u88c7g~\u4e66\u5dbe\u5941\u527a\u88c7ewl\u7a36\u577c\u56b2\u653c\u9183\u8dff\u5953\u304e", 76), 3);
        this.a(bb.h, this::x);
        this.a(bb.I, this::C);
    }

    @Override
    protected boolean a() {
        return true;
    }

    public void onActivate() {
        this.d = -1;
        this.e = -1;
        this.f = -1;
        this.w();
    }

    private void w() {
        int n2;
        boolean bl2 = this.E();
        if (!bl2) {
            this.toggle();
            return;
        }
        Inventory class_16612 = this.e();
        int n3 = 0;
        int n4 = 0;
        for (n2 = 0; n2 < 36; ++n2) {
            ItemStack class_17992 = class_16612.getItem(n2);
            if (class_17992.getItem() == Items.MAP) {
                n4 += class_17992.getCount();
                continue;
            }
            if (class_17992.getItem() != Items.FILLED_MAP) continue;
            if (class_17992.getCount() == 1) {
                ++n3;
                continue;
            }
            if (class_17992.getCount() <= 2) continue;
            this.warning(b_0.a("\u80c2\u530b\u4e23\u5b56\u5726\u657e\u91c1\u5929\u4e80<\u768a\u573e\u56f0\u7535\".\u8bf9\u5146\u657a\u7408\u80c2\u530b", 14), new Object[0]);
            this.toggle();
            return;
        }
        n2 = this.h(this.d) + n3;
        if (n2 == 0) {
            this.warning(b_0.a("\u6c50\u67f8\u97f1\u8970\u59fc\u52c7\u7675\u57c1\u560f\u75ca", 241), new Object[0]);
            this.toggle();
            return;
        }
        if (n4 < n2) {
            this.warning(b_0.a("\u7a9d\u57d7\u5619\u6597\u9128\u4eea\u8d54\u00cb\u00c7\u97e7\u8966\u00bc\u00c2\u0094\u00ba\u4ecd\u00cb\u00c7\u530d\u67ee\u00bc\u00c2\u0094\u00ba\u4ecd", 231), new Object[]{n2, n4});
            this.toggle();
            return;
        }
        if (this.p() == -1) {
            this.warning(b_0.a("\u80de\u5317\u9712\u8993\u81e1\u5c03#\u4e38\u7a68\u4f5f", 18), new Object[0]);
            this.toggle();
            return;
        }
        this.warning(b_0.a("\u687a\u675f\u5b36\u62aa\u0096\u009a\u5f3f\u59b7\u528c\u00e1\u009f\u00c9\u00e7\u5f9a\u578a\u5644\u7581", 186), new Object[]{n2});
        if (this.mc.player.containerMenu instanceof InventoryMenu) {
            this.m = bb.h;
        } else {
            bl.a();
            this.c(bb.h);
        }
    }

    private void x() {
        ItemStack class_17993 = this.a((ItemStack class_17992) -> class_17992.getItem() == Items.FILLED_MAP && class_17992.getCount() == 2);
        if (!class_17993.isEmpty()) {
            this.f(this.t());
            return;
        }
        ItemStack class_17994 = this.a((ItemStack class_17992) -> class_17992.getItem() == Items.FILLED_MAP && class_17992.getCount() == 1);
        if (!class_17994.isEmpty()) {
            this.m = bb.I;
            return;
        }
        int n2 = this.h(this.d);
        if (n2 <= 0) {
            this.warning(b_0.a("\u5715\u56db\u751e\u514d\u90cd\u5928\u5213\u5ba9\u6235", 37), new Object[0]);
            this.F();
            return;
        }
        int n3 = this.p();
        if (n3 == -1) {
            this.warning(b_0.a("\u8058\u5391\u6c35\u679d\u7aee\u4fd9\u00b8\u00b4\u5999\u52a2\u4eb9\u6539", 148), new Object[0]);
            this.F();
            return;
        }
        this.g(n3);
    }

    private void C() {
        if (!this.D()) {
            return;
        }
        InventoryMenu class_17232 = this.mc.player.inventoryMenu;
        ItemStack class_17993 = class_17232.getSlot(0).getItem();
        if (!class_17993.isEmpty()) {
            InvUtils.shiftClick().slotId(0);
        } else if (class_17232.getSlot(1).getItem().isEmpty()) {
            ItemStack class_17994 = this.a((ItemStack class_17992) -> class_17992.getItem() == Items.FILLED_MAP && class_17992.getCount() == 1);
            if (class_17994.isEmpty()) {
                this.m = bb.h;
                return;
            }
            this.a(this.t(), 1);
        } else if (class_17232.getSlot(2).getItem().isEmpty()) {
            ItemStack class_17995 = this.a((ItemStack class_17992) -> class_17992.getItem() == Items.MAP);
            if (class_17995.isEmpty()) {
                this.warning(b_0.a("\u7aa2\u57e8\u5626\u4ed5\u8d6b\u00f4\u00f8\u59d5\u52ee\u4ef5\u6575", 216), new Object[0]);
                this.F();
                return;
            }
            this.a(this.t(), 2);
        }
        this.l();
    }

    private void a(int n2, int n3) {
        int n4 = this.mc.player.containerMenu.containerId;
        this.mc.gameMode.handleContainerInput(n4, SlotUtils.indexToId((int)n2), 0, ContainerInput.PICKUP, (Player)this.mc.player);
        this.mc.gameMode.handleContainerInput(n4, n3, 0, ContainerInput.PICKUP, (Player)this.mc.player);
    }

    private void f(int n2) {
        if (!this.D()) {
            return;
        }
        if (this.i(this.e) >= 64 || this.i(this.f) >= 64) {
            this.warning(b_0.a("\u5dd4\u592b\u5210\u88ad\u5dd4\u6ec7\n\u0006\u592b\u5210\u4e0b\u658b", 38), new Object[0]);
            this.F();
            return;
        }
        int n3 = this.mc.player.containerMenu.containerId;
        int n4 = SlotUtils.indexToId((int)n2);
        this.mc.gameMode.handleContainerInput(n3, n4, 1, ContainerInput.PICKUP, (Player)this.mc.player);
        this.mc.gameMode.handleContainerInput(n3, SlotUtils.indexToId((int)this.e), 0, ContainerInput.PICKUP, (Player)this.mc.player);
        this.mc.gameMode.handleContainerInput(n3, n4, 0, ContainerInput.PICKUP, (Player)this.mc.player);
        this.mc.gameMode.handleContainerInput(n3, SlotUtils.indexToId((int)this.f), 0, ContainerInput.PICKUP, (Player)this.mc.player);
        this.l();
    }

    private void g(int n2) {
        if (!this.D()) {
            return;
        }
        bl.d(SlotUtils.indexToId((int)this.d), SlotUtils.indexToId((int)n2));
        this.l();
    }

    private boolean D() {
        if (this.mc.player.containerMenu instanceof InventoryMenu) {
            if (!(this.mc.gui.screen() instanceof InventoryScreen)) {
                this.mc.gui.setScreen((Screen)new InventoryScreen((Player)this.mc.player));
            }
            return true;
        }
        bl.a();
        this.l();
        return false;
    }

    private boolean E() {
        boolean bl2;
        boolean bl3;
        int n2;
        Inventory class_16612 = this.e();
        ArrayList<Integer> arrayList = new ArrayList<Integer>();
        for (n2 = 0; n2 < 36; ++n2) {
            if (!(class_16612.getItem(n2).getItem() instanceof BundleItem)) continue;
            arrayList.add(n2);
        }
        if (arrayList.size() != 3) {
            this.warning(b_0.a("\u97be\u893f\u008d\u4e94\u6588\u7e0d\u8835\u0096\u008f\u4e94\u5f3b\u59b3\u5288\u8835\u0095\u008c\u4e94\u5d4c\u59b3\u5288\u8835\u0097\u0092\u009e\u5fed\u52f3\u67b7\u00e5\u009b\u00cd\u00e3\u4e94", 190), new Object[]{arrayList.size()});
            return false;
        }
        n2 = (Integer)arrayList.get(0);
        int n3 = (Integer)arrayList.get(1);
        int n4 = (Integer)arrayList.get(2);
        Set<Object> set = this.a(class_16612.getItem(n2));
        Set<Object> set2 = this.a(class_16612.getItem(n3));
        Set<Object> set3 = this.a(class_16612.getItem(n4));
        int n5 = this.a(set, set2);
        int n6 = this.a(set, set3);
        int n7 = this.a(set2, set3);
        if (n5 > 0 || n6 > 0 || n7 > 0) {
            if (n5 >= n6 && n5 >= n7) {
                this.e = n2;
                this.f = n3;
                this.d = n4;
            } else if (n6 >= n7) {
                this.e = n2;
                this.f = n4;
                this.d = n3;
            } else {
                this.e = n3;
                this.f = n4;
                this.d = n2;
            }
            return true;
        }
        boolean bl4 = set.isEmpty();
        if ((bl4 ? 1 : 0) + ((bl3 = set2.isEmpty()) ? 1 : 0) + ((bl2 = set3.isEmpty()) ? 1 : 0) == 2) {
            if (!bl4) {
                this.d = n2;
                this.e = n3;
                this.f = n4;
            } else if (!bl3) {
                this.d = n3;
                this.e = n2;
                this.f = n4;
            } else {
                this.d = n4;
                this.e = n2;
                this.f = n3;
            }
            return true;
        }
        this.warning(b_0.a("\u65ec\u6cd9\u5228\u65a1\u653a\u7ebf\u8887\u7688\u7c77\u5787 ,\u8bfb\u7862\u4fd1>\u4e26\u5dfe\u5901\u523a\u8887\u4e21\u6705\u76f4\u5400\u7688\u573c\u56f2\u7537", 12), new Object[0]);
        return false;
    }

    private Set<Object> a(ItemStack class_17992) {
        HashSet<Object> hashSet = new HashSet<Object>();
        BundleContents class_92762 = (BundleContents)class_17992.get(DataComponents.BUNDLE_CONTENTS);
        if (class_92762 != null) {
            for (ItemStack class_17993 : class_92762.items().stream().map(net.minecraft.world.item.ItemStackTemplate::create).toList()) {
                hashSet.add(class_17993.getItem() == Items.FILLED_MAP ? class_17993.get(DataComponents.MAP_ID) : class_17993.getItem());
            }
        }
        return hashSet;
    }

    private int a(Set<Object> set, Set<Object> set2) {
        int n2 = 0;
        for (Object object : set) {
            if (!set2.contains(object)) continue;
            ++n2;
        }
        return n2;
    }

    private int h(int n2) {
        BundleContents class_92762 = (BundleContents)this.a(n2).get(DataComponents.BUNDLE_CONTENTS);
        if (class_92762 == null) {
            return 0;
        }
        int n3 = 0;
        for (ItemStack class_17992 : class_92762.items().stream().map(net.minecraft.world.item.ItemStackTemplate::create).toList()) {
            if (class_17992.getItem() != Items.FILLED_MAP) continue;
            n3 += class_17992.getCount();
        }
        return n3;
    }

    private int i(int n2) {
        BundleContents class_92762 = (BundleContents)this.a(n2).get(DataComponents.BUNDLE_CONTENTS);
        if (class_92762 == null) {
            return 0;
        }
        int n3 = 0;
        for (ItemStack class_17992 : class_92762.items().stream().map(net.minecraft.world.item.ItemStackTemplate::create).toList()) {
            n3 += class_17992.getCount();
        }
        return n3;
    }

    private void F() {
        bl.a();
        if (this.mc.gui.screen() != null) {
            this.mc.gui.screen().onClose();
        }
        this.toggle();
    }

    private static String b(ItemStack class_17992) {
        Component class_25612 = class_17992.getCustomName();
        return class_25612 == null ? Names.get((ItemStack)class_17992) : class_25612.getString();
    }
}

