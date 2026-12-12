/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import net.minecraft.world.item.DyeColor;

import com.xiaohe66.mc.meteor.lotus.az;
import com.xiaohe66.mc.meteor.lotus.b_0;
import com.xiaohe66.mc.meteor.lotus.bb;
import com.xiaohe66.mc.meteor.lotus.bl;
import com.xiaohe66.mc.meteor.lotus.bm;
import com.xiaohe66.mc.meteor.lotus.bn;
import com.xiaohe66.mc.meteor.lotus.bu;
import com.xiaohe66.mc.meteor.lotus.by;
import com.xiaohe66.mc.meteor.lotus.g;
import com.xiaohe66.mc.meteor.lotus.h;
import com.xiaohe66.mc.meteor.lotus.m;
import com.xiaohe66.mc.meteor.lotus.u_0;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.ItemSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.utils.misc.Names;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.world.level.block.state.BlockState;

/*
 * Renamed from com.xiaohe66.mc.meteor.lotus.Z
 */
public class z_0
extends az {
    public final Setting<Integer> b;
    public final Setting<Integer> f;
    public final Setting<Integer> g;
    public final Setting<Item> h;
    public final Setting<Item> i;
    public final Setting<Item> l;
    public final Setting<Boolean> v;
    public final by w;
    public m x;
    public m y;
    public m z;
    public final List<h> A;
    public final Map<g, Integer> B;
    public int C;
    public g D;
    public m E;
    public m F;

    public z_0() {
        super(b_0.a("/\u8196\u52d47\u0015\b", 124), b_0.a("\u8183\u52c1\u88ac\u9124\"\u0000\u001dEI\u9769\u89e8\u5741U\u7be9\u667a\u4eba\u5efaW\u4e44\u4f16\u7541\u306b\u7558\u8d2d\u6d98\u7367\u4ed3U\r\b\r\u0006\u001cW\u53a2\u60ac\u8d37\u52c0\u5f69\u53b8\u306b", 105));
        this.b = this.j.add((Setting)((IntSetting.Builder)((IntSetting.Builder)((IntSetting.Builder)new IntSetting.Builder().name(b_0.a("\u62ff\u635b\u8397\u5660", 148))).description(b_0.a("\u686f\u6de4\u5cfa\u7995\u68e9\u5423\u7b1e\u5bff\u762b\u83ac\u565b", 175))).defaultValue(50)).min(1).sliderMax(100).build());
        this.f = this.j.add((Setting)((IntSetting.Builder)((IntSetting.Builder)((IntSetting.Builder)new IntSetting.Builder().name(b_0.a("\u643a\u4fab\u6587", 247))).description(b_0.a("\u6b00\u6bee\u6402\u4f93\u764b\u72a6\u540e\u65bf\u9100", 207))).min(1).sliderMax(9).defaultValue(9)).build());
        this.g = this.j.add((Setting)((IntSetting.Builder)((IntSetting.Builder)((IntSetting.Builder)new IntSetting.Builder().name(b_0.a("\u6243\u536a\u7ac6\u766e\u65cc", 188))).description(b_0.a("\u626b\u5342\u7aee\u7646\u6562\u00b8\u00b4\u9794\u8915\u626b\u7610\u7aee\u7646\u65e4\u915b", 148))).min(1).sliderMax(9).defaultValue(2)).build());
        this.h = this.j.add((Setting)((ItemSetting.Builder)((ItemSetting.Builder)((ItemSetting.Builder)new ItemSetting.Builder().name(b_0.a("\u7adf\u7677\u68a2\u8b63", 165))).description(b_0.a("\u7a79\u76d1\u7bb2\u5b53\u5c56\u7939\u6845\u4e09\u7687\u726a\u54c2", 3))).filter(bm::a).defaultValue(Items.SHULKER_BOX)).build());
        this.i = this.j.add((Setting)((ItemSetting.Builder)((ItemSetting.Builder)((ItemSetting.Builder)new ItemSetting.Builder().name(b_0.a("\u6262\u54b3\u6875\u8bb4", 114))).description(b_0.a("\u62c9\u5418\u00b2\u00b0\u00ad\u7b68\u5b89\u5c8c\u79e3\u689f\u4ed3\u765d\u72b0\u5418", 217))).filter(bm::a).defaultValue(Items.DYED_SHULKER_BOX.pick(DyeColor.LIGHT_BLUE))).build());
        this.l = this.j.add((Setting)((ItemSetting.Builder)((ItemSetting.Builder)((ItemSetting.Builder)new ItemSetting.Builder().name(b_0.a("\u679e\u760e\u68db\u8b1a", 220))).description(b_0.a("\u67c3\u7653\u7b30\u5bd1\u5cd4\u79bb\u68c7\u4e8b\u7605\u72e8\u5440", 129))).filter(bm::a).defaultValue(Items.DYED_SHULKER_BOX.pick(DyeColor.WHITE))).build());
        this.v = this.j.add((Setting)((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)new BoolSetting.Builder().name(b_0.a("\u5239\u59ef\u5332", 36))).description(b_0.a("\u4f3d\u756a\u520f\u9742\u89c3\u510a\u525f\u5989\u5354\uff4e\u4f9f\u5b1a\u6202\u674b\u7bf3\u5b12\u4f0f\u7f2c\u5e34\u8bb9\u5394\u4e79\u6209\u7690\u5b12\u4f1e\u4e78\u6a63\u673d", 66))).defaultValue(false)).onChanged(this::a)).build());
        this.w = new by();
        this.A = new ArrayList<h>(27);
        this.B = new HashMap<g, Integer>();
        this.C = 0;
        this.a(bb.h, this::x);
        this.a(bb.w, this::F);
        this.a(bb.t, this::E);
        this.a(bb.D, () -> this.b(this.x));
        this.a(bb.A, () -> this.a(this.x, (int)((Integer)this.g.get())));
        this.a(bb.B, () -> {
            this.c(this.y);
            this.C = 0;
        });
        this.a(bb.p, () -> this.a(this.E, (bu bu2) -> {
            Map<g, Integer> map = bu2.i();
            return map.containsKey(this.D);
        }));
        this.a(bb.m, () -> this.c(this.E, bu2 -> bu2.a(this.D)));
        this.a(bb.n, this::C);
        this.a(bb.o, this::D);
        this.a(bb.q, () -> this.d(this.F));
    }

    @Override
    protected boolean a() {
        return true;
    }

    @Override
    protected boolean b() {
        return this.m != bb.g;
    }

    @Override
    public void onActivate() {
        super.onActivate();
        if (!this.w.a()) {
            this.warning(b_0.a("\u54f7\u5270\u5295\u6c79\u67d1\u52c5\u5913\u53ce\u00f4\u00f8\u8132\u5270\u52c5\u5913\u53ce", 216), new Object[0]);
            this.a(true);
            if (!this.w.a()) {
                this.warning(b_0.a("\u8168\u522a\u529f\u5949\u5394\u59b3\u8da7", 130), new Object[0]);
                this.toggle();
                return;
            }
        }
        this.C = 0;
        this.D = null;
        this.E = null;
        this.x();
    }

    private void a(Boolean bl2) {
        if (!Boolean.TRUE.equals(bl2)) {
            return;
        }
        this.v.set(false);
        if (this.mc.player == null || this.mc.level == null) {
            this.warning(b_0.a("\u732d\u5b32\u6292\u4e92\u75c8\u67ae\u5224\u8ff9", 132), new Object[0]);
            return;
        }
        try {
            boolean bl3 = this.w();
            if (!bl3) {
                this.H();
            }
        }
        catch (Exception exception) {
            this.error(b_0.a("\u52e4\u5932\u53ef\u5328\u75e6\u5ffb\u5ec1\u00d9\u00c3\u00d9\u00dc\u008a", 249), new Object[]{exception.getMessage()});
        }
    }

    private boolean w() {
        this.H();
        u_0 u_02 = (u_0)Modules.get().get(u_0.class);
        this.w.a((Integer)this.b.get(), u_02.c());
        Map<g, m> map = this.w.f();
        this.y = map.remove(com.xiaohe66.mc.meteor.lotus.g.a((Item)this.i.get()));
        this.x = map.remove(com.xiaohe66.mc.meteor.lotus.g.a((Item)this.h.get()));
        this.z = map.remove(com.xiaohe66.mc.meteor.lotus.g.a((Item)this.l.get()));
        if (this.x == null) {
            this.warning("\u672a\u68c0\u6d4b\u5230<\u7a7a\u76d2>\u4f4d\u7f6e\uff0c\u8bf7\u5728\u5bf9\u5e94\u5c55\u793a\u6846\u653e\u7f6e" + Names.get((Item)((Item)this.h.get())), new Object[0]);
            return false;
        }
        if (this.y == null) {
            this.warning("\u672a\u68c0\u6d4b\u5230<\u6210\u54c1\u76d2>\u4f4d\u7f6e\uff0c\u8bf7\u5728\u5bf9\u5e94\u5c55\u793a\u6846\u653e\u7f6e" + Names.get((Item)((Item)this.i.get())), new Object[0]);
            return false;
        }
        if (this.z == null) {
            this.warning("\u672a\u68c0\u6d4b\u5230<\u6742\u76d2>\u4f4d\u7f6e\uff0c\u8bf7\u5728\u5bf9\u5e94\u5c55\u793a\u6846\u653e\u7f6e" + Names.get((Item)((Item)this.l.get())), new Object[0]);
            return false;
        }
        ItemStack class_17992 = this.mc.player.getMainHandItem();
        if (!bm.a(class_17992.getItem())) {
            this.warning(b_0.a("\u4e8b\u62fb\u679a\u63b1\u67b9\u6fec\u5fc1\u7662\uffbc\u8b47\u62fb\u63b1\u6a91\u67cf\u7662\u5be0\u54be\u917d\u6500\u52ad\u597b\u53a6", 176), new Object[0]);
            return false;
        }
        bu bu2 = new bu(class_17992);
        if (bu2.a()) {
            this.warning(b_0.a("\u4e14\u6264\u6f73\u5f5e\u76fd\u4e15\u7a55\uff23\u8bd8\u6511\u514a\u6a0e\u6750\u7246\u54ee\u5421\u91e2\u659f\u5232\u59e4\u5339", 47), new Object[0]);
            return false;
        }
        this.A.clear();
        Iterator<ItemStack> iterator = bu2.m();
        while (iterator.hasNext()) {
            ItemStack class_17993 = iterator.next();
            if (class_17993.isEmpty()) {
                this.A.add(null);
                continue;
            }
            g g2 = new g(class_17993);
            int n2 = class_17993.getCount();
            if (n2 < class_17993.getMaxStackSize()) {
                int n3 = class_17993.getMaxStackSize() / 2;
                n2 = n2 >= n3 ? n3 : 1;
            }
            this.A.add(new h(g2, n2));
        }
        if (this.A.isEmpty()) {
            this.warning(b_0.a("\u6721\u80f6\u4ec5\u4e30\u6240\u76d9\u5b5b\u8bf0\u53dd\u523b\u6a2a\u6774\u7262\u54ca", 11), new Object[0]);
            return false;
        }
        this.w.b();
        this.info(b_0.a("\u526a\u59bc\u5361\u5bfb\u6ba2\uff76", 119), new Object[0]);
        return true;
    }

    private void x() {
        Object object;
        int n2;
        bu bu3;
        List<ItemEntity> list = this.mc.level.getEntitiesOfClass(ItemEntity.class, this.mc.player.getBoundingBox().inflate(5.0), class_15422 -> bm.a(class_15422.getItem().getItem()));
        if (!list.isEmpty()) {
            ItemEntity class_15423 = (ItemEntity)list.getFirst();
            BlockPos class_23382 = null;
            if (class_15423.getY() != (double)this.mc.player.getBlockY()) {
                class_23382 = bn.a(class_15423.position());
            }
            if (class_23382 == null) {
                class_23382 = class_15423.blockPosition();
            }
            this.a(class_23382, 0, bb.h, b_0.a("\u63fb\u00f1\u00f3\u00ee", 154));
            return;
        }
        int n3 = 0;
        int n4 = -1;
        while ((bu3 = this.c((bu bu2) -> true)) != null) {
            if (bu3.a()) {
                n2 = this.t();
                if (n4 == n2) break;
                if (n4 == -1) {
                    n4 = n2;
                }
                if (++n3 < (Integer)this.g.get()) continue;
                this.m = bb.D;
                return;
            }
            this.m = bu3.a(this.A) ? bb.n : bb.o;
            return;
        }
        this.B.clear();
        int n5 = Math.min(this.A.size(), this.C + (Integer)this.f.get());
        for (n2 = this.C; n2 < n5; ++n2) {
            object = this.A.get(n2);
            this.B.merge(((h)object).a(), ((h)object).b(), Integer::sum);
        }
        if (this.B.isEmpty()) {
            this.G();
            return;
        }
        Set<g> set = this.B.keySet();
        object = bl.a(this.w.c(), set);
        HashSet<g> hashSet = new HashSet<g>();
        for (Map.Entry<g, Integer> entry : this.B.entrySet()) {
            g g2 = entry.getKey();
            Integer n6 = ((java.util.Map<g, Integer>)object).get(g2);
            if (n6 == null) continue;
            Integer n7 = entry.getValue();
            if (n6 >= n7) {
                hashSet.add(g2);
                continue;
            }
            this.B.put(g2, n7 - n6);
        }
        if (hashSet.equals(this.B)) {
            this.m = bb.w;
        } else {
            for (g g3 : hashSet) {
                this.B.remove(g3);
            }
            this.m = bb.t;
        }
    }

    private void C() {
        this.b(this.y, (bu bu2) -> bu2.a(this.A));
    }

    private void D() {
        this.b(this.z, (bu bu2) -> !bu2.a() && !bu2.a(this.A));
    }

    private void E() {
        if (this.B.isEmpty()) {
            this.info(b_0.a("\u6246\u59a6\u6474\u4fe5\u65c9\u0095\u0099\u5302\u6587", 185), new Object[0]);
            this.a(bb.w);
            return;
        }
        g g2 = this.w.a(this.B.keySet());
        if (g2 == null) {
            this.warning(b_0.a("\u7f2b\u5c00\u76c3\u88d4zxe+14b", 17), new Object[]{g2.e()});
            this.toggle();
            return;
        }
        this.E = this.w.a(g2);
        this.D = g2;
        BlockState class_26802 = this.mc.level.getBlockState(this.E.e());
        if (class_26802.isAir()) {
            this.info(b_0.a("\u970f\u898e\u6531df{", 15), new Object[0]);
            this.a(bb.p);
            return;
        }
        if (!(class_26802.getBlock() instanceof ShulkerBoxBlock)) {
            this.a(b_0.a("\u00da\u008d\u008f\u0092\u4fab\u7f88\u00d8\u884d\u5386\u75ce", 230));
            return;
        }
        if (this.a(this.E)) {
            this.info(b_0.a("p\u000eXv\u8df6\u7990\u4e26\u5934", 43), new Object[]{this.D.e()});
            bl.a();
            this.a(this.E.f(), 0, bb.t);
            return;
        }
        this.a(this.E.e(), (AbstractContainerMenu class_17032) -> {
            Integer n2 = this.B.get(g2);
            int n3 = Math.min(n2, g2.a().getDefaultMaxStackSize());
            ItemStack class_17993 = this.d((ItemStack class_17992) -> g2.a((ItemStack)class_17992) && class_17992.getCount() >= n3);
            if (class_17993.isEmpty()) {
                this.F = this.E;
                this.a(bb.q);
                return;
            }
            int n4 = class_17993.getCount();
            this.info("\u62ff\u53d6\u7269\u54c1: " + Names.get((Item)g2.a()), new Object[0]);
            InvUtils.shiftClick().slotId(this.v());
            if (n2 <= n4) {
                this.B.remove(g2);
            } else {
                this.B.put(g2, n2 - n4);
            }
            this.l();
        });
    }

    private void F() {
        if (this.C >= this.A.size()) {
            this.G();
            return;
        }
        h h2 = this.A.get(this.C);
        ItemStack class_17993 = this.a((ItemStack class_17992) -> this.w.a(this.t()) && z_0.a(h2, class_17992));
        if (class_17993.isEmpty()) {
            this.info(b_0.a("\u6543\u7214\u54bc\u4f3b\u8ed6\u4e77\u6cdc\u6774Q]\u0013\u0018\u0005\t", 125), new Object[0]);
            this.a(bb.h);
            return;
        }
        BlockState class_26802 = this.mc.level.getBlockState(this.y.e());
        if (class_26802.isAir()) {
            this.info(b_0.a("\u9788\u8909\u88ed\u7af2\u765a", 136), new Object[0]);
            this.a(bb.B);
            return;
        }
        if (!(class_26802.getBlock() instanceof ShulkerBoxBlock)) {
            this.y();
            this.a(b_0.a("\u00d6\u62fa\u542b\u4fa7\u7f84\u00d4\u8841\u538a\u75c2", 234));
            return;
        }
        if (this.a(this.y)) {
            this.y();
            this.a(this.y, "<\u653e" + h2.a().e() + ">\u8ddd\u79bb\u4e0d\u591f, \u5c1d\u8bd5\u79fb\u52a8", bb.w);
            return;
        }
        this.a(this.y.e(), (AbstractContainerMenu class_17032) -> {
            if (this.f()) {
                this.G();
                return;
            }
            ItemStack class_17993b = class_17032.getSlot(this.C).getItem();
            if (class_17993.isEmpty()) {
                int n2 = this.t();
                if (h2.b() == class_17993.getCount()) {
                    InvUtils.shiftClick().slot(n2);
                } else if (h2.b() == 1) {
                    bl.b(n2, this.C);
                } else {
                    bl.c(n2, this.C);
                }
                this.info(b_0.a("\u6506\u515dc\u001dKe@c\u001dKe", 56), new Object[]{h2.a().e(), h2.b()});
                this.l();
            } else if (!h2.equals(new h(class_17993))) {
                this.G();
                return;
            }
            ++this.C;
        });
    }

    private void G() {
        this.info(b_0.a("8:'\u5da1\u6eb2\uff5f\u6345\u63da\u5b0b\u656d", 83), new Object[0]);
        this.C = 0;
        this.F = this.y;
        this.b(bb.q);
    }

    private static boolean a(h h2, ItemStack class_17992) {
        return h2.a().a(class_17992) && class_17992.getCount() % h2.b() == 0;
    }

    private void H() {
        this.w.j();
        this.x = null;
        this.y = null;
        this.z = null;
    }

    @Override
    public void onDeactivate() {
        super.onDeactivate();
        this.C = 0;
        this.D = null;
        this.E = null;
        bl.a();
    }
}

