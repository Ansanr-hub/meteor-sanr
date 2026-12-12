/*
 * sanr：无动画开箱用的界面屏蔽
 */
package com.xiaohe66.mc.meteor.lotus.mixin;

import com.xiaohe66.mc.meteor.lotus.AutoRefillFirework;
import com.xiaohe66.mc.meteor.lotus.AutoRefillTotem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 「无动画开箱」的核心：拦住新界面的创建。
 *
 * <p><b>注入点选的是 {@code Gui.setScreen(Screen)} 而不是
 * {@code Minecraft.setScreenAndShow(Screen)}</b> ——
 * 实测日志证明「服务端要求打开容器」这条路径**不走 setScreenAndShow**
 * （开箱时它的调用计数不变），真正的出口是 {@code Gui.setScreen}。
 * 在这里取消掉，
 * 容器菜单（{@code player.containerMenu}）**照样建立**，
 * 但屏幕上什么都不显示 —— 于是可以后台搬东西，玩家看不到任何界面。
 *
 * <p>只在<b>同时</b>满足下面两个条件时才拦：
 * <ol>
 *   <li>模块此刻真的处于「等潜影盒打开」的状态
 *       （{@link AutoRefillFirework#SUPPRESSING}，由模块每刻维护）</li>
 *   <li>开箱请求发出的时间窗还没过期
 *       （{@link AutoRefillFirework#SUPPRESS_UNTIL}）</li>
 * </ol>
 *
 * <p><b>两个条件缺一不可。</b> 只靠时间窗会出事：窗口一旦被武装，
 * 这期间玩家自己按 E / 右键想开的界面也会被一起拦掉，
 * 表现就是「打开背包/GUI 又自动关掉」。
 * 加上 {@code SUPPRESSING} 之后，模块一离开「等箱子」状态，
 * 屏蔽立刻失效，不可能再误伤玩家。
 */
@Mixin(value = {Gui.class}, remap = false)
public abstract class SuppressScreenMixin {

    @Inject(method = {"setScreen"}, at = {@At(value = "HEAD")}, cancellable = true)
    private void lotus$suppressScreen(Screen screen, CallbackInfo ci) {
        // 诊断计数写在【模块】里 —— mixin 自己不能声明 public static 字段，
        // 否则会 "contains non-private static field" 直接启动崩溃。
        try {
            AutoRefillFirework.MIXIN_CALLS++;
            AutoRefillFirework.MIXIN_LAST =
                (screen == null) ? "null" : screen.getClass().getSimpleName();
        }
        catch (Throwable ignored) {
        }

        // ---- 关闭界面：默认放行，但有一个例外 ----
        if (screen == null) {
            // 例外：这一发 null 是我们自己「关潜影盒」引发的。
            // LocalPlayer.clientSideCloseContainer() 里有一句无条件的
            //   Minecraft.gui.setScreen(null);
            // 所以关箱会顺手把玩家自己开着的 Meteor GUI / 背包一起清掉
            //（用户报的「补的时候会关闭 GUI」）。
            // SUPPRESS_CLOSE_SCREEN 只在 player.closeContainer() 这一次同步调用
            // 前后为 true，所以只会拦到我们自己引发的那一发，不会误伤玩家关界面。
            if (AutoRefillFirework.SUPPRESS_CLOSE_SCREEN) {
                AutoRefillFirework.MIXIN_BLOCKED++;
                AutoRefillFirework.MIXIN_LAST_BLOCKED = "null(关箱引发，已保留玩家界面)";
                ci.cancel();
            }
            return;
        }

        // 条件①：**两个模块任意一个**真的在「等潜影盒打开」。
        // 两边各有一份自己的标志 —— 不能共用一份！共用过，结果
        // 图腾刚置位、烟花模块在 IDLE 的 onTick 里立刻把它清掉 → 屏蔽失效 → 界面闪一下。
        boolean want = AutoRefillFirework.SUPPRESSING
                    || AutoRefillTotem.TOTEM_SUPPRESSING;
        if (!want) return;

        // 条件②：时间窗还没过期。窗口只覆盖「请求发出 → 服务端回应」这段，
        // 用来兜住「状态机还没来得及响应」的那几毫秒。
        long until = Math.max(AutoRefillFirework.SUPPRESS_UNTIL,
                              AutoRefillTotem.TOTEM_SUPPRESS_UNTIL);
        if (System.currentTimeMillis() > until) return;

        AutoRefillFirework.MIXIN_BLOCKED++;
        try {
            AutoRefillFirework.MIXIN_LAST_BLOCKED = screen.getClass().getSimpleName();
        }
        catch (Throwable ignored) {
        }
        ci.cancel();
    }
}
