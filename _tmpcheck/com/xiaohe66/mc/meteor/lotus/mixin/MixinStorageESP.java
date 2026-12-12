/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus.mixin;

import com.xiaohe66.mc.meteor.lotus.j_0;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.renderer.Renderer3D;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.systems.modules.render.StorageESP;
import meteordevelopment.meteorclient.utils.render.color.Color;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value={StorageESP.class}, remap=false)
public abstract class MixinStorageESP {
    @Shadow
    @Final
    public Setting<Boolean> tracers;
    @Unique
    public BlockEntity blockEntity;

    @Redirect(method={"onRender"}, at=@At(value="INVOKE", target="Lmeteordevelopment/meteorclient/renderer/Renderer3D;line(DDDDDDLmeteordevelopment/meteorclient/utils/render/color/Color;)V"))
    private void injectInvokeLine(Renderer3D renderer3D, double d2, double d3, double d4, double d5, double d6, double d7, Color color) {
        if (((Boolean)this.tracers.get()).booleanValue() && this.blockEntity != null) {
            j_0 j_02 = new j_0(this.blockEntity);
            MeteorClient.EVENT_BUS.post((Object)j_02);
            if (j_02.f()) {
                return;
            }
        }
        renderer3D.line(d2, d3, d4, d5, d6, d7, color, color);
    }

    @Inject(method={"getBlockEntityColor"}, at={@At(value="HEAD")})
    private void injectGetBlockEntityColor(BlockEntity class_25862, CallbackInfo callbackInfo) {
        this.blockEntity = class_25862;
    }
}

