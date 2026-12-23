package gtnhqol.offscreen.mixin;

import gtnhqol.offscreen.host.Windows;
import net.minecraft.client.gui.screens.inventory.AnvilScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Laying an anvil screen out again sends the name in its field, and the packet names no container: from a window whose
 * anvil is closed it would rename what is in another one.
 */
@Mixin(AnvilScreen.class)
public abstract class AnvilScreenMixin {

    @Inject(method = "onNameChanged", at = @At("HEAD"), cancellable = true)
    private void offscreen$closed(String name, CallbackInfo ci) {
        if (Windows.closedScreenActing()) ci.cancel();
    }
}
