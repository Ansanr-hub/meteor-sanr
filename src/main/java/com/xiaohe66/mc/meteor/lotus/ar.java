/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import com.xiaohe66.mc.meteor.lotus.af;
import com.xiaohe66.mc.meteor.lotus.b_0;
import com.xiaohe66.mc.meteor.lotus.bq;
import java.util.Collection;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.utils.Utils;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.core.Holder;

public class ar
extends af {
    public final Setting<Integer> b;
    public final Setting<Integer> c;
    public final Setting<Boolean> d;
    public final Setting<Boolean> e;
    public boolean a;
    public long f;

    public ar() {
        super(b_0.a("\u00e8\u8804\u5152\u5200\u62e2", 169), b_0.a("\u630b\u6733\u88a4\u51f2\u585d\u4f76\u7521\u300b\u5b93\u65ff\u4ec7\u80c5\u530c\u91c5\u62f6\u8366\u3008\u81e3\u52a1\u5594\u8366\u5407\u5f09\u5426\u6749\u6227\u5140\u73a6", 9), 560, 800);
        this.b = this.j.add((Setting)((IntSetting.Builder)((IntSetting.Builder)((IntSetting.Builder)new IntSetting.Builder().name(b_0.a("\u5590\u8362\u63dd\u5240\u91c2", 13))).description(b_0.a("\u57fe\u00ea\u887b\u512d\u4e9d\u5190\u00e8\u7e05\u6789\u7652\u59cc\u5cc7\u00a2\u00bf\u00b5\u00bd\u529b\u554b\u83b9", 214))).defaultValue(30)).sliderRange(0, 32).build());
        this.c = this.j.add((Setting)((IntSetting.Builder)((IntSetting.Builder)((IntSetting.Builder)new IntSetting.Builder().name(b_0.a("\u5977\u8d63\u6886\u6d0d\u65b0\u95b2n\u7994o", 70))).description(b_0.a("\u5f7f\u55b1\u8343\u65da\u95d8\u8da9\u8feb\u8bc9\u65da\u95d8\u6706\u5ba0\u623c\u65da\u0000\f\u5070\u6b4e\u55b1\u8343\u5e5a\u5f2c\u5403\u676c\u6202", 44))).defaultValue(5)).sliderRange(0, 10).build());
        this.d = this.j.add((Setting)((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)new BoolSetting.Builder().name(b_0.a("\u4f13\u7597\u4ece\u7438", 206))).description(b_0.a("\u5fa7\u839b\u5f1f\u5569\u5b78\u6502\u00d8\u00d4\u8107\u5ce5\u4f29\u75ad\u4ef4\u7402", 244))).defaultValue(true)).build());
        this.e = this.j.add((Setting)((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)new BoolSetting.Builder().name(b_0.a("\u551b\u83e9\u8b27\u6570", 134))).description(b_0.a("\u6671\u5478\u8fcd\u51a4\u55c3\u8331\u8bff\u65a8", 94))).defaultValue(true)).build());
    }

    public void onActivate() {
        this.c(0);
        if (!this.w()) {
            this.c();
            bq.d();
            this.l();
            return;
        }
        this.a = false;
    }

    @EventHandler(priority=-100)
    private void onTick(TickEvent.Pre pre) {
        if (!this.d()) {
            int n2;
            int n3;
            if (((Boolean)this.e.get()).booleanValue() && (n3 = this.m()) % 20 == 0 && (n2 = n3 / 20) % 5 == 0) {
                this.info("\u559d\u836f\u8ba1\u65f6 : " + n2, new Object[0]);
            }
            return;
        }
        if (this.a) {
            long l2 = System.currentTimeMillis();
            if (this.w() && l2 - this.f < (long)((Integer)this.c.get() * 1000)) {
                this.a();
            } else {
                this.info(b_0.a("\u55b8\u834a\u7ef6\u677a", 37), new Object[0]);
                this.c();
                bq.d();
                this.l();
            }
        } else {
            if (!this.w()) {
                return;
            }
            bq.e();
            boolean bl2 = this.b();
            if (!bl2) {
                return;
            }
            this.info(b_0.a("\u5f09\u59c2\u5594\u8366", 9), new Object[0]);
            this.f = System.currentTimeMillis();
            this.a();
        }
    }

    private void a() {
        int n2 = this.g();
        ItemStack class_17992 = this.a(n2);
        if (!this.a(class_17992)) {
            this.warning(b_0.a("\u7273\u60c4\u5fc7\u5efd\u00e9\u00e5\u83aa\u4ec8\u57ed\u4efe\u628e\u4ecf", 197), new Object[0]);
            this.b();
            return;
        }
        this.a(true);
        if (!this.mc.player.isUsingItem()) {
            Utils.rightClick();
        }
        this.a = true;
    }

    private boolean b() {
        return this.a(this::a, b_0.a("\u7f75\u5c5es\u4e42\u8ba9\u4e04\u74b9q", 79));
    }

    private boolean a(ItemStack class_17992) {
        return class_17992.getItem() == Items.OMINOUS_BOTTLE && ((Boolean)this.d.get() == false || class_17992.getCount() > 1);
    }

    private void c() {
        this.a(false);
        this.a = false;
    }

    private void a(boolean bl2) {
        this.mc.options.keyUse.setDown(bl2);
    }

    private boolean w() {
        return !this.x() && !this.y();
    }

    private boolean x() {
        Collection<MobEffectInstance> collection = this.mc.player.getActiveEffects();
        for (MobEffectInstance class_12932 : collection) {
            Holder class_68802 = class_12932.getEffect();
            if (class_68802 != MobEffects.BAD_OMEN) continue;
            return true;
        }
        return false;
    }

    private boolean y() {
        Collection<MobEffectInstance> collection = this.mc.player.getActiveEffects();
        for (MobEffectInstance class_12932 : collection) {
            Holder class_68802 = class_12932.getEffect();
            if (class_68802 != MobEffects.RAID_OMEN) continue;
            return class_12932.getDuration() >= (Integer)this.b.get();
        }
        return false;
    }

    public void onDeactivate() {
        this.c();
        bq.e();
    }
}

