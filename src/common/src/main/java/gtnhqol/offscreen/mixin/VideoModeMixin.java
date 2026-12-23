package gtnhqol.offscreen.mixin;

import com.mojang.blaze3d.platform.Window;
import gtnhqol.offscreen.host.HostScope;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Video Settings closing in a window would apply the fullscreen resolution to that window. */
@Mixin(Window.class)
public abstract class VideoModeMixin {

    @Inject(method = "changeFullscreenVideoMode", at = @At("HEAD"), cancellable = true)
    private void offscreen$later(CallbackInfo ci) {
        if (HostScope.active()) {
            HostScope.requestVideoMode();
            ci.cancel();
        }
    }
}
