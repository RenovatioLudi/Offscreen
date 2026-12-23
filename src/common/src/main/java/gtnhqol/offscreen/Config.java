package gtnhqol.offscreen;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** config/offscreen.properties: the two frame limits of the 1.7.10 mod, with its defaults and ranges. */
public final class Config {

    public static final int FOCUSED_DEFAULT = 60;
    public static final int UNFOCUSED_DEFAULT = 10;

    public final int focusedFps;
    public final int unfocusedFps;

    Config(int focusedFps, int unfocusedFps) {
        this.focusedFps = focusedFps;
        this.unfocusedFps = unfocusedFps;
    }

    static int read(Properties p, String key, int fallback, int min, int max) {
        String value = p.getProperty(key);
        if (value == null) return fallback;
        try {
            return Math.max(min, Math.min(max, Integer.parseInt(value.trim())));
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    static Config of(Properties p) {
        return new Config(read(p, "focusedFps", FOCUSED_DEFAULT, 1, 240),
                read(p, "unfocusedFps", UNFOCUSED_DEFAULT, 1, 60));
    }

    /** Reads the file, writing it with the defaults first when it is missing. A file that cannot be used means defaults. */
    public static Config load(Path file) {
        Properties p = new Properties();
        try {
            if (Files.exists(file)) {
                try (Reader in = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                    p.load(in);
                }
            } else {
                Files.createDirectories(file.getParent());
                try (Writer out = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
                    out.write("# Frame limit of a window while it has keyboard focus (1 to 240).\n");
                    out.write("focusedFps=" + FOCUSED_DEFAULT + "\n");
                    out.write("# Frame limit of a window without focus (1 to 60).\n");
                    out.write("unfocusedFps=" + UNFOCUSED_DEFAULT + "\n");
                }
            }
        } catch (IOException | IllegalArgumentException e) {
            Offscreen.LOGGER.warn("Could not read {}, using the defaults", file, e);
        }
        return of(p);
    }
}
