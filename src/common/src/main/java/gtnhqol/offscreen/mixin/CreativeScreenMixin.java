package gtnhqol.offscreen.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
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

/** Opening the creative inventory leaves the container the server has open in place. */
@Mixin(CreativeModeInventoryScreen.class)
public abstract class CreativeScreenMixin {

    @WrapOperation(method = "<init>", at = @At(value = "FIELD", opcode = Opcodes.PUTFIELD,
            //#if >=1.21.1
            target = "Lnet/minecraft/client/player/LocalPlayer;containerMenu:Lnet/minecraft/world/inventory/AbstractContainerMenu;"))
    private void offscreen$keep(LocalPlayer player, AbstractContainerMenu menu, Operation<Void> original) {
            //#else
            target = "Lnet/minecraft/world/entity/player/Player;containerMenu:Lnet/minecraft/world/inventory/AbstractContainerMenu;"))
    private void offscreen$keep(Player player, AbstractContainerMenu menu, Operation<Void> original) {
            //#endif
        if (!Windows.keepsContainer(player, menu)) original.call(player, menu);
    }
}
