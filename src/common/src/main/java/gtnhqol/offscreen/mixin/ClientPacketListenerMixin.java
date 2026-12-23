package gtnhqol.offscreen.mixin;

import gtnhqol.offscreen.host.Windows;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ClientboundAwardStatsPacket;
import net.minecraft.network.protocol.game.ClientboundPlaceGhostRecipePacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public abstract class ClientPacketListenerMixin {

    /** The server closing a container that a window shows must not close the main window's screen. */
    @Redirect(method = "handleContainerClose",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;clientSideCloseContainer()V"))
    private void offscreen$serverClose(LocalPlayer player) {
        if (!Windows.closedByServer(player)) player.clientSideCloseContainer();
    }

    // Statistics and ghost recipes go to the main window's screen; hosted screens get them too.

    @Inject(method = "handleAwardStats", at = @At("RETURN"))
    private void offscreen$stats(ClientboundAwardStatsPacket packet, CallbackInfo ci) {
        Windows.replay(() -> ((ClientPacketListener) (Object) this).handleAwardStats(packet));
    }

    @Inject(method = "handlePlaceRecipe", at = @At("RETURN"))
    private void offscreen$ghostRecipe(ClientboundPlaceGhostRecipePacket packet, CallbackInfo ci) {
        Windows.replay(() -> ((ClientPacketListener) (Object) this).handlePlaceRecipe(packet));
    }
}
