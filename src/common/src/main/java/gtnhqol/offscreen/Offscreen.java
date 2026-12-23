package gtnhqol.offscreen;

import com.mojang.logging.LogUtils;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.slf4j.Logger;

/**
 * The shared part of the mod. Press the move key (F7) with a screen open and the screen moves into its own window;
 * press it there and it moves back. The loader modules create and register the key; everything else is done by the
 * mixins and {@code host/}.
 */
public final class Offscreen {

    public static final String MODID = "offscreen";
    public static final Logger LOGGER = LogUtils.getLogger();

    /** The translation key of the move key (see assets/offscreen/lang/en_us.json). */
    public static final String KEY_MOVE = "key." + MODID + ".move";
    //#if <=1.21.1
    /** The controls screen section: a translation key before 26.1, a KeyMapping.Category made by the loader after. */
    public static final String CATEGORY = "key." + MODID;
    //#endif

    /** Set by the loader module before key registration. */
    public static KeyMapping moveKey;

    private static Config config;

    private Offscreen() {
    }

    /** The settings, read on first use. */
    public static Config config() {
        if (config == null) {
            config = Config.load(Minecraft.getInstance().gameDirectory.toPath()
                    .resolve("config").resolve(MODID + ".properties"));
        }
        return config;
    }
}
