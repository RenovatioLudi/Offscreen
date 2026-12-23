package gtnhqol.offscreen.mixin;

import gtnhqol.offscreen.host.HostScope;
//#if <=1.21.1
import net.minecraft.client.gui.components.toasts.ToastComponent;
//#else
import net.minecraft.client.gui.components.toasts.ToastManager;
//#endif
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Toasts stay in the main window. */
//#if <=1.21.1
@Mixin(ToastComponent.class)
//#else
@Mixin(ToastManager.class)
//#endif
public abstract class ToastsMixin {

    //#if <=1.21.1
    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    //#else
    @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
    //#endif
    private void offscreen$mainOnly(CallbackInfo ci) {
        if (HostScope.active()) ci.cancel();
    }
}
