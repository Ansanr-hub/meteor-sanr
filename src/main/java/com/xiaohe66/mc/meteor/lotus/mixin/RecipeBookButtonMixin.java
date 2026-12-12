/*
 * sanr：物品栏界面 - 隐藏「知识之书」（配方书）按钮
 */
package com.xiaohe66.mc.meteor.lotus.mixin;

import com.xiaohe66.mc.meteor.lotus.HideArmor;
import net.minecraft.client.gui.screens.inventory.AbstractRecipeBookScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * {@code AbstractRecipeBookScreen.initButton()} 只做两件事：
 * 创建绿色配方书 ImageButton 并 addRenderableWidget、把配方书组件 addWidget。
 *
 * <p>开关打开时直接 cancel 这个方法 —— 按钮压根不存在，所以
 * <b>不渲染、点击也不可能有反应</b>，比设 visible=false 更彻底。
 *
 * <p>只对 {@link InventoryScreen} 生效：工作台 / 熔炉等界面的配方书不受影响。
 */
@Mixin(AbstractRecipeBookScreen.class)
public class RecipeBookButtonMixin {

    @Inject(method = "initButton", at = @At("HEAD"), cancellable = true, require = 0)
    private void sanr$noRecipeBookButton(CallbackInfo ci) {
        HideArmor h = HideArmor.INSTANCE;
        if (h != null && h.isActive() && h.invHideRecipeBook.get()
            && ((Object) this) instanceof InventoryScreen) {
            ci.cancel();
        }
    }
}
