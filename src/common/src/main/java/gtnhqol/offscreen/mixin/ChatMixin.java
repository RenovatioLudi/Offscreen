package gtnhqol.offscreen.mixin;

import gtnhqol.offscreen.host.HostScope;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.gui.screens.ChatScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A half-typed chat message comes back in the main window, not where a hosted screen closed. */
@Mixin(ChatComponent.class)
public abstract class ChatMixin {

    @Inject(method = "restoreChatScreen", at = @At("HEAD"), cancellable = true)
    private void offscreen$mainOnly(CallbackInfoReturnable<ChatScreen> cir) {
        if (HostScope.active()) cir.setReturnValue(null);
    }
}
