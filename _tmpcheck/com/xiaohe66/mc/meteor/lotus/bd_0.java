/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import com.xiaohe66.mc.meteor.lotus.ba_0;
import com.xiaohe66.mc.meteor.lotus.bb_0;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.resources.ResourceKey;

/*
 * Renamed from com.xiaohe66.mc.meteor.lotus.bD
 */
public class bd_0
implements ba_0 {
    public final ba_0 a;
    public final ba_0 b;
    public final int c;
    public final int d;
    public int e = -1;
    public Set<ResourceKey<Enchantment>> f;

    public bd_0(ba_0 ba_02, ba_0 ba_03) {
        this.a = ba_02;
        this.b = ba_03;
        this.c = Math.max(ba_02.a(), ba_03.a()) + 1;
        this.d = ba_02.b() + ba_03.b();
    }

    @Override
    public int a() {
        return this.c;
    }

    @Override
    public int b() {
        return this.d;
    }

    @Override
    public int c() {
        if (this.e < 0) {
            this.e = this.a.a() + this.a.c() + this.b.a() + this.b.c() + this.b.b();
        }
        return this.e;
    }

    public ba_0 d() {
        return this.a;
    }

    public ba_0 e() {
        return this.b;
    }

    public Set<ResourceKey<Enchantment>> f() {
        if (this.f == null) {
            bb_0 bb_02;
            bd_0 bd_02;
            HashSet<ResourceKey<Enchantment>> hashSet = new HashSet<ResourceKey<Enchantment>>();
            ba_0 ba_02 = this.a;
            if (ba_02 instanceof bd_0) {
                bd_02 = (bd_0)ba_02;
                hashSet.addAll(bd_02.f());
            } else {
                ba_02 = this.a;
                if (ba_02 instanceof bb_0) {
                    bb_02 = (bb_0)ba_02;
                    hashSet.add(bb_02.d());
                }
            }
            ba_02 = this.b;
            if (ba_02 instanceof bd_0) {
                bd_02 = (bd_0)ba_02;
                hashSet.addAll(bd_02.f());
            } else {
                ba_02 = this.b;
                if (ba_02 instanceof bb_0) {
                    bb_02 = (bb_0)ba_02;
                    hashSet.add(bb_02.d());
                }
            }
            this.f = hashSet;
        }
        return this.f;
    }

    public String g() {
        StringBuilder stringBuilder = new StringBuilder();
        if (this.a instanceof bd_0) {
            stringBuilder.append('(').append(this.a).append('=').append(this.a.a()).append(',').append(this.a.b()).append(',').append(this.a.c()).append(')');
        } else {
            stringBuilder.append(this.a);
        }
        stringBuilder.append('+');
        if (this.b instanceof bd_0) {
            stringBuilder.append('(').append(this.b).append('=').append(this.b.a()).append(',').append(this.b.b()).append(',').append(this.b.c()).append(')');
        } else {
            stringBuilder.append(this.b).append('(').append(this.b.b()).append(')');
        }
        return stringBuilder.toString();
    }
}

