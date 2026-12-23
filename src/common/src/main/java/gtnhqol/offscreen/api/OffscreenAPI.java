package gtnhqol.offscreen.api;

import gtnhqol.offscreen.host.WindowApi;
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

/**
 * Opening and managing windows from other mods. Client only, and every call must be made on the client thread.
 * A call with a window that has been destroyed does nothing.
 */
public final class OffscreenAPI {

    private OffscreenAPI() {
    }

    /**
     * Opens a new window showing the screen {@code factory} returns. The operating system window itself appears with
     * the next frame, so this may be called from a button or key handler; if the system refuses it then, the returned
     * window stops being open.
     *
     * @return the window, or null when there is no screen or it is the player inventory (not supported)
     */
    public static OffscreenWindow open(Supplier<? extends Screen> factory) {
        return WindowApi.create(factory);
    }

    /** Puts a screen on top of a window's screens. */
    public static boolean push(OffscreenWindow window, Supplier<? extends Screen> factory) {
        return WindowApi.push(window, factory);
    }

    /** Goes back to the screen below the top one. False when there is none. */
    public static boolean pop(OffscreenWindow window) {
        return WindowApi.pop(window);
    }

    /** Closes a window the way its close button does: each screen is closed as the player would close it. */
    public static void close(OffscreenWindow window) {
        WindowApi.close(window);
    }

    public static void closeAll() {
        WindowApi.closeAll(window -> true);
    }

    public static void closeAll(Predicate<OffscreenWindow> which) {
        WindowApi.closeAll(which);
    }

    /** The open windows, oldest first. A copy. */
    public static List<OffscreenWindow> getWindows() {
        return WindowApi.windows();
    }

    public static int getWindowCount() {
        return getWindows().size();
    }

    /** The open window with this id, or null. */
    public static OffscreenWindow getWindow(int id) {
        for (OffscreenWindow window : getWindows()) {
            if (window.id() == id) return window;
        }
        return null;
    }

    public static boolean isOpen(int id) {
        return getWindow(id) != null;
    }

    public static boolean isOpen(OffscreenWindow window) {
        return window != null && window.isOpen();
    }

    /** The first open window whose title matches, or null. */
    public static OffscreenWindow findByTitle(Predicate<String> title) {
        for (OffscreenWindow window : getWindows()) {
            if (title.test(window.title())) return window;
        }
        return null;
    }

    /** The first open window with this title, or null. */
    public static OffscreenWindow findByTitle(String title) {
        for (OffscreenWindow window : getWindows()) {
            if (window.title().equals(title)) return window;
        }
        return null;
    }

    /** The screen on top of a window, or null. */
    public static Screen getCurrentScreen(OffscreenWindow window) {
        return WindowApi.currentScreen(window);
    }

    public static int getScreenDepth(OffscreenWindow window) {
        return WindowApi.screenDepth(window);
    }

    /** Changes the window's size, in screen coordinates. */
    public static void resize(OffscreenWindow window, int width, int height) {
        WindowApi.resize(window, width, height);
    }

    public static void setTitle(OffscreenWindow window, String title) {
        WindowApi.setTitle(window, title);
    }

    /** The colour behind the window's screen. */
    public static void setClearColor(OffscreenWindow window, float r, float g, float b, float a) {
        WindowApi.setClearColor(window, r, g, b, a);
    }

    /** The colour behind the window's screen, as 0xAARRGGBB. */
    public static void setClearColor(OffscreenWindow window, int argb) {
        setClearColor(window, (argb >> 16 & 0xFF) / 255f, (argb >> 8 & 0xFF) / 255f, (argb & 0xFF) / 255f,
                (argb >>> 24) / 255f);
    }

    /**
     * Draws behind the window's screens, over the clear colour, every time the window is drawn. Null removes it.
     * Coordinates are the window's own GUI coordinates.
     */
    //#if <=1.21.1
    public static void setBackground(OffscreenWindow window, Consumer<GuiGraphics> background) {
    //#else
    public static void setBackground(OffscreenWindow window, Consumer<GuiGraphicsExtractor> background) {
    //#endif
        WindowApi.setBackground(window, background);
    }

    /**
     * Runs {@code action} with the window's top screen as the current screen and the window's size and input in place,
     * for code that reaches a hosted screen from outside it.
     *
     * @return false when the window is gone or the action threw
     */
    public static boolean runInScope(OffscreenWindow window, Consumer<Screen> action) {
        return WindowApi.runInScope(window, action);
    }
}
