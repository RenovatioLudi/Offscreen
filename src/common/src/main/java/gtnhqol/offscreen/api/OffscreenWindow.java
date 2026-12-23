package gtnhqol.offscreen.api;

/** One window opened by this mod. Every call on it goes through {@link OffscreenAPI}. */
public interface OffscreenWindow {

    /** Unique for the run of the game, never reused. */
    int id();

    /** The title last set on the window. */
    String title();

    /** False once the window has been destroyed. */
    boolean isOpen();
}
