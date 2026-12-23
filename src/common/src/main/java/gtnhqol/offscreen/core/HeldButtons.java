package gtnhqol.offscreen.core;

import java.util.LinkedHashSet;
import java.util.Set;

/** The mouse buttons held down in a window, so they can be released when it loses focus. */
public final class HeldButtons {

    private final Set<Integer> held = new LinkedHashSet<>();

    public void set(int button, boolean down) {
        if (down) held.add(button);
        else held.remove(button);
    }

    /** The held buttons, in the order they went down; none are held afterwards. */
    public int[] drain() {
        int[] out = held.stream().mapToInt(Integer::intValue).toArray();
        held.clear();
        return out;
    }
}
