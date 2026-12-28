package dev.adamko10.secondcourse;

import java.util.List;
import net.minecraftforge.common.ForgeConfigSpec;

/**
 * One switch per station. The stations are always registered and ask here each time a player uses a block, because the config is
 * read only after registration; so a change also works without a restart. The server decides for everybody, but Forge tells the
 * players only when they join: whoever is on a dedicated server during a change has to join again.
 */
public final class SecondCourseConfig {
    private static final String TEXTS = "second_course.configuration.";
    private static final ForgeConfigSpec.BooleanValue MAT;
    private static final ForgeConfigSpec.BooleanValue FEAST;
    private static final ForgeConfigSpec.BooleanValue SLICE;
    static final ForgeConfigSpec SPEC;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
        MAT = station(builder, "mat", "Roll on the baking mat of Ube's Delight by hand.");
        FEAST = station(builder, "feast", "Serve feasts by hand.");
        SLICE = station(builder, "slice", "Cut pies and cakes by hand.");
        SPEC = builder.build();
    }

    private SecondCourseConfig() {
    }

    private static ForgeConfigSpec.BooleanValue station(ForgeConfigSpec.Builder builder, String name, String comment) {
        return builder.comment(comment, "Off: the block works as it does without this mod.")
                .translation(TEXTS + name)
                .define(name, true);
    }

    public static boolean mat() {
        return isOn(MAT);
    }

    public static boolean feast() {
        return isOn(FEAST);
    }

    public static boolean slice() {
        return isOn(SLICE);
    }

    /**
     * A server without this mod sends its players no settings, and asking for them would throw, in the middle of a click. Such a
     * server has no stations: every block keeps its own use.
     */
    private static boolean isOn(ForgeConfigSpec.BooleanValue station) {
        return isLoaded() && station.get();
    }

    /** Whether the settings are there: only inside a world. */
    public static boolean isLoaded() {
        return SPEC.isLoaded();
    }

    /** All switches, for the settings screen. */
    public static List<ForgeConfigSpec.BooleanValue> switches() {
        return List.of(MAT, FEAST, SLICE);
    }

    /** The lang key of a switch; with {@code .tooltip} behind it, that of its explanation. */
    public static String textKey(ForgeConfigSpec.BooleanValue station) {
        return TEXTS + String.join(".", station.getPath());
    }

    /** Changes a switch and writes the file. */
    public static void set(ForgeConfigSpec.BooleanValue station, boolean on) {
        station.set(on);
        station.save();
    }
}
