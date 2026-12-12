/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import com.xiaohe66.mc.meteor.lotus.d;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/*
 * Renamed from com.xiaohe66.mc.meteor.lotus.aW
 */
public class aw_0
extends d {
    public List<BlockState> a;
    public BlockState b;
    public boolean c;
    public Direction d;

    public aw_0(BlockPos class_23382, double d2) {
        super(class_23382, d2);
    }

    public List<BlockState> c() {
        return this.a;
    }

    public void a(List<BlockState> list) {
        this.a = list;
    }

    public BlockState d() {
        return this.b;
    }

    public void a(BlockState class_26802) {
        this.b = class_26802;
    }

    public boolean e() {
        return this.c;
    }

    public void a(boolean bl2) {
        this.c = bl2;
    }

    public Direction f() {
        return this.d;
    }

    public void a(Direction class_23502) {
        this.d = class_23502;
    }
}

