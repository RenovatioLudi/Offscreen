package gtnhqol.offscreen.host;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.device.GpuSurface;
import gtnhqol.offscreen.Offscreen;
import gtnhqol.offscreen.mixin.GlDeviceAccessor;
import java.nio.IntBuffer;
import java.util.HashMap;
import java.util.Map;
import java.util.function.BooleanSupplier;
import net.minecraft.client.Minecraft;
//#if 26.3
import net.minecraft.client.input.InputQuirks;
//#endif
import org.lwjgl.sdl.SDLError;
import org.lwjgl.sdl.SDLEvents;
import org.lwjgl.sdl.SDLKeyboard;
import org.lwjgl.sdl.SDLMouse;
import org.lwjgl.sdl.SDLVideo;
import org.lwjgl.sdl.SDL_Event;
import org.lwjgl.sdl.SDL_KeyboardEvent;
import org.lwjgl.system.MemoryStack;

/**
 * An SDL window with a surface of the game's graphics device (OpenGL or Vulkan). The game's event loop hands this
 * window's events to {@link #capture}.
 */
public final class SdlWindow implements NativeWindow {

    private static final Map<Long, SdlWindow> OPEN = new HashMap<>();
    /** The OpenGL device, filled in the first time it switches windows. Stays null with Vulkan. */
    private static GlDeviceAccessor glDevice;

    private final long handle;
    private final Events events;
    private GpuSurface surface;
    private int surfaceWidth;
    private int surfaceHeight;

    private SdlWindow(long handle, Events events) {
        this.handle = handle;
        this.events = events;
    }

    public static void glDevice(GlDeviceAccessor device) {
        glDevice = device;
    }

    static SdlWindow create(String title, int width, int height, Events events) {
        long wanted = SDLVideo.SDL_WINDOW_OPENGL | SDLVideo.SDL_WINDOW_VULKAN | SDLVideo.SDL_WINDOW_HIGH_PIXEL_DENSITY;
        long flags = SDLVideo.SDL_GetWindowFlags(Game.currentHandle()) & wanted | SDLVideo.SDL_WINDOW_RESIZABLE;
        long handle = SDLVideo.SDL_CreateWindow(title, width, height, flags);
        if (handle == 0L) throw new IllegalStateException("SDL_CreateWindow failed: " + SDLError.SDL_GetError());
        SdlWindow window = new SdlWindow(handle, events);
        try {
            BooleanSupplier iconified =
                    () -> (SDLVideo.SDL_GetWindowFlags(handle) & SDLVideo.SDL_WINDOW_MINIMIZED) != 0;
            //#if 26.3
            window.surface = RenderSystem.getDevice().createSurface(handle, iconified);
            //#else
            // Without the DXGI presentation the main window can use on Windows.
            window.surface = RenderSystem.getDevice().createSurface(handle, iconified, false);
            //#endif
        } catch (RuntimeException e) {
            SDLVideo.SDL_DestroyWindow(handle);
            throw e;
        }
        SDLKeyboard.SDL_StartTextInput(handle);
        OPEN.put(handle, window);
        return window;
    }

    /** Takes an event that belongs to one of these windows, so that the game's own window never sees it. */
    public static boolean capture(SDL_Event event) {
        long handle = SDLEvents.SDL_GetWindowFromEvent(event);
        // A late event of a window that is already gone: the game would take it for one of its own window.
        if (handle == 0L && event.type() >= SDLEvents.SDL_EVENT_WINDOW_FIRST
                && event.type() <= SDLEvents.SDL_EVENT_WINDOW_LAST) return true;
        SdlWindow window = OPEN.get(handle);
        if (window == null) {
            if (event.type() == SDLEvents.SDL_EVENT_WINDOW_FOCUS_GAINED) recentreHeldMouse(handle);
            return false;
        }
        window.dispatch(event);
        return true;
    }

    /**
     * SDL keeps one mouse position for all windows and leaves it alone while the game holds the mouse. A position from
     * another window can lie outside the game window, and SDL then answers the next click by giving up the mouse focus:
     * the game gets no more clicks or movement until a screen opens. Moving the position back inside prevents that.
     * Not on Wayland: there the move itself leaves clicks dead until the mouse moves, and the lost click does not happen.
     */
    private static void recentreHeldMouse(long handle) {
        Minecraft minecraft = Minecraft.getInstance();
        if (handle != Game.currentHandle() || !minecraft.mouseHandler.isMouseGrabbed()) return;
        if ("wayland".equals(SDLVideo.SDL_GetCurrentVideoDriver())) return;
        SDLMouse.SDL_WarpMouseInWindow(handle,
                minecraft.getWindow().getScreenWidth() / 2f, minecraft.getWindow().getScreenHeight() / 2f);
    }

    private void dispatch(SDL_Event event) {
        int type = event.type();
        if (type == SDLEvents.SDL_EVENT_KEY_DOWN || type == SDLEvents.SDL_EVENT_KEY_UP) {
            SDL_KeyboardEvent key = event.key();
            int action = type == SDLEvents.SDL_EVENT_KEY_UP ? 0 : key.repeat() ? -1 : 1;
            events.key(key.scancode(), key.key(), action, key.mod());
        } else if (type == SDLEvents.SDL_EVENT_TEXT_INPUT) {
            String text = event.text().textString();
            if (text != null) text.codePoints().forEach(codepoint -> events.character(codepoint, 0));
        } else if (type == SDLEvents.SDL_EVENT_MOUSE_MOTION) {
            events.move(event.motion().x(), event.motion().y());
        } else if (type == SDLEvents.SDL_EVENT_MOUSE_BUTTON_DOWN || type == SDLEvents.SDL_EVENT_MOUSE_BUTTON_UP) {
            events.button(event.button().button(), type == SDLEvents.SDL_EVENT_MOUSE_BUTTON_DOWN ? 1 : 0,
                    SDLKeyboard.SDL_GetModState());
        } else if (type == SDLEvents.SDL_EVENT_MOUSE_WHEEL) {
            float x = event.wheel().x();
            float y = event.wheel().y();
            //#if 26.3
            // The same Shift-scroll correction as the game's own handler.
            if (InputQuirks.SHIFT_INVERTS_SCROLL_AXIS && y == 0 && x != 0 && (SDLKeyboard.SDL_GetModState() & 3) != 0) {
                y = -x;
                x = 0;
            }
            //#endif
            events.scroll(x, y);
        } else if (type == SDLEvents.SDL_EVENT_WINDOW_FOCUS_GAINED) {
            events.focus(true);
        } else if (type == SDLEvents.SDL_EVENT_WINDOW_FOCUS_LOST) {
            events.focus(false);
        } else if (type == SDLEvents.SDL_EVENT_WINDOW_CLOSE_REQUESTED) {
            events.closeRequested();
        }
    }

    @Override
    public long handle() {
        return handle;
    }

    private int size(boolean pixels, boolean wantWidth) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            IntBuffer w = stack.mallocInt(1);
            IntBuffer h = stack.mallocInt(1);
            if (pixels) SDLVideo.SDL_GetWindowSizeInPixels(handle, w, h);
            else SDLVideo.SDL_GetWindowSize(handle, w, h);
            return wantWidth ? w.get(0) : h.get(0);
        }
    }

    @Override
    public int width() {
        return size(false, true);
    }

    @Override
    public int height() {
        return size(false, false);
    }

    @Override
    public int framebufferWidth() {
        return size(true, true);
    }

    @Override
    public int framebufferHeight() {
        return size(true, false);
    }

    @Override
    public boolean focused() {
        return (SDLVideo.SDL_GetWindowFlags(handle) & SDLVideo.SDL_WINDOW_INPUT_FOCUS) != 0;
    }

    @Override
    public boolean minimized() {
        return (SDLVideo.SDL_GetWindowFlags(handle) & SDLVideo.SDL_WINDOW_MINIMIZED) != 0;
    }

    @Override
    public void setTitle(String title) {
        SDLVideo.SDL_SetWindowTitle(handle, title);
    }

    @Override
    public void setSize(int width, int height) {
        SDLVideo.SDL_SetWindowSize(handle, width, height);
    }

    @Override
    public void present(RenderTarget target) {
        int width = framebufferWidth();
        int height = framebufferHeight();
        if (width <= 0 || height <= 0) return;
        try {
            if (width != surfaceWidth || height != surfaceHeight || surface.isSuboptimal()) {
                GpuSurface.PresentMode mode =
                        GpuSurface.PresentMode.getSupportedVsyncMode(surface.supportedPresentModes(), false);
                surface.configure(new GpuSurface.Configuration(width, height, mode));
                surfaceWidth = width;
                surfaceHeight = height;
                restoreMainSwapInterval();
            }
            surface.acquireNextTexture();
            CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
            surface.blitFromTexture(encoder, target.getColorTextureView());
            encoder.submit();
            surface.present();
        } catch (Exception e) {
            // Out of date after a resize or a driver change: configure it again on the next frame.
            surfaceWidth = 0;
            Offscreen.LOGGER.debug("Could not present an Offscreen window", e);
        }
    }

    /**
     * Configuring a surface with OpenGL sets the swap interval of the one shared context. Some drivers keep it for
     * the context and not for the window, which would turn off the game window's vertical sync.
     */
    private static void restoreMainSwapInterval() {
        if (glDevice == null) return;
        glDevice.offscreen$makeCurrent(Game.currentHandle());
        SDLVideo.SDL_GL_SetSwapInterval(Game.vsync() ? 1 : 0);
    }

    @Override
    public void destroy() {
        OPEN.remove(handle);
        // The OpenGL device must not be left pointing at a window that is about to go.
        if (glDevice != null) glDevice.offscreen$makeCurrent(Game.currentHandle());
        if (surface != null) surface.close();
        surface = null;
        SDLKeyboard.SDL_StopTextInput(handle);
        SDLVideo.SDL_DestroyWindow(handle);
    }
}
