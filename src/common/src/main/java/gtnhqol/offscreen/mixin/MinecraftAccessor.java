package gtnhqol.offscreen.mixin;

//#if <=26.1.2
import com.mojang.blaze3d.pipeline.RenderTarget;
//#endif
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;
//#if >=26.2
import org.spongepowered.asm.mixin.gen.Invoker;
//#endif

@Mixin(Minecraft.class)
public interface MinecraftAccessor {

    @Mutable
    @Accessor("mouseHandler")
    void offscreen$setMouseHandler(MouseHandler handler);

    //#if <=1.21.1
    @Accessor("windowActive")
    boolean offscreen$windowActive();

    @Accessor("windowActive")
    void offscreen$setWindowActive(boolean active);
    //#endif
    //#if >=26.2
    @Invoker("toggleFullscreen")
    void offscreen$toggleFullscreen();
    //#endif
    //#if <=26.1.2
    @Mutable
    @Accessor("mainRenderTarget")
    void offscreen$setMainRenderTarget(RenderTarget target);
    //#endif
}
