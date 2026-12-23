package gtnhqol.offscreen.host;

import com.mojang.blaze3d.pipeline.RenderTarget;

/**
 * Stands in for a window's operating system window until the frame after it was asked for. Its screen can already be
 * opened and laid out, at the default size.
 */
final class PendingWindow implements NativeWindow {

    private int width;
    private int height;

    PendingWindow(int width, int height) {
        this.width = width;
        this.height = height;
    }

    /** The main window's, which exists: anything that uses a handle now has a real one. */
    @Override
    public long handle() {
        return HostScope.mainHandle();
    }

    @Override
    public int width() {
        return width;
    }

    @Override
    public int height() {
        return height;
    }

    @Override
    public int framebufferWidth() {
        return width;
    }

    @Override
    public int framebufferHeight() {
        return height;
    }

    @Override
    public boolean focused() {
        return false;
    }

    @Override
    public boolean minimized() {
        return false;
    }

    @Override
    public void setTitle(String title) {
        // The window takes its title from the HostedWindow when it opens.
    }

    @Override
    public void setSize(int width, int height) {
        this.width = width;
        this.height = height;
    }

    @Override
    public void present(RenderTarget target) {
    }

    @Override
    public void destroy() {
    }
}
