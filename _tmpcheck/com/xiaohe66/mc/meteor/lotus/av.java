/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import com.xiaohe66.mc.meteor.lotus.b_0;
import com.xiaohe66.mc.meteor.lotus.bh;
import com.xiaohe66.mc.meteor.lotus.j_0;
import com.xiaohe66.mc.meteor.lotus.k_0;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.settings.BlockListSetting;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Block;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class av
extends Module {
    private static final Cache<String, Boolean> c = CacheBuilder.newBuilder().maximumSize(1024L).expireAfterWrite(5L, TimeUnit.SECONDS).expireAfterAccess(5L, TimeUnit.SECONDS).build();
    public final SettingGroup d;
    public final Setting<Boolean> a;
    public final Setting<Boolean> b;
    public final Setting<List<Block>> e;
    public final Setting<Integer> f;
    public final Setting<Integer> g;
    public final Setting<Integer> h;

    public av() {
        super(bh.d, b_0.a("\u0006\u5b08\u50f8\u67b5\u622e\u58ce\u5f6a", 80), b_0.a("\u7ebb9\u5b3a\u50ca\u906d\u89a4?\u54ee9\u5b3a\u50ca\u6787\u621c\u560a?\u58fc\u52c2\u63f0\u9606\u9035\u8f9b\u76e6\u906b\u981b", 98));
        this.d = this.settings.getDefaultGroup();
        this.a = this.d.add((Setting)((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)new BoolSetting.Builder().name(b_0.a("\u5b49\u50b9\u901e\u89d7\u588f\u5f2b", 17))).description(b_0.a("\u51ec\u5c32\u5b7b\u508b\u902c\u89e5\u76a7\u8ffd\u6386\u7e9c", 35))).defaultValue(true)).build());
        this.b = this.d.add((Setting)((BoolSetting.Builder)((BoolSetting.Builder)((BoolSetting.Builder)new BoolSetting.Builder().name(b_0.a("\u5bb4\u5044\u6709\u6292\u5684\u5872\u5fd6", 236))).description(b_0.a("\u51f0\u5c2e\u5b67\u5097\u67da\u6241\u5657\u76bb\u63ef\u7905", 63))).defaultValue(true)).build());
        this.e = this.d.add((Setting)((BlockListSetting.Builder)((BlockListSetting.Builder)new BlockListSetting.Builder().name(b_0.a("\u639f\u9669\u65b4\u575a", 13))).description(b_0.a("\u96e4\u8f71\u67a9\u63a7\u5b3a\u6519\u57f7\u6556\u4ead\u669e\u799a\u8f7e\u6305\u7e1f", 160))).defaultValue(new Block[]{Blocks.COPPER_BLOCK.asList().get(0), Blocks.COPPER_BULB.asList().get(0), Blocks.MOSSY_COBBLESTONE, Blocks.MOSSY_STONE_BRICKS, Blocks.NETHER_BRICKS, Blocks.BLACKSTONE, Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS}).build());
        this.f = this.d.add((Setting)((IntSetting.Builder)((IntSetting.Builder)((IntSetting.Builder)new IntSetting.Builder().name(b_0.a("\u6387\u9671\u8316\u56e1", 21))).description(b_0.a("\u638c\u967a\u831d\u56ea", 30))).min(1).sliderMax(5).defaultValue(3)).build());
        this.g = this.d.add((Setting)((IntSetting.Builder)((IntSetting.Builder)((IntSetting.Builder)new IntSetting.Builder().name(b_0.a("\u6313\u96e5\u9689\u50bd", 129))).description(b_0.a("\u8f6a\u52e4\u96dc\u50e8\u54da\u4ed9\u66ea\u79ee\u8f0a\u6371\u7e6b", 212))).min(1).sliderMax(10).defaultValue(5)).build());
        this.h = this.d.add((Setting)((IntSetting.Builder)((IntSetting.Builder)((IntSetting.Builder)new IntSetting.Builder().name(b_0.a("\u5fa6\u52aa\u5b25\u56f4\u65ec", 156))).description(b_0.a("\u5fdb\u96cc\u8f59\u760c\u5b31\u56e0\u8f36\u52b8\u638f\u5b12\u65f8\u9147\u657e\uff84\u5fb2\u52be\u66b6\u79b2\u8f56\u632d\u7e37", 136))).min(1).sliderMax(10).defaultValue(3)).build());
    }

    @EventHandler
    private void onEvent(j_0 j_02) {
        if (((Boolean)this.a.get()).booleanValue() && this.a(j_02.a())) {
            j_02.e();
        }
    }

    @EventHandler
    private void onEvent(k_0 k_02) {
        if (((Boolean)this.b.get()).booleanValue() && this.a(k_02.a())) {
            k_02.e();
        }
    }

    private boolean a(BlockEntity class_25862) {
        BlockPos class_23382 = class_25862.getBlockPos();
        String string = class_23382.getX() + "_" + class_23382.getY() + "_" + class_23382.getZ();
        try {
            return (Boolean)c.get(string, () -> this.b(class_25862));
        }
        catch (ExecutionException executionException) {
            executionException.printStackTrace();
            return false;
        }
    }

    private boolean b(BlockEntity class_25862) {
        int n2 = (Integer)this.f.get() - 1;
        List<Block> list = (List)this.e.get();
        Set<Item> set = list.stream().map(Block::asItem).collect(Collectors.toSet());
        int n3 = 0;
        int n4 = 0;
        BlockPos class_23382 = class_25862.getBlockPos();
        int n5 = class_23382.getX() - n2;
        int n6 = class_23382.getX() + n2;
        int n7 = class_23382.getY() - n2;
        int n8 = class_23382.getY() + n2;
        int n9 = class_23382.getZ() - n2;
        int n10 = class_23382.getZ() + n2;
        for (int i2 = n5; i2 <= n6; ++i2) {
            for (int i3 = n7; i3 <= n8; ++i3) {
                for (int i4 = n9; i4 <= n10; ++i4) {
                    BlockPos class_23383 = new BlockPos(i2, i3, i4);
                    BlockState class_26802 = MeteorClient.mc.level.getBlockState(class_23383);
                    Item class_17922 = class_26802.getBlock().asItem();
                    if (class_17922 == Items.CHEST || class_17922 == Items.TRAPPED_CHEST || class_17922 == Items.HOPPER) {
                        ++n4;
                        continue;
                    }
                    if (!set.contains(class_17922)) continue;
                    ++n3;
                }
            }
        }
        return n4 < (Integer)this.h.get() && n3 >= (Integer)this.g.get();
    }
}

