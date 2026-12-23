package gtnhqol.offscreen.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import gtnhqol.offscreen.host.Windows;
import net.minecraft.client.gui.screens.recipebook.OverlayRecipeComponent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The popup of recipe variants takes the screen's menu, which is not the open container while a window's container is kept. */
@Mixin(OverlayRecipeComponent.class)
public abstract class RecipeOverlayMixin {

    @WrapOperation(method = "init", at = @At(value = "FIELD", opcode = Opcodes.GETFIELD,
            target = "Lnet/minecraft/client/player/LocalPlayer;containerMenu:Lnet/minecraft/world/inventory/AbstractContainerMenu;"))
    private AbstractContainerMenu offscreen$screenMenu(LocalPlayer player,
            Operation<AbstractContainerMenu> original) {
        return Windows.recipeMenu(original.call(player));
    }
}
