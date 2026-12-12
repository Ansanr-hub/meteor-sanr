/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import com.xiaohe66.mc.meteor.lotus.aw_0;
import com.xiaohe66.mc.meteor.lotus.d;
import java.util.Comparator;
import java.util.List;

/**
 * 26.2 移植：由 CFR 的「伪枚举基类 + 常量子类」还原成真正的 enum。
 * 原本 au_0 / av_0 分别是常量 a / b 的常量体，这里内联回来。
 */
public enum at_0 {
    a {
        public void a(List<aw_0> list) {
        list.sort((aw_02, aw_03) -> Double.compare(aw_03.b(), aw_02.b()));
    }
    },
    b {
        public void a(List<aw_0> list) {
        list.sort(Comparator.comparingDouble(d::b));
    }
    };

    public abstract void a(List<aw_0> var1);
}
