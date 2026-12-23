package gtnhqol.offscreen.mixin;

import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.platform.cursor.CursorType;
import gtnhqol.offscreen.host.Game;
import gtnhqol.offscreen.host.Windows;
import org.lwjgl.sdl.SDLMouse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** SDL has one cursor for all windows, so only the window under the pointer chooses its shape. */
@Mixin(Window.class)
public abstract class CursorMixin {

    @Inject(method = "selectCursor", at = @At("HEAD"), cancellable = true)
    private void offscreen$pointed(CursorType cursor, CallbackInfo ci) {
        if (Windows.anyOpen() && SDLMouse.SDL_GetMouseFocus() != Game.currentHandle()) ci.cancel();
    }
}
