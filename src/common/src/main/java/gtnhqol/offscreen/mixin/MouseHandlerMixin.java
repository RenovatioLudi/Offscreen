package gtnhqol.offscreen.mixin;

import gtnhqol.offscreen.host.HostScope;
//#if 26.4
import net.minecraft.client.InputType;
//#endif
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

    //#if 26.4
    /**
     * Keyboard input hides the pointer, everywhere at once. Done for a window, the main window's handler would not know
     * and its menus would be left without a pointer.
     */
    @Inject(method = "onInputTypeChanged", at = @At("HEAD"), cancellable = true)
    private void offscreen$pointer(InputType type, CallbackInfo ci) {
        if (HostScope.active()) ci.cancel();
    }
    //#endif
}
