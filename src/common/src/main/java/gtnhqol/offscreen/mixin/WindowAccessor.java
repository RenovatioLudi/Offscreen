package gtnhqol.offscreen.mixin;

import com.mojang.blaze3d.platform.Window;
//#if >=26.1.2
import com.mojang.blaze3d.platform.cursor.CursorType;
//#endif
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Window.class)
public interface WindowAccessor {

    //#if <=1.21.1
    @Accessor("window")
    long offscreen$handle();

    @Mutable
    @Accessor("window")
    void offscreen$setHandle(long handle);

    @Accessor("guiScale")
    double offscreen$guiScale();

    @Accessor("guiScale")
    void offscreen$setGuiScale(double scale);
    //#else
    @Accessor("handle")
    long offscreen$handle();

    @Mutable
    @Accessor("handle")
    void offscreen$setHandle(long handle);

    @Accessor("guiScale")
    int offscreen$guiScale();

    @Accessor("guiScale")
    void offscreen$setGuiScale(int scale);

    @Accessor("focused")
    boolean offscreen$focused();

    @Accessor("focused")
    void offscreen$setFocused(boolean focused);

    @Accessor("iconified")
    boolean offscreen$iconified();

    @Accessor("iconified")
    void offscreen$setIconified(boolean iconified);

    @Accessor("currentCursor")
    CursorType offscreen$currentCursor();

    @Accessor("currentCursor")
    void offscreen$setCurrentCursor(CursorType cursor);
    //#endif

    @Accessor("width")
    int offscreen$width();

    @Accessor("width")
    void offscreen$setWidth(int width);

    @Accessor("height")
    int offscreen$height();

    @Accessor("height")
    void offscreen$setHeight(int height);

    @Accessor("framebufferWidth")
    int offscreen$framebufferWidth();

    @Accessor("framebufferWidth")
    void offscreen$setFramebufferWidth(int width);

    @Accessor("framebufferHeight")
    int offscreen$framebufferHeight();

    @Accessor("framebufferHeight")
    void offscreen$setFramebufferHeight(int height);

    @Accessor("guiScaledWidth")
    int offscreen$guiScaledWidth();

    @Accessor("guiScaledWidth")
    void offscreen$setGuiScaledWidth(int width);

    @Accessor("guiScaledHeight")
    int offscreen$guiScaledHeight();

    @Accessor("guiScaledHeight")
    void offscreen$setGuiScaledHeight(int height);
}
