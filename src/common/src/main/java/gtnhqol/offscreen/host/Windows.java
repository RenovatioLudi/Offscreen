package gtnhqol.offscreen.host;

import gtnhqol.offscreen.Config;
import gtnhqol.offscreen.Offscreen;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AnvilScreen;
import net.minecraft.client.gui.screens.inventory.BeaconScreen;
//#if >=26.1.2
import net.minecraft.client.gui.screens.inventory.BookEditScreen;
import net.minecraft.client.gui.screens.inventory.BookSignScreen;
//#endif
//#if >=1.21.1
import net.minecraft.client.gui.screens.inventory.CrafterScreen;
//#endif
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.inventory.MerchantScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
//#if <=1.21.1
import net.minecraft.world.inventory.RecipeBookMenu;
//#endif
//#if <=26.2
import org.lwjgl.glfw.GLFW;
//#else
import org.lwjgl.sdl.SDLHints;
//#endif

/** The open windows and everything that happens to them. All of it runs on the client thread. */
public final class Windows {

    static final int DEFAULT_WIDTH = 1280;
    static final int DEFAULT_HEIGHT = 800;

    private static final List<HostedWindow> OPEN = new ArrayList<>();
    /** Operating system windows of closed windows, destroyed at the next frame (see {@link #destroy}). */
    private static final List<NativeWindow> CLOSED = new ArrayList<>();
    /** The main window's screen, when the move key has asked for it to move. */
    private static Screen leaving;
    private static LocalPlayer lastPlayer;
    private static boolean updating;
    //#if <=26.2
    /** The main window's "do not minimize on focus loss" setting before the first window opened; -1 when unset. */
    private static int autoIconify = -1;
    //#else
    private static boolean keptUp;
    /** The "minimize on focus loss" hint before the first window opened. */
    private static String minimizeHint;
    //#endif

    private Windows() {
    }

    public static boolean anyOpen() {
        return !OPEN.isEmpty();
    }

    static List<HostedWindow> open() {
        return new ArrayList<>(OPEN);
    }

    /**
     * The screen each window shows, for NEI, which autocrafts in the first that has a crafting grid. A screen whose
     * container is not the open one is left out: the server drops its clicks. So are all of them while the game
     * window shows the inventory over a window's container: a click from here would close that container and land in
     * the inventory on the same slot number (see {@link #usingInventory}).
     */
    static List<Screen> liveScreens() {
        List<Screen> screens = new ArrayList<>();
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return screens;
        if (!HostScope.active() && Game.screen() instanceof InventoryScreen && hosted(player)) return screens;
        for (HostedWindow window : OPEN) {
            Screen top = window.screens.top();
            if (top == null) continue;
            AbstractContainerMenu menu = Game.menuOf(top);
            if (menu == null || menu == player.containerMenu) screens.add(top);
        }
        return screens;
    }

    static boolean inWindow(Screen screen) {
        for (HostedWindow window : OPEN) {
            if (window.screens.topDown().contains(screen)) return true;
        }
        return false;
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
        HostScope.runLater();
        if (leaving != null) {
            Screen screen = leaving;
            leaving = null;
            if (inWorld() && Game.screen() == screen) moveOut(screen);
        }
        if (OPEN.isEmpty()) {
            lastPlayer = null;
            return;
        }
        if (!inWorld()) {
            leaveWorld();
            return;
        }
        playerChanged();
        updating = true;
        try {
            for (HostedWindow window : open()) update(window);
        } finally {
            updating = false;
        }
        if (HostScope.takeMainResize()) Game.resizeMain();
        HostScope.runLater();
    }

    /**
     * A new player object (another dimension, a respawn) has a new inventory menu with the old one's number. An
     * inventory screen left on the old menu would show one thing and click another, so its window goes.
     */
    private static void playerChanged() {
        LocalPlayer player = Game.mc().player;
        LocalPlayer old = lastPlayer;
        lastPlayer = player;
        if (old == null || old == player) return;
        for (HostedWindow window : open()) {
            for (Screen screen : window.screens.topDown()) {
                if (Game.menuOf(screen) == old.inventoryMenu || screen instanceof CreativeModeInventoryScreen) {
                    destroy(window);
                    break;
                }
            }
        }
    }

    /** After each game tick: each hosted screen ticks. */
    public static void tick() {
        if (OPEN.isEmpty() || HostScope.active()) return;
        if (!inWorld()) {
            leaveWorld();
            return;
        }
        for (HostedWindow window : open()) {
            run(window, screen -> {
                Offscreen.beforeTick.accept(screen);
                screen.tick();
                Offscreen.afterTick.accept(screen);
            });
        }
    }

    /**
     * The world is being left, or the game is closing: every window goes and its screens are not closed. A screen in
     * a window can cause this itself, so the main window is put back first and takes whatever comes next.
     */
    public static void leaveWorld() {
        leaving = null;
        lastPlayer = null;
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
        // A death screen left behind in a window would still offer to leave the world after the respawn.
        if (screen == null || Game.isDeathScreen(screen) || Game.isRebindingKey(screen)) return false;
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
        AbstractContainerMenu menu = Game.menuOf(Game.screen());
        if (menu == null || menu == player.containerMenu) return false;
        // In the main window this is only for an inventory closed while a window shows a container, which stays.
        boolean ownInventory = menu == player.inventoryMenu
                || Game.screen() instanceof CreativeModeInventoryScreen;
        if (!HostScope.active() && !(ownInventory && hosted(player))) return false;
        Game.openScreen(null);
        return true;
    }

    /** True when a window shows the container the player has open (never the player's own inventory). */
    private static boolean hosted(LocalPlayer player) {
        if (player.containerMenu.containerId == 0) return false;
        for (HostedWindow window : OPEN) {
            for (Screen screen : window.screens.topDown()) {
                if (Game.menuOf(screen) == player.containerMenu) return true;
            }
        }
        return false;
    }

    /**
     * Some screens set the player's open container from the client as they open or are laid out: the recipe book up
     * to 1.21.1, the inventory on 26.4, the creative inventory on all. The server does not hear of it, so the
     * container it has open would be lost, and a closed one would pass for open.
     *
     * @return true when the open container must stay as it is
     */
    public static boolean keepsContainer(Player player, AbstractContainerMenu menu) {
        if (!anyOpen() || menu == player.containerMenu) return false;
        return menu.containerId != 0 || HostScope.active()
                || player instanceof LocalPlayer local && hosted(local);
    }

    //#if <=1.21.1
    /** The recipe book casts the open container to its screen's kind, which a kept container is not. */
    public static AbstractContainerMenu recipeMenu(AbstractContainerMenu open) {
        AbstractContainerMenu menu = Game.menuOf(Game.screen());
        return menu instanceof RecipeBookMenu ? menu : open;
    }
    //#endif

    /**
     * The server has closed the open container. When a window shows it, the main window's screen (chat, a menu) is
     * not that container and stays.
     *
     * @return true when this has been dealt with
     */
    public static boolean closedByServer(LocalPlayer player) {
        if (!hosted(player) || Game.menuOf(Game.screen()) == player.containerMenu) return false;
        player.containerMenu = player.inventoryMenu;
        return true;
    }

    /**
     * An inventory screen is about to act on the server. It only can with no container open, so one that a window
     * shows is closed first. Until then both work, as in the 1.7.10 mod, where the inventory's clicks do not.
     *
     * @return the container number to act on
     */
    public static int usingInventory(int containerId) {
        LocalPlayer player = Game.mc().player;
        if (player == null || !(Game.screen() instanceof InventoryScreen) || !hosted(player)) return containerId;
        Game.dropContainer(player);
        return player.inventoryMenu.containerId;
    }

    /**
     * True while the acting hosted screen must send nothing: its container is closed, or it is the player's inventory
     * and the game has another container open, into which a clicked recipe would be placed.
     */
    public static boolean closedScreenActing() {
        if (!HostScope.active()) return false;
        Screen screen = Game.screen();
        LocalPlayer player = Game.mc().player;
        return showsClosedContainer(screen) || screen instanceof InventoryScreen && player != null
                && player.containerMenu != player.inventoryMenu && !hosted(player);
    }

    /** True for a container screen whose container the player no longer has open. */
    static boolean showsClosedContainer(Screen screen) {
        LocalPlayer player = Game.mc().player;
        AbstractContainerMenu menu = Game.menuOf(screen);
        // The server numbers its containers from 1. The creative inventory and menus that only a client has are 0.
        return player != null && menu != null && menu.containerId > 0 && menu != player.containerMenu;
    }

    /**
     * Merchant, anvil and beacon packets name no container, and a crafter switches a slot off before it tells the
     * server, so one of these with a closed container gets no input.
     */
    static boolean sendsStalePackets(Screen screen) {
        boolean kind = screen instanceof MerchantScreen || screen instanceof AnvilScreen
                || screen instanceof BeaconScreen;
        //#if >=1.21.1
        kind |= screen instanceof CrafterScreen;
        //#endif
        return kind && showsClosedContainer(screen);
    }

    /** Runs a packet handler again with each window's screen in place: the game tells only the main window's. */
    public static void replay(Runnable handler) {
        if (HostScope.active()) return;
        for (HostedWindow window : open()) run(window, screen -> handler.run());
    }

    /** As {@link #replay}, for the windows that show the open container: a ghost recipe is laid out on its slots. */
    public static void replayOnContainer(Runnable handler) {
        LocalPlayer player = Game.mc().player;
        if (HostScope.active() || player == null) return;
        for (HostedWindow window : open()) {
            if (Game.menuOf(window.screens.top()) == player.containerMenu) run(window, screen -> handler.run());
        }
    }

    // ---- moving screens ----

    /** The main window's screen to a new window. It is not closed, so a container stays open on the server. */
    private static void moveOut(Screen screen) {
        HostedWindow window = create(titleOf(screen), false);
        if (window == null) return;
        releaseCreativeMenu(screen);
        // Popup screens under this one go with it; closing the main screen would remove them.
        window.layers = Game.layers();
        Game.setLayers(List.of());
        Game.setScreenField(null);
        // With no screen in place, the game's own "close screen" call grabs the mouse and resumes sounds.
        Game.openScreen(null);
        window.screens.push(screen);
        syncSize(window);
    }

    /** The top screen of a window back to the main window, if the main window has no screen. */
    static void moveBack(HostedWindow window) {
        if (Game.screen() != null || !inWorld() || window.screens.isEmpty()) return;
        // A closed container stays where it is: the main window does not guard against using it.
        if (showsClosedContainer(window.screens.top())) return;
        Screen screen = window.screens.pop();
        Game.keepingTextFocus(screen, () -> {
            Game.openScreen(screen);
            Game.refill(screen);
        });
        if (Game.screen() != screen) {
            // A mod refused it: it stays in its window.
            if (Game.screen() != null) Game.openScreen(null);
            window.screens.push(screen);
            return;
        }
        Game.setLayers(window.layers);
        window.layers = new ArrayList<>();
        if (window.screens.isEmpty()) {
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

    /**
     * @param later open the operating system window after the next frame: the caller may be inside a GLFW callback,
     *              where that is not allowed
     * @return null when the window could not be opened
     */
    static HostedWindow create(String title, boolean later) {
        NeiCompat.register();
        HostedWindow window = new HostedWindow(title, Game.newMouseHandler());
        window.window = new PendingWindow(DEFAULT_WIDTH, DEFAULT_HEIGHT);
        OPEN.add(window);
        return later || open(window) ? window : null;
    }

    /** Gives a window its operating system window; destroys it when that fails. */
    private static boolean open(HostedWindow window) {
        PendingWindow pending = (PendingWindow) window.window;
        try {
            //#if <=26.2
            window.window = GlfwWindow.create(window.nativeTitle(), pending.width(), pending.height(), window);
            keepMainWindowUp(true);
            //#else
            window.window = SdlWindow.create(window.nativeTitle(), pending.width(), pending.height(), window);
            keepMainWindowUp(true);
            //#endif
            return true;
        } catch (Exception | LinkageError e) {
            Offscreen.LOGGER.error("Could not open a window", e);
            destroy(window);
            return false;
        }
    }

    //#if <=26.2
    /** A fullscreen GLFW window minimizes when it loses focus, which a click into one of ours would do. */
    private static void keepMainWindowUp(boolean up) {
        long main = HostScope.mainHandle();
        if (up && autoIconify < 0) {
            autoIconify = GLFW.glfwGetWindowAttrib(main, GLFW.GLFW_AUTO_ICONIFY);
            GLFW.glfwSetWindowAttrib(main, GLFW.GLFW_AUTO_ICONIFY, GLFW.GLFW_FALSE);
        } else if (!up && autoIconify >= 0) {
            GLFW.glfwSetWindowAttrib(main, GLFW.GLFW_AUTO_ICONIFY, autoIconify);
            autoIconify = -1;
        }
    }
    //#else
    /** A fullscreen window minimizes when it loses focus, which a click into one of ours would do. 26.4 lets it. */
    private static void keepMainWindowUp(boolean up) {
        if (up == keptUp) return;
        keptUp = up;
        String hint = "SDL_VIDEO_MINIMIZE_ON_FOCUS_LOSS";
        if (up) {
            minimizeHint = SDLHints.SDL_GetHint(hint);
            SDLHints.SDL_SetHint(hint, "0");
        } else if (minimizeHint != null) {
            SDLHints.SDL_SetHint(hint, minimizeHint);
        } else {
            SDLHints.SDL_ResetHint(hint);
        }
    }
    //#endif

    /** The close button: every screen is closed top-down the way the player would close it, then the window goes. */
    static void close(HostedWindow window) {
        if (window.destroyed) return;
        if (HostScope.window() == window) {
            // Asked for by the window's own screen: wait until it has returned.
            window.closeRequested = true;
            return;
        }
        List<Screen> closing = window.screens.topDown();
        // A screen may open its parent as it closes, so this can take more steps than there are screens now.
        for (int left = 16; left > 0 && !window.destroyed && !window.screens.isEmpty(); left--) {
            Screen top = window.screens.top();
            run(window, Screen::onClose);
            if (!window.destroyed && window.screens.top() == top) {
                // It did not close itself.
                HostScope.run(window, top, top::removed);
                if (window.destroyed) break;
                window.screens.pop();
                if (!window.screens.isEmpty()) show(window, window.screens.top());
            }
        }
        if (!window.destroyed) {
            // Screens that kept opening others: drop what is left.
            for (Screen screen : window.screens.topDown()) HostScope.run(window, screen, screen::removed);
        }
        releaseContainer(closing);
        destroy(window);
    }

    /** Closes the container on the server when one of these screens, which are going away, still shows it. */
    private static void releaseContainer(List<Screen> screens) {
        if (!inWorld()) return;
        LocalPlayer player = Game.mc().player;
        if (player.containerMenu.containerId == 0) return;
        for (Screen screen : screens) {
            if (Game.menuOf(screen) == player.containerMenu) {
                Game.dropContainer(player);
                return;
            }
        }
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
        if (OPEN.isEmpty()) keepMainWindowUp(false);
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
        Screen top = window.screens.top();
        // The survival and creative inventories swap for each other when the game mode changes. Stacked, each would
        // open the other again as soon as it was closed.
        if (after != top && isInventory(top) && isInventory(after)) {
            releaseCreativeMenu(top);
            window.screens.pop();
            window.screens.push(after);
            return;
        }
        //#if >=26.1.2
        // In 1.7.10 signing is a page of the book screen, so closing it closes the book. Here it is a screen of its
        // own, and the book under it must not come back.
        if (after == null && top instanceof BookSignScreen) {
            window.screens.pop();
            if (window.screens.top() instanceof BookEditScreen) window.screens.pop();
            if (window.screens.isEmpty()) destroy(window);
            else show(window, window.screens.top());
            return;
        }
        //#endif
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

    /**
     * The creative inventory sets its own menu as the open one from the client. Left there, server slot updates would
     * be written into its item grid, and the survival inventory that replaces it would take no clicks.
     */
    private static void releaseCreativeMenu(Screen screen) {
        LocalPlayer player = Game.mc().player;
        if (screen instanceof CreativeModeInventoryScreen && player != null
                && player.containerMenu == Game.menuOf(screen)) {
            player.containerMenu = player.inventoryMenu;
        }
    }

    private static boolean isInventory(Screen screen) {
        return screen instanceof InventoryScreen || screen instanceof CreativeModeInventoryScreen;
    }

    /** Opens a screen in a window with the game's own call, so that it is laid out and mods hear of it. */
    static boolean show(HostedWindow window, Screen screen) {
        HostScope.Result result = HostScope.run(window, null, () -> {
            Game.openScreen(screen);
            Game.refill(screen);
        });
        if (result.aborted() || window.destroyed) return false;
        // A listener may have put another screen in its place.
        if (result.screen() != null && result.screen() != screen) follow(window, result.screen());
        return !result.failed() && result.screen() != null;
    }

    //#if >=26.1.2
    public static boolean anyShown() {
        for (HostedWindow window : open()) {
            if (!window.window.minimized()) return true;
        }
        return false;
    }
    //#endif

    //#if 26.4
    /** The slot buttons take the screen's menu, which is not the open container while a window's container is kept. */
    public static AbstractContainerMenu slotMenu(AbstractContainerMenu open) {
        AbstractContainerMenu menu = Game.menuOf(Game.screen());
        return menu != null ? menu : open;
    }
    //#endif

    // ---- per frame ----

    private static void update(HostedWindow window) {
        if (window.destroyed || window.window instanceof PendingWindow && !open(window)) return;
        syncSize(window);
        Runnable event;
        while (!window.destroyed && (event = window.input.poll()) != null) {
            //#if >=26.1.2
            // Using a window counts as playing, or the game slows both down as if the player had left.
            Game.mc().getFramerateLimitTracker().onInputReceived();
            //#endif
            event.run();
        }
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
        if (window.destroyed) return;
        window.setClosed(showsClosedContainer(window.screens.top()));
        if (window.window.minimized()) return;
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
            for (Screen layer : List.copyOf(window.layers)) {
                if (window.destroyed) return;
                HostScope.run(window, layer,
                        () -> Game.resizeScreen(layer, state.guiScaledWidth, state.guiScaledHeight));
            }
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
        Game.submitFrame();
        if (result.failed()) {
            // A half-drawn frame leaves the renderer's stacks dirty; drawing it again every frame would pile up.
            releaseContainer(window.screens.topDown());
            destroy(window);
            return;
        }
        follow(window, result.screen());
        if (!window.destroyed) window.window.present(window.target);
    }
}
