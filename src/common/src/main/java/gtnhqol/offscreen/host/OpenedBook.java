package gtnhqol.offscreen.host;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/**
 * Where the book of a book screen was when it opened. The game saves to whatever slot is selected when it saves, which
 * a book in a window lets the player change: the edit would be lost, or written over another book.
 */
public final class OpenedBook {

    private final int slot;
    private final ItemStack stack;
    private final ItemStack copy;

    public OpenedBook(InteractionHand hand) {
        Inventory inventory = Game.mc().player.getInventory();
        //#if <=1.21.1
        slot = hand == InteractionHand.MAIN_HAND ? inventory.selected : Inventory.SLOT_OFFHAND;
        //#else
        slot = hand == InteractionHand.MAIN_HAND ? inventory.getSelectedSlot() : Inventory.SLOT_OFFHAND;
        //#endif
        stack = inventory.getItem(slot);
        copy = stack.copy();
    }

    /** The slot to save to, or -1, which the server ignores, when the book is no longer there. */
    public int saveSlot() {
        ItemStack now = Game.mc().player.getInventory().getItem(slot);
        return now == stack || ItemStack.matches(now, copy) ? slot : -1;
    }
}
