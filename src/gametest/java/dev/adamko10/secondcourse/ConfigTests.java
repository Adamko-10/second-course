package dev.adamko10.secondcourse;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.fml.config.ModConfigs;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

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
        var settings = ModConfigs.getModConfigs(SecondCourse.MOD_ID).getFirst().getLoadedConfig();
        helper.assertTrue(settings != null, "The server has no settings to begin with");
        boolean anyOn;
        // All within one step of the server, so no other test ever sees the settings gone.
        SecondCourseConfig.SPEC.acceptConfig(null);
        try {
            anyOn = SecondCourseConfig.mat() || SecondCourseConfig.feast() || SecondCourseConfig.slice();
        } finally {
            SecondCourseConfig.SPEC.acceptConfig(settings);
        }
        helper.assertFalse(anyOn, "Without settings every block must keep its own use");
        helper.assertTrue(SecondCourseConfig.mat() && SecondCourseConfig.feast() && SecondCourseConfig.slice(), "The settings are back");
        helper.succeed();
    }
}
