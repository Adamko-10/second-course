package dev.adamko10.secondcourse.gametest;

import com.pockyl.diegesis.api.Diegesis;
import dev.adamko10.secondcourse.SecondCourse;
import dev.adamko10.secondcourse.StagedDish;
import dev.adamko10.secondcourse.feast.Feast;
import dev.adamko10.secondcourse.feast.FeastServing;
import dev.adamko10.secondcourse.feast.FeastStation;
import dev.adamko10.secondcourse.slice.Pastry;
import dev.adamko10.secondcourse.slice.SliceStation;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import vectorwing.farmersdelight.common.registry.ModItems;

/** The dishes of other mods that change from block to block, in the real mods. Without a mod its dishes are passed over. */
@GameTestHolder(SecondCourse.MOD_ID)
@PrefixGameTestTemplate(false)
public final class StagedDishTests {
    private static final BlockPos TABLE = new BlockPos(4, 1, 4);
    private static final Direction FACING = Direction.EAST;

    private StagedDishTests() {
    }

    /** Without this the other tests would pass although a mod renamed its dish. */
    @GameTest(template = FoundationTests.PLATFORM)
    public static void everyDishOfAModThatIsThereIsFound(GameTestHelper helper) {
        Map<String, List<String>> pies = Map.of(
                "gobberdelight", List.of("gooey_pie", "nether_gooey_pie", "ender_gooey_pie"),
                "undergardendelight", List.of("blisterberry_pie", "droopfruit_pie", "gloomgourd_pie"),
                "tinkersdelight", List.of("honey_pie", "cheesecake"),
                "cheesedelight", List.of("cheese_wheel", "parmesan_wheel", "cheddar_wheel", "pizza"));
        Map<String, List<String>> feasts = Map.of(
                "undergardendelight", List.of("stuffed_gloomgourd"),
                "roll_delight", List.of("legendary_roll_medley", "mythical_roll_medley"),
                "unusual_delight", List.of("dragon_loaf", "snow_head"));
        check(helper, pies, SliceStation.ID);
        check(helper, feasts, FeastStation.ID);
        helper.succeed();
    }

    private static void check(GameTestHelper helper, Map<String, List<String>> dishes, ResourceLocation station) {
        dishes.forEach((mod, names) -> names.stream().filter(name -> ModList.get().isLoaded(mod)).forEach(name -> {
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(mod, name);
            helper.assertTrue(BuiltInRegistries.BLOCK.containsKey(id), "No block " + id);
            Block block = BuiltInRegistries.BLOCK.get(id);
            StagedDish dish = StagedDish.pie(block).or(() -> StagedDish.feast(block)).orElseThrow();
            for (ResourceLocation stage : dish.blocks()) {
                helper.assertTrue(BuiltInRegistries.BLOCK.containsKey(stage), "No block " + stage);
                BlockState state = BuiltInRegistries.BLOCK.get(stage).defaultBlockState();
                helper.assertTrue(Diegesis.stationFor(state).filter(type -> type.id().equals(station)).isPresent(), stage + " is no " + station);
            }
            dish.portions().forEach(portion -> helper.assertTrue(BuiltInRegistries.ITEM.containsKey(portion), "No item " + portion));
        }));
    }

    @GameTest(template = FoundationTests.PLATFORM)
    public static void everyPieGivesAllItsSlices(GameTestHelper helper) {
        for (Block block : StagedDish.pies()) {
            StagedDish dish = StagedDish.pie(block).orElseThrow();
            if (dish.gone(block.defaultBlockState()) > 0) {
                continue;
            }
            FakePlayer cook = guest(helper, block, new ItemStack(ModItems.IRON_KNIFE.get()));
            for (int gone = 0; gone < dish.total(); gone++) {
                BlockState now = helper.getBlockState(TABLE);
                helper.assertTrue(Pastry.of(now).orElseThrow().gone() == gone, block + ": wrong slice " + now);
                helper.assertTrue(now.getOptionalValue(BlockStateProperties.HORIZONTAL_FACING).orElse(FACING) == FACING, block + " turned round");
                cut(helper, cook, SliceStation.ACTION_CUT, gone);
                // The same cut once more comes too late.
                cut(helper, cook, SliceStation.ACTION_CUT, gone);
                has(helper, cook, dish.portion(gone), gone + 1);
            }
            isGone(helper, block);
            helper.assertTrue(cook.getMainHandItem().is(ModItems.IRON_KNIFE.get()), "The knife left the hand");
            Diegesis.close(cook);
        }
        helper.assertTrue(helper.getEntities(EntityType.ITEM).isEmpty(), "Something fell to the floor");
        helper.succeed();
    }

    @GameTest(template = FoundationTests.PLATFORM)
    public static void aSliceIsEatenOnlyWhereTheBlockAllowsIt(GameTestHelper helper) {
        for (Block block : StagedDish.pies()) {
            StagedDish dish = StagedDish.pie(block).orElseThrow();
            int before = dish.gone(block.defaultBlockState());
            FakePlayer cook = guest(helper, block, new ItemStack(ModItems.IRON_KNIFE.get()));
            cook.getFoodData().setFoodLevel(4);
            cut(helper, cook, SliceStation.ACTION_EAT, before);
            int after = Pastry.of(helper.getBlockState(TABLE)).map(Pastry::gone).orElse(dish.total());
            helper.assertTrue(after == before + (dish.isWheel() ? 0 : 1), block + ": after a bite " + after + " slices are gone");
            helper.assertTrue(cook.getFoodData().getFoodLevel() > 4 != dish.isWheel(), block + ": food " + cook.getFoodData().getFoodLevel());
            has(helper, cook, dish.portion(before), 0);
            Diegesis.close(cook);
        }
        helper.succeed();
    }

    @GameTest(template = FoundationTests.PLATFORM)
    public static void everyFeastServesAllItsPortions(GameTestHelper helper) {
        for (Block block : StagedDish.feasts()) {
            StagedDish dish = StagedDish.feast(block).orElseThrow();
            if (dish.gone(block.defaultBlockState()) > 0) {
                continue;
            }
            FakePlayer guest = guest(helper, block, ItemStack.EMPTY);
            if (dish.needsBowl()) {
                serve(helper, guest, FeastStation.ACTION_SERVE);
                helper.assertTrue(portionsLeft(helper) == dish.total(), block + " served without a bowl");
                guest.getInventory().setItem(20, new ItemStack(Items.BOWL, dish.total() + 1));
            }
            for (int gone = 0; gone < dish.total(); gone++) {
                Feast feast = Feast.read(helper.getBlockState(TABLE)).orElseThrow();
                helper.assertTrue(feast.servings() == dish.total() - gone, block + ": wrong number left " + feast);
                helper.assertTrue(feast.portion().is(dish.portion(gone)) && feast.portionAt(feast.servings()).is(dish.portion(gone)),
                        block + " offers " + feast.portion());
                Item portion = dish.portion(gone);
                int before = everywhere(helper, guest, portion);
                serve(helper, guest, FeastStation.ACTION_SERVE);
                helper.assertTrue(everywhere(helper, guest, portion) == before + 1, block + " did not give " + portion);
                helper.assertTrue(!dish.needsBowl() || guest.getInventory().countItem(Items.BOWL) == dish.total() - gone, "Wrong number of bowls");
            }
            if (!dish.needsBowl()) {
                helper.assertTrue(portionsLeft(helper) == 0, block + " is not empty");
                serve(helper, guest, FeastStation.ACTION_CLEAR);
                helper.assertTrue(everywhere(helper, guest, Items.BOWL) == 1, "The platter's bowl is missing");
            }
            isGone(helper, block);
            helper.killAllEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class);
            Diegesis.close(guest);
        }
        helper.succeed();
    }

    private static FakePlayer guest(GameTestHelper helper, Block block, ItemStack held) {
        helper.setBlock(TABLE, block.defaultBlockState().trySetValue(BlockStateProperties.HORIZONTAL_FACING, FACING));
        FakePlayer player = TestPlayers.at(helper, TABLE);
        player.setItemInHand(InteractionHand.MAIN_HAND, held);
        helper.assertTrue(TestStations.open(player, helper.absolutePos(TABLE)), block + " did not open");
        return player;
    }

    private static void cut(GameTestHelper helper, FakePlayer player, String action, int gone) {
        CompoundTag data = new CompoundTag();
        data.putInt(SliceStation.GONE, gone);
        TestStations.act(player, helper.absolutePos(TABLE), action, data);
    }

    private static void serve(GameTestHelper helper, FakePlayer player, String action) {
        CompoundTag data = new CompoundTag();
        data.putInt(FeastStation.FROM, FeastServing.ANYWHERE);
        TestStations.act(player, helper.absolutePos(TABLE), action, data);
    }

    private static int portionsLeft(GameTestHelper helper) {
        return Feast.read(helper.getBlockState(TABLE)).map(Feast::servings).orElse(-1);
    }

    /** With the player or at their feet: some blocks drop a portion there. */
    private static int everywhere(GameTestHelper helper, FakePlayer player, Item item) {
        return player.getInventory().countItem(item) + helper.getEntities(EntityType.ITEM).stream()
                .filter(entity -> entity.getItem().is(item)).mapToInt(entity -> entity.getItem().getCount()).sum();
    }

    private static void has(GameTestHelper helper, FakePlayer player, Item item, int count) {
        int found = player.getInventory().countItem(item);
        helper.assertTrue(found == count, "Expected " + count + " of " + item + ", the player has " + found);
    }

    private static void isGone(GameTestHelper helper, Block block) {
        helper.assertTrue(helper.getBlockState(TABLE).isAir(), block + " should be gone after its last portion");
    }
}
