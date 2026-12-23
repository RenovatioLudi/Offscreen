package gtnhqol.offscreen.host;

import gtnhqol.offscreen.Offscreen;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import net.minecraft.client.MouseHandler;
//#if <=1.21.1
import net.minecraft.client.gui.GuiGraphics;
//#else
import net.minecraft.client.gui.GuiGraphicsExtractor;
//#endif
import net.minecraft.client.gui.screens.Screen;

/**
 * Runs code as if a hosted window were the game's window: the Window object's handle and size, the current screen and
 * the mouse handler are that window's while it runs, and are put back afterwards. The game's own input and drawing
 * code then works on the hosted screen unchanged. The mixins ask {@link #active()} to keep that code away from the
 * things that belong to the main window.
 */
public final class HostScope {

    /** What was in place before a scope was entered. */
    private static final class Frame {
        final WindowState window = new WindowState();
        final Screen screen;
        final MouseHandler mouse;
        final boolean windowActive;
        final List<Screen> layers = Game.layers();
        final HostedWindow outer;

        Frame(HostedWindow outer) {
            Game.readWindow(window);
            screen = Game.screen();
            mouse = Game.mouseHandler();
            windowActive = Game.windowActive();
            this.outer = outer;
        }

        void restore() {
            Game.writeWindow(window);
            Game.setMouseHandler(mouse);
            Game.setWindowActive(windowActive);
            Game.setScreenField(screen);
            Game.setLayers(layers);
        }
    }

    /**
     * @param screen  the current screen when the action finished
     * @param aborted the world was left while it ran, so nothing more may be done with the window
     * @param failed  the action threw
     */
    record Result(Screen screen, boolean aborted, boolean failed) {
    }

    private static final Deque<Frame> FRAMES = new ArrayDeque<>();
    private static HostedWindow window;
    private static Screen dimmed;
    private static boolean mainResize;
    private static final List<Runnable> LATER = new ArrayList<>();

    private HostScope() {
    }

    /** True while the game is running as a hosted window. */
    public static boolean active() {
        return !FRAMES.isEmpty();
    }

    static HostedWindow window() {
        return window;
    }

    /** Called as a screen starts to draw: the window's backdrop goes under the first one. */
    //#if <=1.21.1
    public static void drawBackdrop(GuiGraphics graphics) {
    //#else
    public static void drawBackdrop(GuiGraphicsExtractor graphics) {
    //#endif
        if (window == null || !window.backdropDue) return;
        window.backdropDue = false;
        if (window.backdrop != null) window.backdrop.accept(graphics);
    }

    /** True for the hosted screen being drawn, whose background dim is left out. */
    public static boolean isDimmed(Screen screen) {
        return screen != null && screen == dimmed;
    }

    static void dim(Screen screen) {
        dimmed = screen;
    }

    /** A hosted screen asked for the main window to be laid out again; it is done once the scope is left. */
    public static void requestMainResize() {
        mainResize = true;
    }

    static boolean takeMainResize() {
        boolean wanted = mainResize;
        mainResize = false;
        return wanted;
    }

    /** The main window's handle, also while a hosted window is in place. */
    static long mainHandle() {
        Frame outermost = FRAMES.peekLast();
        return outermost == null ? Game.currentHandle() : outermost.window.handle;
    }

    /** Something a hosted screen asked of the game's window; it is done once the main window is back in place. */
    public static void later(Runnable action) {
        LATER.add(action);
    }

    static void runLater() {
        if (LATER.isEmpty()) return;
        List<Runnable> actions = List.copyOf(LATER);
        LATER.clear();
        actions.forEach(Runnable::run);
    }

    static Result run(HostedWindow target, Screen current, Runnable action) {
        Frame frame = new Frame(window);
        FRAMES.push(frame);
        window = target;
        boolean failed = false;
        boolean aborted = false;
        Screen after = null;
        try {
            apply(target, current);
            action.run();
        } catch (Exception | LinkageError | AssertionError | StackOverflowError e) {
            failed = true;
            Offscreen.LOGGER.error("A screen in an Offscreen window failed", e);
        } finally {
            if (FRAMES.peek() == frame) {
                after = Game.screen();
                // The action may have set the GUI scale or the cursor.
                Game.readWindow(target.state);
                target.layers = Game.layers();
                FRAMES.pop();
                frame.restore();
                window = frame.outer;
            } else {
                aborted = true;
            }
        }
        return new Result(after, aborted, failed);
    }

    private static void apply(HostedWindow target, Screen current) {
        target.state.handle = target.window.handle();
        target.state.focused = true;
        target.state.iconified = false;
        Game.writeWindow(target.state);
        Game.setMouseHandler(target.mouse);
        Game.setWindowActive(true);
        Game.setScreenField(current);
        Game.setLayers(target.layers);
    }

    /** Puts the main window back at once, however deep the scopes are. */
    static void abort() {
        Frame outermost = FRAMES.peekLast();
        if (outermost == null) return;
        outermost.restore();
        FRAMES.clear();
        window = null;
        dimmed = null;
    }
}
