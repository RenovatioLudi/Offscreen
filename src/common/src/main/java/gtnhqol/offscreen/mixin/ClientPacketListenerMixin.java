package gtnhqol.offscreen.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import gtnhqol.offscreen.host.Windows;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
//#if >=26.1.2
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;
//#endif
import net.minecraft.network.protocol.game.ClientboundAwardStatsPacket;
import net.minecraft.network.protocol.game.ClientboundPlaceGhostRecipePacket;
//#if >=26.1.2
import com.llamalad7.mixinextras.sugar.Local;
//#endif
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public abstract class ClientPacketListenerMixin {

    /** The server closing a container that a window shows must not close the main window's screen. */
    @WrapOperation(method = "handleContainerClose",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;clientSideCloseContainer()V"))
    private void offscreen$serverClose(LocalPlayer player, Operation<Void> original) {
        if (!Windows.closedByServer(player)) original.call(player);
    }

    //#if >=26.1.2
    /**
     * With the creative inventory open, the game notes every container's slot in the player's own menu too. It never
     * has a chest open behind that screen; a window can, and most chest slots are past the end of that menu, which
     * would disconnect the player.
     */
    @WrapOperation(method = "handleContainerSetSlot", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/inventory/InventoryMenu;setRemoteSlot(ILnet/minecraft/world/item/ItemStack;)V"))
    private void offscreen$ownSlots(InventoryMenu menu, int slot, ItemStack stack, Operation<Void> original,
            @Local(argsOnly = true) ClientboundContainerSetSlotPacket packet) {
        if (packet.getContainerId() == 0) original.call(menu, slot, stack);
    }
    //#endif

    // Statistics and ghost recipes go to the main window's screen; hosted screens get them too.

    @Inject(method = "handleAwardStats", at = @At("RETURN"))
    private void offscreen$stats(ClientboundAwardStatsPacket packet, CallbackInfo ci) {
        Windows.replay(() -> ((ClientPacketListener) (Object) this).handleAwardStats(packet));
    }

    @Inject(method = "handlePlaceRecipe", at = @At("RETURN"))
    private void offscreen$ghostRecipe(ClientboundPlaceGhostRecipePacket packet, CallbackInfo ci) {
        Windows.replayOnContainer(() -> ((ClientPacketListener) (Object) this).handlePlaceRecipe(packet));
    }
}
