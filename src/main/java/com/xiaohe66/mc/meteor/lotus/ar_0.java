/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import com.xiaohe66.mc.meteor.lotus.bl;
import com.xiaohe66.mc.meteor.lotus.bu;
import com.xiaohe66.mc.meteor.lotus.f_0;
import com.xiaohe66.mc.meteor.lotus.i_0;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.utils.render.color.Color;
import net.minecraft.world.item.ItemStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.Mth;
import org.joml.Matrix3x2fStack;

/*
 * Renamed from com.xiaohe66.mc.meteor.lotus.aR
 */
public class ar_0 {
    private static final int b = 18;
    private static final int c = 2;
    protected final Minecraft a = Minecraft.getInstance();
    public final Setting<Integer> d;
    public final Setting<Integer> e;
    public final Setting<Integer> f;
    public final Setting<Double> g;
    public final Setting<Boolean> h;
    public final Setting<Integer> i;
    public int j = 0;
    public int k = 0;

    public ar_0(Setting<Integer> setting, Setting<Integer> setting2, Setting<Integer> setting3, Setting<Double> setting4, Setting<Boolean> setting5, Setting<Integer> setting6) {
        this.d = setting;
        this.e = setting2;
        this.f = setting3;
        this.g = setting4;
        this.h = setting5;
        this.i = setting6;
    }

    public void a(i_0 i_02) {
        List<bu> list = this.a();
        if (list.isEmpty()) {
            return;
        }
        if (this.k != this.a.player.containerMenu.containerId) {
            this.j = 0;
            this.k = this.a.player.containerMenu.containerId;
        }
        GuiGraphicsExtractor gfx = i_02.a();
        gfx.nextStratum();
        Matrix3x2fStack matrix3x2fStack = gfx.pose();
        matrix3x2fStack.pushMatrix();
        float f2 = ((Double)this.g.get()).floatValue();
        matrix3x2fStack.scale(f2, f2);
        float f3 = (float)this.j / f2;
        int n2 = (Integer)this.e.get();
        int n3 = (Integer)this.d.get() + (int)f3;
        ItemStack class_17993 = ItemStack.EMPTY;
        for (bu bu2 : list) {
            int n4;
            ArrayList<ItemStack> arrayList;
            ArrayList<ItemStack> arrayList2 = arrayList = (Boolean)this.h.get() != false ? (ArrayList<ItemStack>)bu2.h() : new ArrayList<ItemStack>(bu2.k());
            if (!((Boolean)this.h.get()).booleanValue()) {
                while (arrayList.size() < 27) {
                    arrayList.add(ItemStack.EMPTY);
                }
            }
            int n5 = (Boolean)this.h.get() != false ? (int)arrayList.stream().filter(class_17992 -> !class_17992.isEmpty()).count() : arrayList.size();
            int n6 = Math.max(1, (n5 - 1) / 9 + 1);
            int n7 = Mth.clamp((int)n5, (int)1, (int)9);
            int n8 = n7 * 18 + 4;
            int n9 = n6 * 18 + 4;
            int n10 = bu2.l();
            int n11 = (Integer)this.i.get();
            int n12 = n11 << 24;
            gfx.fill(n2, n3, n2 + n8, n3 + n9, n12);
            gfx.fill(n2, n3 - 1, n2 + n8, n3, n10);
            int n13 = 0;
            for (ItemStack class_17994 : arrayList) {
                if (((Boolean)this.h.get()).booleanValue() && class_17994.isEmpty()) continue;
                n4 = n13 % 9;
                int n14 = n13 / 9;
                int n15 = n2 + 2 + n4 * 18;
                int n16 = n3 + 2 + n14 * 18;
                this.a(gfx, i_02.b(), class_17994, n15, n16);
                if (this.a(i_02.c(), i_02.d(), n15, n16, f2)) {
                    class_17993 = class_17994;
                }
                ++n13;
            }
            if (bu2.j() > 1) {
                String string = "x" + bu2.j();
                int n17 = n2 + n8 + 2;
                Objects.requireNonNull(this.a.font);
                n4 = n3 + n9 - 9 - 2;
                gfx.text(i_02.b(), string, n17, n4, Color.GREEN.getPacked(), true);
            }
            n3 += n9 + (Integer)this.f.get();
        }
        if (!class_17993.isEmpty()) {
            float f4 = 1.0f / f2;
            matrix3x2fStack.pushMatrix();
            matrix3x2fStack.scale(f4, f4);
            gfx.setTooltipForNextFrame(i_02.b(), class_17993, i_02.c(), i_02.d());
            matrix3x2fStack.popMatrix();
        }
        matrix3x2fStack.popMatrix();
    }

    public void a(f_0 f_02) {
        List<bu> list = this.a();
        if (list.isEmpty()) {
            return;
        }
        float f2 = 0.0f;
        for (bu bu2 : list) {
            List<ItemStack> list2 = (Boolean)this.h.get() != false ? bu2.h() : bu2.k();
            int n2 = (Boolean)this.h.get() != false ? (int)list2.stream().filter(class_17992 -> !class_17992.isEmpty()).count() : 27;
            int n3 = Math.max(1, (n2 - 1) / 9 + 1);
            f2 += (float)(n3 * 18 + 4 + (Integer)this.f.get());
        }
        float f3 = ((Double)this.g.get()).floatValue();
        float f4 = Math.min(-(f2 += (float)((Integer)this.f.get()).intValue()) + (float)this.a.getWindow().getGuiScaledHeight() / f3, 0.0f);
        this.j = (int)Mth.clamp((double)((double)this.j + Math.ceil(f_02.a()) * 15.0), (double)f4, (double)0.0);
    }

    private List<bu> a() {
        ArrayList<bu> arrayList = new ArrayList<bu>();
        for (ItemStack class_17992 : bl.b()) {
            bu bu2 = new bu(class_17992);
            if (bu2.a()) continue;
            arrayList.add(bu2);
        }
        return arrayList;
    }

    private void a(GuiGraphicsExtractor gfx, Font class_3272, ItemStack class_17992, int n2, int n3) {
        if (class_17992.isEmpty()) {
            return;
        }
        gfx.item(class_17992, n2, n3);
        if (class_17992.getCount() > 999) {
            String string = "%.1fk".formatted(Float.valueOf((float)class_17992.getCount() / 1000.0f));
            gfx.itemDecorations(class_3272, class_17992, n2, n3, string);
        } else {
            gfx.itemDecorations(class_3272, class_17992, n2, n3);
        }
    }

    private boolean a(int n2, int n3, int n4, int n5, float f2) {
        int n6 = (int)((float)n2 / f2);
        int n7 = (int)((float)n3 / f2);
        return n6 >= n4 && n6 < n4 + 18 && n7 >= n5 && n7 < n5 + 18;
    }
}

