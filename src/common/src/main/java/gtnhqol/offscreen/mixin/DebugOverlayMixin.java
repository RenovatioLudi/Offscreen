package gtnhqol.offscreen.mixin;

import gtnhqol.offscreen.host.HostScope;
//#if 26.1.2
import net.minecraft.client.gui.Gui;
//#else
import net.minecraft.client.gui.Hud;
//#endif
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The debug overlay stays in the main window. */
//#if 26.1.2
@Mixin(Gui.class)
//#else
@Mixin(Hud.class)
//#endif
public abstract class DebugOverlayMixin {

    @Inject(method = "extractDebugOverlay", at = @At("HEAD"), cancellable = true)
    private void offscreen$mainOnly(CallbackInfo ci) {
        if (HostScope.active()) ci.cancel();
    }
}
