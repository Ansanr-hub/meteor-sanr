/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

/*
 * Renamed from com.xiaohe66.mc.meteor.lotus.b
 */
public final class b_0 {
    public static String a(String string, int n2) {
        char[] cArray = string.toCharArray();
        int n3 = 0;
        while (n3 < cArray.length) {
            int n4 = n3++;
            cArray[n4] = (char)(cArray[n4] ^ n2);
        }
        return new String(cArray);
    }
}

