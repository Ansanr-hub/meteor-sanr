/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import com.xiaohe66.mc.meteor.lotus.ay;
import com.xiaohe66.mc.meteor.lotus.b_0;
import com.xiaohe66.mc.meteor.lotus.bb;
import com.xiaohe66.mc.meteor.lotus.bj;
import com.xiaohe66.mc.meteor.lotus.bl;
import com.xiaohe66.mc.meteor.lotus.bm;
import com.xiaohe66.mc.meteor.lotus.bp;
import com.xiaohe66.mc.meteor.lotus.bu;
import com.xiaohe66.mc.meteor.lotus.m;
import java.util.Set;
import java.util.function.Predicate;
import meteordevelopment.meteorclient.utils.misc.Names;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import meteordevelopment.meteorclient.utils.world.BlockUtils;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.world.level.block.state.BlockState;

public class az
extends ay {
    public static final Set<Item> a = Set.of(Items.DIAMOND_PICKAXE, Items.NETHERITE_PICKAXE);

    public az(String string, String string2) {
        super(string, string2);
    }

    protected void b(m m2) {
        bu bu2 = this.c(bu::a);
        if (bu2 == null) {
            this.a(bb.h);
            return;
        }
        if (this.a(m2)) {
            this.a(m2, b_0.a("`\u5b0475(b\u8d81\u79e7\u4e51\u5943\uff50\u5c41\u8b89\u79a7\u52f4", 92), bb.D);
            return;
        }
        this.a(m2.c(), (AbstractContainerMenu class_17032) -> {
            if (this.q()) {
                this.a(b_0.a("\u00c9\u5bad\u009e\u009c\u0081\u00cb\u7b44\u6e14\ufff9\u6515\u6c20\u5bad\u65cb", 245));
                return;
            }
            InvUtils.shiftClick().slot(this.t());
            this.b(bb.h);
        });
    }

    protected void a(m m2, int n2) {
        int n3 = 0;
        for (int i2 = 0; i2 < 36; ++i2) {
            bu bu2;
            ItemStack class_17992 = this.a(i2);
            if (!bm.a(class_17992.getItem()) || !(bu2 = new bu(class_17992)).a()) continue;
            ++n3;
        }
        if (n3 >= n2) {
            this.a(bb.B);
            return;
        }
        if (this.a(m2)) {
            this.a(m2, b_0.a("\u00d1\u6212\u7a97\u763f\u00d3\u8d30\u7956\u4ee0\u59f2\uffe1\u5cf0\u8b38\u7916\u5245", 237), bb.A);
            return;
        }
        this.a(m2.d(), (AbstractContainerMenu class_17032) -> {
            bu bu2 = this.e(bu::a);
            if (bu2 != null) {
                InvUtils.shiftClick().slotId(this.v());
                this.l();
                return;
            }
            this.error(b_0.a("\u0001\u7a47\u76ef\u7b8c\u0003\u7f07\u5c2c\u7a47\u76ef\u5b6d", 61), new Object[0]);
            this.toggle();
        });
    }

    protected void c(m m2) {
        BlockState class_26802 = this.mc.level.getBlockState(m2.e());
        if (class_26802.getBlock() instanceof ShulkerBoxBlock) {
            this.m = bb.w;
            return;
        }
        if (!class_26802.isAir()) {
            this.a("<\u4f4d\u7f6e>\u88ab\u5360\u7528: " + Names.get((Item)m2.a().a()));
            return;
        }
        bu bu2 = this.c(bu::a);
        if (bu2 == null) {
            this.m = bb.A;
            return;
        }
        if (this.a(m2)) {
            this.a(m2.f(), 0, bb.B);
            return;
        }
        int n2 = this.t();
        bl.a(n2, () -> bj.d(m2.e()));
        this.c(bb.w);
    }

    protected void a(m m2, Predicate<bu> predicate) {
        BlockState class_26802 = this.mc.level.getBlockState(m2.e());
        if (class_26802.getBlock() instanceof ShulkerBoxBlock) {
            this.m = bb.t;
            return;
        }
        if (!class_26802.isAir()) {
            this.a("<\u4f4d\u7f6e>\u88ab\u5360\u7528: " + Names.get((Item)m2.a().a()));
            return;
        }
        bu bu2 = this.c(predicate);
        if (bu2 == null) {
            this.m = bb.m;
            return;
        }
        if (this.a(m2)) {
            this.a(m2, b_0.a("\u53df\u629b\u000f\r\u0010", 100), bb.p);
            return;
        }
        int n2 = this.t();
        bl.a(n2, () -> bj.d(m2.e()));
        this.c(bb.t);
    }

    protected void b(m m2, Predicate<bu> predicate) {
        if (this.a(m2)) {
            this.a(m2, b_0.a("\u00fa\u5b9e\u00ad\u00af\u00b2\u00f8\u8d1b\u797d\u4ecb\u59d9\uffca\u5cdb\u8b13\u793d\u526e", 198), bb.n);
            return;
        }
        bu bu2 = this.c(predicate);
        if (bu2 == null) {
            this.warning("\u653ekit, \u4f46\u8eab\u4e0a\u6ca1\u6709...", new Object[0]);
            this.m = bb.h;
            return;
        }
        this.a(m2.c(), (AbstractContainerMenu class_17032) -> {
            if (this.q()) {
                this.error(b_0.a("\u001e\u5b7aIKV\u001c\u7b93\u6ec3\uff2e\u65c2\u6cf7\u5b7a\u651c", 34), new Object[0]);
                this.toggle();
                return;
            }
            InvUtils.shiftClick().slot(this.t());
            this.b(bb.h);
        });
    }

    protected void c(m m2, Predicate<bu> predicate) {
        if (this.a(m2)) {
            this.a(m2, b_0.a("\u00ee\u622d\u00b9\u00bb\u00a6\u00ec\u8d0f\u7969\u4edf\u59cd\uffde\u5ccf\u8b07\u7929\u527a", 210), bb.m);
            return;
        }
        this.a(m2.d(), (AbstractContainerMenu class_17032) -> {
            bu bu2 = this.e(predicate);
            if (bu2 == null) {
                this.error(b_0.a("\u5eb8\u5b73\u4e26\u8d98", 43), new Object[0]);
                this.toggle();
                return;
            }
            InvUtils.shiftClick().slotId(this.v());
            this.b(bb.p);
        });
    }

    protected void d(m m2) {
        if (this.a(m2)) {
            this.a(m2, b_0.a(";\u6311\u76d5\u5b579\u8dda\u79bc\u4e0a\u5918+'\u5c1a\u8bd2\u79fc\u52af", 7), bb.q);
            return;
        }
        BlockPos class_23382 = m2.e();
        BlockState class_26802 = this.mc.level.getBlockState(class_23382);
        if (!bm.a(class_26802.getBlock().asItem())) {
            this.m = bb.h;
            this.c(20);
            return;
        }
        this.f(class_17992 -> a.contains(class_17992.getItem()));
        bp.a(class_23382, () -> BlockUtils.breakBlock((BlockPos)class_23382, (boolean)true));
    }
}

