package gtnhqol.offscreen.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import gtnhqol.offscreen.host.Windows;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** No pause on lost focus while a window is open: the player is using it. */
@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {

    @WrapOperation(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;isWindowActive()Z"))
    private boolean offscreen$active(Minecraft minecraft, Operation<Boolean> original) {
        return original.call(minecraft) || Windows.anyOpen();
    }
}
