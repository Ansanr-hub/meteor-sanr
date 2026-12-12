/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import com.xiaohe66.mc.meteor.lotus.bm;
import com.xiaohe66.mc.meteor.lotus.bu;
import java.awt.Color;
import java.util.List;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.settings.Setting;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.joml.Matrix3x2fStack;

/*
 * Renamed from com.xiaohe66.mc.meteor.lotus.aQ
 */
public class aq_0 {
    public final Setting<Double> a;
    public final Setting<Integer> b;
    public final Setting<Integer> c;

    public aq_0(Setting<Double> setting, Setting<Integer> setting2, Setting<Integer> setting3) {
        this.a = setting;
        this.b = setting2;
        this.c = setting3;
    }

    public void a(GuiGraphicsExtractor gfx) {
        int n2 = MeteorClient.mc.getWindow().getGuiScaledWidth();
        int n3 = MeteorClient.mc.getWindow().getGuiScaledHeight();
        int n4 = 182;
        int n5 = 22;
        int n6 = (n2 - n4) / 2 + 3;
        int n7 = n3 - n5 + 3;
        for (int i2 = 0; i2 < 9; ++i2) {
            ItemStack class_17992 = MeteorClient.mc.player.getInventory().getItem(i2);
            if (class_17992 == null || !bm.a(class_17992.getItem())) continue;
            int n8 = n6 + i2 * 20;
            int n9 = n7;
            this.a(gfx, class_17992, n8, n9);
        }
    }

    public void a(GuiGraphicsExtractor gfx, List<Slot> list) {
        for (Slot class_17352 : list) {
            ItemStack class_17992 = class_17352.getItem();
            if (class_17992 == null || !bm.a(class_17992.getItem())) continue;
            this.a(gfx, class_17992, class_17352.x, class_17352.y);
        }
    }

    private void a(GuiGraphicsExtractor gfx, ItemStack class_17992, int n2, int n3) {
        bu bu2 = new bu(class_17992);
        ItemStack class_17993 = bu2.g();
        if (class_17993.isEmpty()) {
            return;
        }
        float f2 = ((Double)this.a.get()).floatValue();
        Matrix3x2fStack matrix3x2fStack = gfx.pose();
        matrix3x2fStack.pushMatrix();
        matrix3x2fStack.translate((float)(n2 + (Integer)this.b.get()), (float)(n3 + (Integer)this.c.get()));
        matrix3x2fStack.scale(f2, f2);
        gfx.item(class_17993, 0, 0);
        matrix3x2fStack.popMatrix();
        matrix3x2fStack.pushMatrix();
        matrix3x2fStack.translate(-2.0f, 0.0f);
        int n4 = 2;
        int n5 = 12;
        int n6 = (int)((double)class_17993.getCount() * 1.0 / (double)class_17993.getMaxStackSize() / 27.0 * (double)n5);
        int n7 = n2 + 16;
        int n8 = n2 + 17;
        int n9 = n3 + n4;
        int n10 = n9 + n5;
        if (n6 == n5) {
            gfx.fill(n7, n9, n8, n10, new Color(255, 0, 0).getRGB());
        } else {
            int n11 = n10 - n6;
            gfx.fill(n7, n9, n8, n11, -1);
            gfx.fill(n7, n11, n8, n10, -16711936);
        }
        matrix3x2fStack.popMatrix();
    }
}

