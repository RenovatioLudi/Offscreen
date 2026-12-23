package gtnhqol.offscreen.host;

import gtnhqol.offscreen.Offscreen;
import java.util.Collection;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.client.gui.screens.Screen;

/**
 * NEI Rewrite is optional and older builds lack these calls, so they are made by name. Both take only Java's own
 * types, which keeps NEI's jar out of the build.
 */
final class NeiCompat {

    private static boolean done;

    private NeiCompat() {
    }

    static void register() {
        if (done) return;
        done = true;
        try {
            Class<?> api = Class.forName("codechicken.nei.api.API");
            // Autocrafting goes on in screens that are in windows, and the terminal search sync reaches them.
            api.getMethod("addLiveScreens", Supplier.class)
                    .invoke(null, (Supplier<Collection<Screen>>) Windows::liveScreens);
            // As in 1.7.10, there is no item zoom in a window.
            api.getMethod("suppressItemZoom", Predicate.class).invoke(null, (Predicate<Screen>) Windows::inWindow);
        } catch (ClassNotFoundException e) {
            // NEI is not installed.
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            Offscreen.LOGGER.info("This version of NEI cannot be told about screens in windows: {}", e.toString());
        }
    }
}
