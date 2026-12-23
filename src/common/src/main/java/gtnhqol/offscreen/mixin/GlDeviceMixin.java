package gtnhqol.offscreen.mixin;

import gtnhqol.offscreen.host.SdlWindow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Remembers the OpenGL device, which tracks the window its one context is current on. */
@Mixin(targets = "com.mojang.renderpearl.backend.opengl.GlDevice")
public abstract class GlDeviceMixin {

    @Inject(method = "makeCurrent", at = @At("HEAD"))
    private void offscreen$remember(long window, CallbackInfo ci) {
        SdlWindow.glDevice((GlDeviceAccessor) (Object) this);
    }
}
