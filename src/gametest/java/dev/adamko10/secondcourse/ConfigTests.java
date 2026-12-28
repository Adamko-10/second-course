package dev.adamko10.secondcourse;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.fml.config.ConfigTracker;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** The switches of the stations. */
@GameTestHolder(SecondCourse.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ConfigTests {
    private static final String PLATFORM = "platform";

    private ConfigTests() {
    }

    /** What a player's game has on a server without this mod: no settings at all. Every click on a cake asks for them. */
    @GameTest(template = PLATFORM)
    public static void withoutSettingsEveryStationIsOff(GameTestHelper helper) {
        var settings = ConfigTracker.INSTANCE.configSets().get(ModConfig.Type.SERVER).stream()
                .filter(config -> config.getModId().equals(SecondCourse.MOD_ID)).findFirst().orElseThrow().getConfigData();
        helper.assertTrue(settings != null, "The server has no settings to begin with");
        boolean anyOn;
        // All within one step of the server, so no other test ever sees the settings gone.
        SecondCourseConfig.SPEC.setConfig(null);
        try {
            anyOn = SecondCourseConfig.feast() || SecondCourseConfig.slice();
        } finally {
            SecondCourseConfig.SPEC.setConfig(settings);
        }
        helper.assertFalse(anyOn, "Without settings every block must keep its own use");
        helper.assertTrue(SecondCourseConfig.feast() && SecondCourseConfig.slice(), "The settings are back");
        helper.succeed();
    }
}
