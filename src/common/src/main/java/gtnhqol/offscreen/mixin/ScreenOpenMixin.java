package gtnhqol.offscreen.mixin;

import gtnhqol.offscreen.host.Windows;
//#if <=26.1.2
import net.minecraft.client.Minecraft;
//#else
import net.minecraft.client.gui.Gui;
//#endif
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Hears of screens opening in the main window. */
//#if <=26.1.2
@Mixin(Minecraft.class)
//#else
@Mixin(Gui.class)
//#endif
public abstract class ScreenOpenMixin {

    @Inject(method = "setScreen", at = @At("HEAD"))
    private void offscreen$opening(Screen screen, CallbackInfo ci) {
        Windows.openingScreen(screen);
    }
}
