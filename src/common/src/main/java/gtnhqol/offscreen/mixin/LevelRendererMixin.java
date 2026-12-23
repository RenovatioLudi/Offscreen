package gtnhqol.offscreen.mixin;

import gtnhqol.offscreen.host.HostScope;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Graphics settings changed in a window would size the world's buffers to that window. */
@Mixin(LevelRenderer.class)
public abstract class LevelRendererMixin {

    @Inject(method = "allChanged", at = @At("HEAD"), cancellable = true)
    private void offscreen$later(CallbackInfo ci) {
        if (HostScope.active()) {
            LevelRenderer renderer = (LevelRenderer) (Object) this;
            HostScope.later(renderer::allChanged);
            ci.cancel();
        }
    }
}
