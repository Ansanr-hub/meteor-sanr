/*
 * sanr：拿 SoundEngine.channelAccess
 */
package com.xiaohe66.mc.meteor.lotus.mixin;

import net.minecraft.client.sounds.ChannelAccess;
import net.minecraft.client.sounds.SoundEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(SoundEngine.class)
public interface SoundEngineAccessor {

    @Accessor("channelAccess")
    ChannelAccess sanr$channelAccess();
}
