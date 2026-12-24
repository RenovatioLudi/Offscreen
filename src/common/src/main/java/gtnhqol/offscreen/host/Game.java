package gtnhqol.offscreen.host;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
//#if 1.20.1
import com.mojang.blaze3d.vertex.PoseStack;
//#endif
import com.mojang.blaze3d.platform.InputConstants;
//#if 26.2
import com.mojang.blaze3d.GpuFormat;
//#elif >=26.3
import com.mojang.renderpearl.api.GpuFormat;
//#endif
import gtnhqol.offscreen.Offscreen;
//#if >=26.1.2
import gtnhqol.offscreen.mixin.GameRendererAccessor;
//#endif
//#if >=26.1.2
import gtnhqol.offscreen.mixin.GuiRendererAccessor;
//#endif
//#if >=26.2
import gtnhqol.offscreen.mixin.GuiAccessor;
//#endif
import gtnhqol.offscreen.mixin.KeyboardHandlerAccessor;
import gtnhqol.offscreen.mixin.MinecraftAccessor;
import gtnhqol.offscreen.mixin.MouseHandlerAccessor;
import gtnhqol.offscreen.mixin.WindowAccessor;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
//#if >=26.1.2
import net.minecraft.client.DeltaTracker;
//#endif
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
//#if 1.20.1
import net.minecraft.Util;
//#endif
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AnvilScreen;
import net.minecraft.client.gui.screens.inventory.CommandBlockEditScreen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.world.inventory.AbstractContainerMenu;
//#if 1.20.1
import net.minecraft.client.gui.screens.controls.KeyBindsScreen;
//#else
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;
//#endif
//#if >=26.1.2
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonInfo;
//#endif

/** The calls into Minecraft that differ between the versions. */
public final class Game {

    private Game() {
    }

    static Minecraft mc() {
        return Minecraft.getInstance();
    }

    /** The handle on the game's Window object: the main window's, or in a window's scope that window's. */
    public static long currentHandle() {
        //#if <=1.21.1
        return mc().getWindow().getWindow();
        //#else
        return mc().getWindow().handle();
        //#endif
    }

    static Screen screen() {
        //#if <=26.1.2
        return mc().screen;
        //#else
        return mc().gui.screen();
        //#endif
    }

    /** Sets the current screen with no events and no calls on either screen. */
    static void setScreenField(Screen screen) {
        //#if <=26.1.2
        mc().screen = screen;
        //#else
        ((GuiAccessor) mc().gui).offscreen$setScreenField(screen);
        //#endif
    }

    /** The game's own "open screen" call. */
    static void openScreen(Screen screen) {
        //#if <=26.1.2
        mc().setScreen(screen);
        //#else
        mc().gui.setScreen(screen);
        //#endif
    }

    static boolean overlayShowing() {
        //#if <=26.1.2
        return mc().getOverlay() != null;
        //#else
        return mc().gui.overlay() != null;
        //#endif
    }

    static void submitFrame() {
        //#if >=26.2
        // Every GUI render takes a slot of a ring buffer that the next submit frees. Three hosted renders in one
        // frame with no submit between them would end in the game waiting on a slot it has not submitted.
        RenderSystem.getDevice().createCommandEncoder().submit();
        //#endif
    }

    /** The container a screen shows, or null. */
    static AbstractContainerMenu menuOf(Screen screen) {
        return screen instanceof MenuAccess<?> access ? access.getMenu() : null;
    }

    /** Tells the server the open container is closed, without touching any screen. */
    static void dropContainer(LocalPlayer player) {
        player.connection.send(new ServerboundContainerClosePacket(player.containerMenu.containerId));
        player.containerMenu = player.inventoryMenu;
    }

    /** The popup screens under the current one, bottom first; a copy. */
    static List<Screen> layers() {
        List<Screen> layers = Offscreen.screenLayers.get();
        return layers == null ? new ArrayList<>() : new ArrayList<>(layers);
    }

    static void setLayers(List<Screen> screens) {
        List<Screen> layers = Offscreen.screenLayers.get();
        if (layers == null) return;
        layers.clear();
        layers.addAll(screens);
    }

    /** Asks while the game's window handle is {@code handle}: for code that reads the keyboard of "the window". */
    static boolean asWindow(long handle, BooleanSupplier question) {
        WindowAccessor w = (WindowAccessor) (Object) mc().getWindow();
        long before = w.offscreen$handle();
        w.offscreen$setHandle(handle);
        try {
            return question.getAsBoolean();
        } finally {
            w.offscreen$setHandle(before);
        }
    }

    /** Escape or the inventory key: what closes a screen. */
    static boolean isCloseKey(int key, int scancode, int mods) {
        //#if <=1.21.1
        return key == InputConstants.KEY_ESCAPE || mc().options.keyInventory.matches(key, scancode);
        //#else
        return key == InputConstants.KEY_ESCAPE || mc().options.keyInventory.matches(keyEvent(key, scancode, mods, 1));
        //#endif
    }

    static boolean isDeathScreen(Screen screen) {
        return screen instanceof DeathScreen || screen instanceof DeathScreen.TitleConfirmScreen;
    }

    /** The command block screen is filled by a packet, not by its setup, so opening it again leaves it empty. */
    static void refill(Screen screen) {
        if (screen instanceof CommandBlockEditScreen command) command.updateGui();
    }

    /** The controls screen, waiting for the key to bind. */
    static boolean isRebindingKey(Screen screen) {
        return screen instanceof KeyBindsScreen keys && keys.selectedKey != null;
    }

    static void resizeScreen(Screen screen, int width, int height) {
        keepingTextFocus(screen, () -> {
            //#if <=1.21.1
            screen.resize(mc(), width, height);
            //#else
            screen.resize(width, height);
            //#endif
        });
    }

    /**
     * Runs a new layout and keeps what is being typed. The layout makes new widgets: 26.4 only focuses the anvil's name
     * field when the item is put in, 1.20.1 only makes it writable then, and opening the anvil again empties it.
     */
    static void keepingTextFocus(Screen screen, Runnable layout) {
        int focused = screen.getFocused() instanceof EditBox box && box.canConsumeInput()
                ? screen.children().indexOf(box) : -1;
        EditBox name = anvilName(screen);
        String typed = name == null ? "" : name.getValue();
        layout.run();
        EditBox fresh = anvilName(screen);
        if (name != null && fresh != null) {
            fresh.setEditable(true);
            if (!fresh.getValue().equals(typed)) fresh.setValue(typed);
        }
        if (focused >= 0 && focused < screen.children().size()
                && screen.children().get(focused) instanceof EditBox box) {
            screen.setFocused(box);
        }
    }

    /** The name field of an anvil with something in it to name, else null. */
    private static EditBox anvilName(Screen screen) {
        if (screen instanceof AnvilScreen anvil && anvil.getMenu().getSlot(0).hasItem()) {
            for (Object child : anvil.children()) {
                if (child instanceof EditBox box) return box;
            }
        }
        return null;
    }

    /** The main window's own "my size or GUI scale changed" handling. */
    static void resizeMain() {
        //#if <=1.21.1
        mc().resizeDisplay();
        //#else
        mc().resizeGui();
        //#endif
    }

    static int guiScaleFor() {
        return mc().getWindow().calculateScale(mc().options.guiScale().get(), mc().isEnforceUnicode());
    }

    static void setGuiScale(int scale) {
        mc().getWindow().setGuiScale(scale);
    }

    static boolean vsync() {
        return mc().options.enableVsync().get();
    }

    static void toggleFullscreen() {
        //#if <=26.1.2
        mc().getWindow().toggleFullScreen();
        mc().options.fullscreen().set(mc().getWindow().isFullscreen());
        //#else
        ((MinecraftAccessor) mc()).offscreen$toggleFullscreen();
        //#endif
    }

    // ---- the window fields ----

    static void readWindow(WindowState into) {
        WindowAccessor w = (WindowAccessor) (Object) mc().getWindow();
        into.handle = w.offscreen$handle();
        into.width = w.offscreen$width();
        into.height = w.offscreen$height();
        into.framebufferWidth = w.offscreen$framebufferWidth();
        into.framebufferHeight = w.offscreen$framebufferHeight();
        into.guiScaledWidth = w.offscreen$guiScaledWidth();
        into.guiScaledHeight = w.offscreen$guiScaledHeight();
        into.guiScale = w.offscreen$guiScale();
        //#if >=26.1.2
        into.focused = w.offscreen$focused();
        into.iconified = w.offscreen$iconified();
        into.cursor = w.offscreen$currentCursor();
        //#endif
    }

    static void writeWindow(WindowState from) {
        WindowAccessor w = (WindowAccessor) (Object) mc().getWindow();
        w.offscreen$setHandle(from.handle);
        w.offscreen$setWidth(from.width);
        w.offscreen$setHeight(from.height);
        w.offscreen$setFramebufferWidth(from.framebufferWidth);
        w.offscreen$setFramebufferHeight(from.framebufferHeight);
        w.offscreen$setGuiScaledWidth(from.guiScaledWidth);
        w.offscreen$setGuiScaledHeight(from.guiScaledHeight);
        //#if <=1.21.1
        w.offscreen$setGuiScale(from.guiScale);
        //#else
        w.offscreen$setGuiScale((int) from.guiScale);
        w.offscreen$setFocused(from.focused);
        w.offscreen$setIconified(from.iconified);
        //#endif
        // A null cursor means "not set yet", which makes the next selection apply it.
        //#if 26.1.2 26.2
        w.offscreen$setCurrentCursor((com.mojang.blaze3d.platform.cursor.CursorType) from.cursor);
        //#elif >=26.3
        // SDL's cursor is one for all windows, so the next selection always has to apply.
        w.offscreen$setCurrentCursor(null);
        //#endif
    }

    // ---- the mouse handler and focus ----

    static MouseHandler mouseHandler() {
        return mc().mouseHandler;
    }

    static void setMouseHandler(MouseHandler handler) {
        ((MinecraftAccessor) mc()).offscreen$setMouseHandler(handler);
    }

    /** A mouse handler for one window. The pointer is off the window until it first moves. */
    static MouseHandler newMouseHandler() {
        MouseHandler handler = new MouseHandler(mc());
        ((MouseHandlerAccessor) handler).offscreen$setXpos(-1000);
        ((MouseHandlerAccessor) handler).offscreen$setYpos(-1000);
        return handler;
    }

    /** Before 26.1 "the game window has focus" is a flag on the game; after that it is on the window. */
    static boolean windowActive() {
        //#if <=1.21.1
        return ((MinecraftAccessor) mc()).offscreen$windowActive();
        //#else
        return mc().getWindow().isFocused();
        //#endif
    }

    static void setWindowActive(boolean active) {
        //#if <=1.21.1
        ((MinecraftAccessor) mc()).offscreen$setWindowActive(active);
        //#endif
    }

    static void grabMouseIfActive() {
        if (windowActive()) mc().mouseHandler.grabMouse();
    }

    // ---- input, through the game's own handlers ----

    static void mouseMove(MouseHandler mouse, double x, double y, double dx, double dy) {
        //#if <=26.2
        ((MouseHandlerAccessor) mouse).offscreen$onMove(currentHandle(), x, y);
        //#else
        ((MouseHandlerAccessor) mouse).offscreen$onMove(currentHandle(), x, y, dx, dy);
        //#endif
    }

    static void mouseButton(MouseHandler mouse, int button, int action, int mods) {
        //#if <=1.21.1
        ((MouseHandlerAccessor) mouse).offscreen$onPress(currentHandle(), button, action, mods);
        //#else
        ((MouseHandlerAccessor) mouse).offscreen$onButton(currentHandle(), new MouseButtonInfo(button, mods), action);
        //#endif
    }

    static void mouseScroll(MouseHandler mouse, double x, double y) {
        ((MouseHandlerAccessor) mouse).offscreen$onScroll(currentHandle(), x, y);
    }

    /** From 1.21 on, moves and drags reach the screen once a frame instead of with each event. */
    static void mouseFrame(MouseHandler mouse) {
        //#if >=1.21.1
        mouse.handleAccumulatedMovement();
        //#endif
    }

    static void key(int key, int scancode, int action, int mods) {
        KeyboardHandlerAccessor keyboard = (KeyboardHandlerAccessor) mc().keyboardHandler;
        //#if <=1.21.1
        keyboard.offscreen$keyPress(currentHandle(), key, scancode, action, mods);
        //#else
        keyboard.offscreen$keyPress(currentHandle(), action, keyEvent(key, scancode, mods, action));
        //#endif
    }

    static void character(int codepoint, int mods) {
        KeyboardHandlerAccessor keyboard = (KeyboardHandlerAccessor) mc().keyboardHandler;
        //#if <=1.21.1
        keyboard.offscreen$charTyped(currentHandle(), codepoint, mods);
        //#else
        keyboard.offscreen$charTyped(currentHandle(), new CharacterEvent(codepoint));
        //#endif
    }

    //#if 26.1.2 26.2 26.3
    private static KeyEvent keyEvent(int key, int scancode, int mods, int action) {
        return new KeyEvent(key, scancode, mods);
    }
    //#elif >=26.4
    private static KeyEvent keyEvent(int key, int scancode, int mods, int action) {
        return new KeyEvent(key, scancode, mods, action != 0 && action != 1);
    }
    //#endif

    static boolean isMoveKey(int key, int scancode, int mods) {
        if (Offscreen.moveKey == null) return false;
        //#if <=1.21.1
        return Offscreen.moveKey.matches(key, scancode) && Offscreen.moveModifierHeld.getAsBoolean();
        //#else
        return Offscreen.moveKey.matches(keyEvent(key, scancode, mods, 1)) && Offscreen.moveModifierHeld.getAsBoolean();
        //#endif
    }

    static boolean isFullscreenKey(int key, int scancode, int mods) {
        //#if <=1.21.1
        return mc().options.keyFullscreen.matches(key, scancode);
        //#else
        return mc().options.keyFullscreen.matches(keyEvent(key, scancode, mods, 1));
        //#endif
    }

    // ---- drawing ----

    static RenderTarget newTarget(int width, int height) {
        //#if <=1.21.1
        return new TextureTarget(width, height, true, Minecraft.ON_OSX);
        //#elif 26.1.2
        return new TextureTarget("offscreen", width, height, true);
        //#elif 26.2
        return new TextureTarget("offscreen", width, height, true, GpuFormat.RGBA8_UNORM);
        //#else
        return new TextureTarget("offscreen", width, height, GpuFormat.RGBA8_UNORM, GpuFormat.D32_FLOAT);
        //#endif
    }

    private static RenderTarget mainTarget() {
        //#if <=26.1.2
        return mc().getMainRenderTarget();
        //#else
        return mc().gameRenderer.mainRenderTarget();
        //#endif
    }

    private static void setMainTarget(RenderTarget target) {
        //#if <=26.1.2
        ((MinecraftAccessor) mc()).offscreen$setMainRenderTarget(target);
        //#else
        ((GameRendererAccessor) mc().gameRenderer).offscreen$setMainRenderTarget(target);
        //#endif
    }

    /**
     * Draws the current screen into {@code window}'s target with the game's own GUI code, so that everything other
     * mods add to a screen is drawn too. No world, no HUD. Call inside the window's scope.
     */
    static void drawScreen(HostedWindow window) {
        RenderTarget main = mainTarget();
        setMainTarget(window.target);
        //#if >=26.1.2
        // The item atlas is rebuilt when the GUI scale changes, so each window keeps its own.
        GuiRendererAccessor gui = (GuiRendererAccessor) ((GameRendererAccessor) mc().gameRenderer).offscreen$guiRenderer();
        Object mainAtlas = gui.offscreen$itemAtlas();
        int mainScale = gui.offscreen$cachedGuiScale();
        gui.offscreen$setItemAtlas((net.minecraft.client.gui.render.GuiItemAtlas) window.itemAtlas);
        gui.offscreen$setCachedGuiScale(window.itemAtlasScale);
        //#endif
        boolean drawn = false;
        try {
            window.backdropDue = true;
            float[] color = window.background();
            //#if <=1.21.1
            window.target.setClearColor(color[0], color[1], color[2], color[3]);
            window.target.clear(Minecraft.ON_OSX);
            window.target.bindWrite(true);
            //#endif
            //#if 1.20.1
            mc().gameRenderer.render(mc().getFrameTime(), Util.getNanos(), false);
            //#elif 1.21.1
            mc().gameRenderer.render(mc().getTimer(), false);
            //#else
            DeltaTracker delta = mc().getDeltaTracker();
            mc().gameRenderer.extract(delta, false);
            //#endif
            //#if 26.1.2
            mc().gameRenderer.getGameRenderState().guiRenderState.clearColorOverride =
                    Math.round(color[3] * 255) << 24 | Math.round(color[0] * 255) << 16
                            | Math.round(color[1] * 255) << 8 | Math.round(color[2] * 255);
            mc().gameRenderer.render(delta, false);
            //#elif 26.2
            mc().gameRenderer.gameRenderState().guiRenderState.clearColorOverride.set(color[0], color[1], color[2], color[3]);
            mc().gameRenderer.render(delta, false);
            //#elif >=26.3
            mc().gameRenderer.gameRenderState().guiRenderState.clearColorOverride.set(color[0], color[1], color[2], color[3]);
            mc().gameRenderer.render();
            //#endif
            drawn = true;
        } finally {
            window.backdropDue = false;
            //#if <=1.21.1
            // A screen that threw half way through drawing must not leave the main window clipped or moved.
            RenderSystem.disableScissor();
            if (!drawn) resetModelView();
            window.target.unbindWrite();
            //#else
            window.itemAtlas = gui.offscreen$itemAtlas();
            window.itemAtlasScale = gui.offscreen$cachedGuiScale();
            gui.offscreen$setItemAtlas((net.minecraft.client.gui.render.GuiItemAtlas) mainAtlas);
            gui.offscreen$setCachedGuiScale(mainScale);
            //#endif
            setMainTarget(main);
            //#if <=1.21.1
            main.bindWrite(true);
            //#endif
        }
    }

    // The game pops what it pushed around a screen only when the screen returns.
    //#if 1.20.1
    private static void resetModelView() {
        PoseStack stack = RenderSystem.getModelViewStack();
        while (!stack.clear()) stack.popPose();
        stack.setIdentity();
        RenderSystem.applyModelViewMatrix();
    }
    //#elif 1.21.1
    private static void resetModelView() {
        RenderSystem.getModelViewStack().clear();
        RenderSystem.applyModelViewMatrix();
    }
    //#endif

    static void closeAtlas(Object atlas) {
        if (atlas instanceof AutoCloseable closeable) {
            try {
                closeable.close();
            } catch (Exception e) {
                Offscreen.LOGGER.debug("Could not close an item atlas", e);
            }
        }
    }
}
