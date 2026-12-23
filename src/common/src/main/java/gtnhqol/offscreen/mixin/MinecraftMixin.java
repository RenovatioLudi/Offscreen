package gtnhqol.offscreen.mixin;

//#if >=26.1.2
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.platform.Window;
//#endif
import gtnhqol.offscreen.host.HostScope;
import gtnhqol.offscreen.host.Windows;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class MinecraftMixin {

    @Inject(method = "runTick", at = @At("TAIL"))
    private void offscreen$frame(CallbackInfo ci) {
        Windows.frame();
    }

    @Inject(method = "tick()V", at = @At("TAIL"))
    private void offscreen$tick(CallbackInfo ci) {
        Windows.tick();
    }

    //#if 1.20.1
    @Inject(method = "clearLevel(Lnet/minecraft/client/gui/screens/Screen;)V", at = @At("HEAD"))
    //#elif 1.21.1
    @Inject(method = "disconnect(Lnet/minecraft/client/gui/screens/Screen;Z)V", at = @At("HEAD"))
    //#else
    // Leaving a server calls this one directly.
    @Inject(method = "disconnect(Lnet/minecraft/client/gui/screens/Screen;ZZ)V", at = @At("HEAD"))
    //#endif
    private void offscreen$leaveWorld(CallbackInfo ci) {
        Windows.leaveWorld();
    }

    @Inject(method = "close", at = @At("HEAD"))
    private void offscreen$shutDown(CallbackInfo ci) {
        Windows.shutDown();
    }

    /** The window title belongs to the main window, and a hosted screen would set it on its own. */
    @Inject(method = "updateTitle", at = @At("HEAD"), cancellable = true)
    private void offscreen$keepTitle(CallbackInfo ci) {
        if (HostScope.active()) ci.cancel();
    }

    //#if <=1.21.1
    @Inject(method = "resizeDisplay", at = @At("HEAD"), cancellable = true)
    //#else
    @Inject(method = "resizeGui", at = @At("HEAD"), cancellable = true)
    //#endif
    private void offscreen$resizeLater(CallbackInfo ci) {
        if (HostScope.active()) {
            HostScope.requestMainResize();
            ci.cancel();
        }
    }

    //#if >=26.1.2
    /** No pause on lost focus while a window is open: the player is using it. */
    @WrapOperation(method = "pauseIfInactive",
            at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/platform/Window;isFocused()Z"))
    private boolean offscreen$focused(Window window, Operation<Boolean> original) {
        return original.call(window) || Windows.anyOpen();
    }
    //#endif
}
