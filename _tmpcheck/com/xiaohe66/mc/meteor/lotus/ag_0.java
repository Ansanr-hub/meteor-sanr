/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import com.xiaohe66.mc.meteor.lotus.ao;
import com.xiaohe66.mc.meteor.lotus.b_0;
import com.xiaohe66.mc.meteor.lotus.bl;
import meteordevelopment.meteorclient.utils.player.ChatUtils;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.client.Minecraft;

/*
 * Renamed from com.xiaohe66.mc.meteor.lotus.aG
 */
public class ag_0 {
    private static final float a = 37.72f;
    private static final float b = -54.77f;
    private static final float c = 0.9f;
    private static final float d = 5.45f;
    private static final float e = 0.5f;
    private static final float f = 1.0f;
    public final Minecraft g = Minecraft.getInstance();
    public final ao h;
    public float i = 37.72f;
    public volatile boolean j = true;
    public volatile double k;
    public long l;
    public boolean m;

    public ag_0(ao ao2) {
        this.h = ao2;
    }

    public void a() {
        this.i = 37.72f;
        this.k = this.g.player.getY();
        this.m = true;
        this.j = false;
    }

    public void b() {
        double d2 = this.g.player.getY();
        if (this.j && d2 < this.d()) {
            this.j = false;
        }
        if (d2 < (double)((Integer)this.h.d.get()).intValue()) {
            this.m = true;
        }
        if (this.j) {
            if (this.i < 37.72f) {
                this.i += this.a(0.9f, 0.5f);
            }
        } else {
            if (this.i > -54.77f) {
                this.i -= this.a(5.45f, 1.0f);
                if (this.i < -54.77f) {
                    this.i = -54.77f;
                }
            }
            if (this.i <= -54.77f) {
                if (this.m) {
                    boolean bl2;
                    boolean bl3 = bl2 = this.g.player.getDeltaMovement().y < 1.0;
                    if (bl2) {
                        if (d2 > (double)((Integer)this.h.d.get() + (Integer)this.h.c.get())) {
                            this.m = false;
                            this.k = d2;
                            this.j = true;
                            ChatUtils.warning((String)"\u8c03\u6574\u9ad8\u5ea6\u4e0a\u9650 : %.1f", (Object[])new Object[]{this.k});
                        } else {
                            this.c();
                        }
                    }
                } else {
                    this.j = true;
                }
            }
        }
        this.g.player.setXRot(this.i);
    }

    public void c() {
        long l2 = System.currentTimeMillis();
        if (l2 - this.l <= 2000L) {
            return;
        }
        boolean bl2 = this.f();
        if (!bl2) {
            return;
        }
        ChatUtils.warning((String)"\u4f7f\u7528\u70df\u82b1\u62c9\u5347\u9ad8\u5ea6 : %.1f", (Object[])new Object[]{this.g.player.getY()});
        this.l = l2;
        this.g.gameMode.useItem((Player)this.g.player, InteractionHand.MAIN_HAND);
    }

    private boolean f() {
        ItemStack class_17992 = this.g.player.getMainHandItem();
        if (class_17992.getItem() == Items.FIREWORK_ROCKET) {
            return true;
        }
        int n2 = this.g();
        if (n2 == -1) {
            ChatUtils.warning((String)b_0.a("\u7f25\u5c0e\u70c0\u82ae\u7074\u7bb2", 31), (Object[])new Object[0]);
        } else {
            bl.a(n2);
        }
        return false;
    }

    private int g() {
        ItemStack class_17992;
        int n2;
        for (n2 = 0; n2 < 9; ++n2) {
            class_17992 = this.g.player.getInventory().getItem(n2);
            if (class_17992.getItem() != Items.FIREWORK_ROCKET) continue;
            return n2;
        }
        for (n2 = 9; n2 < 36; ++n2) {
            class_17992 = this.g.player.getInventory().getItem(n2);
            if (class_17992.getItem() != Items.FIREWORK_ROCKET) continue;
            return n2;
        }
        return -1;
    }

    public double d() {
        return this.k - (double)((Integer)this.h.c.get()).intValue();
    }

    private float a(float f2, float f3) {
        return (float)((double)f2 + (double)f3 * (Math.random() - 0.5));
    }

    public double e() {
        return this.k;
    }
}

