/*
 * Decompiled with CFR 0.152.
 */
package com.xiaohe66.mc.meteor.lotus.mixin;

import com.xiaohe66.mc.meteor.lotus.k_0;
import java.util.List;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.systems.modules.world.StashFinder;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value={StashFinder.class}, remap=false)
public class MixinStashFinder {
    @Shadow
    @Final
    public Setting<List<BlockEntityType<?>>> storageBlocks;
    @Unique
    public BlockEntity blockEntity;

    @Redirect(method={"onChunkData"}, at=@At(value="INVOKE", target="Ljava/util/List;contains(Ljava/lang/Object;)Z"))
    private boolean isStorage(List<?> list, Object object) {
        boolean bl2 = ((List)this.storageBlocks.get()).contains(object);
        if (bl2) {
            k_0 k_02 = k_0.a(this.blockEntity);
            MeteorClient.EVENT_BUS.post((Object)k_02);
            if (k_02.f()) {
                bl2 = false;
            }
        }
        return bl2;
    }

    @ModifyVariable(method={"onChunkData"}, at=@At(value="INVOKE", target="Ljava/util/List;contains(Ljava/lang/Object;)Z", shift=At.Shift.BEFORE))
    private BlockEntity captureBlockEntity(BlockEntity class_25862) {
        this.blockEntity = class_25862;
        return class_25862;
    }
}

