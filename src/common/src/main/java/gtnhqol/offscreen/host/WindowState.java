package gtnhqol.offscreen.host;

/** The fields of Minecraft's Window object that say which window the game is drawing into and reading from. */
public final class WindowState {
    public long handle;
    public int width;
    public int height;
    public int framebufferWidth;
    public int framebufferHeight;
    public int guiScaledWidth;
    public int guiScaledHeight;
    public double guiScale;
    /** 26.1 and newer keep focus, the minimized flag and the cursor shape on the window. */
    public boolean focused;
    public boolean iconified;
    public Object cursor;
}
