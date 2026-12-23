package gtnhqol.offscreen.core;

import java.util.ArrayList;
import java.util.List;

/**
 * The screens of one window, bottom first; the last one is shown. Compared by identity.
 * Plain logic, no Minecraft types, so it can be tested outside the game.
 */
public final class ScreenStack<S> {

    /** What {@link #apply} did, and so what the window has to do next. */
    public enum Change {
        /** The top screen is still the current one. */
        NONE,
        /** The top screen left; the one below is now on top and has to be opened again. */
        REVEAL,
        /** The last screen left; the window goes. */
        EMPTY,
        /** The new screen went on top. */
        PUSHED,
        /** A screen lower down is current again; everything above it was dropped. */
        BACK
    }

    private final List<S> screens = new ArrayList<>();

    public S top() {
        return screens.isEmpty() ? null : screens.get(screens.size() - 1);
    }

    public int size() {
        return screens.size();
    }

    public boolean isEmpty() {
        return screens.isEmpty();
    }

    public void push(S screen) {
        screens.add(screen);
    }

    public S pop() {
        return screens.isEmpty() ? null : screens.remove(screens.size() - 1);
    }

    /** A copy, top first. */
    public List<S> topDown() {
        List<S> copy = new ArrayList<>(screens);
        java.util.Collections.reverse(copy);
        return copy;
    }

    /**
     * Follows the current screen after the top screen ran.
     *
     * @param after  the current screen now, null when the top screen closed itself
     * @param toMain the new screen belongs in the main window (a death screen): the window only loses its top
     */
    public Change apply(S after, boolean toMain) {
        if (screens.isEmpty()) return Change.EMPTY;
        if (after == top()) return Change.NONE;
        if (after == null || toMain) {
            pop();
            return screens.isEmpty() ? Change.EMPTY : Change.REVEAL;
        }
        for (int i = screens.size() - 2; i >= 0; i--) {
            if (screens.get(i) == after) {
                while (screens.size() > i + 1) pop();
                return Change.BACK;
            }
        }
        screens.add(after);
        return Change.PUSHED;
    }
}
