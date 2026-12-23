package gtnhqol.offscreen.mixin;

import gtnhqol.offscreen.host.Windows;
import net.minecraft.client.gui.BundleMouseActions;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Picking an item in a bundle tells the server a slot number and no container, so the server applies it to the
 * container that is open.
 */
@Mixin(BundleMouseActions.class)
public abstract class BundleMouseActionsMixin {

    @Inject(method = "toggleSelectedBundleItem", at = @At("HEAD"), cancellable = true)
    private void offscreen$select(ItemStack bundle, int slot, int selected, CallbackInfo ci) {
        if (Windows.closedScreenActing()) {
            ci.cancel();
        } else if (selected >= 0) {
            // In the player's own inventory this closes the container a window shows, as a click would.
            Windows.usingInventory(0);
        }
    }
}
