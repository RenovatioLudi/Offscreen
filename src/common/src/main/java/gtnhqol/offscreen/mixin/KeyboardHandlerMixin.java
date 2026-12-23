package gtnhqol.offscreen.mixin;

import gtnhqol.offscreen.host.Game;
import gtnhqol.offscreen.host.HostScope;
import gtnhqol.offscreen.host.Windows;
import net.minecraft.client.KeyboardHandler;
//#if >=26.1.2
import net.minecraft.client.input.KeyEvent;
//#endif
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The move key in the main window: the screen moves to a window of its own and never sees the key. */
@Mixin(KeyboardHandler.class)
public abstract class KeyboardHandlerMixin {

    /** The character the move key types, which follows the key event, must not reach the screen either. */
    @Unique
    private boolean offscreen$swallowCharacter;

    @Inject(method = "keyPress", at = @At("HEAD"), cancellable = true)
    //#if <=1.21.1
    private void offscreen$moveKey(long window, int key, int scancode, int action, int mods, CallbackInfo ci) {
        if (window != Game.currentHandle() || action != 1 || HostScope.active()) return;
        offscreen$swallowCharacter = Windows.moveKeyPressed(key, scancode, mods);
        if (offscreen$swallowCharacter) ci.cancel();
    }
    //#elif <=26.2
    private void offscreen$moveKey(long window, int action, KeyEvent event, CallbackInfo ci) {
        if (window != Game.currentHandle() || action != 1 || HostScope.active()) return;
        offscreen$swallowCharacter = Windows.moveKeyPressed(event.key(), event.scancode(), event.modifiers());
        if (offscreen$swallowCharacter) ci.cancel();
    }
    //#else
    private void offscreen$moveKey(long window, int action, KeyEvent event, CallbackInfo ci) {
        if (window != Game.currentHandle() || action != 1 || HostScope.active()) return;
        offscreen$swallowCharacter = Windows.moveKeyPressed(event.key(), event.keycode(), event.modifiers());
        if (offscreen$swallowCharacter) ci.cancel();
    }
    //#endif

    @Inject(method = "charTyped", at = @At("HEAD"), cancellable = true)
    private void offscreen$moveCharacter(CallbackInfo ci) {
        if (offscreen$swallowCharacter && !HostScope.active()) {
            offscreen$swallowCharacter = false;
            ci.cancel();
        }
    }
}
