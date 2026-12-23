package gtnhqol.offscreen.mixin;

import com.mojang.blaze3d.platform.Window;
import gtnhqol.offscreen.host.HostScope;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Video and mouse settings used in a window are about the game's window, not the one they are shown in. */
@Mixin(Window.class)
public abstract class VideoModeMixin {

    @Inject(method = "changeFullscreenVideoMode", at = @At("HEAD"), cancellable = true)
    private void offscreen$videoModeLater(CallbackInfo ci) {
        if (HostScope.active()) {
            Window window = (Window) (Object) this;
            HostScope.later(window::changeFullscreenVideoMode);
            ci.cancel();
        }
    }

    //#if >=26.3
    @Inject(method = "setExclusiveFullscreen", at = @At("HEAD"), cancellable = true)
    private void offscreen$exclusiveLater(boolean value, CallbackInfo ci) {
        if (HostScope.active()) {
            Window window = (Window) (Object) this;
            HostScope.later(() -> window.setExclusiveFullscreen(value));
            ci.cancel();
        }
    }
    //#else
    @Inject(method = "updateRawMouseInput", at = @At("HEAD"), cancellable = true)
    private void offscreen$rawMouseLater(boolean value, CallbackInfo ci) {
        if (HostScope.active()) {
            Window window = (Window) (Object) this;
            HostScope.later(() -> window.updateRawMouseInput(value));
            ci.cancel();
        }
    }
    //#endif
}
