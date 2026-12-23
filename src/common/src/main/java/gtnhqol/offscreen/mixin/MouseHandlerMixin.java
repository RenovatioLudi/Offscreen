package gtnhqol.offscreen.mixin;

import gtnhqol.offscreen.host.HostScope;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A hosted screen opening or closing must not grab or free the pointer of the main window. */
@Mixin(MouseHandler.class)
public abstract class MouseHandlerMixin {

    @Inject(method = {"grabMouse", "releaseMouse"}, at = @At("HEAD"), cancellable = true)
    private void offscreen$leaveMouse(CallbackInfo ci) {
        if (HostScope.active()) ci.cancel();
    }
}
