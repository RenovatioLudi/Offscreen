package gtnhqol.offscreen.core;

import java.util.LinkedHashSet;
import java.util.Set;

/** The mouse buttons held down in a window, so they can be released when it loses focus. */
public final class HeldButtons {

    private final Set<Integer> held = new LinkedHashSet<>();

    /** @return false when this changes nothing: a button already held, or a release of one that is not. */
    public boolean set(int button, boolean down) {
        return down ? held.add(button) : held.remove(button);
    }

    /** The held buttons, in the order they went down; none are held afterwards. */
    public int[] drain() {
        int[] out = held.stream().mapToInt(Integer::intValue).toArray();
        held.clear();
        return out;
    }
}
