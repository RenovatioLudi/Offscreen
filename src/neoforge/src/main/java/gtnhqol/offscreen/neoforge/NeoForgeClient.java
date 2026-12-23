package gtnhqol.offscreen.neoforge;

import com.mojang.blaze3d.platform.InputConstants;
import gtnhqol.offscreen.Offscreen;
import java.lang.reflect.Field;
import java.util.List;
import net.minecraft.client.KeyMapping;
//#if >=26.2
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
//#endif
import net.minecraft.client.gui.screens.Screen;
//#if >=26.1.2
import net.minecraft.resources.Identifier;
//#endif
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
//#if <=26.1.2
import net.neoforged.neoforge.client.ClientHooks;
//#endif
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.client.settings.KeyModifier;

/** The NeoForge entry point: a client-only mod (it does nothing on a dedicated server). */
@Mod(value = Offscreen.MODID, dist = Dist.CLIENT)
public final class NeoForgeClient {

    //#if <=1.21.1
    private static final String CATEGORY = Offscreen.CATEGORY;
    //#else
    private static final KeyMapping.Category CATEGORY =
            new KeyMapping.Category(Identifier.fromNamespaceAndPath(Offscreen.MODID, "main"));
    //#endif

    public NeoForgeClient(IEventBus modBus) {
        Offscreen.screenLayers = NeoForgeClient::screenLayers;
        Offscreen.moveModifierHeld = () -> Offscreen.moveKey.getKeyModifier() == KeyModifier.NONE
                || Offscreen.moveKey.getKeyModifier().isActive(Offscreen.moveKey.getKeyConflictContext());

        //#if <=26.2
        Offscreen.moveKey = new KeyMapping(Offscreen.KEY_MOVE, KeyConflictContext.GUI,
                InputConstants.Type.KEYSYM, InputConstants.KEY_F7, CATEGORY);
        //#else
        Offscreen.moveKey = new KeyMapping(Offscreen.KEY_MOVE, KeyConflictContext.GUI,
                InputConstants.Type.KEYBOARD, InputConstants.KEY_F7, CATEGORY);
        //#endif

        //#if <=1.21.1
        modBus.addListener((RegisterKeyMappingsEvent e) -> e.register(Offscreen.moveKey));
        //#else
        modBus.addListener((RegisterKeyMappingsEvent e) -> {
            e.registerCategory(CATEGORY);
            e.register(Offscreen.moveKey);
        });
        //#endif
    }

    /** The stack behind {@code pushGuiLayer}, which the loader keeps private; null when it cannot be read. */
    @SuppressWarnings("unchecked")
    private static List<Screen> screenLayers() {
        try {
            //#if <=26.1.2
            Field field = ClientHooks.class.getDeclaredField("guiLayers");
            field.setAccessible(true);
            return (List<Screen>) field.get(null);
            //#else
            Field field = Gui.class.getDeclaredField("screenLayers");
            field.setAccessible(true);
            return (List<Screen>) field.get(Minecraft.getInstance().gui);
            //#endif
        } catch (ReflectiveOperationException e) {
            Offscreen.LOGGER.debug("Popup screens are not kept per window", e);
            return null;
        }
    }
}
