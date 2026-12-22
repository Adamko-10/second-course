package dev.adamko10.secondcourse;

import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;

/**
 * One switch per station. The stations are always registered and ask here each time a player uses a block, so a change also works
 * without a restart. The server decides for everybody: {@link ConfigSync} brings its switches to the players.
 */
public final class SecondCourseConfig {
    /** Which stations are on. */
    public record Switches(boolean mat, boolean feast, boolean slice) {
        public static final Switches ALL_ON = new Switches(true, true, true);
        public static final Switches ALL_OFF = new Switches(false, false, false);
    }

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve(SecondCourse.MOD_ID + "-server.toml");

    private static volatile Switches current = Switches.ALL_ON;

    private SecondCourseConfig() {
    }

    public static boolean mat() {
        return current.mat();
    }

    public static boolean feast() {
        return current.feast();
    }

    public static boolean slice() {
        return current.slice();
    }

    public static Switches switches() {
        return current;
    }

    /** Sets what counts from now on in this game, without writing it down. */
    public static void use(Switches switches) {
        current = switches;
    }

    /** Reads the file anew, and writes it when it is missing. What can't be read in it counts as on. */
    public static void load() {
        if (!Files.exists(FILE)) {
            save(Switches.ALL_ON);
            return;
        }
        try {
            Map<String, String> values = new HashMap<>();
            for (String line : Files.readAllLines(FILE)) {
                String[] parts = line.split("#", 2)[0].split("=", 2);
                if (parts.length == 2) {
                    values.put(parts[0].strip(), parts[1].strip());
                }
            }
            current = new Switches(isOn(values, "mat"), isOn(values, "feast"), isOn(values, "slice"));
        } catch (IOException e) {
            LOGGER.warn("Could not read {}, all stations are on", FILE, e);
            current = Switches.ALL_ON;
        }
    }

    private static boolean isOn(Map<String, String> values, String station) {
        return !"false".equalsIgnoreCase(values.get(station));
    }

    /** Makes {@code switches} count and writes them to the file. */
    public static void save(Switches switches) {
        current = switches;
        String text = station("mat", "Roll on the baking mat of Ube's Delight by hand.", switches.mat())
                + station("feast", "Serve feasts by hand.", switches.feast())
                + station("slice", "Cut pies and cakes by hand.", switches.slice());
        try {
            Files.createDirectories(FILE.getParent());
            Files.writeString(FILE, text);
        } catch (IOException e) {
            LOGGER.warn("Could not write {}", FILE, e);
        }
    }

    private static String station(String name, String comment, boolean on) {
        return "#" + comment + "\n#Off: the block works as it does without this mod.\n" + name + " = " + on + "\n";
    }
}
