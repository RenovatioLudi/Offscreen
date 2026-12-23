package gtnhqol.offscreen.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(targets = "com.mojang.renderpearl.backend.opengl.GlDevice")
public interface GlDeviceAccessor {

    @Invoker("makeCurrent")
    void offscreen$makeCurrent(long window);
}
