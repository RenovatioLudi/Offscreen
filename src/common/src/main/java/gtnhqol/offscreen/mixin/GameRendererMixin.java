package gtnhqol.offscreen.mixin;

import gtnhqol.offscreen.host.Windows;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** No pause on lost focus while a window is open: the player is using it. */
@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {

    @Redirect(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;isWindowActive()Z"))
    private boolean offscreen$active(Minecraft minecraft) {
        return minecraft.isWindowActive() || Windows.anyOpen();
    }
}
