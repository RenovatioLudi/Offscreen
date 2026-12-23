package gtnhqol.offscreen.mixin;

import gtnhqol.offscreen.host.HostScope;
import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A hosted screen opening or closing must not let go of the keys the player is walking with. */
@Mixin(KeyMapping.class)
public abstract class KeyMappingMixin {

    //#if <=1.21.1
    @Inject(method = "releaseAll", at = @At("HEAD"), cancellable = true)
    //#else
    @Inject(method = {"releaseAll", "restoreToggleStatesOnScreenClosed"}, at = @At("HEAD"), cancellable = true)
    //#endif
    private static void offscreen$keepKeys(CallbackInfo ci) {
        if (HostScope.active()) ci.cancel();
    }
}
