package gtnhqol.offscreen.host;

import gtnhqol.offscreen.Offscreen;
import gtnhqol.offscreen.api.OffscreenWindow;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;
//#if <=1.21.1
import net.minecraft.client.gui.GuiGraphics;
//#else
import net.minecraft.client.gui.GuiGraphicsExtractor;
//#endif
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;

/** What {@link gtnhqol.offscreen.api.OffscreenAPI} does. */
public final class WindowApi {

    private WindowApi() {
    }

    private static HostedWindow open(OffscreenWindow window) {
        return window instanceof HostedWindow hosted && !hosted.destroyed ? hosted : null;
    }

    public static OffscreenWindow create(Supplier<? extends Screen> factory) {
        Screen screen = factory.get();
        if (screen == null) return null;
        if (screen instanceof InventoryScreen) {
            Offscreen.LOGGER.error("Inventories are not supported in a separate window");
            return null;
        }
        HostedWindow window = Windows.create(Windows.titleOf(screen), true);
        if (window == null) return null;
        // The size first, so that opening the screen lays it out for this window.
        Windows.syncSize(window);
        window.screens.push(screen);
        if (!Windows.show(window, screen)) {
            Windows.destroy(window);
            return null;
        }
        return window.destroyed ? null : window;
    }

    public static boolean push(OffscreenWindow window, Supplier<? extends Screen> factory) {
        HostedWindow hosted = open(window);
        if (hosted == null) return false;
        Screen screen = factory.get();
        if (screen == null) return false;
        return runInScope(hosted, top -> Game.openScreen(screen));
    }

    public static boolean pop(OffscreenWindow window) {
        HostedWindow hosted = open(window);
        if (hosted == null || hosted.screens.size() <= 1) return false;
        List<Screen> screens = hosted.screens.topDown();
        Screen below = screens.get(1);
        return runInScope(hosted, top -> Game.openScreen(below));
    }

    public static void close(OffscreenWindow window) {
        HostedWindow hosted = open(window);
        if (hosted != null) Windows.close(hosted);
    }

    public static void closeAll(Predicate<OffscreenWindow> which) {
        for (HostedWindow window : Windows.open()) {
            if (which.test(window)) Windows.close(window);
        }
    }

    public static List<OffscreenWindow> windows() {
        return new ArrayList<>(Windows.open());
    }

    public static Screen currentScreen(OffscreenWindow window) {
        HostedWindow hosted = open(window);
        return hosted == null ? null : hosted.screens.top();
    }

    public static int screenDepth(OffscreenWindow window) {
        HostedWindow hosted = open(window);
        return hosted == null ? 0 : hosted.screens.size();
    }

    public static void resize(OffscreenWindow window, int width, int height) {
        HostedWindow hosted = open(window);
        if (hosted != null) hosted.window.setSize(width, height);
    }

    public static void setTitle(OffscreenWindow window, String title) {
        HostedWindow hosted = open(window);
        if (hosted == null) return;
        hosted.title = title;
        hosted.window.setTitle(hosted.nativeTitle());
    }

    public static void setClearColor(OffscreenWindow window, float r, float g, float b, float a) {
        HostedWindow hosted = open(window);
        if (hosted != null) hosted.clearColor = new float[] {r, g, b, a};
    }

    //#if <=1.21.1
    public static void setBackground(OffscreenWindow window, Consumer<GuiGraphics> background) {
    //#else
    public static void setBackground(OffscreenWindow window, Consumer<GuiGraphicsExtractor> background) {
    //#endif
        HostedWindow hosted = open(window);
        if (hosted != null) hosted.backdrop = background;
    }

    public static boolean runInScope(OffscreenWindow window, Consumer<Screen> action) {
        HostedWindow hosted = open(window);
        if (hosted == null) return false;
        if (HostScope.window() == hosted) {
            // Called by the window's own screen: the scope is in place, and its end follows what happens here.
            action.accept(Game.screen());
            return true;
        }
        return Windows.run(hosted, action);
    }
}
