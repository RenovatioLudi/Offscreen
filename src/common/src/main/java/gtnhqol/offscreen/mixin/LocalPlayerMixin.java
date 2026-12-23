package gtnhqol.offscreen.mixin;

import gtnhqol.offscreen.host.Windows;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LocalPlayer.class)
public abstract class LocalPlayerMixin {

    /** Closing a window whose container is long gone must not close the one the player has open now. */
    @Inject(method = "closeContainer", at = @At("HEAD"), cancellable = true)
    private void offscreen$closeStale(CallbackInfo ci) {
        if (Windows.closedStaleContainer((LocalPlayer) (Object) this)) ci.cancel();
    }
}
