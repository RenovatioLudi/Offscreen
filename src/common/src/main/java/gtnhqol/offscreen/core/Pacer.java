package gtnhqol.offscreen.core;

/** Limits how often a window is drawn, the way the 1.7.10 mod does: a frame step of {@code 1000 / fps} milliseconds. */
public final class Pacer {

    private long next;
    private int fps;

    /** True when a frame is due at {@code nowMillis}. A change of {@code fps} makes the next frame due at once. */
    public boolean due(long nowMillis, int targetFps) {
        if (targetFps != fps) {
            fps = targetFps;
            next = 0;
        }
        if (nowMillis < next) return false;
        next = nowMillis + 1000 / fps;
        return true;
    }

    /** The next call to {@link #due} returns true. */
    public void reset() {
        next = 0;
    }
}
