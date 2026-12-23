package gtnhqol.offscreen.mixin;

import net.minecraft.client.KeyboardHandler;
//#if >=26.1.2
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
//#endif
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(KeyboardHandler.class)
public interface KeyboardHandlerAccessor {

    //#if <=1.21.1
    @Invoker("keyPress")
    void offscreen$keyPress(long window, int key, int scancode, int action, int mods);

    @Invoker("charTyped")
    void offscreen$charTyped(long window, int codepoint, int mods);
    //#else
    @Invoker("keyPress")
    void offscreen$keyPress(long window, int action, KeyEvent event);

    @Invoker("charTyped")
    void offscreen$charTyped(long window, CharacterEvent event);
    //#endif
}
