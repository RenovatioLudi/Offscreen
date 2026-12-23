package gtnhqol.offscreen.mixin;

import gtnhqol.offscreen.host.Windows;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * What container screens send. A hosted screen whose container is closed sends nothing: its container number comes
 * back after a hundred others, and a recipe is sent with the number of the container that is open now. An inventory
 * screen closes the container a window shows before it acts.
 */
@Mixin(MultiPlayerGameMode.class)
public abstract class GameModeMixin {

    //#if 1.20.1
    @Inject(method = {"handleInventoryMouseClick", "handleInventoryButtonClick", "handlePlaceRecipe"},
    //#elif 1.21.1
    @Inject(method = {"handleInventoryMouseClick", "handleInventoryButtonClick", "handlePlaceRecipe",
            "handleSlotStateChanged"},
    //#else
    @Inject(method = {"handleContainerInput", "handleInventoryButtonClick", "handlePlaceRecipe",
            "handleSlotStateChanged"},
    //#endif
            at = @At("HEAD"), cancellable = true)
    private void offscreen$closed(CallbackInfo ci) {
        if (Windows.closedScreenActing()) ci.cancel();
    }

    //#if <=1.21.1
    @ModifyVariable(method = {"handleInventoryMouseClick", "handlePlaceRecipe"}, at = @At("HEAD"),
    //#else
    @ModifyVariable(method = {"handleContainerInput", "handlePlaceRecipe"}, at = @At("HEAD"),
    //#endif
            ordinal = 0, argsOnly = true)
    private int offscreen$inventory(int containerId) {
        return Windows.usingInventory(containerId);
    }
}
