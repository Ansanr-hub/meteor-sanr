package com.xiaohe66.mc.meteor.lotus.mixin;

import com.xiaohe66.mc.meteor.lotus.HideArmor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 隐藏 Xaero 小地图上的坐标显示。
 *
 * <p>Xaero 26.x 的坐标走 {@code InfoDisplay} 体系：
 * {@code xaero.hud.minimap.info.BuiltInInfoDisplays.COORDINATES} /
 * {@code OVERWORLD_COORDINATES} / {@code CHUNK_COORDINATES}，
 * 这些对象<b>没有公开 setter</b>（配置数据是不可变的 ConfigData），
 * 所以只能拦「取值」这一步：{@code getState()} 返回 false 就等于没开。
 *
 * <p>★ 用 {@code targets = "..."} 字符串指定目标，<b>不产生编译期依赖</b> ——
 * 没装 Xaero 时这个 mixin 只是注入失败（配置里 required=false / defaultRequire=0）。
 */
@Mixin(targets = "xaero.hud.minimap.info.InfoDisplay")
public class XaeroCoordsMixin {

    /** 直接读模块设置 —— 模块没启用时也能生效（不止 TickEvent 同步那条路） */
    @Unique
    private static boolean sanr$enabled() {
        return HideArmor.HIDE_XAERO_COORDS;
    }

    /** 这个 InfoDisplay 是不是「坐标」类（第一次调用时算一次） */
    @Unique
    private boolean sanr$isCoords;
    @Unique
    private boolean sanr$idChecked;

    @Inject(method = "getState", at = @At("RETURN"), cancellable = true, require = 0)
    private void sanr$hideCoordsState(CallbackInfoReturnable<Object> cir) {
        if (!sanr$enabled()) return;

        if (!this.sanr$idChecked) {
            this.sanr$idChecked = true;
            try {
                Object id = this.getClass().getMethod("getId").invoke(this);
                String s = String.valueOf(id).toLowerCase();
                this.sanr$isCoords = s.contains("coordinate");
            }
            catch (Throwable ignored) {
                this.sanr$isCoords = false;
            }
        }

        if (this.sanr$isCoords) {
            cir.setReturnValue(Boolean.FALSE);
        }
    }

    @Inject(method = "getEffectiveState", at = @At("RETURN"), cancellable = true, require = 0)
    private void sanr$hideCoordsEffective(CallbackInfoReturnable<Object> cir) {
        if (!sanr$enabled()) return;

        if (!this.sanr$idChecked) {
            this.sanr$idChecked = true;
            try {
                Object id = this.getClass().getMethod("getId").invoke(this);
                String s = String.valueOf(id).toLowerCase();
                this.sanr$isCoords = s.contains("coordinate");
            }
            catch (Throwable ignored) {
                this.sanr$isCoords = false;
            }
        }

        if (this.sanr$isCoords) {
            cir.setReturnValue(Boolean.FALSE);
        }
    }

    @Unique
    private static boolean sanr$isCoords(Object o) {
        try {
            Object id = o.getClass().getMethod("getId").invoke(o);
            return String.valueOf(id).toLowerCase().contains("coordinate");
        }
        catch (Throwable ignored) {
            return false;
        }
    }

    /** 渲染真正遍历的是这两个流 —— 直接把坐标项过滤掉 */
    @Inject(method = "getStream", at = @At("RETURN"), cancellable = true, require = 0)
    private void sanr$filterStream(CallbackInfoReturnable<java.util.stream.Stream<?>> cir) {
        if (!sanr$enabled()) return;
        java.util.stream.Stream<?> st = cir.getReturnValue();
        if (st == null) return;
        cir.setReturnValue(st.filter(o -> !sanr$isCoords(o)));
    }

    @Inject(method = "getOrderedStream", at = @At("RETURN"), cancellable = true, require = 0)
    private void sanr$filterOrdered(CallbackInfoReturnable<java.util.stream.Stream<?>> cir) {
        if (!sanr$enabled()) return;
        java.util.stream.Stream<?> st = cir.getReturnValue();
        if (st == null) return;
        cir.setReturnValue(st.filter(o -> !sanr$isCoords(o)));
    }
}
