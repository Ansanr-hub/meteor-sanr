package com.xiaohe66.mc.meteor.lotus.mixin;

import com.xiaohe66.mc.meteor.lotus.Sanr;
import com.xiaohe66.mc.meteor.lotus.SanrAboutScreen;
import meteordevelopment.meteorclient.gui.screens.CommitsScreen;
import meteordevelopment.meteorclient.utils.player.TitleScreenCredits;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 标题界面的 addon credit：点「Sanr by Ansanr」时不进 CommitsScreen，
 * 改成打开 {@link SanrAboutScreen}（彩蛋）。
 *
 * <p>为什么这么绕：Meteor 的 credit 点击逻辑写死在
 * {@code TitleScreenCredits.onClicked} 里 —— 只有「addon 声明了 repo + commit」才可点，
 * 点开固定 {@code new CommitsScreen(...)} + {@code gui.setScreen(...)}，没有给 addon 留回调。
 * 所以 Sanr 里 override {@code getRepo()/getCommit()} 让 credit 变成可点，
 * 这里再把那句 {@code setScreen} 拦下来换掉。
 *
 * <p>★ 为什么用 @Redirect 而不是「onClicked 返回后再检查当前屏幕」：
 *   Meteor 换屏是**延迟生效**的，onClicked 刚返回时 {@code gui.screen()} 还是旧屏幕，
 *   上一版就是这么没生效的（点了还是 CommitsScreen）。
 *   直接在调用点截胡，拿到的是**即将打开的那个 Screen 对象**，不依赖任何时序。
 *
 * <p>★ 注册在 {@code sanr-gui.mixins.json}（required=false、defaultRequire=0）：
 *   Meteor 以后改了这句调用，redirect 不上去也只是保持原样（进 CommitsScreen），不会启动崩。
 */
@Mixin(TitleScreenCredits.class)
public abstract class TitleScreenCreditsMixin {

    @Redirect(method = "onClicked",
        at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/Gui;setScreen(Lnet/minecraft/client/gui/screens/Screen;)V"))
    private static void sanr$aboutInsteadOfCommits(Gui gui, Screen screen) {
        if (screen instanceof CommitsScreen cs) {
            try {
                // CommitsScreen.addon 是 private final，读一下（只读）
                var f = CommitsScreen.class.getDeclaredField("addon");
                f.setAccessible(true);
                if (f.get(cs) instanceof Sanr) {
                    System.out.println("[sanr] 点开 credit → 彩蛋窗");
                    gui.setScreen(new SanrAboutScreen());
                    return;
                }
            }
            catch (Throwable t) {
                System.out.println("[sanr] 彩蛋窗失败: " + t);
            }
        }
        gui.setScreen(screen);      // 不是 sanr 的（比如 MeteorAdditions）→ 原样
    }
}
