package dev.adamko10.secondcourse;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * One switch per station. The stations are always registered and ask here each time a player uses a block, because the config is
 * read only after registration; so a change also works without a restart. The server decides for everybody, but NeoForge tells the
 * players only when they join: whoever is on a dedicated server during a change has to join again.
 */
public final class SecondCourseConfig {
    private static final ModConfigSpec.BooleanValue MAT;
    private static final ModConfigSpec.BooleanValue FEAST;
    private static final ModConfigSpec.BooleanValue SLICE;
    static final ModConfigSpec SPEC;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        MAT = station(builder, "mat", "Roll on the baking mat of Ube's Delight by hand.");
        FEAST = station(builder, "feast", "Serve feasts by hand.");
        SLICE = station(builder, "slice", "Cut pies and cakes by hand.");
        SPEC = builder.build();
    }

    private SecondCourseConfig() {
    }

    private static ModConfigSpec.BooleanValue station(ModConfigSpec.Builder builder, String name, String comment) {
        return builder.comment(comment, "Off: the block works as it does without this mod.")
                .translation("second_course.configuration." + name)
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
    private static boolean isOn(ModConfigSpec.BooleanValue station) {
        return SPEC.isLoaded() && station.get();
    }
}
