/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;

public class e {
    public final BlockPos a;
    public final BlockPos b;

    public e(BlockPos class_23382, BlockPos class_23383) {
        if (class_23382.compareTo((Vec3i)class_23383) > 0) {
            this.a = class_23383;
            this.b = class_23382;
        } else {
            this.a = class_23382;
            this.b = class_23383;
        }
    }

    public BlockPos a() {
        return this.a;
    }

    public BlockPos b() {
        return this.b;
    }

    public boolean equals(Object object) {
        if (this == object) {
            return true;
        }
        if (object == null || this.getClass() != object.getClass()) {
            return false;
        }
        e e2 = (e)object;
        return Objects.equals(this.a, e2.a) && Objects.equals(this.b, e2.b);
    }

    public int hashCode() {
        return Objects.hash(this.a, this.b);
    }
}

