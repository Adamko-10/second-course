package dev.adamko10.secondcourse.gametest;

import com.pockyl.diegesis.api.Diegesis;
import dev.adamko10.secondcourse.SecondCourse;
import dev.adamko10.secondcourse.feast.FeastStation;
import dev.adamko10.secondcourse.slice.SliceStation;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;

/** The mod loads next to the real mods, and a test player can work at a station. */
public final class FoundationTests implements FabricGameTest {
    /** A 9 x 6 x 9 room: a floor of smooth stone at y 0, air above. */
    static final String PLATFORM = "second_course:platform";
    private static final BlockPos TABLE = new BlockPos(4, 1, 4);

    @GameTest(template = PLATFORM)
    public static void stationsAreRegistered(GameTestHelper helper) {
        // By its name, not MatStation.ID: these tests also run without Ube's Delight.
        helper.assertTrue(Diegesis.stationType(SecondCourse.id("mat")).isPresent() == SecondCourse.hasMat(),
                "The mat must exist exactly when Ube's Delight does and Hands-On Delight has none");
        helper.assertTrue(Diegesis.stationType(FeastStation.ID).isPresent(), "The feast is missing");
        helper.assertTrue(Diegesis.stationType(SliceStation.ID).isPresent(), "The slice is missing");
        helper.succeed();
    }

    /** With Hands-On Delight's own cutting board, so a failure here is one of the test's setting, not of our stations. */
    @GameTest(template = PLATFORM)
    public static void testPlayerOpensStation(GameTestHelper helper) {
        helper.setBlock(TABLE, BuiltInRegistries.BLOCK.get(ResourceLocation.parse("farmersdelight:cutting_board")));
        FakePlayer player = TestPlayers.at(helper, TABLE);
        helper.assertTrue(TestStations.open(player, helper.absolutePos(TABLE)), "The cutting board did not open");
        helper.assertTrue(Diegesis.activeStation(helper.getLevel(), helper.absolutePos(TABLE)).isPresent(), "Nothing is open");
        Diegesis.close(player);
        helper.succeed();
    }
}
