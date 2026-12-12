/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus.mixin;

import com.xiaohe66.mc.meteor.lotus.q;
import java.util.function.Consumer;
import meteordevelopment.meteorclient.MeteorClient;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.core.component.DataComponentGetter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value={ItemContainerContents.class})
public abstract class ContainerComponentMixin {
    @Inject(method={"addToTooltip"}, at={@At(value="HEAD")}, cancellable=true)
    private void onAppendTooltip(Item.TooltipContext class_96352, Consumer<Component> consumer, TooltipFlag class_18362, DataComponentGetter class_94732, CallbackInfo callbackInfo) {
        q q2 = q.a();
        MeteorClient.EVENT_BUS.post((Object)q2);
        if (q2.g()) {
            callbackInfo.cancel();
        }
    }
}

