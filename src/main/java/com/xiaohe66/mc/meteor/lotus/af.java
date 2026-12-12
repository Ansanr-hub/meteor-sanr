/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import com.xiaohe66.mc.meteor.lotus.b_0;
import com.xiaohe66.mc.meteor.lotus.ba;
import com.xiaohe66.mc.meteor.lotus.bb;
import com.xiaohe66.mc.meteor.lotus.bh;
import com.xiaohe66.mc.meteor.lotus.bj;
import com.xiaohe66.mc.meteor.lotus.bl;
import com.xiaohe66.mc.meteor.lotus.bm;
import com.xiaohe66.mc.meteor.lotus.bp;
import com.xiaohe66.mc.meteor.lotus.bq;
import com.xiaohe66.mc.meteor.lotus.bu;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.player.FindItemResult;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import meteordevelopment.meteorclient.utils.world.BlockUtils;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.ShulkerBoxMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.core.Vec3i;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.EntityHitResult;

public abstract class af
extends Module {
    protected final SettingGroup j;
    public final Setting<Integer> k;
    public int a;
    public int b;
    public int c;
    public ba d;
    public long e;
    public BlockPos f;

    public af(String string, String string2) {
        this(string, string2, 5);
    }

    public af(String string, String string2, int n2) {
        this(string, string2, n2, 40);
    }

    public af(String string, String string2, int n2, int n3) {
        super(bh.d, string, string2);
        this.j = this.settings.getDefaultGroup();
        this.d = bb.K;
        this.e = 0L;
        boolean bl2 = n2 >= 0;
        this.k = this.j.add((Setting)((IntSetting.Builder)((IntSetting.Builder)((IntSetting.Builder)new IntSetting.Builder().name(b_0.a("\u5ee9\u8fc0", 31))).min(0).sliderMax(n3).defaultValue(n2)).visible(() -> bl2)).build());
    }

    protected boolean d() {
        if (this.a > 0) {
            --this.a;
            return false;
        }
        return true;
    }

    protected Inventory e() {
        return this.mc.player.getInventory();
    }

    protected ItemStack a(int n2) {
        return this.e().getItem(n2);
    }

    protected ItemStack b(int n2) {
        AbstractContainerMenu class_17032 = this.mc.player.containerMenu;
        return class_17032.getSlot(n2).getItem();
    }

    protected ItemStack a(Predicate<ItemStack> predicate) {
        ItemStack class_17993 = this.a((ItemStack class_17992) -> predicate.test((ItemStack)class_17992) ? class_17992.copy() : null);
        return class_17993 == null ? ItemStack.EMPTY : class_17993;
    }

    protected ItemStack b(Predicate<ItemStack> predicate) {
        return this.a((ItemStack class_17992) -> !bq.a(this.b) && predicate.test((ItemStack)class_17992));
    }

    protected <T> T a(Function<ItemStack, T> function) {
        int n2 = this.b;
        int n3 = this.n() - 1;
        do {
            T t2;
            this.b = this.b >= n3 ? 0 : ++this.b;
            ItemStack class_17992 = this.a(this.b);
            if (class_17992.isEmpty() || (t2 = function.apply(class_17992)) == null) continue;
            return t2;
        } while (this.b != n2);
        return null;
    }

    protected bu c(Predicate<bu> predicate) {
        return this.a((ItemStack class_17992) -> {
            bu bu2;
            if (bm.a(class_17992.getItem()) && predicate.test(bu2 = new bu((ItemStack)class_17992))) {
                return bu2;
            }
            return null;
        });
    }

    protected ItemStack d(Predicate<ItemStack> predicate) {
        ItemStack class_17993 = this.b((ItemStack class_17992) -> predicate.test((ItemStack)class_17992) ? class_17992.copy() : null);
        return class_17993 == null ? ItemStack.EMPTY : class_17993;
    }

    protected <T> T b(Function<ItemStack, T> function) {
        AbstractContainerMenu class_17032 = this.mc.player.containerMenu;
        int n2 = this.o() - 1;
        int n3 = this.c;
        do {
            T t2;
            this.c = this.c >= n2 ? 0 : ++this.c;
            ItemStack class_17992 = class_17032.getSlot(this.c).getItem();
            if (class_17992.isEmpty() || (t2 = function.apply(class_17992)) == null) continue;
            return t2;
        } while (this.c != n3);
        return null;
    }

    protected bu e(Predicate<bu> predicate) {
        return this.b((ItemStack class_17992) -> {
            bu bu2;
            if (bm.a(class_17992.getItem()) && predicate.test(bu2 = new bu((ItemStack)class_17992))) {
                return bu2;
            }
            return null;
        });
    }

    protected boolean f() {
        AbstractContainerMenu class_17032 = this.mc.player.containerMenu;
        int n2 = this.o();
        for (int i2 = 0; i2 < n2; ++i2) {
            ItemStack class_17992 = class_17032.getSlot(i2).getItem();
            if (!class_17992.isEmpty()) continue;
            return false;
        }
        return true;
    }

    protected void a(BlockPos class_23382, Consumer<AbstractContainerMenu> consumer) {
        this.a(class_23382, null, consumer);
    }

    protected void a(BlockPos class_23382, Direction class_23502, Consumer<AbstractContainerMenu> consumer) {
        AbstractContainerMenu class_17032 = this.mc.player.containerMenu;
        if (class_17032 instanceof InventoryMenu || !class_23382.equals((Object)this.f)) {
            this.c(class_23382, class_23502);
        } else if (class_17032 instanceof ChestMenu || class_17032 instanceof ShulkerBoxMenu) {
            this.d = bb.K;
            consumer.accept(class_17032);
        } else {
            this.d = bb.K;
            bl.a();
            this.warning(b_0.a("\u62b5\u5fe6\u7662\u5b5f\u568e\u95ff\u8b09", 230), new Object[0]);
            this.l();
        }
    }

    protected void b(BlockPos class_23382) {
        this.a(class_23382, (Direction)null);
    }

    protected void a(BlockPos class_23382, Direction class_23502) {
        Direction class_23503 = class_23502 == null ? BlockUtils.getDirection((BlockPos)class_23382) : class_23502;
        Vec3i class_23822 = class_23503.getUnitVec3i();
        double d2 = 0.45;
        Vec3 class_2432 = new Vec3((double)class_23382.getX() + 0.5 + (double)class_23822.getX() * d2, (double)class_23382.getY() + 0.5 + (double)class_23822.getY() * d2, (double)class_23382.getZ() + 0.5 + (double)class_23822.getZ() * d2);
        bp.a(class_2432, () -> bj.a(class_23382, class_23503, class_2432));
    }

    private void c(BlockPos class_23382, Direction class_23502) {
        long l2 = System.currentTimeMillis();
        if (this.d == bb.K || l2 - this.e > 1000L) {
            if (class_23502 == null) {
                bj.c(class_23382);
            } else {
                bj.b(class_23382, class_23502);
            }
            this.d = bb.L;
            this.e = l2;
            this.f = new BlockPos((Vec3i)class_23382);
        } else {
            this.warning("\u6253\u5f00\u6ca1\u6709\u53cd\u5e94...", new Object[0]);
        }
        this.l();
    }

    protected void b(BlockPos class_23382, Direction class_23502) {
        Vec3 class_2432;
        if (class_23502 == Direction.UP) {
            double d2 = this.mc.player.getX();
            double d3 = this.mc.player.getZ();
            double d4 = (double)class_23382.getX() + 0.5;
            double d5 = (double)class_23382.getZ() + 0.5;
            double d6 = Math.abs(d2 - d4);
            double d7 = Math.abs(d3 - d5);
            double d8 = 0.4;
            double d9 = 0.5;
            double d10 = 0.5;
            if (d6 > d7) {
                d9 = d2 > d4 ? 0.5 + d8 : 0.5 - d8;
            } else {
                d10 = d3 > d5 ? 0.5 + d8 : 0.5 - d8;
            }
            double d11 = (double)class_23382.getY() + 0.95;
            class_2432 = new Vec3((double)class_23382.getX() + d9, d11, (double)class_23382.getZ() + d10);
        } else {
            Vec3i class_23822 = class_23502.getUnitVec3i();
            double d12 = 0.5;
            class_2432 = new Vec3((double)class_23382.getX() + 0.5 + (double)class_23822.getX() * d12, (double)class_23382.getY() + 0.5 + (double)class_23822.getY() * d12, (double)class_23382.getZ() + 0.5 + (double)class_23822.getZ() * d12);
        }
        bp.a(class_2432, () -> bj.a(class_23382, class_23502, class_2432));
    }

    protected void a(Entity class_12972) {
        Vec3 class_2432;
        Vec3 class_2433 = this.mc.player.position();
        EntityHitResult class_39662 = ProjectileUtil.getEntityHitResult((Entity)this.mc.player, (Vec3)class_2433, (Vec3)(class_2432 = class_12972.position()), (AABB)class_12972.getBoundingBox(), Entity::isPickable, (double)class_2433.distanceToSqr(class_2432));
        if (class_39662 == null) {
            bp.b(class_12972.getEyePosition());
            this.mc.gameMode.interact((Player)this.mc.player, class_12972, null, InteractionHand.MAIN_HAND);
        } else {
            bp.b(class_12972.getEyePosition());
            InteractionResult class_12692 = this.mc.gameMode.interact((Player)this.mc.player, class_12972, class_39662, InteractionHand.MAIN_HAND);
            if (!class_12692.consumesAction()) {
                this.mc.gameMode.interact((Player)this.mc.player, class_12972, null, InteractionHand.MAIN_HAND);
            }
        }
    }

    protected boolean a(Predicate<ItemStack> predicate, String string) {
        FindItemResult findItemResult = InvUtils.find(predicate);
        if (!findItemResult.found()) {
            this.error(string, new Object[0]);
            this.toggle();
            return false;
        }
        if (!findItemResult.isMainHand()) {
            bl.a(findItemResult.slot(), this.g());
            return false;
        }
        return true;
    }

    protected boolean f(Predicate<ItemStack> predicate) {
        FindItemResult findItemResult = InvUtils.find(predicate);
        if (!findItemResult.found()) {
            return false;
        }
        if (!findItemResult.isMainHand()) {
            bl.a(findItemResult.slot(), this.g());
            return false;
        }
        return true;
    }

    protected int g() {
        return bl.g();
    }

    protected boolean h() {
        return this.mc.player != null && this.mc.level != null;
    }

    protected long i() {
        return this.mc.level.getGameTime();
    }

    protected long j() {
        return this.mc.level.getGameTime() / 24000L;
    }

    protected long k() {
        return this.mc.level.getGameTime() % 24000L;
    }

    protected void l() {
        this.a = (Integer)this.k.get();
    }

    protected void c(int n2) {
        this.a = n2;
    }

    public int m() {
        return this.a;
    }

    public int n() {
        return bl.i();
    }

    public int o() {
        return bl.h();
    }

    public boolean d(int n2) {
        return n2 < this.o();
    }

    public int p() {
        Inventory class_16612 = this.e();
        for (int i2 = 0; i2 < 36; ++i2) {
            ItemStack class_17992 = class_16612.getItem(i2);
            if (!class_17992.isEmpty()) continue;
            return i2;
        }
        return -1;
    }

    public boolean q() {
        int n2 = this.o();
        AbstractContainerMenu class_17032 = this.mc.player.containerMenu;
        for (int i2 = 0; i2 < n2; ++i2) {
            ItemStack class_17992 = class_17032.getSlot(i2).getItem();
            if (!class_17992.isEmpty()) continue;
            return false;
        }
        return true;
    }

    public boolean r() {
        int n2 = this.n();
        Inventory class_16612 = this.e();
        for (int i2 = 0; i2 < n2; ++i2) {
            ItemStack class_17992 = class_16612.getItem(i2);
            if (!class_17992.isEmpty()) continue;
            return false;
        }
        return true;
    }

    public void s() {
        this.b = this.n() - 1;
    }

    public int t() {
        return this.b;
    }

    public void u() {
        this.b = this.o() - 1;
    }

    public int v() {
        return this.c;
    }
}

