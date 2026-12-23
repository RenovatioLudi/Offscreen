package gtnhqol.offscreen.mixin;

import gtnhqol.offscreen.host.OpenedBook;
import java.util.List;
import net.minecraft.client.gui.screens.inventory.BookEditScreen;
import net.minecraft.client.gui.screens.inventory.BookSignScreen;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Signing saves to the slot the book was opened from. The edit screen builds this one as it opens. */
@Mixin(BookSignScreen.class)
public abstract class BookSignScreenMixin {

    @Unique
    private OpenedBook offscreen$book;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void offscreen$opened(BookEditScreen edit, Player owner, InteractionHand hand, List<String> pages,
            CallbackInfo ci) {
        offscreen$book = new OpenedBook(hand);
    }

    @ModifyArg(method = "saveChanges", index = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/network/protocol/game/ServerboundEditBookPacket;<init>(ILjava/util/List;Ljava/util/Optional;)V"))
    private int offscreen$slot(int slot) {
        return offscreen$book.saveSlot();
    }
}
