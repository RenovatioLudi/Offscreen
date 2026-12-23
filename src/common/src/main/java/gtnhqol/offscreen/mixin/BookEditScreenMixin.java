package gtnhqol.offscreen.mixin;

import gtnhqol.offscreen.host.OpenedBook;
import net.minecraft.client.gui.screens.inventory.BookEditScreen;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
//#if >=26.1.2
import net.minecraft.world.item.component.WritableBookContent;
//#endif
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A book saves to the slot it was opened from. */
@Mixin(BookEditScreen.class)
public abstract class BookEditScreenMixin {

    @Unique
    private OpenedBook offscreen$book;

    @Inject(method = "<init>", at = @At("RETURN"))
    //#if <=1.21.1
    private void offscreen$opened(Player owner, ItemStack book, InteractionHand hand, CallbackInfo ci) {
    //#else
    private void offscreen$opened(Player owner, ItemStack book, InteractionHand hand, WritableBookContent content,
            CallbackInfo ci) {
    //#endif
        offscreen$book = new OpenedBook(hand);
    }

    @ModifyArg(method = "saveChanges", index = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/network/protocol/game/ServerboundEditBookPacket;<init>(ILjava/util/List;Ljava/util/Optional;)V"))
    private int offscreen$slot(int slot) {
        return offscreen$book.saveSlot();
    }
}
