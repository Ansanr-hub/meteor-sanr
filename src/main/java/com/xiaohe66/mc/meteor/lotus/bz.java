/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import com.xiaohe66.mc.meteor.lotus.b_0;
import java.util.Comparator;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class bz
implements Comparator<String> {
    private static final Pattern b = Pattern.compile(b_0.a("\rz\u000e6y{\rz\u000e6y{", 82));
    public static final bz a = new bz();

    private bz() {
    }

    @Override
    public int compare(String string, String string2) {
        int n2;
        Matcher matcher = b.matcher(string);
        String string3 = string;
        int n3 = 0;
        int n4 = 0;
        if (matcher.find()) {
            string3 = string.substring(0, matcher.start());
            n3 = Integer.parseInt(matcher.group(1));
            n4 = Integer.parseInt(matcher.group(2));
        }
        Matcher matcher2 = b.matcher(string2);
        String string4 = string2;
        int n5 = 0;
        int n6 = 0;
        if (matcher2.find()) {
            string4 = string2.substring(0, matcher2.start());
            n5 = Integer.parseInt(matcher2.group(1));
            n6 = Integer.parseInt(matcher2.group(2));
        }
        if ((n2 = string3.compareTo(string4)) == 0 && (n2 = Integer.compare(n3, n5)) == 0) {
            n2 = Integer.compare(n4, n6);
        }
        return n2;
    }
}

