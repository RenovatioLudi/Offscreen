package gtnhqol.offscreen.mixin;

import com.mojang.blaze3d.platform.TextInputManager;
import gtnhqol.offscreen.host.HostScope;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The game keeps one text input state, for the main window; a hosted window takes text from the start. */
@Mixin(TextInputManager.class)
public abstract class TextInputMixin {

    //#if <=26.2
    @Inject(method = {"startTextInput", "stopTextInput"}, at = @At("HEAD"), cancellable = true)
    //#else
    @Inject(method = {"startTextInput", "stopTextInput*"}, at = @At("HEAD"), cancellable = true)
    //#endif
    private void offscreen$mainOnly(CallbackInfo ci) {
        if (HostScope.active()) ci.cancel();
    }
}
