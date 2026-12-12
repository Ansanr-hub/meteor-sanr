/*
 * sanr：物品栏界面 - 让配方书（知识之书）组件本身不可见
 *
 * <p>只 cancel {@code AbstractRecipeBookScreen.initButton()} 不够：
 * {@code init()} 里在它之前还会执行
 * {@code recipeBookComponent.init(w, h, mc, narrow)}（按玩家的配方书数据把 visible 设成 true）
 * 和 {@code updateScreenPosition(w, h)}（按「有配方书」把界面整体偏移）。
 * 结果就是：按钮没了，但配方书面板还开着、界面还是偏的 —— 看着像「没完全隐藏」。
 *
 * <p>这里直接让 {@code isVisible()} 在物品栏界面返回 false：
 * 面板不画、布局按没有配方书算、B 键也打不开。
 * 工作台 / 熔炉的配方书不受影响（它们的 screen 不是 InventoryScreen）。
 */
package com.xiaohe66.mc.meteor.lotus.mixin;

import com.xiaohe66.mc.meteor.lotus.HideArmor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(RecipeBookComponent.class)
public class RecipeBookVisibleMixin {

    @Inject(method = "isVisible", at = @At("HEAD"), cancellable = true, require = 0)
    private void sanr$hideInInventory(CallbackInfoReturnable<Boolean> cir) {
        HideArmor h = HideArmor.INSTANCE;
        if (h == null || !h.isActive() || !h.invHideRecipeBook.get()) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.gui != null && mc.gui.screen() instanceof InventoryScreen) {
            cir.setReturnValue(false);
        }
    }
}
