/*
 * sanr：暴露 RenderType.create（包私有静态工厂）
 */
package com.xiaohe66.mc.meteor.lotus.mixin;

import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(RenderType.class)
public interface RenderTypeAccessor {

    /** RenderType.create(String, RenderSetup) 是包私有，这里开个口子给 HandOverlay 用 */
    @Invoker("create")
    static RenderType sanr$create(java.lang.String name, RenderSetup setup) {
        throw new AssertionError();
    }
}
