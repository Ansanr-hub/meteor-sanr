/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import com.xiaohe66.mc.meteor.lotus.ak_0;
import com.xiaohe66.mc.meteor.lotus.al_0;
import com.xiaohe66.mc.meteor.lotus.bm;
import com.xiaohe66.mc.meteor.lotus.q;
import com.xiaohe66.mc.meteor.lotus.s;
import com.xiaohe66.mc.meteor.lotus.z;
import java.util.ArrayList;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.events.render.TooltipDataEvent;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.utils.Utils;
import meteordevelopment.meteorclient.utils.misc.Keybind;
import meteordevelopment.meteorclient.utils.tooltip.BundleTooltipComponent;
import meteordevelopment.meteorclient.utils.tooltip.ContainerTooltipComponent;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.core.component.DataComponents;
import org.joml.Vector2i;

/*
 * Renamed from com.xiaohe66.mc.meteor.lotus.aJ
 */
public class aj_0 {
    public final Setting<Boolean> a;
    public final Setting<Keybind> b;
    public final ItemStack[] c = new ItemStack[27];
    public Slot d = null;
    public boolean e = false;
    public final al_0 f = new al_0();
    public final al_0 g = new al_0();
    public int h = -1;

    public aj_0(Setting<Boolean> setting, Setting<Keybind> setting2) {
        this.a = setting;
        this.b = setting2;
    }

    public void a(q q2) {
        if (((Boolean)this.a.get()).booleanValue() && MeteorClient.mc.gui.screen() instanceof AbstractContainerScreen) {
            q2.e();
        }
    }

    public void a(TooltipDataEvent tooltipDataEvent) {
        if (!((Boolean)this.a.get()).booleanValue() || !(MeteorClient.mc.gui.screen() instanceof AbstractContainerScreen)) {
            return;
        }
        ItemStack class_17992 = tooltipDataEvent.itemStack;
        if (bm.a(class_17992.getItem())) {
            if (Utils.hasItems((ItemStack)class_17992)) {
                Utils.getItemsInContainerItem((ItemStack)class_17992, (ItemStack[])this.c);
                tooltipDataEvent.tooltipData = new ContainerTooltipComponent(this.c, Utils.getShulkerColor((ItemStack)class_17992));
            }
            return;
        }
        BundleContents class_92762 = (BundleContents)class_17992.get(DataComponents.BUNDLE_CONTENTS);
        if (class_92762 != null && !class_92762.isEmpty()) {
            tooltipDataEvent.tooltipData = new BundleTooltipComponent(this.a(class_92762), class_92762);
        }
    }

    public void a() {
        this.c();
        this.e = false;
    }

    public void a(z z2) {
        if (!((Boolean)this.a.get()).booleanValue()) {
            this.c();
            return;
        }
        if (this.d == null) {
            return;
        }
        AbstractContainerMenu class_17032 = MeteorClient.mc.player.containerMenu;
        if (this.d.hasItem() && class_17032.slots.contains(this.d)) {
            z2.b(z2.a() == this.d && class_17032.getCarried().isEmpty());
            z2.e();
        } else {
            this.c();
        }
    }

    public void a(s s2) {
        if (((Boolean)this.a.get()).booleanValue() && this.d != null) {
            this.a(s2.a(), s2.b(), s2.c());
            s2.e();
        }
    }

    private void a(GuiGraphicsExtractor gfx, int n2, int n3) {
        ItemStack class_17992 = this.d.getItem();
        if (class_17992.isEmpty() || !this.a(class_17992)) {
            this.c();
            return;
        }
        this.a(gfx, this.f, class_17992);
        if (this.h >= 0) {
            ItemStack class_17993 = this.a(this.f, this.h);
            if (class_17993 == null || !this.a(class_17993)) {
                this.h = -1;
            } else {
                this.a(gfx, this.g, class_17993);
            }
        }
        if (this.h >= 0 && (this.a(gfx, this.g, n2, n3) || this.g.a(n2, n3))) {
            return;
        }
        this.a(gfx, this.f, n2, n3);
    }

    private boolean a(ItemStack class_17992) {
        if (bm.a(class_17992.getItem())) {
            return Utils.hasItems((ItemStack)class_17992);
        }
        BundleContents class_92762 = (BundleContents)class_17992.get(DataComponents.BUNDLE_CONTENTS);
        return class_92762 != null && !class_92762.isEmpty();
    }

    public void a(int n2, int n3, Slot class_17352) {
        boolean bl2;
        Keybind keybind = (Keybind)this.b.get();
        boolean bl3 = bl2 = keybind.isSet() && keybind.isPressed();
        if (bl2 && !this.e) {
            if (this.d == null) {
                if (class_17352 != null && class_17352.hasItem() && this.a(class_17352.getItem())) {
                    this.d = class_17352;
                    this.f.a = n2;
                    this.f.b = n3;
                }
            } else if (this.h >= 0 && this.g.a(n2, n3)) {
                this.h = -1;
            } else {
                ak_0 ak_02 = this.b(this.f, n2, n3);
                if (ak_02 != null && this.a(ak_02.h())) {
                    if (this.h == ak_02.g()) {
                        this.h = -1;
                    } else {
                        this.h = ak_02.g();
                        this.g.a = n2;
                        this.g.b = n3;
                    }
                } else {
                    this.c();
                }
            }
        }
        this.e = bl2;
    }

    private void a(GuiGraphicsExtractor gfx, al_0 al_02, ItemStack class_17992) {
        Font class_3272 = MeteorClient.mc.font;
        BundleContents class_92762 = (BundleContents)class_17992.get(DataComponents.BUNDLE_CONTENTS);
        boolean bl2 = !bm.a(class_17992.getItem()) && class_92762 != null && !class_92762.isEmpty();
        ArrayList<Object> arrayList = new ArrayList<Object>();
        for (Component class_25612 : Screen.getTooltipFromItem((Minecraft)MeteorClient.mc, (ItemStack)class_17992)) {
            arrayList.add(ClientTooltipComponent.create((FormattedCharSequence)class_25612.getVisualOrderText()));
        }
        if (bl2) {
            arrayList.add(new BundleTooltipComponent(this.a(class_92762), class_92762));
        } else {
            Utils.getItemsInContainerItem((ItemStack)class_17992, (ItemStack[])this.c);
            arrayList.add(new ContainerTooltipComponent(this.c, Utils.getShulkerColor((ItemStack)class_17992)));
        }
        ClientTooltipPositioner class_80002 = (n2, n3, n4, n5, n6, n7) -> {
            int n8 = al_02.a + 12;
            int n9 = al_02.b - 12;
            if (n8 + n6 > n2) {
                n8 = Math.max(n8 - 24 - n6, 4);
            }
            if (n9 + n7 + 3 > n3) {
                n9 = n3 - n7 - 3;
            }
            al_02.c = n8;
            al_02.d = n9;
            al_02.e = n6;
            al_02.f = n7;
            return new Vector2i(n8, n9);
        };
        gfx.tooltip(class_3272, new java.util.ArrayList<net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent>(), al_02.a, al_02.b, class_80002, (Identifier)class_17992.get(DataComponents.TOOLTIP_STYLE));
        al_02.g.clear();
        int n8 = al_02.d;
        for (int i2 = 0; i2 < arrayList.size() - 1; ++i2) {
            n8 += ((ClientTooltipComponent)arrayList.get(i2)).getHeight(class_3272) + (i2 == 0 ? 2 : 0);
        }
        if (bl2) {
            this.a(al_02, class_92762, n8);
        } else {
            this.a(al_02, al_02.c + 8, n8 + 7);
        }
    }

    private void a(al_0 al_02, int n2, int n3) {
        for (int i2 = 0; i2 < 3; ++i2) {
            for (int i3 = 0; i3 < 9; ++i3) {
                int n4 = i2 * 9 + i3;
                ItemStack class_17992 = this.c[n4];
                if (class_17992 == null || class_17992.isEmpty()) continue;
                int n5 = n2 + i3 * 18;
                int n6 = n3 + i2 * 18;
                al_02.g.add(new ak_0(n5, n6, 18, n5, n6, n4, class_17992));
            }
        }
    }

    private void a(al_0 al_02, BundleContents class_92762, int n2) {
        for (int i2 = 0; i2 < class_92762.size(); ++i2) {
            int n3 = al_02.c + 8 + i2 % 8 * 24;
            int n4 = n2 + 8 + i2 / 8 * 24;
            al_02.g.add(new ak_0(n3, n4, 24, n3 + 4, n4 + 4, i2, class_92762.items().get(i2).create()));
        }
    }

    private boolean a(GuiGraphicsExtractor gfx, al_0 al_02, int n2, int n3) {
        ak_0 ak_02 = this.b(al_02, n2, n3);
        if (ak_02 == null) {
            return false;
        }
        gfx.fill(ak_02.e(), ak_02.f(), ak_02.e() + 16, ak_02.f() + 16, -2130706433);
        gfx.setTooltipForNextFrame(MeteorClient.mc.font, ak_02.h(), n2, n3);
        return true;
    }

    private ak_0 b(al_0 al_02, int n2, int n3) {
        for (ak_0 ak_02 : al_02.g) {
            if (n2 < ak_02.b() || n2 >= ak_02.b() + ak_02.d() || n3 < ak_02.c() || n3 >= ak_02.c() + ak_02.d()) continue;
            return ak_02;
        }
        return null;
    }

    private ItemStack a(al_0 al_02, int n2) {
        for (ak_0 ak_02 : al_02.g) {
            if (ak_02.g() != n2) continue;
            return ak_02.h();
        }
        return null;
    }

    private ItemStack[] a(BundleContents class_92762) {
        ItemStack[] class_1799Array = new ItemStack[class_92762.size()];
        int n2 = 0;
        for (ItemStack class_17992 : class_92762.items().stream().map(net.minecraft.world.item.ItemStackTemplate::create).toList()) {
            class_1799Array[n2++] = class_17992;
        }
        return class_1799Array;
    }

    private void c() {
        this.d = null;
        this.h = -1;
    }

    public void b() {
        this.c();
        this.e = false;
    }
}

