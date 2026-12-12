/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus;

import java.io.IOException;
import java.io.Writer;
import java.util.Objects;

public class c {
    public int a;
    public int b;
    public int c;

    public c(int n2, int n3, int n4) {
        this.a = n2;
        this.b = n3;
        this.c = n4;
    }

    public void a(Writer writer) throws IOException {
        writer.write(this.a + "," + this.b + "," + this.c + "\n");
    }

    public boolean equals(Object object) {
        if (this == object) {
            return true;
        }
        if (!(object instanceof c)) {
            return false;
        }
        c c2 = (c)object;
        return this.a == c2.a && this.b == c2.b && this.c == c2.c;
    }

    public int hashCode() {
        return Objects.hash(this.a, this.b, this.c);
    }
}

