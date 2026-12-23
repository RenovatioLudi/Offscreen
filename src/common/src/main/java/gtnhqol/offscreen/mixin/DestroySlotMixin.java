package gtnhqol.offscreen.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import gtnhqol.offscreen.host.Windows;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** As {@link SlotWidgetMixin}, for the creative screen's "destroy item" slot, which reads the cursor on its own. */
@Mixin(targets = "net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen$DestroyItemSlotWidget")
public abstract class DestroySlotMixin {

    @WrapOperation(method = "createNarrationUsage",
            at = @At(value = "FIELD", opcode = Opcodes.GETFIELD,
                    target = "Lnet/minecraft/client/player/LocalPlayer;containerMenu:Lnet/minecraft/world/inventory/AbstractContainerMenu;"))
    private AbstractContainerMenu offscreen$screenMenu(LocalPlayer player,
            Operation<AbstractContainerMenu> original) {
        return Windows.slotMenu(original.call(player));
    }
}
