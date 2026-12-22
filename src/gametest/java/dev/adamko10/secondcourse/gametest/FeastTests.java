package dev.adamko10.secondcourse.gametest;

import com.pockyl.diegesis.api.Diegesis;
import dev.adamko10.secondcourse.feast.Feast;
import dev.adamko10.secondcourse.feast.FeastServing;
import dev.adamko10.secondcourse.feast.FeastStation;
import java.util.List;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import vectorwing.farmersdelight.common.block.FeastBlock;
import vectorwing.farmersdelight.common.block.RiceRollMedleyBlock;

/** Feasts served by hand: the right things for the right containers, and never one item more or less than at the block itself. */
public final class FeastTests {
    private static final BlockPos TABLE = new BlockPos(4, 1, 4);
    private static final String CHICKEN = "roast_chicken";
    /** How far from the dish what falls to the ground still counts, blocks. */
    private static final double AROUND = 4;

    // The setting

    private static Block delightBlock(String name) {
        return BuiltInRegistries.BLOCK.getValue(delight(name));
    }

    private static Item delightItem(String name) {
        return BuiltInRegistries.ITEM.getValue(delight(name));
    }

    private static Identifier delight(String name) {
        return Identifier.fromNamespaceAndPath("farmersdelight", name);
    }

    private static BlockState withServings(Block feast, int servings) {
        return feast.defaultBlockState().setValue(((FeastBlock) feast).getServingsProperty(), servings);
    }

    private static BlockState chicken(int servings) {
        return withServings(delightBlock(CHICKEN + "_block"), servings);
    }

    /** A player at the open station on {@code dish}. */
    private static FakePlayer guest(GameTestHelper helper, BlockState dish) {
        helper.setBlock(TABLE, dish);
        return anotherGuest(helper);
    }

    private static FakePlayer anotherGuest(GameTestHelper helper) {
        FakePlayer player = TestPlayers.at(helper, TABLE);
        helper.assertTrue(TestStations.open(player, helper.absolutePos(TABLE)), "The feast did not open");
        return player;
    }

    private static void act(GameTestHelper helper, FakePlayer player, String action, int from, boolean all) {
        CompoundTag data = new CompoundTag();
        data.putInt(FeastStation.FROM, from);
        data.putBoolean(FeastStation.ALL, all);
        TestStations.act(player, helper.absolutePos(TABLE), action, data);
    }

    private static void serve(GameTestHelper helper, FakePlayer player, int from) {
        act(helper, player, FeastStation.ACTION_SERVE, from, false);
    }

    private static int servings(GameTestHelper helper) {
        return Feast.read(helper.getBlockState(TABLE)).map(Feast::servings).orElse(-1);
    }

    /** What the player has of an item anywhere: inventory, off hand, cursor. */
    private static int has(Player player, Item item) {
        ItemStack carried = player.inventoryMenu.getCarried();
        return player.getInventory().countItem(item) + (carried.is(item) ? carried.getCount() : 0);
    }

    private static int onGround(GameTestHelper helper, Item item) {
        AABB area = new AABB(helper.absolutePos(TABLE)).inflate(AROUND);
        List<ItemEntity> found = helper.getLevel().getEntitiesOfClass(ItemEntity.class, area, entity -> entity.getItem().is(item));
        return found.stream().mapToInt(entity -> entity.getItem().getCount()).sum();
    }

    private static void check(GameTestHelper helper, String what, int expected, int found) {
        helper.assertTrue(expected == found, what + ": expected " + expected + ", found " + found);
    }

    private static void finish(GameTestHelper helper, FakePlayer... players) {
        for (FakePlayer player : players) {
            Diegesis.close(player);
        }
        helper.succeed();
    }

    // Opening

    @GameTest(structure = FoundationTests.PLATFORM, maxTicks = FoundationTests.TICKS)
    public void everyFeastIsAStation(GameTestHelper helper) {
        List<Block> feasts = BuiltInRegistries.BLOCK.stream().filter(FeastBlock.class::isInstance).toList();
        helper.assertTrue(feasts.size() >= 6, "Farmer's Delight alone has six feasts, found " + feasts);
        for (Block feast : feasts) {
            boolean ours = Diegesis.stationFor(feast.defaultBlockState()).filter(type -> type.id().equals(FeastStation.ID)).isPresent();
            helper.assertTrue(ours, feast + " has no station");
        }
        helper.succeed();
    }

    @GameTest(structure = FoundationTests.PLATFORM, maxTicks = FoundationTests.TICKS)
    public void opensOnlyForTheRightHand(GameTestHelper helper) {
        helper.setBlock(TABLE, chicken(4));
        BlockPos pos = helper.absolutePos(TABLE);
        FakePlayer player = TestPlayers.at(helper, TABLE);
        helper.assertTrue(FeastStation.opens(player, pos, chicken(4)), "An empty hand opens");
        player.getInventory().setItem(0, new ItemStack(Items.BOWL));
        helper.assertTrue(FeastStation.opens(player, pos, chicken(4)), "A bowl opens");
        player.setShiftKeyDown(true);
        helper.assertFalse(FeastStation.opens(player, pos, chicken(4)), "Sneaking keeps the block's own use");
        player.setShiftKeyDown(false);
        player.getInventory().setItem(0, new ItemStack(Items.IRON_SWORD));
        helper.assertFalse(FeastStation.opens(player, pos, chicken(4)), "A sword keeps the block's own use");
        player.getInventory().setItem(0, ItemStack.EMPTY);
        helper.assertFalse(FeastStation.opens(player, pos, chicken(0)), "An empty dish keeps the block's own use");
        helper.succeed();
    }

    // Serving

    @GameTest(structure = FoundationTests.PLATFORM, maxTicks = FoundationTests.TICKS)
    public void bowlInHandIsFilled(GameTestHelper helper) {
        FakePlayer player = guest(helper, chicken(4));
        player.getInventory().setItem(0, new ItemStack(Items.BOWL, 3));
        serve(helper, player, FeastServing.ANYWHERE);
        check(helper, "Portions", 1, has(player, delightItem(CHICKEN)));
        check(helper, "Bowls", 2, has(player, Items.BOWL));
        check(helper, "Servings left", 3, servings(helper));
        helper.assertTrue(player.getMainHandItem().is(Items.BOWL), "The bowls stay in the hand");
        finish(helper, player);
    }

    @GameTest(structure = FoundationTests.PLATFORM, maxTicks = FoundationTests.TICKS)
    public void bowlIsFoundInTheInventory(GameTestHelper helper) {
        FakePlayer player = guest(helper, chicken(4));
        player.getInventory().setItem(0, new ItemStack(Items.IRON_SWORD));
        player.getInventory().setItem(20, new ItemStack(Items.BOWL, 2));
        serve(helper, player, FeastServing.ANYWHERE);
        check(helper, "Portions", 1, has(player, delightItem(CHICKEN)));
        check(helper, "Bowls in their slot", 1, player.getInventory().getItem(20).getCount());
        helper.assertTrue(player.getMainHandItem().is(Items.IRON_SWORD), "The sword is back in the hand");
        finish(helper, player);
    }

    @GameTest(structure = FoundationTests.PLATFORM, maxTicks = FoundationTests.TICKS)
    public void bowlInTheOffHandIsFilled(GameTestHelper helper) {
        FakePlayer player = guest(helper, chicken(4));
        player.getInventory().setItem(Inventory.SLOT_OFFHAND, new ItemStack(Items.BOWL, 2));
        serve(helper, player, FeastServing.ANYWHERE);
        check(helper, "Portions", 1, has(player, delightItem(CHICKEN)));
        check(helper, "Bowls in the off hand", 1, player.getOffhandItem().getCount());
        finish(helper, player);
    }

    @GameTest(structure = FoundationTests.PLATFORM, maxTicks = FoundationTests.TICKS)
    public void bowlOnTheCursorIsDipped(GameTestHelper helper) {
        FakePlayer player = guest(helper, chicken(4));
        player.getInventory().setItem(0, new ItemStack(Items.IRON_SWORD));
        player.inventoryMenu.setCarried(new ItemStack(Items.BOWL, 2));
        serve(helper, player, FeastServing.CURSOR);
        check(helper, "Bowls on the cursor", 1, player.inventoryMenu.getCarried().getCount());
        serve(helper, player, FeastServing.CURSOR);
        check(helper, "Portions", 2, has(player, delightItem(CHICKEN)));
        check(helper, "Bowls", 0, has(player, Items.BOWL));
        check(helper, "Servings left", 2, servings(helper));
        check(helper, "Swords", 1, has(player, Items.IRON_SWORD));
        helper.assertTrue(player.getMainHandItem().is(Items.IRON_SWORD), "The sword is back in the hand");
        player.inventoryMenu.setCarried(ItemStack.EMPTY);
        finish(helper, player);
    }

    @GameTest(structure = FoundationTests.PLATFORM, maxTicks = FoundationTests.TICKS)
    public void wrongContainerDoesNothing(GameTestHelper helper) {
        FakePlayer player = guest(helper, chicken(4));
        player.getInventory().setItem(0, new ItemStack(Items.STICK, 5));
        player.inventoryMenu.setCarried(new ItemStack(Items.GLASS_BOTTLE, 5));
        for (int from : new int[] {FeastServing.ANYWHERE, FeastServing.CURSOR, 0, 7, 36, 99, -50}) {
            serve(helper, player, from);
        }
        check(helper, "Servings left", 4, servings(helper));
        check(helper, "Portions", 0, has(player, delightItem(CHICKEN)));
        check(helper, "Sticks", 5, has(player, Items.STICK));
        check(helper, "Bottles", 5, has(player, Items.GLASS_BOTTLE));
        helper.assertFalse(Feast.isLeftAlone(delightBlock(CHICKEN + "_block")), "A missing bowl is not the feast's fault");
        player.inventoryMenu.setCarried(ItemStack.EMPTY);
        finish(helper, player);
    }

    /** Every feast of Farmer's Delight, portion by portion to the end, against what the block says it serves. */
    @GameTest(structure = FoundationTests.PLATFORM, maxTicks = FoundationTests.TICKS)
    public void everyFeastServesAllItsPortions(GameTestHelper helper) {
        for (Block block : BuiltInRegistries.BLOCK.stream().filter(FeastBlock.class::isInstance).toList()) {
            if (!BuiltInRegistries.BLOCK.getKey(block).getNamespace().equals("farmersdelight")) {
                continue;
            }
            FeastBlock feast = (FeastBlock) block;
            FakePlayer player = guest(helper, withServings(block, feast.getMaxServings()));
            for (int left = feast.getMaxServings(); left > 0; left--) {
                Feast now = Feast.read(helper.getBlockState(TABLE)).orElseThrow();
                check(helper, block + " servings", left, now.servings());
                int before = has(player, now.portion().getItem());
                if (now.needsContainer()) {
                    player.getInventory().add(now.container().copy());
                }
                serve(helper, player, FeastServing.ANYWHERE);
                check(helper, block + " portion " + left, before + 1, has(player, now.portion().getItem()));
                if (now.needsContainer()) {
                    check(helper, block + " containers", 0, has(player, now.container().getItem()));
                }
            }
            check(helper, block + " at the end", feast.hasLeftovers ? 0 : -1, servings(helper));
            Diegesis.close(player);
        }
        helper.succeed();
    }

    /** The medley needs no container and serves another roll as it empties. */
    @GameTest(structure = FoundationTests.PLATFORM, maxTicks = FoundationTests.TICKS)
    public void riceRollsAreTakenByHand(GameTestHelper helper) {
        RiceRollMedleyBlock medley = (RiceRollMedleyBlock) delightBlock("rice_roll_medley_block");
        FakePlayer player = guest(helper, medley.defaultBlockState());
        act(helper, player, FeastStation.ACTION_SERVE, FeastServing.ANYWHERE, true);
        check(helper, "Kelp rolls", 3, has(player, delightItem("kelp_roll_slice")));
        check(helper, "Salmon rolls", 3, has(player, delightItem("salmon_roll")));
        check(helper, "Cod rolls", 2, has(player, delightItem("cod_roll")));
        check(helper, "Servings left", 0, servings(helper));
        finish(helper, player);
    }

    @GameTest(structure = FoundationTests.PLATFORM, maxTicks = FoundationTests.TICKS)
    public void shiftFillsAsManyBowlsAsThereAre(GameTestHelper helper) {
        FakePlayer player = guest(helper, chicken(4));
        player.getInventory().setItem(9, new ItemStack(Items.BOWL, 3));
        act(helper, player, FeastStation.ACTION_SERVE, 9, true);
        check(helper, "Portions", 3, has(player, delightItem(CHICKEN)));
        check(helper, "Bowls", 0, has(player, Items.BOWL));
        check(helper, "Servings left", 1, servings(helper));
        finish(helper, player);
    }

    // Edges

    @GameTest(structure = FoundationTests.PLATFORM, maxTicks = FoundationTests.TICKS)
    public void fullInventoryLosesNothing(GameTestHelper helper) {
        FakePlayer player = guest(helper, chicken(4));
        for (int slot = 0; slot < Inventory.INVENTORY_SIZE; slot++) {
            player.getInventory().setItem(slot, new ItemStack(Items.IRON_SWORD));
        }
        player.getInventory().setItem(30, new ItemStack(Items.BOWL, 2));
        Item portion = delightItem(CHICKEN);
        // One bowl stays, so there is no room: the portion falls at the player's feet, as at the block itself.
        serve(helper, player, FeastServing.ANYWHERE);
        check(helper, "Portions in the inventory", 0, has(player, portion));
        check(helper, "Portions on the ground", 1, onGround(helper, portion));
        // The last bowl makes room for its own portion.
        serve(helper, player, FeastServing.ANYWHERE);
        check(helper, "Portions in the inventory", 1, has(player, portion));
        check(helper, "Portions on the ground", 1, onGround(helper, portion));
        check(helper, "Swords", Inventory.INVENTORY_SIZE - 1, has(player, Items.IRON_SWORD));
        check(helper, "Servings left", 2, servings(helper));
        finish(helper, player);
    }

    /** With no room, Shift must not throw the whole dish on the floor. */
    @GameTest(structure = FoundationTests.PLATFORM, maxTicks = FoundationTests.TICKS)
    public void shiftStopsAtAFullInventory(GameTestHelper helper) {
        FakePlayer player = guest(helper, chicken(4));
        for (int slot = 0; slot < Inventory.INVENTORY_SIZE; slot++) {
            player.getInventory().setItem(slot, new ItemStack(Items.IRON_SWORD));
        }
        player.getInventory().setItem(30, new ItemStack(Items.BOWL, 10));
        act(helper, player, FeastStation.ACTION_SERVE, FeastServing.ANYWHERE, true);
        check(helper, "Portions on the ground", 1, onGround(helper, delightItem(CHICKEN)));
        check(helper, "Bowls", 9, has(player, Items.BOWL));
        check(helper, "Servings left", 3, servings(helper));
        finish(helper, player);
    }

    @GameTest(structure = FoundationTests.PLATFORM, maxTicks = FoundationTests.TICKS)
    public void twoGuestsDoNotGetTheSamePortion(GameTestHelper helper) {
        FakePlayer first = guest(helper, chicken(1));
        FakePlayer second = anotherGuest(helper);
        first.getInventory().setItem(0, new ItemStack(Items.BOWL, 2));
        second.getInventory().setItem(0, new ItemStack(Items.BOWL, 2));
        serve(helper, first, FeastServing.ANYWHERE);
        serve(helper, second, FeastServing.ANYWHERE);
        Item portion = delightItem(CHICKEN);
        check(helper, "Portions of the first", 1, has(first, portion));
        check(helper, "Portions of the second", 0, has(second, portion));
        check(helper, "Bowls of the second", 2, has(second, Items.BOWL));
        check(helper, "Servings left", 0, servings(helper));
        finish(helper, first, second);
    }

    /** The empty dish stays until it is cleared, and then drops just what the block itself drops. */
    @GameTest(structure = FoundationTests.PLATFORM, maxTicks = FoundationTests.TICKS)
    public void emptyDishIsClearedOnce(GameTestHelper helper) {
        FakePlayer player = guest(helper, chicken(1));
        player.getInventory().setItem(0, new ItemStack(Items.BOWL, 2));
        act(helper, player, FeastStation.ACTION_CLEAR, 0, false);
        check(helper, "A dish with food is not cleared", 1, servings(helper));
        serve(helper, player, FeastServing.ANYWHERE);
        serve(helper, player, FeastServing.ANYWHERE);
        check(helper, "Serving never breaks the empty dish", 0, servings(helper));
        act(helper, player, FeastStation.ACTION_CLEAR, 0, false);
        helper.assertBlockPresent(Blocks.AIR, TABLE);
        check(helper, "Bowls dropped", 1, onGround(helper, Items.BOWL));
        check(helper, "Portions", 1, has(player, delightItem(CHICKEN)) + onGround(helper, delightItem(CHICKEN)));
        finish(helper, player);
    }

    /** In creative mode the block keeps the bowl, and still wants one. */
    @GameTest(structure = FoundationTests.PLATFORM, maxTicks = FoundationTests.TICKS)
    public void creativeKeepsTheBowl(GameTestHelper helper) {
        FakePlayer player = guest(helper, chicken(4));
        player.setGameMode(GameType.CREATIVE);
        serve(helper, player, FeastServing.ANYWHERE);
        check(helper, "Servings without a bowl", 4, servings(helper));
        player.getInventory().setItem(12, new ItemStack(Items.BOWL));
        serve(helper, player, FeastServing.ANYWHERE);
        check(helper, "Portions", 1, has(player, delightItem(CHICKEN)));
        check(helper, "Bowls", 1, has(player, Items.BOWL));
        check(helper, "Servings left", 3, servings(helper));
        finish(helper, player);
    }

    /** A feast that refuses its own container is given back to its own use, and the player leaves the station. */
    @GameTest(structure = FoundationTests.PLATFORM, maxTicks = FoundationTests.TICKS)
    public void feastWithItsOwnWayIsLeftAlone(GameTestHelper helper) {
        FakePlayer player = guest(helper, StubbornFeast.BLOCK.defaultBlockState());
        player.getInventory().setItem(0, new ItemStack(Items.BOWL));
        serve(helper, player, FeastServing.ANYWHERE);
        check(helper, "Bowls", 1, has(player, Items.BOWL));
        helper.assertTrue(Feast.isLeftAlone(StubbornFeast.BLOCK), "The feast is not left alone");
        helper.succeedWhen(() -> helper.assertTrue(
                Diegesis.activeStation(helper.getLevel(), helper.absolutePos(TABLE)).isEmpty(), "The station is still open"));
    }
}
