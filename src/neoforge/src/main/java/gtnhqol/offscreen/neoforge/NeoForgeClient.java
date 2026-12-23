package gtnhqol.offscreen.neoforge;

import com.mojang.blaze3d.platform.InputConstants;
import gtnhqol.offscreen.Offscreen;
import net.minecraft.client.KeyMapping;
//#if >=26.1.2
import net.minecraft.resources.Identifier;
//#endif
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;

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
}
