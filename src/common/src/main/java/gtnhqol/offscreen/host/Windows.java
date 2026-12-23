package gtnhqol.offscreen.host;

import gtnhqol.offscreen.Config;
import gtnhqol.offscreen.Offscreen;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.player.LocalPlayer;

/** The open windows and everything that happens to them. All of it runs on the client thread. */
public final class Windows {

    static final int DEFAULT_WIDTH = 1280;
    static final int DEFAULT_HEIGHT = 800;

    private static final List<HostedWindow> OPEN = new ArrayList<>();
    /** Operating system windows of closed windows, destroyed at the next frame (see {@link #destroy}). */
    private static final List<NativeWindow> CLOSED = new ArrayList<>();
    /** The main window's screen, when the move key has asked for it to move. */
    private static Screen leaving;
    private static boolean updating;

    private Windows() {
    }

    public static boolean anyOpen() {
        return !OPEN.isEmpty();
    }

    static List<HostedWindow> open() {
        return new ArrayList<>(OPEN);
    }

    private static boolean inWorld() {
        Minecraft mc = Game.mc();
        return mc.level != null && mc.player != null;
    }

    // ---- hooks ----

    /** After each frame of the game: each window's input, then its picture when one is due. */
    public static void frame() {
        if (updating || HostScope.active()) return;
        destroyClosed();
        if (leaving != null) {
            Screen screen = leaving;
            leaving = null;
            if (inWorld() && Game.screen() == screen) moveOut(screen);
        }
        if (OPEN.isEmpty()) return;
        if (!inWorld()) {
            leaveWorld();
            return;
        }
        updating = true;
        try {
            for (HostedWindow window : open()) update(window);
        } finally {
            updating = false;
        }
        if (HostScope.takeMainResize()) Game.resizeMain();
    }

    /** After each game tick: each hosted screen ticks. */
    public static void tick() {
        if (OPEN.isEmpty() || HostScope.active()) return;
        if (!inWorld()) {
            leaveWorld();
            return;
        }
        for (HostedWindow window : open()) run(window, Screen::tick);
    }

    /**
     * The world is being left, or the game is closing: every window goes and its screens are not closed. A screen in
     * a window can cause this itself, so the main window is put back first and takes whatever comes next.
     */
    public static void leaveWorld() {
        leaving = null;
        if (OPEN.isEmpty()) return;
        HostScope.abort();
        for (HostedWindow window : open()) destroy(window);
    }

    /** The game is closing: no later frame will destroy the windows. */
    public static void shutDown() {
        leaveWorld();
        destroyClosed();
    }

    private static void destroyClosed() {
        CLOSED.forEach(NativeWindow::destroy);
        CLOSED.clear();
    }

    /**
     * The move key in the main window.
     *
     * @return true when the key was used, so the screen must not get it
     */
    public static boolean moveKeyPressed(int key, int scancode, int mods) {
        if (HostScope.active() || !inWorld() || !Game.isMoveKey(key, scancode, mods)) return false;
        Screen screen = Game.screen();
        if (screen == null || Game.isRebindingKey(screen)) return false;
        // The key arrives in a GLFW callback, where a window must not be created: the move happens after the frame.
        leaving = screen;
        return true;
    }

    /**
     * A container screen closing in a window whose container the player no longer has open: the window's screen goes,
     * and nothing is sent, since the server would close whatever is open now.
     *
     * @return true when it was such a screen and has been closed
     */
    public static boolean closedStaleContainer(LocalPlayer player) {
        if (!HostScope.active() || player.containerMenu == player.inventoryMenu) return false;
        if (!(Game.screen() instanceof AbstractContainerScreen<?> screen)
                || screen.getMenu() == player.containerMenu) return false;
        Game.openScreen(null);
        return true;
    }

    // ---- moving screens ----

    /** The main window's screen to a new window. It is not closed, so a container stays open on the server. */
    private static void moveOut(Screen screen) {
        HostedWindow window = create(titleOf(screen));
        if (window == null) return;
        Game.setScreenField(null);
        // With no screen in place, the game's own "close screen" call grabs the mouse and resumes sounds.
        Game.openScreen(null);
        window.screens.push(screen);
        syncSize(window);
    }

    /** The top screen of a window back to the main window, if the main window has no screen. */
    static void moveBack(HostedWindow window) {
        if (Game.screen() != null || !inWorld() || window.screens.isEmpty()) return;
        Screen screen = window.screens.pop();
        Game.openScreen(screen);
        if (Game.screen() != screen) {
            // A mod refused it: it stays in its window.
            if (Game.screen() != null) Game.openScreen(null);
            window.screens.push(screen);
        } else if (window.screens.isEmpty()) {
            destroy(window);
        } else {
            show(window, window.screens.top());
        }
    }

    // ---- windows ----

    static String titleOf(Screen screen) {
        String name = screen.getClass().getSimpleName();
        // Fabric up to 1.21.1 runs with names like class_476; show the screen's own title there.
        if (!name.isEmpty() && !name.startsWith("class_")) return name;
        String title = screen.getTitle().getString();
        return title.isEmpty() ? "Offscreen" : title;
    }

    static HostedWindow create(String title) {
        HostedWindow window = new HostedWindow(title, Game.newMouseHandler());
        try {
            //#if <=26.2
            window.window = GlfwWindow.create(title, DEFAULT_WIDTH, DEFAULT_HEIGHT, window);
            //#else
            window.window = SdlWindow.create(title, DEFAULT_WIDTH, DEFAULT_HEIGHT, window);
            //#endif
        } catch (Exception | LinkageError e) {
            Offscreen.LOGGER.error("Could not open a window", e);
            return null;
        }
        OPEN.add(window);
        return window;
    }

    /** The close button: every screen is closed top-down the way the player would close it, then the window goes. */
    static void close(HostedWindow window) {
        if (window.destroyed) return;
        if (HostScope.window() == window) {
            // Asked for by the window's own screen: wait until it has returned.
            window.closeRequested = true;
            return;
        }
        for (int left = window.screens.size(); left > 0 && !window.destroyed && !window.screens.isEmpty(); left--) {
            Screen top = window.screens.top();
            run(window, Screen::onClose);
            if (!window.destroyed && window.screens.top() == top) {
                // It did not close itself.
                HostScope.run(window, top, top::removed);
                if (window.destroyed) return;
                window.screens.pop();
                if (!window.screens.isEmpty()) show(window, window.screens.top());
            }
        }
        if (window.destroyed) return;
        // Screens that kept opening others: drop what is left.
        for (Screen screen : window.screens.topDown()) HostScope.run(window, screen, screen::removed);
        destroy(window);
    }

    static void destroy(HostedWindow window) {
        if (window.destroyed) return;
        window.destroyed = true;
        OPEN.remove(window);
        window.input.clear();
        if (window.target != null) window.target.destroyBuffers();
        window.target = null;
        Game.closeAtlas(window.itemAtlas);
        window.itemAtlas = null;
        // This can run inside a GLFW callback (leaving the world from a menu), where a window must not be destroyed.
        CLOSED.add(window.window);
    }

    // ---- running screens ----

    /** Runs {@code action} on the window's top screen in the window's scope, then follows what it did. */
    static boolean run(HostedWindow window, Consumer<Screen> action) {
        Screen top = window.screens.top();
        if (window.destroyed || top == null) return false;
        HostScope.Result result = HostScope.run(window, top, () -> action.accept(top));
        if (result.aborted() || result.failed()) return false;
        follow(window, result.screen());
        return true;
    }

    private static void follow(HostedWindow window, Screen after) {
        if (window.destroyed) return;
        // A death screen that opens belongs to the main window.
        boolean toMain = after != window.screens.top() && Game.isDeathScreen(after);
        switch (window.screens.apply(after, toMain)) {
            case REVEAL -> show(window, window.screens.top());
            case EMPTY -> destroy(window);
            default -> {
            }
        }
        if (toMain && !Game.isDeathScreen(Game.screen())) Game.openScreen(after);
    }

    /** Opens a screen in a window with the game's own call, so that it is laid out and mods hear of it. */
    static boolean show(HostedWindow window, Screen screen) {
        HostScope.Result result = HostScope.run(window, null, () -> Game.openScreen(screen));
        if (result.aborted() || window.destroyed) return false;
        // A listener may have put another screen in its place.
        if (result.screen() != null && result.screen() != screen) follow(window, result.screen());
        return !result.failed() && result.screen() != null;
    }

    // ---- per frame ----

    private static void update(HostedWindow window) {
        if (window.destroyed) return;
        syncSize(window);
        Runnable event;
        while (!window.destroyed && (event = window.input.poll()) != null) event.run();
        if (window.destroyed) return;
        if (window.closeRequested) {
            window.closeRequested = false;
            close(window);
            return;
        }
        if (window.moveRequested) {
            window.moveRequested = false;
            moveBack(window);
        }
        run(window, screen -> Game.mouseFrame(window.mouse));
        if (window.destroyed || window.window.minimized()) return;
        Config config = Offscreen.config();
        int fps = window.window.focused() ? config.focusedFps : config.unfocusedFps;
        if (window.pacer.due(System.currentTimeMillis(), fps)) render(window);
    }

    /** Lays the window's screen out again when the window or the GUI scale changed. */
    static void syncSize(HostedWindow window) {
        int width = window.window.width();
        int height = window.window.height();
        int framebufferWidth = window.window.framebufferWidth();
        int framebufferHeight = window.window.framebufferHeight();
        if (window.destroyed || width <= 0 || height <= 0 || framebufferWidth <= 0 || framebufferHeight <= 0) return;

        WindowState state = window.state;
        int oldWidth = state.guiScaledWidth;
        int oldHeight = state.guiScaledHeight;
        double oldScale = state.guiScale;
        state.width = width;
        state.height = height;
        state.framebufferWidth = framebufferWidth;
        state.framebufferHeight = framebufferHeight;
        HostScope.run(window, window.screens.top(), () -> Game.setGuiScale(Game.guiScaleFor()));
        if (window.destroyed) return;

        if (window.target == null || window.target.width != framebufferWidth
                || window.target.height != framebufferHeight) {
            if (window.target != null) window.target.destroyBuffers();
            window.target = Game.newTarget(framebufferWidth, framebufferHeight);
            window.pacer.reset();
        }
        if (state.guiScaledWidth != oldWidth || state.guiScaledHeight != oldHeight || state.guiScale != oldScale) {
            run(window, screen -> Game.resizeScreen(screen, state.guiScaledWidth, state.guiScaledHeight));
        }
    }

    private static void render(HostedWindow window) {
        Screen top = window.screens.top();
        if (top == null || window.target == null || Game.overlayShowing()) return;
        HostScope.Result result = HostScope.run(window, top, () -> {
            HostScope.dim(top);
            try {
                Game.drawScreen(window);
            } finally {
                HostScope.dim(null);
            }
        });
        if (result.aborted()) return;
        if (result.failed()) {
            // A half-drawn frame leaves the renderer's stacks dirty; drawing it again every frame would pile up.
            destroy(window);
            return;
        }
        follow(window, result.screen());
        if (!window.destroyed) window.window.present(window.target);
    }
}
