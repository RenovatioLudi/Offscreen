package gtnhqol.offscreen.mixin;

import net.minecraft.client.gui.render.GuiItemAtlas;
import net.minecraft.client.gui.render.GuiRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(GuiRenderer.class)
public interface GuiRendererAccessor {

    @Accessor("itemAtlas")
    GuiItemAtlas offscreen$itemAtlas();

    @Accessor("itemAtlas")
    void offscreen$setItemAtlas(GuiItemAtlas atlas);

    @Accessor("cachedGuiScale")
    int offscreen$cachedGuiScale();

    @Accessor("cachedGuiScale")
    void offscreen$setCachedGuiScale(int scale);
}
