/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus.mixin;

import com.xiaohe66.mc.meteor.lotus.c_0;
import com.xiaohe66.mc.meteor.lotus.d_0;
import com.xiaohe66.mc.meteor.lotus.e_0;
import com.xiaohe66.mc.meteor.lotus.f_0;
import com.xiaohe66.mc.meteor.lotus.h_0;
import com.xiaohe66.mc.meteor.lotus.s;
import com.xiaohe66.mc.meteor.lotus.x;
import com.xiaohe66.mc.meteor.lotus.z;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.orbit.ICancellable;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value={AbstractContainerScreen.class})
public abstract class HandledScreenMixin<T extends AbstractContainerMenu>
implements MenuAccess<T> {
    @Shadow
    protected int leftPos;
    @Shadow
    protected int topPos;

    @Inject(method={"extractRenderState"}, at={@At(value="TAIL")})
    private void onRender(GuiGraphicsExtractor gfx, int n2, int n3, float f2, CallbackInfo callbackInfo) {
        AbstractContainerScreen class_4652 = (AbstractContainerScreen)(Object)this;
        Slot class_17352 = null;
        for (Slot class_17353 : class_4652.getMenu().slots) {
            if (n2 < this.leftPos + class_17353.x - 1 || n2 >= this.leftPos + class_17353.x + 17 || n3 < this.topPos + class_17353.y - 1 || n3 >= this.topPos + class_17353.y + 17) continue;
            class_17352 = class_17353;
            break;
        }
        MeteorClient.EVENT_BUS.post((Object)x.a(gfx, class_4652.getFont(), n2, n3, class_17352));
    }

    // ---- 「只显示壁纸」不再劫持原版容器界面（v1.3.20 修复）----
    // 旧实现在这里 cancel 了 extractSlot / extractTooltip / extractCarriedItem，
    // 会把**所有**容器 GUI（背包、箱子、潜影盒、末影箱…）里的物品图标一起藏掉，
    // 表现就是「东西还在、能拖动，但背包和潜影盒全是空格」，快捷栏却正常。
    // 这个开关的语义应该是「自定义背包 HUD 只显示壁纸」——
    // 那部分逻辑在 ItemDisplay.draw() 里（if (hideItems.get()) return;），**保留不动**。
    // 原版容器的物品渲染一律放行，不再受它影响。

    @Inject(method={"isHovering"}, at={@At(value="HEAD")}, cancellable=true)
    private void onIsPointOverSlot(Slot class_17352, double d2, double d3, CallbackInfoReturnable<Boolean> callbackInfoReturnable) {
        z z2 = z.a(class_17352, d2, d3);
        MeteorClient.EVENT_BUS.post((Object)z2);
        if (z2.g()) {
            callbackInfoReturnable.setReturnValue(z2.d());
        }
    }


    @Inject(method={"mouseScrolled"}, at={@At(value="HEAD")}, cancellable=true)
    private void onMouseScrolled(double d2, double d3, double d4, double d5, CallbackInfoReturnable<Boolean> callbackInfoReturnable) {
        f_0 f_02 = f_0.a(d2, d3, d5, this.leftPos, this.topPos);
        MeteorClient.EVENT_BUS.post((ICancellable)f_02);
        if (f_02.isCancelled()) {
            callbackInfoReturnable.setReturnValue(true);
            callbackInfoReturnable.cancel();
        }
    }

    @Inject(method={"mouseClicked"}, at={@At(value="HEAD")}, cancellable=true)
    private void onMouseClicked(MouseButtonEvent class_119092, boolean bl2, CallbackInfoReturnable<Boolean> callbackInfoReturnable) {
        c_0 c_02 = c_0.a(class_119092.x(), class_119092.y(), class_119092.button(), bl2, this.leftPos, this.topPos);
        MeteorClient.EVENT_BUS.post((ICancellable)c_02);
        if (c_02.isCancelled()) {
            callbackInfoReturnable.setReturnValue(true);
            callbackInfoReturnable.cancel();
        }
    }

    @Inject(method={"mouseReleased"}, at={@At(value="HEAD")}, cancellable=true)
    private void onMouseReleased(MouseButtonEvent class_119092, CallbackInfoReturnable<Boolean> callbackInfoReturnable) {
        e_0 e_02 = e_0.a(class_119092.x(), class_119092.y(), class_119092.button(), this.leftPos, this.topPos);
        MeteorClient.EVENT_BUS.post((ICancellable)e_02);
        if (e_02.isCancelled()) {
            callbackInfoReturnable.setReturnValue(true);
            callbackInfoReturnable.cancel();
        }
    }

    @Inject(method={"mouseDragged"}, at={@At(value="HEAD")}, cancellable=true)
    private void onMouseDragged(MouseButtonEvent class_119092, double d2, double d3, CallbackInfoReturnable<Boolean> callbackInfoReturnable) {
        d_0 d_02 = d_0.a(class_119092.x(), class_119092.y(), class_119092.button(), d2, d3, this.leftPos, this.topPos);
        MeteorClient.EVENT_BUS.post((ICancellable)d_02);
        if (d_02.isCancelled()) {
            callbackInfoReturnable.setReturnValue(true);
            callbackInfoReturnable.cancel();
        }
    }

    @Inject(method={"onClose"}, at={@At(value="HEAD")})
    private void onClose(CallbackInfo callbackInfo) {
        MeteorClient.EVENT_BUS.post((Object)h_0.a());
    }

    @Inject(method={"removed"}, at={@At(value="HEAD")})
    private void onRemoved(CallbackInfo callbackInfo) {
        MeteorClient.EVENT_BUS.post((Object)h_0.a());
    }
}

