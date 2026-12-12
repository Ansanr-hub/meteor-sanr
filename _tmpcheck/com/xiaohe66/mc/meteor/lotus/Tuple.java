/*
 * 26.2 移植补丁：Minecraft 26.2 已移除 net.minecraft.util.Tuple，
 * 此处提供等价本地实现（getA/getB/setA/setB 语义与原版一致）。
 */
package com.xiaohe66.mc.meteor.lotus;

public class Tuple<A, B> {
    public A a;
    public B b;

    public Tuple(A a, B b) {
        this.a = a;
        this.b = b;
    }

    public A getA() {
        return this.a;
    }

    public void setA(A a) {
        this.a = a;
    }

    public B getB() {
        return this.b;
    }

    public void setB(B b) {
        this.b = b;
    }

    @Override
    public String toString() {
        return "Tuple[" + this.a + ", " + this.b + "]";
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Tuple)) {
            return false;
        }
        Tuple<?, ?> other = (Tuple<?, ?>) o;
        return java.util.Objects.equals(this.a, other.a)
                && java.util.Objects.equals(this.b, other.b);
    }

    @Override
    public int hashCode() {
        return java.util.Objects.hash(this.a, this.b);
    }
}
