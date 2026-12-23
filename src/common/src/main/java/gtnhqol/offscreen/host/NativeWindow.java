package gtnhqol.offscreen.host;

import com.mojang.blaze3d.pipeline.RenderTarget;

/** The operating system window behind a {@link HostedWindow}: GLFW up to 26.2, SDL from 26.3. */
interface NativeWindow {

    /** Input and window events, in the order they happen, on the client thread. */
    interface Events {
        /** Pointer position in window coordinates. */
        void move(double x, double y);

        /** {@code action}: 1 pressed, 0 released. */
        void button(int button, int action, int mods);

        void scroll(double x, double y);

        /**
         * {@code key} and {@code scancode} are the first two parts of the game's key event, {@code action} is 1 when
         * the key goes down, 0 when it comes up and anything else for a repeat.
         */
        void key(int key, int scancode, int action, int mods);

        void character(int codepoint, int mods);

        void focus(boolean focused);

        void closeRequested();
    }

    long handle();

    int width();

    int height();

    int framebufferWidth();

    int framebufferHeight();

    boolean focused();

    boolean minimized();

    void setTitle(String title);

    void setSize(int width, int height);

    /** Shows {@code target}'s colour in the window. Leaves the game's own window current. */
    void present(RenderTarget target);

    void destroy();
}
