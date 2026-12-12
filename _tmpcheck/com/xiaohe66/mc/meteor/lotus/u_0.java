/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import net.minecraft.world.item.DyeColor;

import com.xiaohe66.mc.meteor.lotus.aa_0;
import com.xiaohe66.mc.meteor.lotus.az;
import com.xiaohe66.mc.meteor.lotus.b_0;
import com.xiaohe66.mc.meteor.lotus.bb;
import com.xiaohe66.mc.meteor.lotus.bg;
import com.xiaohe66.mc.meteor.lotus.bl;
import com.xiaohe66.mc.meteor.lotus.bm;
import com.xiaohe66.mc.meteor.lotus.bn;
import com.xiaohe66.mc.meteor.lotus.bq;
import com.xiaohe66.mc.meteor.lotus.bu;
import com.xiaohe66.mc.meteor.lotus.by;
import com.xiaohe66.mc.meteor.lotus.g;
import com.xiaohe66.mc.meteor.lotus.m;
import java.io.File;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import meteordevelopment.meteorclient.gui.GuiTheme;
import meteordevelopment.meteorclient.gui.screens.settings.ItemListSettingScreen;
import meteordevelopment.meteorclient.gui.screens.settings.ItemSettingScreen;
import meteordevelopment.meteorclient.gui.widgets.WWidget;
import meteordevelopment.meteorclient.gui.widgets.containers.WSection;
import meteordevelopment.meteorclient.gui.widgets.containers.WTable;
import meteordevelopment.meteorclient.gui.widgets.containers.WVerticalList;
import meteordevelopment.meteorclient.gui.widgets.pressable.WButton;
import meteordevelopment.meteorclient.gui.widgets.pressable.WCheckbox;
import meteordevelopment.meteorclient.gui.widgets.pressable.WMinus;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.ItemListSetting;
import meteordevelopment.meteorclient.settings.ItemSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.StringSetting;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.misc.Names;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.client.gui.screens.Screen;

/*
 * Renamed from com.xiaohe66.mc.meteor.lotus.U
 */
public class u_0
extends az {
    public final Setting<Integer> b;
    public final Setting<Integer> f;
    public final Setting<Integer> g;
    public final Setting<Item> h;
    public final Setting<Item> i;
    public final Setting<Item> l;
    public final Setting<String> v;
    public final Setting<Boolean> w;
    public final Map<Item, aa_0> x;
    public final by y;
    public m z;
    public m A;
    public m B;
    public m C;
    public g D;
    public Set<Item> E;
    public m F;
    public boolean G;
    public int H;

    public u_0() {
        super(b_0.a("\u00aa\u8113\u5251\u52ff\u7c82", 249), b_0.a("\u6731\u4ecf\u5004\u7251\u54f9\u626b\u533d\u3039\u655b\u88fd\u7251\u54f9\u88fd\u7b89\u0014\u0018\u9738\u89b9\u5710TWLMK\u7bb8\u662b\u4eeb\u5eab\u6275\u53d7\u4f47\u7510\u303a\u7509\u8d7c\u6dc9\u7336\u4e82\u0004RQY^W_\t\u0001\u0001\u0006\u53f3\u60fd\u8d66\u5291\u5f38\u53e9", 56));
        this.b = this.j.add((Setting)((IntSetting.Builder)((IntSetting.Builder)((IntSetting.Builder)new IntSetting.Builder().name(b_0.a("\u628b\u632f\u83e3\u5614", 224))).description(b_0.a("\u680a\u6d81\u5c9f\u79f0\u688c\u5446\u7b7b\u5b9a\u764e\u83c9\u563e", 202))).defaultValue(50)).min(1).sliderMax(100).build());
        this.f = this.j.add((Setting)((IntSetting.Builder)((IntSetting.Builder)((IntSetting.Builder)new IntSetting.Builder().name(b_0.a("\u6464\u4ff5\u65d9", 169))).description(b_0.a("\u6b7a\u6b94\u6478\u4fe9\u7631\u72dc\u5474\u65c5\u917a", 181))).min(1).sliderMax(27).defaultValue(18)).build());
        this.g = this.j.add((Setting)((IntSetting.Builder)((IntSetting.Builder)((IntSetting.Builder)new IntSetting.Builder().name(b_0.a("\u6207\u532e\u7a82\u762a\u6588", 248))).description(b_0.a("\u62b2\u539b\u7a37\u769f\u65bbam\u974d\u89cc\u62b2\u76c9\u7a37\u769f\u653d\u9182", 77))).min(1).sliderMax(9).defaultValue(2)).build());
        this.h = this.j.add((Setting)((ItemSetting.Builder)((ItemSetting.Builder)((ItemSetting.Builder)new ItemSetting.Builder().name(b_0.a("\u7a0e\u76a6\u6873\u8bb2", 116))).description(b_0.a("\u7ad1\u7679\u7b1a\u5bfb\u5cfe\u7991\u68ed\u4ea1\u762f\u72c2\u546a", 171))).filter(bm::a).defaultValue(Items.SHULKER_BOX)).build());
        this.i = this.j.add((Setting)((ItemSetting.Builder)((ItemSetting.Builder)((ItemSetting.Builder)new ItemSetting.Builder().name(b_0.a("\u5f11\u65e0\u7492\u6893\u8b52", 148))).description(b_0.a("\u5ff6\u6507\u7475\u7bc2\u5b23\u5c26\u7949\u6835\u4e79\u76f7\u721a\u54b2", 115))).filter(bm::a).defaultValue(Items.DYED_SHULKER_BOX.pick(DyeColor.WHITE))).build());
        this.l = this.j.add((Setting)((ItemSetting.Builder)((ItemSetting.Builder)((ItemSetting.Builder)new ItemSetting.Builder().name(b_0.a("\u653c\u6c09\u65a8\u74da\u68db\u8b1a", 220))).description(b_0.a("\u65ad\u6c98\u6539\u744b\u7bfc\u5b1d\u5c18\u7977\u680b\u4e47\u76c9\u7224\u548c", 77))).filter(bm::a).defaultValue(Items.DYED_SHULKER_BOX.pick(DyeColor.BLUE))).build());
        this.v = this.j.add((Setting)((StringSetting.Builder)((StringSetting.Builder)((StringSetting.Builder)new StringSetting.Builder().name(b_0.a("\u65b3\u8815\u72b9\u5411\u919d\u7fbe", 208))).description("\u6563\u88c5\u7269\u54c1\u5206\u7c7b\u914d\u7f6e\u6587\u4ef6\u8def\u5f84(\u76f8\u5bf9Lotus\u6587\u4ef6\u5939, \u4e5f\u53ef\u586b\u7edd\u5bf9\u8def\u5f84), \u6587\u4ef6\u683c\u5f0f: {\"\u76ee\u6807\u7269\u54c1id\":[\"\u5173\u8054\u7269\u54c1id\", ...]}, \u4fee\u6539\u540e\u9700\u91cd\u65b0\u521d\u59cb\u5316")).defaultValue("warehouse/mappings.json")).build());
        this.w = this.j.add((Setting)((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)new BoolSetting.Builder().name(b_0.a("\u524c\u599a\u5347", 81))).description(b_0.a("\u4fee\u75b9\u52dc\u9791\u8910\u51d9\u528c\u595a\u5387\uff9d\u4f4c\u5bc9\u62d1\u6798\u7b20\u5bc1\u4fdc\u7fff", 145))).defaultValue(false)).onChanged(this::a)).build());
        this.x = new LinkedHashMap<Item, aa_0>();
        this.y = new by();
        this.H = 0;
        this.a(bb.h, this::x);
        this.a(bb.w, this::G);
        this.a(bb.x, this::H);
        this.a(bb.t, this::F);
        this.a(bb.B, () -> this.c(this.C));
        this.a(bb.A, () -> this.a(this.z, (int)((Integer)this.g.get())));
        this.a(bb.D, () -> this.b(this.z));
        this.a(bb.m, this::E);
        this.a(bb.n, this::C);
        this.a(bb.o, this::D);
        this.a(bb.p, () -> this.a(this.A, this::a));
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
        if (!this.y.a()) {
            this.warning(b_0.a("\u5444\u52c3\u5226\u6cca\u6762\u5276\u59a0\u537dGK\u8181\u52c3\u5276\u59a0\u537d", 107), new Object[0]);
            this.a(true);
            if (!this.y.a()) {
                this.warning(b_0.a("\u8161\u5223\u5296\u5940\u539d\u59ba\u8dae", 139), new Object[0]);
                this.toggle();
                return;
            }
        }
        this.G = false;
        this.x();
    }

    private void a(Boolean bl2) {
        if (!Boolean.TRUE.equals(bl2)) {
            return;
        }
        this.w.set(false);
        if (this.mc.player == null || this.mc.level == null) {
            this.warning(b_0.a("\u73a3\u5bbc\u621c\u4e1c\u7546\u6720\u52aa\u8f77", 10), new Object[0]);
            return;
        }
        boolean bl3 = this.w();
        if (!bl3) {
            this.J();
        }
    }

    private boolean w() {
        this.J();
        this.y.a((Integer)this.b.get(), this.c());
        Map<g, m> map = bn.b((Integer)this.b.get(), 4);
        this.A = map.remove(com.xiaohe66.mc.meteor.lotus.g.a((Item)this.i.get()));
        this.z = map.remove(com.xiaohe66.mc.meteor.lotus.g.a((Item)this.h.get()));
        this.B = map.remove(com.xiaohe66.mc.meteor.lotus.g.a((Item)this.l.get()));
        if (this.z == null) {
            this.warning("\u672a\u68c0\u6d4b\u5230<\u7a7a\u76d2\u4f4d\u7f6e>\uff0c\u8bf7\u5728\u5bf9\u5e94\u5c55\u793a\u6846\u653e\u7f6e" + Names.get((Item)((Item)this.h.get())), new Object[0]);
            return false;
        }
        if (this.A == null) {
            this.warning("\u672a\u68c0\u6d4b\u5230<\u5f85\u6574\u7406\u4f4d\u7f6e>\uff0c\u8bf7\u5728\u5bf9\u5e94\u5c55\u793a\u6846\u653e\u7f6e" + Names.get((Item)((Item)this.i.get())), new Object[0]);
            return false;
        }
        if (this.B == null) {
            this.warning("\u672a\u68c0\u6d4b\u5230<\u65e0\u6cd5\u6574\u7406\u4f4d\u7f6e>\uff0c\u8bf7\u5728\u5bf9\u5e94\u5c55\u793a\u6846\u653e\u7f6e" + Names.get((Item)((Item)this.l.get())), new Object[0]);
            return false;
        }
        this.info(b_0.a("\u52f5\u5923\u53fe\u5b64\u6b3d\uffe9", 232), new Object[0]);
        return true;
    }

    private void x() {
        Object object;
        int n2;
        Iterable<ItemStack> iterable;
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
            this.a(class_23382, 0, bb.h, b_0.a("\u63a1\u00ab\u00a9\u00b4", 192));
            return;
        }
        int n3 = 0;
        int n4 = -1;
        while ((iterable = this.c((bu bu2) -> true)) != null && n4 != (n2 = this.t())) {
            if (n4 == -1) {
                n4 = n2;
            }
            if (((bu)iterable).a()) {
                if (++n3 < (Integer)this.g.get()) continue;
                this.m = bb.D;
                return;
            }
            if (((bu)iterable).d()) {
                object = ((bu)iterable).b();
                this.m = this.y.c((g)object) ? bb.n : bb.o;
                return;
            }
            Map<?, ?> objectm = ((bu)iterable).i();
            boolean bl2 = true;
            for (Map.Entry<?, ?> entry : objectm.entrySet()) {
                g g2 = (g)entry.getKey();
                if (!this.y.c(g2)) continue;
                bl2 = false;
                break;
            }
            if (!bl2) continue;
            this.m = bb.o;
            return;
        }
        Set<Integer> iterable2 = Set.of(Integer.valueOf(this.mc.player.getInventory().getSelectedSlot()));
        Map<g, Integer> map = bl.a(iterable2, null);
        g objectg = this.y.b(map.keySet());
        if (objectg != null) {
            this.C = this.y.b(objectg);
            this.E = this.y.a(objectg.a());
            this.m = bb.x;
            return;
        }
        g objectg2 = this.y.a(map.keySet());
        if (objectg2 != null) {
            this.C = this.y.a(objectg2);
            this.D = objectg2;
            this.m = bb.w;
            return;
        }
        if (this.G) {
            this.warning(b_0.a("\u52c1\u7cbc\u5b4b\u62d7", 199), new Object[0]);
            this.toggle();
            return;
        }
        this.H = 0;
        this.m = bb.t;
    }

    private void C() {
        bu bu3 = this.c((bu bu2) -> {
            if (bu2.d()) {
                g g2 = bu2.b();
                return this.y.c(g2);
            }
            return false;
        });
        if (bu3 == null) {
            this.a(bb.h);
            return;
        }
        g g2 = bu3.b();
        m m2 = this.y.a(g2);
        if (m2 == null) {
            m2 = this.y.b(g2);
        }
        if (this.a(m2)) {
            this.a(m2.f(), 0, bb.n);
            return;
        }
        this.a(m2.c(), (AbstractContainerMenu class_17032) -> {
            if (this.q()) {
                this.a(b_0.a("\u7ba2\u5b43\u6ef2\u4e95", 19));
                return;
            }
            InvUtils.shiftClick().slot(this.t());
            this.l();
        });
    }

    private void D() {
        bu bu3 = this.c((bu bu2) -> {
            if (bu2.a()) {
                return false;
            }
            if (bu2.d()) {
                g g2 = bu2.b();
                return !this.y.c(g2);
            }
            Map<g, Integer> map = bu2.i();
            for (Map.Entry<g, Integer> entry : map.entrySet()) {
                g g3 = entry.getKey();
                if (!this.y.c(g3)) continue;
                return false;
            }
            return true;
        });
        if (bu3 == null) {
            this.a(bb.h);
            return;
        }
        if (this.a(this.B)) {
            this.a(this.B.f(), 0, bb.o);
            return;
        }
        this.a(this.B.c(), (AbstractContainerMenu class_17032) -> {
            if (this.q()) {
                this.a(b_0.a("\u7bee\u5b0f\u6ebe\u4ed9", 95));
                return;
            }
            InvUtils.shiftClick().slot(this.t());
            this.l();
        });
    }

    private void E() {
        if (this.H >= (Integer)this.f.get()) {
            this.a(bb.h);
            return;
        }
        if (this.a(this.A)) {
            this.a(this.A.f(), 0, bb.m);
            return;
        }
        this.a(this.A.d(), (AbstractContainerMenu class_17032) -> {
            ItemStack class_17993 = this.d((ItemStack class_17992) -> {
                g g2 = new g((ItemStack)class_17992);
                return this.y.c(g2);
            });
            if (!class_17993.isEmpty()) {
                this.info("\u62ff\u53d6\u7269\u54c1: " + Names.get((ItemStack)class_17993), new Object[0]);
                InvUtils.shiftClick().slotId(this.v());
                this.l();
                ++this.H;
                return;
            }
            bu bu2 = this.e(this::a);
            if (bu2 == null) {
                this.G = true;
                this.a(bb.h);
                return;
            }
            this.info(b_0.a("\u62ea\u53c3~|a", 21), new Object[0]);
            InvUtils.shiftClick().slotId(this.v());
            this.b(bb.p);
        });
    }

    private void F() {
        if (this.H >= (Integer)this.f.get()) {
            this.a(bb.h);
            return;
        }
        BlockState class_26802 = this.mc.level.getBlockState(this.A.e());
        if (class_26802.isAir()) {
            this.a(bb.p);
            return;
        }
        if (!(class_26802.getBlock() instanceof ShulkerBoxBlock)) {
            this.a(b_0.a("\u0087\u00d0\u00d2\u00cf\u4ff6\u7fd5\u0085\u8810\u53db\u7593", 187));
            return;
        }
        if (this.a(this.A)) {
            this.a(this.A.f(), 0, bb.t);
            return;
        }
        this.a(this.A.e(), (AbstractContainerMenu class_17032) -> {
            ItemStack class_17993 = this.d((ItemStack class_17992) -> {
                g g2 = new g((ItemStack)class_17992);
                return this.y.c(g2);
            });
            if (class_17993.isEmpty()) {
                this.F = this.A;
                this.b(bb.q);
                return;
            }
            this.info("\u62ff\u53d6\u7269\u54c1: " + Names.get((ItemStack)class_17993), new Object[0]);
            InvUtils.shiftClick().slotId(this.v());
            this.l();
            ++this.H;
        });
    }

    private void G() {
        BlockState class_26802 = this.mc.level.getBlockState(this.C.e());
        if (class_26802.isAir()) {
            this.a(bb.B);
            return;
        }
        if (!(class_26802.getBlock() instanceof ShulkerBoxBlock)) {
            this.a(b_0.a("B\u0015\u0017\n\u4f33\u7f10@\u88d5\u531e\u7556", 126));
            return;
        }
        if (this.a(this.C)) {
            this.a(this.C.f(), 0, bb.w);
            return;
        }
        ItemStack class_17993 = this.a((ItemStack class_17992) -> this.I() && new g((ItemStack)class_17992).equals(this.D));
        if (class_17993.isEmpty()) {
            this.a(bb.h);
            return;
        }
        this.a(this.C.e(), (AbstractContainerMenu class_17032) -> {
            if (this.q()) {
                this.info(b_0.a("\u00c8\u00b6\u00e0\u00ce\u7641\u5bc3\u6e72\u4e15", 147), new Object[]{this.D.e()});
                this.F = this.C;
                this.b(bb.q);
                return;
            }
            InvUtils.shiftClick().slot(this.t());
            this.l();
        });
    }

    private void H() {
        if (this.a(this.C)) {
            this.a(this.C.f(), 0, bb.x);
            return;
        }
        ItemStack class_17993 = this.a((ItemStack class_17992) -> this.I() && this.E.contains(class_17992.getItem()));
        if (class_17993.isEmpty()) {
            this.a(bb.h);
            return;
        }
        this.a(this.C.c(), (AbstractContainerMenu class_17032) -> {
            if (this.q()) {
                this.warning(b_0.a("\u7bc5\u5b24\u6e95\u4ef2XT\u7b3d\u5ff1\u4e74\u4f6e\u2052\u2052", 116), new Object[0]);
                this.c((Integer)this.k.get() * 10);
                return;
            }
            InvUtils.shiftClick().slot(this.t());
            this.l();
        });
    }

    public CompoundTag toTag() {
        CompoundTag class_24872 = super.toTag();
        ListTag class_24992 = new ListTag();
        for (aa_0 aa_02 : this.x.values()) {
            class_24992.add(aa_02.toTag());
        }
        class_24872.put(b_0.a("'(!%6\u00114\t%44-*#7", 68), (Tag)class_24992);
        return class_24872;
    }

    public Module fromTag(CompoundTag class_24872) {
        super.fromTag(class_24872);
        if (class_24872.contains(b_0.a("\u009f\u0090\u0099\u009d\u008e\u00a9\u008c\u00b1\u009d\u008c\u008c\u0095\u0092\u009b\u008f", 252))) {
            ListTag class_24992 = class_24872.getListOrEmpty(b_0.a("\t\u0006\u000f\u000b\u0018?\u001a'\u000b\u001a\u001a\u0003\u0004\r\u0019", 106));
            this.x.clear();
            for (Tag class_25202 : class_24992) {
                if (class_25202.getId() != 10) continue;
                aa_0 aa_02 = new aa_0().a((CompoundTag)class_25202);
                this.x.put(aa_02.a(), aa_02);
            }
        }
        return this;
    }

    public WWidget getWidget(GuiTheme guiTheme) {
        WVerticalList wVerticalList = guiTheme.verticalList();
        this.a(guiTheme, wVerticalList);
        return wVerticalList;
    }

    private void a(GuiTheme guiTheme, WVerticalList wVerticalList) {
        WButton wButton;
        ItemStack class_17992;
        Item class_17922;
        WSection wSection = (WSection)wVerticalList.add((WWidget)guiTheme.section("\u6563\u88c5\u7269\u54c1\u5206\u7c7b (" + this.x.size() + ")")).expandX().widget();
        WTable wTable = (WTable)wSection.add((WWidget)guiTheme.table()).expandX().widget();
        ArrayList<aa_0> arrayList = new ArrayList<aa_0>(this.x.values());
        for (aa_0 aa_022f : arrayList) {
            final Item class_17922f = aa_022f.a();
            class_17922 = class_17922f;
            class_17992 = aa_022f.a().getDefaultInstance();
            wTable.add((WWidget)guiTheme.item(class_17992));
            wButton = (WButton)wTable.add((WWidget)guiTheme.button(Names.get((Item)aa_022f.a()))).expandX().widget();
            wButton.action = () -> {
                ItemSetting itemSetting = ((ItemSetting.Builder)((ItemSetting.Builder)((ItemSetting.Builder)((ItemSetting.Builder)new ItemSetting.Builder().name(b_0.a("\u0006\u0013\u0000\u0015\u0017\u0006_\u001b\u0006\u0017\u001f", 114))).description("")).defaultValue(aa_022f.a())).onChanged(class_17923 -> {
                    this.x.remove(class_17922f);
                    aa_022f.a((Item)class_17923);
                    this.x.put((Item)class_17923, aa_022f);
                    wVerticalList.clear();
                    this.a(guiTheme, wVerticalList);
                })).build();
                this.mc.gui.setScreen((Screen)new ItemSettingScreen(guiTheme, itemSetting));
            };
            String string = aa_022f.b().isEmpty() ? "\u7a7a" : aa_022f.b().size() + " \u4e2a\u7269\u54c1";
            WButton wButton2 = (WButton)wTable.add((WWidget)guiTheme.button(string)).expandX().widget();
            wButton2.action = () -> {
                ItemListSetting itemListSetting = ((ItemListSetting.Builder)((ItemListSetting.Builder)((ItemListSetting.Builder)new ItemListSetting.Builder().name(b_0.a("\u00f9\u00ee\u00e7\u00ea\u00ff\u00ee\u00ef\u00a6\u00e2\u00ff\u00ee\u00e6\u00f8", 139))).description("")).defaultValue(aa_022f.b().toArray(new Item[0])).onChanged(list -> aa_022f.a(new HashSet<Item>((Collection<Item>)list)))).build();
                ItemListSettingScreen itemListSettingScreen = new ItemListSettingScreen(guiTheme, itemListSetting);
                itemListSettingScreen.onClosed(() -> {
                    wVerticalList.clear();
                    this.a(guiTheme, wVerticalList);
                });
                this.mc.gui.setScreen((Screen)itemListSettingScreen);
            };
            WCheckbox wCheckbox = (WCheckbox)wTable.add((WWidget)guiTheme.checkbox(aa_022f.c())).widget();
            wCheckbox.action = () -> aa_022f.a(wCheckbox.checked);
            WMinus wMinus = (WMinus)wTable.add((WWidget)guiTheme.minus()).widget();
            wMinus.action = () -> {
                this.x.remove(aa_022f.a());
                wVerticalList.clear();
                this.a(guiTheme, wVerticalList);
            };
            wTable.row();
        }
        WTable wTable2 = (WTable)wVerticalList.add((WWidget)guiTheme.table()).expandX().widget();
        WButton aa_022b = (WButton)wTable2.add((WWidget)guiTheme.button(b_0.a("\u657c\u5852\u52ca\u7cb7", 204))).expandX().widget();
        aa_022b.action = () -> {
            this.x.put(Items.AIR, new aa_0());
            wVerticalList.clear();
            this.a(guiTheme, wVerticalList);
        };
        WButton class_17922b = (WButton)wTable2.add((WWidget)guiTheme.button(b_0.a("\u5bb9\u5120\u9108\u7f2b", 69))).expandX().widget();
        class_17922b.action = () -> {
            this.warning(b_0.a("\u5b61\u51f8\u91d0\u7ff3", 157), new Object[0]);
            this.x.clear();
            Map<Item, aa_0> map = bg.c((String)this.v.get());
            this.x.putAll(map);
            this.warning("\u5df2\u52a0\u8f7d\u6563\u88c5\u7269\u54c1\u5206\u7c7b: " + map.size() + " \u7ec4", new Object[0]);
            wVerticalList.clear();
            this.a(guiTheme, wVerticalList);
        };
        WButton class_17992b = (WButton)wTable2.add((WWidget)guiTheme.button(b_0.a("\u5b6c\u516a\u91dd\u7ffe", 144))).expandX().widget();
        class_17992b.action = () -> {
            this.warning(b_0.a("\u5bec\u51ea\u915d\u7f7e", 16), new Object[0]);
            bg.a((String)this.v.get(), this.x);
        };
        wButton = (WButton)wTable2.add((WWidget)guiTheme.button(b_0.a("\u626f\u5f3c\u9171\u7f52\u65bb\u4eca\u5905", 60))).expandX().widget();
        wButton.action = () -> {
            File file = bg.a((String)this.v.get()).getParent().toFile();
            bq.a(file);
        };
        wTable2.row();
    }

    private boolean a(bu bu2) {
        Map<g, Integer> map = bu2.i();
        Iterator<Map.Entry<g, Integer>> iterator = map.entrySet().iterator();
        if (iterator.hasNext()) {
            Map.Entry<g, Integer> entry = iterator.next();
            g g2 = entry.getKey();
            return this.y.c(g2);
        }
        return false;
    }

    private boolean I() {
        return this.t() != this.mc.player.getInventory().getSelectedSlot();
    }

    private void J() {
        this.y.j();
        this.A = null;
        this.z = null;
        this.B = null;
        this.C = null;
        this.D = null;
        this.E = null;
    }

    @Override
    public void onDeactivate() {
        super.onDeactivate();
        this.C = null;
        this.H = 0;
        bl.a();
    }

    public Map<Item, aa_0> c() {
        HashMap<Item, aa_0> hashMap = new HashMap<Item, aa_0>();
        for (Map.Entry<Item, aa_0> entry : this.x.entrySet()) {
            if (!entry.getValue().c()) continue;
            hashMap.put(entry.getKey(), entry.getValue());
        }
        return hashMap;
    }

    public /* synthetic */ Object a(CompoundTag class_24872) {
        return this.fromTag(class_24872);
    }
}

