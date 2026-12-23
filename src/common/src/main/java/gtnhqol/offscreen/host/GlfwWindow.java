package gtnhqol.offscreen.host;

import com.mojang.blaze3d.pipeline.RenderTarget;
//#if 26.1.2 26.2
import com.mojang.blaze3d.opengl.GlTexture;
//#endif
//#if 26.2
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.GpuSurface;
import com.mojang.blaze3d.systems.RenderSystem;
//#endif
import gtnhqol.offscreen.Offscreen;
import org.lwjgl.glfw.Callbacks;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL32;

/**
 * A GLFW window. With OpenGL it has a context of its own that shares objects with the game's, and shows a frame by
 * blitting the frame's texture there. With Vulkan (26.2 only) it has a surface of the game's device.
 */
final class GlfwWindow implements NativeWindow {

    private final long handle;
    private final boolean vulkan;
    private int readFramebuffer;
    //#if 26.2
    private GpuSurface surface;
    private int surfaceWidth;
    private int surfaceHeight;
    //#endif

    private GlfwWindow(long handle, boolean vulkan) {
        this.handle = handle;
        this.vulkan = vulkan;
    }

    static GlfwWindow create(String title, int width, int height, Events events) {
        long main = HostScope.mainHandle();
        boolean vulkan = GLFW.glfwGetWindowAttrib(main, GLFW.GLFW_CLIENT_API) == GLFW.GLFW_NO_API;
        GLFW.glfwDefaultWindowHints();
        if (vulkan) {
            GLFW.glfwWindowHint(GLFW.GLFW_CLIENT_API, GLFW.GLFW_NO_API);
        } else {
            int[] copied = {GLFW.GLFW_CLIENT_API, GLFW.GLFW_CONTEXT_CREATION_API, GLFW.GLFW_CONTEXT_VERSION_MAJOR,
                    GLFW.GLFW_CONTEXT_VERSION_MINOR, GLFW.GLFW_OPENGL_PROFILE, GLFW.GLFW_OPENGL_FORWARD_COMPAT};
            for (int hint : copied) GLFW.glfwWindowHint(hint, GLFW.glfwGetWindowAttrib(main, hint));
        }
        long handle = GLFW.glfwCreateWindow(width, height, title, 0L, vulkan ? 0L : main);
        GLFW.glfwDefaultWindowHints();
        if (handle == 0L) throw new IllegalStateException("glfwCreateWindow failed, see the GLFW error above");

        GLFW.glfwSetCursorPosCallback(handle, (w, x, y) -> events.move(x, y));
        GLFW.glfwSetMouseButtonCallback(handle, (w, button, action, mods) -> events.button(button, action, mods));
        GLFW.glfwSetScrollCallback(handle, (w, x, y) -> events.scroll(x, y));
        GLFW.glfwSetKeyCallback(handle, (w, key, scancode, action, mods) -> events.key(key, scancode, action, mods));
        //#if <=1.21.1
        GLFW.glfwSetCharModsCallback(handle, (w, codepoint, mods) -> events.character(codepoint, mods));
        //#else
        GLFW.glfwSetCharCallback(handle, (w, codepoint) -> events.character(codepoint, 0));
        //#endif
        GLFW.glfwSetWindowFocusCallback(handle, (w, focused) -> events.focus(focused));
        GLFW.glfwSetWindowCloseCallback(handle, w -> {
            GLFW.glfwSetWindowShouldClose(w, false);
            events.closeRequested();
        });
        return new GlfwWindow(handle, vulkan);
    }

    @Override
    public long handle() {
        return handle;
    }

    @Override
    public int width() {
        int[] w = new int[1], h = new int[1];
        GLFW.glfwGetWindowSize(handle, w, h);
        return w[0];
    }

    @Override
    public int height() {
        int[] w = new int[1], h = new int[1];
        GLFW.glfwGetWindowSize(handle, w, h);
        return h[0];
    }

    @Override
    public int framebufferWidth() {
        int[] w = new int[1], h = new int[1];
        GLFW.glfwGetFramebufferSize(handle, w, h);
        return w[0];
    }

    @Override
    public int framebufferHeight() {
        int[] w = new int[1], h = new int[1];
        GLFW.glfwGetFramebufferSize(handle, w, h);
        return h[0];
    }

    @Override
    public boolean focused() {
        return GLFW.glfwGetWindowAttrib(handle, GLFW.GLFW_FOCUSED) == GLFW.GLFW_TRUE;
    }

    @Override
    public boolean minimized() {
        return GLFW.glfwGetWindowAttrib(handle, GLFW.GLFW_ICONIFIED) == GLFW.GLFW_TRUE;
    }

    @Override
    public void setTitle(String title) {
        GLFW.glfwSetWindowTitle(handle, title);
    }

    @Override
    public void setSize(int width, int height) {
        GLFW.glfwSetWindowSize(handle, width, height);
    }

    @Override
    public void present(RenderTarget target) {
        int width = framebufferWidth();
        int height = framebufferHeight();
        if (width <= 0 || height <= 0) return;
        //#if 26.2
        if (vulkan) {
            presentSurface(target, width, height);
            return;
        }
        //#endif
        //#if <=1.21.1
        int texture = target.getColorTextureId();
        //#else
        int texture = ((GlTexture) target.getColorTexture()).glId();
        //#endif

        // The frame was drawn in the game's context; this one must not read it before the GPU is done with it.
        long fence = GL32.glFenceSync(GL32.GL_SYNC_GPU_COMMANDS_COMPLETE, 0);
        GL11.glFlush();
        long main = Game.currentHandle();
        GLFW.glfwMakeContextCurrent(handle);
        try {
            GL32.glWaitSync(fence, 0, GL32.GL_TIMEOUT_IGNORED);
            GL32.glDeleteSync(fence);
            if (readFramebuffer == 0) {
                // Never wait for this window's vertical sync: it would slow the game down.
                GLFW.glfwSwapInterval(0);
                readFramebuffer = GL30.glGenFramebuffers();
            }
            GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, readFramebuffer);
            GL30.glFramebufferTexture2D(GL30.GL_READ_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D,
                    texture, 0);
            GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, 0);
            boolean sameSize = target.width == width && target.height == height;
            GL30.glBlitFramebuffer(0, 0, target.width, target.height, 0, 0, width, height, GL11.GL_COLOR_BUFFER_BIT,
                    sameSize ? GL11.GL_NEAREST : GL11.GL_LINEAR);
            GL30.glFramebufferTexture2D(GL30.GL_READ_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D,
                    0, 0);
            GLFW.glfwSwapBuffers(handle);
        } finally {
            GLFW.glfwMakeContextCurrent(main);
        }
    }

    //#if 26.2
    private void presentSurface(RenderTarget target, int width, int height) {
        try {
            if (surface == null) surface = RenderSystem.getDevice().createSurface(handle);
            if (width != surfaceWidth || height != surfaceHeight || surface.isSuboptimal()) {
                GpuSurface.PresentMode mode =
                        GpuSurface.PresentMode.getSupportedVsyncMode(surface.supportedPresentModes(), false);
                surface.configure(new GpuSurface.Configuration(width, height, mode));
                surfaceWidth = width;
                surfaceHeight = height;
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
    //#endif

    @Override
    public void destroy() {
        //#if 26.2
        if (surface != null) surface.close();
        surface = null;
        //#endif
        Callbacks.glfwFreeCallbacks(handle);
        GLFW.glfwDestroyWindow(handle);
    }
}
