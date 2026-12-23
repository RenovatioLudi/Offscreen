package gtnhqol.offscreen.mixin;

import gtnhqol.offscreen.host.Game;
import gtnhqol.offscreen.host.Windows;
import net.minecraft.client.KeyboardHandler;
//#if >=26.1.2
import net.minecraft.client.input.KeyEvent;
//#endif
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The move key in the main window: the screen moves to a window of its own and never sees the key. */
@Mixin(KeyboardHandler.class)
public abstract class KeyboardHandlerMixin {

    @Inject(method = "keyPress", at = @At("HEAD"), cancellable = true)
    //#if <=1.21.1
    private void offscreen$moveKey(long window, int key, int scancode, int action, int mods, CallbackInfo ci) {
        if (window == Game.currentHandle() && action == 1 && Windows.moveKeyPressed(key, scancode, mods)) ci.cancel();
    }
    //#elif <=26.2
    private void offscreen$moveKey(long window, int action, KeyEvent event, CallbackInfo ci) {
        if (window == Game.currentHandle() && action == 1
                && Windows.moveKeyPressed(event.key(), event.scancode(), event.modifiers())) {
            ci.cancel();
        }
    }
    //#else
    private void offscreen$moveKey(long window, int action, KeyEvent event, CallbackInfo ci) {
        if (window == Game.currentHandle() && action == 1
                && Windows.moveKeyPressed(event.key(), event.keycode(), event.modifiers())) {
            ci.cancel();
        }
    }
    //#endif
}
