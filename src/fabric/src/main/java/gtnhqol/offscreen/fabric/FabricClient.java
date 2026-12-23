package gtnhqol.offscreen.fabric;

import com.mojang.blaze3d.platform.InputConstants;
import gtnhqol.offscreen.Offscreen;
import net.fabricmc.api.ClientModInitializer;
//#if <=1.21.1
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
//#endif
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
//#if <=1.21.1
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
//#else
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.resources.Identifier;
//#endif
import net.minecraft.client.KeyMapping;
//#if <=1.21.1
import net.minecraft.client.Minecraft;
//#endif

/** The Fabric entry point (fabric.mod.json, "client"). */
public final class FabricClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        Offscreen.beforeTick = screen -> ScreenEvents.beforeTick(screen).invoker().beforeTick(screen);
        Offscreen.afterTick = screen -> ScreenEvents.afterTick(screen).invoker().afterTick(screen);

        //#if <=1.21.1
        Offscreen.moveKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(Offscreen.KEY_MOVE,
                InputConstants.Type.KEYSYM, InputConstants.KEY_F7, Offscreen.CATEGORY));
        // with no options file yet, nothing has rebuilt the key table for KeyMappingMixin to act on
        ClientTickEvents.END_CLIENT_TICK.register(new ClientTickEvents.EndTick() {
            private boolean sorted;

            @Override
            public void onEndTick(Minecraft mc) {
                if (sorted) return;
                sorted = true;
                KeyMapping.resetMapping();
            }
        });
        //#elif <=26.2
        KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath(Offscreen.MODID, "main"));
        Offscreen.moveKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(Offscreen.KEY_MOVE,
                InputConstants.Type.KEYSYM, InputConstants.KEY_F7, category));
        //#else
        KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath(Offscreen.MODID, "main"));
        Offscreen.moveKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(Offscreen.KEY_MOVE,
                InputConstants.Type.KEYBOARD, InputConstants.KEY_F7, category));
        //#endif
    }
}
