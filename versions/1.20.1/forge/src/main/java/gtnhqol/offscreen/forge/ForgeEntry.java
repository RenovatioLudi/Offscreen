package gtnhqol.offscreen.forge;

import com.mojang.blaze3d.platform.InputConstants;
import gtnhqol.offscreen.Offscreen;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;

/** The Forge 1.20.1 entry point. Client-only: on a dedicated server it does nothing. */
@Mod(Offscreen.MODID)
public final class ForgeEntry {

    public ForgeEntry() {
        if (FMLEnvironment.dist != Dist.CLIENT) return;
        Client.init(FMLJavaModLoadingContext.get().getModEventBus());
    }

    /** Kept in its own class so a server never loads the client classes it names. */
    private static final class Client {
        static void init(IEventBus modBus) {
            Offscreen.moveKey = new KeyMapping(Offscreen.KEY_MOVE, KeyConflictContext.GUI,
                    InputConstants.Type.KEYSYM, InputConstants.KEY_F7, Offscreen.CATEGORY);
            modBus.addListener((RegisterKeyMappingsEvent e) -> e.register(Offscreen.moveKey));
        }
    }
}
