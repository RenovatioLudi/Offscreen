package gtnhqol.offscreen.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import gtnhqol.offscreen.host.Windows;
import net.minecraft.client.gui.components.inventory.CrafterSlotWidget;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The slot buttons ask the open container what is on the cursor, which is not their menu while one is kept. */
@Mixin({SlotWidget.class, CrafterSlotWidget.class})
public abstract class SlotWidgetMixin {

    @WrapOperation(method = {"extractTooltipForNextRenderPass", "createNarrationUsage"},
            at = @At(value = "FIELD", opcode = Opcodes.GETFIELD,
                    target = "Lnet/minecraft/client/player/LocalPlayer;containerMenu:Lnet/minecraft/world/inventory/AbstractContainerMenu;"))
    private AbstractContainerMenu offscreen$screenMenu(LocalPlayer player,
            Operation<AbstractContainerMenu> original) {
        return Windows.slotMenu(original.call(player));
    }
}
