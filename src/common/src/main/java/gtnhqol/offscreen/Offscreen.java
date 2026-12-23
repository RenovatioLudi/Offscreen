package gtnhqol.offscreen;

import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.util.List;
import java.util.Objects;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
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

    // What only the loader can reach; each stays as it is on a loader that has no such thing.
    /** Whether the modifier the move key is bound with is held (Forge and NeoForge). */
    public static BooleanSupplier moveModifierHeld = () -> true;
    /** Fabric's per-screen tick events, which it fires for the main window's screen only. */
    public static Consumer<Screen> beforeTick = screen -> { };
    public static Consumer<Screen> afterTick = screen -> { };
    /** Forge's and NeoForge's popup screens under the current one; null where there are none. */
    public static Supplier<List<Screen>> screenLayers = () -> null;

    private static Config config;
    private static FileTime configTime;
    private static long configChecked;

    private Offscreen() {
    }

    /** The settings, read on first use and again when the file changes. */
    public static Config config() {
        long now = System.currentTimeMillis();
        if (config != null && now - configChecked < 1000) return config;
        configChecked = now;
        Path file = Minecraft.getInstance().gameDirectory.toPath().resolve("config").resolve(MODID + ".properties");
        FileTime time = modified(file);
        if (config == null || !Objects.equals(time, configTime)) {
            config = Config.load(file);
            configTime = modified(file);
        }
        return config;
    }

    private static FileTime modified(Path file) {
        try {
            return Files.getLastModifiedTime(file);
        } catch (IOException e) {
            return null;
        }
    }
}
