package dev.adamko10.secondcourse.gametest;

import com.pockyl.diegesis.api.Diegesis;
import dev.adamko10.secondcourse.slice.Pastry;
import dev.adamko10.secondcourse.slice.SliceStation;
import java.util.List;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import vectorwing.farmersdelight.common.block.PieBlock;
import vectorwing.farmersdelight.common.registry.ModBlocks;
import vectorwing.farmersdelight.common.registry.ModItems;

/** Pies and cakes: the right slices, never one too many or too few, and no use taken away from the block. */
public final class SliceTests implements FabricGameTest {
    private static final BlockPos TABLE = new BlockPos(4, 1, 4);
    private static final int CAKE_SLICES = 7;
    private static final int PIE_SLICES = 4;

    @GameTest(template = FoundationTests.PLATFORM)
    public static void everyPieGivesAllItsSlices(GameTestHelper helper) {
        List<PieBlock> pies = BuiltInRegistries.BLOCK.stream().filter(PieBlock.class::isInstance).map(PieBlock.class::cast).toList();
        helper.assertTrue(pies.size() >= PIE_SLICES, "Farmer's Delight's pies are missing");
        for (PieBlock pie : pies) {
            FakePlayer cook = cook(helper, pie);
            open(helper, cook);
            for (int gone = 0; gone < pie.getMaxBites(); gone++) {
                act(helper, cook, SliceStation.ACTION_CUT, gone);
                assertCount(helper, cook, pie.getPieSliceItem().getItem(), gone + 1);
            }
            assertGone(helper);
            Diegesis.close(cook);
        }
        assertFloor(helper, 0);
        helper.succeed();
    }

    @GameTest(template = FoundationTests.PLATFORM)
    public static void cakeGivesSevenSlices(GameTestHelper helper) {
        FakePlayer cook = cook(helper, Blocks.CAKE);
        open(helper, cook);
        for (int gone = 0; gone < CAKE_SLICES; gone++) {
            act(helper, cook, SliceStation.ACTION_CUT, gone);
        }
        assertCount(helper, cook, ModItems.CAKE_SLICE.get(), CAKE_SLICES);
        assertGone(helper);
        assertFloor(helper, 0);
        helper.succeed();
    }

    /** Farmer's Delight cuts the cake from the click itself: opening the station must not cost a slice. */
    @GameTest(template = FoundationTests.PLATFORM)
    public static void openingTheStationLeavesTheCakeWhole(GameTestHelper helper) {
        FakePlayer cook = cook(helper, Blocks.CAKE);
        open(helper, cook);
        assertGoneSlices(helper, 0);
        assertCount(helper, cook, ModItems.CAKE_SLICE.get(), 0);
        assertFloor(helper, 0);
        helper.succeed();
    }

    /**
     * Any click that reaches the server opened no station (sneaking, a client without Diegesis): it stays as it was. The cook stands on
     * the cake, because Refabricated for 1.20.1 cuts the cake at the player's feet and not the one that was clicked.
     */
    @GameTest(template = FoundationTests.PLATFORM)
    public static void normalClickStillCutsTheCake(GameTestHelper helper) {
        FakePlayer cook = cook(helper, Blocks.CAKE);
        BlockPos pos = helper.absolutePos(TABLE);
        cook.moveTo(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
        BlockHitResult hit = new BlockHitResult(new Vec3(pos.getX() + 0.6, pos.getY() + 0.5, pos.getZ() + 0.4), Direction.UP, pos, false);
        cook.gameMode.useItemOn(cook, helper.getLevel(), cook.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
        assertGoneSlices(helper, 1);
        assertFloor(helper, 1);
        helper.succeed();
    }

    /** Our cut tells Farmer's Delight where the dish is, so a cake under the cook's feet stays whole. */
    @GameTest(template = FoundationTests.PLATFORM)
    public static void aCakeAtTheFeetStaysWhole(GameTestHelper helper) {
        for (Block dish : new Block[] {ModBlocks.APPLE_PIE.get(), Blocks.CAKE}) {
            FakePlayer cook = cook(helper, dish);
            helper.setBlock(TABLE.north(), Blocks.CAKE);
            open(helper, cook);
            act(helper, cook, SliceStation.ACTION_CUT, 0);
            assertGoneSlices(helper, 1);
            helper.assertBlockState(TABLE.north(), state -> state.equals(Blocks.CAKE.defaultBlockState()), () -> "The wrong cake was cut");
            Diegesis.close(cook);
        }
        helper.succeed();
    }

    /** The click passes Farmer's Delight by, but a mod that protects the place must still be asked, at opening and at each cut. */
    @GameTest(template = FoundationTests.PLATFORM)
    public static void aProtectedCakeStaysWhole(GameTestHelper helper) {
        FakePlayer cook = cook(helper, Blocks.CAKE);
        BlockPos pos = helper.absolutePos(TABLE);
        ClaimedLand.BLOCKS.add(pos);
        helper.assertFalse(TestStations.open(cook, pos), "The station opened on protected land");
        ClaimedLand.BLOCKS.remove(pos);
        open(helper, cook);
        ClaimedLand.BLOCKS.add(pos);
        act(helper, cook, SliceStation.ACTION_CUT, 0);
        cook.getFoodData().setFoodLevel(4);
        act(helper, cook, SliceStation.ACTION_EAT, 0);
        ClaimedLand.BLOCKS.remove(pos);
        assertGoneSlices(helper, 0);
        assertFloor(helper, 0);
        helper.succeed();
    }

    /** A machine right above the cake clicks the exact middle of its top, and that is the middle of the block too. It stands on the cake as above. */
    @GameTest(template = FoundationTests.PLATFORM)
    public static void aMachineStillCutsTheCake(GameTestHelper helper) {
        helper.setBlock(TABLE, Blocks.CAKE);
        FakePlayer machine = TestPlayers.at(helper, TABLE);
        machine.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.IRON_KNIFE.get()));
        BlockPos pos = helper.absolutePos(TABLE);
        machine.moveTo(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        machine.gameMode.useItemOn(machine, helper.getLevel(), machine.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
        assertGoneSlices(helper, 1);
        assertFloor(helper, 1);
        helper.succeed();
    }

    @GameTest(template = FoundationTests.PLATFORM)
    public static void onlyAKnifeOpens(GameTestHelper helper) {
        FakePlayer player = cook(helper, ModBlocks.APPLE_PIE.get());
        helper.assertTrue(opens(helper, player), "A knife in the hand should open the pie");
        player.setShiftKeyDown(true);
        helper.assertFalse(opens(helper, player), "Sneaking should leave the pie its own use");
        player.setShiftKeyDown(false);
        player.getInventory().setItem(5, player.getMainHandItem().copy());
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
        helper.assertFalse(opens(helper, player), "Another item in the hand should leave the pie its own use");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.assertTrue(opens(helper, player), "An empty hand and a knife in the inventory should open the pie");
        player.getInventory().setItem(5, ItemStack.EMPTY);
        helper.assertFalse(opens(helper, player), "Without a knife the pie should not open");
        helper.succeed();
    }

    @GameTest(template = FoundationTests.PLATFORM)
    public static void withoutAKnifeNothingIsCut(GameTestHelper helper) {
        FakePlayer cook = cook(helper, ModBlocks.APPLE_PIE.get());
        open(helper, cook);
        cook.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
        act(helper, cook, SliceStation.ACTION_CUT, 0);
        assertGoneSlices(helper, 0);
        assertFloor(helper, 0);
        helper.succeed();
    }

    /** The second player's cut of the same slice comes too late and changes nothing; the next slice is theirs. */
    @GameTest(template = FoundationTests.PLATFORM)
    public static void twoPlayersNeverGetTheSameSlice(GameTestHelper helper) {
        FakePlayer first = cook(helper, ModBlocks.APPLE_PIE.get());
        FakePlayer second = TestPlayers.at(helper, TABLE);
        second.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.IRON_KNIFE.get()));
        open(helper, first);
        helper.assertTrue(TestStations.open(second, helper.absolutePos(TABLE)), "The second player could not join");
        for (int gone = 0; gone < PIE_SLICES; gone++) {
            FakePlayer fast = gone % 2 == 0 ? first : second;
            act(helper, fast, SliceStation.ACTION_CUT, gone);
            act(helper, fast == first ? second : first, SliceStation.ACTION_CUT, gone);
        }
        assertCount(helper, first, ModItems.APPLE_PIE_SLICE.get(), PIE_SLICES / 2);
        assertCount(helper, second, ModItems.APPLE_PIE_SLICE.get(), PIE_SLICES / 2);
        assertGone(helper);
        assertFloor(helper, 0);
        helper.succeed();
    }

    @GameTest(template = FoundationTests.PLATFORM)
    public static void aFullInventoryDropsTheSlice(GameTestHelper helper) {
        for (GameType mode : new GameType[] {GameType.SURVIVAL, GameType.CREATIVE}) {
            FakePlayer cook = cook(helper, ModBlocks.APPLE_PIE.get());
            cook.setGameMode(mode);
            for (int slot = 0; slot < Inventory.INVENTORY_SIZE; slot++) {
                if (slot != cook.getInventory().selected) {
                    cook.getInventory().setItem(slot, new ItemStack(Items.DIRT, 64));
                }
            }
            open(helper, cook);
            act(helper, cook, SliceStation.ACTION_CUT, 0);
            assertGoneSlices(helper, 1);
            assertCount(helper, cook, ModItems.APPLE_PIE_SLICE.get(), 0);
            assertFloor(helper, 1);
            helper.killAllEntitiesOfClass(ItemEntity.class);
            Diegesis.close(cook);
        }
        helper.succeed();
    }

    /** A normal cut does not wear a knife, so neither does ours; and everything stays in the slot it was in. */
    @GameTest(template = FoundationTests.PLATFORM)
    public static void theKnifeStaysWhereItWas(GameTestHelper helper) {
        ItemStack knife = new ItemStack(ModItems.IRON_KNIFE.get());
        for (int slot : new int[] {0, 7, 20, Inventory.SLOT_OFFHAND}) {
            FakePlayer cook = cook(helper, Blocks.CAKE);
            open(helper, cook);
            cook.getInventory().clearContent();
            cook.getInventory().setItem(slot, knife.copy());
            if (slot != 0) {
                cook.getInventory().setItem(0, new ItemStack(Items.STICK, 3));
            }
            act(helper, cook, SliceStation.ACTION_CUT, 0);
            assertGoneSlices(helper, 1);
            helper.assertTrue(ItemStack.matches(cook.getInventory().getItem(slot), knife), "The knife in slot " + slot + " changed");
            helper.assertTrue(slot == 0 || cook.getInventory().getItem(0).getCount() == 3, "The hand's own item changed");
            assertCount(helper, cook, ModItems.CAKE_SLICE.get(), 1);
            Diegesis.close(cook);
        }
        FakePlayer cook = cook(helper, Blocks.CAKE);
        open(helper, cook);
        cook.getInventory().clearContent();
        cook.inventoryMenu.setCarried(knife.copy());
        act(helper, cook, SliceStation.ACTION_CUT, 0);
        helper.assertTrue(ItemStack.matches(cook.inventoryMenu.getCarried(), knife), "The knife on the cursor changed");
        assertCount(helper, cook, ModItems.CAKE_SLICE.get(), 1);
        helper.succeed();
    }

    @GameTest(template = FoundationTests.PLATFORM)
    public static void aSliceCanBeEatenFromTheDish(GameTestHelper helper) {
        for (Block block : new Block[] {ModBlocks.APPLE_PIE.get(), Blocks.CAKE}) {
            FakePlayer cook = cook(helper, block);
            open(helper, cook);
            cook.getFoodData().setFoodLevel(20);
            act(helper, cook, SliceStation.ACTION_EAT, 0);
            assertGoneSlices(helper, 0);
            cook.getFoodData().setFoodLevel(4);
            act(helper, cook, SliceStation.ACTION_EAT, 0);
            assertGoneSlices(helper, 1);
            helper.assertTrue(cook.getFoodData().getFoodLevel() > 4, "Eating did not feed the player");
            Diegesis.close(cook);
        }
        assertFloor(helper, 0);
        helper.succeed();
    }

    /** Puts {@code block} on the table and a player with a knife in the hand before it. */
    private static FakePlayer cook(GameTestHelper helper, Block block) {
        helper.setBlock(TABLE, block);
        FakePlayer player = TestPlayers.person(helper, TABLE);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.IRON_KNIFE.get()));
        return player;
    }

    private static void open(GameTestHelper helper, FakePlayer player) {
        helper.assertTrue(TestStations.open(player, helper.absolutePos(TABLE)), "The station did not open");
    }

    private static boolean opens(GameTestHelper helper, FakePlayer player) {
        return SliceStation.opens(player, helper.absolutePos(TABLE), helper.getBlockState(TABLE));
    }

    private static void act(GameTestHelper helper, FakePlayer player, String action, int gone) {
        CompoundTag data = new CompoundTag();
        data.putInt(SliceStation.GONE, gone);
        TestStations.act(player, helper.absolutePos(TABLE), action, data);
    }

    private static void assertCount(GameTestHelper helper, FakePlayer player, Item item, int count) {
        int found = player.getInventory().countItem(item);
        helper.assertTrue(found == count, "Expected " + count + " of " + item + ", the player has " + found);
    }

    private static void assertGoneSlices(GameTestHelper helper, int gone) {
        int found = Pastry.of(helper.getBlockState(TABLE)).map(Pastry::gone).orElse(-1);
        helper.assertTrue(found == gone, "Expected " + gone + " slices gone, but it is " + found);
    }

    private static void assertGone(GameTestHelper helper) {
        helper.assertTrue(helper.getBlockState(TABLE).isAir(), "The dish should be gone after its last slice");
    }

    private static void assertFloor(GameTestHelper helper, int count) {
        int found = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(TABLE)).inflate(4)).size();
        helper.assertTrue(found == count, "Expected " + count + " items on the floor, found " + found);
    }
}
