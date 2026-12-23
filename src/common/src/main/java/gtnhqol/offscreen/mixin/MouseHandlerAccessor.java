package gtnhqol.offscreen.mixin;

import net.minecraft.client.MouseHandler;
//#if >=26.1.2
import net.minecraft.client.input.MouseButtonInfo;
//#endif
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(MouseHandler.class)
public interface MouseHandlerAccessor {

    @Accessor("xpos")
    void offscreen$setXpos(double x);

    @Accessor("ypos")
    void offscreen$setYpos(double y);

    @Invoker("onScroll")
    void offscreen$onScroll(long window, double x, double y);

    //#if <=1.21.1
    @Invoker("onPress")
    void offscreen$onPress(long window, int button, int action, int mods);
    //#else
    @Invoker("onButton")
    void offscreen$onButton(long window, MouseButtonInfo button, int action);
    //#endif

    //#if <=26.2
    @Invoker("onMove")
    void offscreen$onMove(long window, double x, double y);
    //#else
    @Invoker("onMove")
    void offscreen$onMove(long window, double x, double y, double dx, double dy);
    //#endif
}
