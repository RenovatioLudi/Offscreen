package gtnhqol.offscreen.mixin;

import gtnhqol.offscreen.host.HostScope;
//#if <=1.21.1
import net.minecraft.client.gui.GuiGraphics;
//#else
import net.minecraft.client.gui.GuiGraphicsExtractor;
//#endif
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
//#if 1.20.1
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
//#endif
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The background dim (and with it the blur, the menu background and the panorama) of the screen being drawn in a
 * window is left out; the window has its own colour. What the screen draws itself stays. A background another mod
 * set on the window is drawn first.
 */
@Mixin(Screen.class)
public abstract class ScreenMixin {

    //#if <=1.21.1
    @Inject(method = "renderWithTooltip", at = @At("HEAD"))
    private void offscreen$backdrop(GuiGraphics graphics, int mouseX, int mouseY, float partialTick,
            CallbackInfo ci) {
        HostScope.drawBackdrop(graphics);
    }
    //#elif 26.4
    @Inject(method = "extractRenderStateWithTooltipAndSubtitles", at = @At("HEAD"))
    private void offscreen$backdrop(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        HostScope.drawBackdrop(graphics);
    }
    //#else
    @Inject(method = "extractRenderStateWithTooltipAndSubtitles", at = @At("HEAD"))
    private void offscreen$backdrop(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick,
            CallbackInfo ci) {
        HostScope.drawBackdrop(graphics);
    }
    //#endif

    //#if 1.20.1
    @WrapOperation(method = "renderBackground",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;fillGradient(IIIIII)V"))
    private void offscreen$noDim(GuiGraphics graphics, int x1, int y1, int x2, int y2, int top, int bottom,
            Operation<Void> original) {
        if (!HostScope.isDimmed((Screen) (Object) this)) original.call(graphics, x1, y1, x2, y2, top, bottom);
    }

    @WrapOperation(method = "renderBackground", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/screens/Screen;renderDirtBackground(Lnet/minecraft/client/gui/GuiGraphics;)V"))
    private void offscreen$noDirt(Screen screen, GuiGraphics graphics, Operation<Void> original) {
        if (!HostScope.isDimmed(screen)) original.call(screen, graphics);
    }
    //#elif 1.21.1
    @Inject(method = {"renderTransparentBackground", "renderBlurredBackground",
            "renderMenuBackground(Lnet/minecraft/client/gui/GuiGraphics;IIII)V", "renderPanorama"},
            at = @At("HEAD"), cancellable = true)
    private void offscreen$noBackground(CallbackInfo ci) {
        if (HostScope.isDimmed((Screen) (Object) this)) ci.cancel();
    }
    //#else
    @Inject(method = {"extractTransparentBackground", "extractBlurredBackground",
            "extractMenuBackground(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIII)V", "extractPanorama"},
            at = @At("HEAD"), cancellable = true)
    private void offscreen$noBackground(CallbackInfo ci) {
        if (HostScope.isDimmed((Screen) (Object) this)) ci.cancel();
    }
    //#endif
}
