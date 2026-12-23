package gtnhqol.offscreen.neoforge;

import com.mojang.blaze3d.platform.InputConstants;
import gtnhqol.offscreen.Offscreen;
import net.minecraft.client.KeyMapping;
//#if >=26.1.2
import net.minecraft.resources.Identifier;
//#endif
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.common.NeoForge;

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
        Offscreen.hello = new KeyMapping(Offscreen.KEY_HELLO, KeyConflictContext.IN_GAME,
                InputConstants.Type.KEYSYM, InputConstants.KEY_H, CATEGORY);
        //#else
        Offscreen.hello = new KeyMapping(Offscreen.KEY_HELLO, KeyConflictContext.IN_GAME,
                InputConstants.Type.KEYBOARD, InputConstants.KEY_H, CATEGORY);
        //#endif

        //#if <=1.21.1
        modBus.addListener((RegisterKeyMappingsEvent e) -> e.register(Offscreen.hello));
        //#else
        modBus.addListener((RegisterKeyMappingsEvent e) -> {
            e.registerCategory(CATEGORY);
            e.register(Offscreen.hello);
        });
        //#endif
        modBus.addListener((FMLClientSetupEvent e) -> e.enqueueWork(() ->
                Offscreen.onClientStarted(ModList.get().isLoaded("notenoughitems"))));
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> Offscreen.onClientTick());
    }
}
