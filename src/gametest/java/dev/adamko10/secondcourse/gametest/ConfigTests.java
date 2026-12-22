package dev.adamko10.secondcourse.gametest;

import dev.adamko10.secondcourse.SecondCourseConfig;
import dev.adamko10.secondcourse.SecondCourseConfig.Switches;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

/** The file with the switches, which NeoForge reads and writes by itself in the main version. */
public final class ConfigTests implements FabricGameTest {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("second_course-server.toml");

    /** All in one tick, so no other test meets a station that is switched off. */
    @GameTest(template = FoundationTests.PLATFORM)
    public static void switchesAreKeptInTheirFile(GameTestHelper helper) throws IOException {
        try {
            Switches some = new Switches(true, false, true);
            SecondCourseConfig.save(some);
            SecondCourseConfig.use(Switches.ALL_ON);
            SecondCourseConfig.load();
            helper.assertTrue(SecondCourseConfig.switches().equals(some), "Read back " + SecondCourseConfig.switches());
            helper.assertFalse(SecondCourseConfig.feast(), "The feast is off");

            Files.writeString(FILE, "# slice = false\nmat=FALSE # off\nfeast = what\n");
            SecondCourseConfig.load();
            helper.assertTrue(SecondCourseConfig.switches().equals(new Switches(false, true, true)),
                    "Read from a file written by hand " + SecondCourseConfig.switches());

            Files.delete(FILE);
            SecondCourseConfig.load();
            helper.assertTrue(SecondCourseConfig.switches().equals(Switches.ALL_ON) && Files.exists(FILE), "A new file has all stations on");
        } finally {
            SecondCourseConfig.save(Switches.ALL_ON);
        }
        helper.succeed();
    }
}
