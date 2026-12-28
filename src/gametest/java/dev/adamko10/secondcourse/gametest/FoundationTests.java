package dev.adamko10.secondcourse.gametest;

import com.pockyl.diegesis.api.Diegesis;
import dev.adamko10.secondcourse.SecondCourse;
import dev.adamko10.secondcourse.feast.FeastStation;
import dev.adamko10.secondcourse.slice.Knives;
import dev.adamko10.secondcourse.slice.SliceStation;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** The mod loads next to the real mods, and a test player can work at a station. */
@GameTestHolder(SecondCourse.MOD_ID)
@PrefixGameTestTemplate(false)
public final class FoundationTests {
    /** A 9 x 6 x 9 room: a floor of smooth stone at y 0, air above. */
    static final String PLATFORM = "platform";
    private static final BlockPos TABLE = new BlockPos(4, 1, 4);

    private FoundationTests() {
    }

    @GameTest(template = PLATFORM)
    public static void stationsAreRegistered(GameTestHelper helper) {
        // By its name, not MatStation.ID: these tests also run without Ube's Delight.
        helper.assertTrue(Diegesis.stationType(SecondCourse.id("mat")).isPresent() == (ModList.get().isLoaded("ubesdelight")
                        && Diegesis.stationType(new ResourceLocation("handson_delight", "ubes_baking_mat")).isEmpty()),
                "The mat must exist exactly when Ube's Delight does and Hands-On Delight has none");
        helper.assertTrue(Diegesis.stationType(FeastStation.ID).isPresent(), "The feast is missing");
        helper.assertTrue(Diegesis.stationType(SliceStation.ID).isPresent(), "The slice is missing");
        helper.succeed();
    }

    /** Without this the tests of the addons would pass although a block was renamed or is no longer a feast or a pie. */
    @GameTest(template = PLATFORM)
    public static void ramadanDelightsDishesAreStations(GameTestHelper helper) {
        if (ModList.get().isLoaded("ramadandelight")) {
            for (String feast : new String[] {"bourek_block", "knafeh_tray_block", "maqluba_block"}) {
                assertStation(helper, "ramadandelight:" + feast, FeastStation.ID);
            }
            assertStation(helper, "ramadandelight:quiche", SliceStation.ID);
        }
        helper.succeed();
    }

    /** With any other knife a pie would be bitten into instead of cut. */
    @GameTest(template = PLATFORM)
    public static void theKnivesOfOtherModsAreKnives(GameTestHelper helper) {
        Set<String> mods = Set.of("gobberdelight", "undergardendelight", "frenchdelight", "soldiersdelight", "tinkersdelight");
        for (ResourceLocation id : BuiltInRegistries.ITEM.keySet()) {
            if (mods.contains(id.getNamespace()) && id.getPath().endsWith("_knife")) {
                helper.assertTrue(Knives.isKnife(new ItemStack(BuiltInRegistries.ITEM.get(id))), id + " is no knife");
            }
        }
        helper.succeed();
    }

    private static void assertStation(GameTestHelper helper, String block, ResourceLocation station) {
        BlockState state = BuiltInRegistries.BLOCK.get(new ResourceLocation(block)).defaultBlockState();
        helper.assertTrue(Diegesis.stationFor(state).filter(type -> type.id().equals(station)).isPresent(), block + " is no " + station);
    }

    /** With Hands-On Delight's own cutting board, so a failure here is one of the test's setting, not of our stations. */
    @GameTest(template = PLATFORM)
    public static void testPlayerOpensStation(GameTestHelper helper) {
        helper.setBlock(TABLE, BuiltInRegistries.BLOCK.get(new ResourceLocation("farmersdelight:cutting_board")));
        FakePlayer player = TestPlayers.at(helper, TABLE);
        helper.assertTrue(TestStations.open(player, helper.absolutePos(TABLE)), "The cutting board did not open");
        helper.assertTrue(Diegesis.activeStation(helper.getLevel(), helper.absolutePos(TABLE)).isPresent(), "Nothing is open");
        Diegesis.close(player);
        helper.succeed();
    }
}
