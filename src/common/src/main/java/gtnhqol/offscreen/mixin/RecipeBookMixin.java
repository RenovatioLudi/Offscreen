package gtnhqol.offscreen.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import gtnhqol.offscreen.host.Windows;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Laying out a screen with a recipe book leaves the container the server has open in place. */
@Mixin(RecipeBookComponent.class)
public abstract class RecipeBookMixin {

    @WrapOperation(method = "init", at = @At(value = "FIELD", opcode = Opcodes.PUTFIELD,
            target = "Lnet/minecraft/client/player/LocalPlayer;containerMenu:Lnet/minecraft/world/inventory/AbstractContainerMenu;"))
    private void offscreen$keep(LocalPlayer player, AbstractContainerMenu menu, Operation<Void> original) {
        if (!Windows.keepsContainer(player, menu)) original.call(player, menu);
    }
}
