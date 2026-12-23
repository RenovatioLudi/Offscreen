package gtnhqol.offscreen.mixin;

import com.mojang.blaze3d.platform.FramerateLimitTracker;
import gtnhqol.offscreen.host.Windows;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The windows are drawn from the game's loop, which runs at 10 frames a second while the game's window is minimized.
 * 1.7.10 does not slow down, so it must not while another window is showing.
 */
@Mixin(FramerateLimitTracker.class)
public abstract class FramerateLimitTrackerMixin {

    @Inject(method = "getThrottleReason", at = @At("RETURN"), cancellable = true)
    private void offscreen$keepDrawing(CallbackInfoReturnable<FramerateLimitTracker.FramerateThrottleReason> cir) {
        if (cir.getReturnValue() == FramerateLimitTracker.FramerateThrottleReason.WINDOW_ICONIFIED
                && Windows.anyShown()) {
            // The menu limit of 60: nothing of the game's window is shown, so vsync cannot hold the loop back.
            cir.setReturnValue(FramerateLimitTracker.FramerateThrottleReason.OUT_OF_LEVEL_MENU);
        }
    }
}
