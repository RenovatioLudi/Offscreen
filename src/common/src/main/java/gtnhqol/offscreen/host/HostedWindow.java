package gtnhqol.offscreen.host;

import com.mojang.blaze3d.pipeline.RenderTarget;
import gtnhqol.offscreen.api.OffscreenWindow;
import gtnhqol.offscreen.core.HeldButtons;
import gtnhqol.offscreen.core.Pacer;
import gtnhqol.offscreen.core.ScreenStack;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.MouseHandler;
//#if <=1.21.1
import net.minecraft.client.gui.GuiGraphics;
//#else
import net.minecraft.client.gui.GuiGraphicsExtractor;
//#endif
import net.minecraft.client.gui.screens.Screen;

/**
 * One window and what belongs to it. Events arrive from the operating system window while the game polls, and are
 * queued; {@link Windows#frame} runs them in the window's scope.
 */
final class HostedWindow implements OffscreenWindow, NativeWindow.Events {

    /** RGBA behind the screen, as in the 1.7.10 mod. */
    static final float[] DEFAULT_CLEAR = {0.08f, 0.09f, 0.11f, 1.0f};
    /** Behind a screen whose container is closed, so that it does not pass for a live one. */
    private static final float[] CLOSED_CLEAR = {0.28f, 0.05f, 0.05f, 1.0f};

    private static int nextId = 1;

    private final int id = nextId++;
    NativeWindow window;
    final MouseHandler mouse;
    final ScreenStack<Screen> screens = new ScreenStack<>();
    final Deque<Runnable> input = new ArrayDeque<>();
    final Pacer pacer = new Pacer();
    private final HeldButtons held = new HeldButtons();
    /** The window fields the game sees while running as this window. */
    final WindowState state = new WindowState();
    RenderTarget target;
    float[] clearColor = DEFAULT_CLEAR.clone();
    /** Another mod's drawing behind the screens, or null. */
    //#if <=1.21.1
    Consumer<GuiGraphics> backdrop;
    //#else
    Consumer<GuiGraphicsExtractor> backdrop;
    //#endif
    /** Set while the window is being drawn and no screen has started to. */
    boolean backdropDue;
    String title;
    Object itemAtlas;
    int itemAtlasScale;
    boolean closeRequested;
    boolean moveRequested;
    boolean destroyed;
    /** The shown container is closed: the window only shows what was in it. */
    private boolean closed;
    /** The popup screens under this window's current one (Forge and NeoForge), bottom first. */
    List<Screen> layers = new ArrayList<>();
    /** The character the move key types, which follows the key event, must not reach the screen. */
    private boolean swallowCharacter;
    private double mouseX;
    private double mouseY;
    private boolean mouseSeen;

    HostedWindow(String title, MouseHandler mouse) {
        this.title = title;
        this.mouse = mouse;
    }

    @Override
    public int id() {
        return id;
    }

    @Override
    public String title() {
        return title;
    }

    @Override
    public boolean isOpen() {
        return !destroyed;
    }

    String nativeTitle() {
        return closed ? title + " (closed)" : title;
    }

    float[] background() {
        return closed ? CLOSED_CLEAR : clearColor;
    }

    void setClosed(boolean closed) {
        if (this.closed == closed) return;
        this.closed = closed;
        window.setTitle(nativeTitle());
        pacer.reset();
    }

    @Override
    public boolean isFocused() {
        return !destroyed && window.focused();
    }

    @Override
    public int getPixelWidth() {
        return destroyed ? 0 : window.framebufferWidth();
    }

    @Override
    public int getPixelHeight() {
        return destroyed ? 0 : window.framebufferHeight();
    }

    private void queue(Runnable action) {
        input.add(() -> Windows.run(this, screen -> action.run()));
    }

    /** Input that could send a packet: a screen left over from a closed container does not get it. */
    private void queueAction(Runnable action) {
        input.add(() -> Windows.run(this, screen -> {
            if (!Windows.sendsStalePackets(screen)) action.run();
        }));
    }

    @Override
    public void move(double x, double y) {
        double dx = mouseSeen ? x - mouseX : 0;
        double dy = mouseSeen ? y - mouseY : 0;
        mouseX = x;
        mouseY = y;
        mouseSeen = true;
        queue(() -> Game.mouseMove(mouse, x, y, dx, dy));
    }

    @Override
    public void button(int button, int action, int mods) {
        // Losing focus releases the held buttons, and GLFW then reports the same releases itself.
        if (!held.set(button, action != 0) && action == 0) return;
        if (action == 0) queue(() -> Game.mouseButton(mouse, button, action, mods));
        else queueAction(() -> Game.mouseButton(mouse, button, action, mods));
    }

    @Override
    public void scroll(double x, double y) {
        queue(() -> Game.mouseScroll(mouse, x, y));
    }

    @Override
    public void key(int key, int scancode, int action, int mods) {
        Screen top = screens.top();
        // A modifier the key is bound with has to be read from this window's keyboard.
        boolean move = Game.asWindow(window.handle(), () -> Game.isMoveKey(key, scancode, mods))
                && !(top != null && Game.isRebindingKey(top));
        if (action == 1) swallowCharacter = move;
        if (move) {
            // The screen never sees the move key, pressed, repeated or released.
            if (action == 1) input.add(() -> moveRequested = true);
        } else if (Game.isFullscreenKey(key, scancode, mods)) {
            // Fullscreen is the main window's, so it must not run with this window's handle in place.
            if (action == 1) input.add(Game::toggleFullscreen);
        } else if (Game.isCloseKey(key, scancode, mods)) {
            queue(() -> Game.key(key, scancode, action, mods));
        } else {
            queueAction(() -> Game.key(key, scancode, action, mods));
        }
    }

    @Override
    public void character(int codepoint, int mods) {
        if (swallowCharacter) swallowCharacter = false;
        else queueAction(() -> Game.character(codepoint, mods));
    }

    @Override
    public void focus(boolean focused) {
        if (focused) return;
        // A drag would never see its button come up.
        for (int button : held.drain()) queue(() -> Game.mouseButton(mouse, button, 0, 0));
    }

    @Override
    public void closeRequested() {
        closeRequested = true;
    }
}
