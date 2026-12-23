package gtnhqol.offscreen.mixin;

import com.mojang.blaze3d.platform.SDLEventHandler;
import gtnhqol.offscreen.host.SdlWindow;
import org.lwjgl.sdl.SDLEvents;
import org.lwjgl.sdl.SDL_Event;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** SDL has one event queue for all windows; the events of the hosted ones are taken out here. */
@Mixin(SDLEventHandler.class)
public abstract class SdlEventMixin {

    @Redirect(method = "pollEvents", at = @At(value = "INVOKE",
            target = "Lorg/lwjgl/sdl/SDLEvents;SDL_PollEvent(Lorg/lwjgl/sdl/SDL_Event;)Z"))
    private boolean offscreen$pollEvent(SDL_Event event) {
        boolean more;
        do {
            more = SDLEvents.SDL_PollEvent(event);
        } while (more && SdlWindow.capture(event));
        return more;
    }
}
