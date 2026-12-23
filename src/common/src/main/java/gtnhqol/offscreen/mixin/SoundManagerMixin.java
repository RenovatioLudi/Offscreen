package gtnhqol.offscreen.mixin;

import gtnhqol.offscreen.host.HostScope;
import net.minecraft.client.sounds.SoundManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A screen closing in a window must not restart the sounds of a game paused in its own window. */
@Mixin(SoundManager.class)
public abstract class SoundManagerMixin {

    @Inject(method = "resume", at = @At("HEAD"), cancellable = true)
    private void offscreen$mainOnly(CallbackInfo ci) {
        if (HostScope.active()) ci.cancel();
    }
}
