package gtnhqol.offscreen.mixin;

//#if >=26.2
import com.mojang.blaze3d.pipeline.RenderTarget;
import org.spongepowered.asm.mixin.Mutable;
//#endif
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(GameRenderer.class)
public interface GameRendererAccessor {

    @Accessor("guiRenderer")
    GuiRenderer offscreen$guiRenderer();

    //#if >=26.2
    @Mutable
    @Accessor("mainRenderTarget")
    void offscreen$setMainRenderTarget(RenderTarget target);
    //#endif
}
