package gtnhqol.offscreen.mixin;

import gtnhqol.offscreen.host.Windows;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
//#if >=1.21.1
import net.minecraft.client.player.LocalPlayer;
//#else
import net.minecraft.world.entity.player.Player;
//#endif
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Opening the creative inventory leaves the container the server has open in place. */
@Mixin(CreativeModeInventoryScreen.class)
public abstract class CreativeScreenMixin {

    @Redirect(method = "<init>", at = @At(value = "FIELD", opcode = Opcodes.PUTFIELD,
            //#if >=1.21.1
            target = "Lnet/minecraft/client/player/LocalPlayer;containerMenu:Lnet/minecraft/world/inventory/AbstractContainerMenu;"))
    private void offscreen$keep(LocalPlayer player, AbstractContainerMenu menu) {
            //#else
            target = "Lnet/minecraft/world/entity/player/Player;containerMenu:Lnet/minecraft/world/inventory/AbstractContainerMenu;"))
    private void offscreen$keep(Player player, AbstractContainerMenu menu) {
            //#endif
        if (!Windows.keepsContainer(player, menu)) player.containerMenu = menu;
    }
}
