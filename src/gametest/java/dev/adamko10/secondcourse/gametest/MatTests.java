package dev.adamko10.secondcourse.gametest;

import dev.adamko10.secondcourse.SecondCourse;
import java.util.List;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;

/** The baking mat: the right things come out, and nothing is ever made twice or lost. Without Ube's Delight every test passes at once. */
public final class MatTests {
    /** Longer than the station makes a player wait between two rolls. */
    private static final int NEXT_ROLL = 7;
    /** Longer than a finished thing is shown before it goes to the player. */
    private static final int HANDED_OVER = 20;
    private static final String POLVORONE = "ubesdelight:polvorone";
    private static final String RAW_POLVORONE = "ubesdelight:raw_polvorone";

    /** Runs only where the mat is our station. */
    private static void withOurMat(GameTestHelper helper, Consumer<GameTestHelper> test) {
        if (SecondCourse.hasMat()) {
            test.accept(helper);
        } else {
            helper.succeed();
        }
    }

    private static void check(GameTestHelper helper, int is, int wanted, String what) {
        helper.assertTrue(is == wanted, what + ": wanted " + wanted + ", got " + is);
    }

    private static ItemStack of(String id, int count) {
        return new ItemStack(MatTable.item(id), count);
    }

    private static void fillWithStones(FakePlayer cook, int from) {
        for (int slot = from; slot < cook.getInventory().getNonEquipmentItems().size(); slot++) {
            cook.getInventory().setItem(slot, new ItemStack(Items.COBBLESTONE, 64));
        }
    }

    @GameTest(structure = FoundationTests.PLATFORM, maxTicks = FoundationTests.TICKS)
    public void matOpensForTheRightHands(GameTestHelper outer) {
        withOurMat(outer, helper -> {
            MatTable table = new MatTable(helper);
            FakePlayer player = table.passerBy();
            helper.assertTrue(table.opensFor(player), "An empty hand opens the mat");
            player.getInventory().setItem(0, MatTable.pin());
            helper.assertTrue(table.opensFor(player), "A rolling pin opens the mat");
            player.getInventory().setItem(0, new ItemStack(Items.WHEAT));
            helper.assertTrue(table.opensFor(player), "Wheat opens the mat");
            player.setShiftKeyDown(true);
            helper.assertFalse(table.opensFor(player), "Sneaking keeps the mat's own use");
            player.setShiftKeyDown(false);
            player.getInventory().setItem(0, new ItemStack(Items.COBBLESTONE));
            helper.assertFalse(table.opensFor(player), "Cobblestone keeps the mat's own use");
            helper.succeed();
        });
    }

    @GameTest(structure = FoundationTests.PLATFORM, maxTicks = FoundationTests.TICKS)
    public void matKnowsEveryRecipe(GameTestHelper outer) {
        withOurMat(outer, helper -> {
            MatTable table = new MatTable(helper);
            helper.assertTrue(table.recipes() >= 20, "Only " + table.recipes() + " recipes were read");
            List<String> wrong = table.recipesNotFound();
            helper.assertTrue(wrong.isEmpty(), "Not found: " + wrong);
            helper.assertTrue(table.recipesReachTheClient(), "The clients are not sent the recipes of the mat");
            helper.succeed();
        });
    }

    @GameTest(structure = FoundationTests.PLATFORM, maxTicks = FoundationTests.TICKS)
    public void matReadsRecipesAnewAfterAReload(GameTestHelper outer) {
        withOurMat(outer, helper -> {
            MatTable table = new MatTable(helper);
            FakePlayer cook = table.cook(new ItemStack(Items.WHEAT, 3));
            for (int i = 0; i < 3; i++) {
                table.put(cook, 1);
            }
            helper.assertTrue(table.worksWithReloadedRecipe(), "The recipe from before the reload is still used");
            helper.assertTrue(table.noticesReload(), "The recipe book would not notice a reload");
            helper.succeed();
        });
    }

    @GameTest(structure = FoundationTests.PLATFORM, maxTicks = FoundationTests.TICKS)
    public void matBreadTakesOneRoll(GameTestHelper outer) {
        withOurMat(outer, helper -> {
            MatTable table = new MatTable(helper);
            FakePlayer cook = table.cook(new ItemStack(Items.WHEAT, 5), MatTable.pin());
            for (int i = 0; i < 3; i++) {
                table.put(cook, 1);
            }
            check(helper, table.lying(), 3, "wheat on the mat");
            check(helper, table.rollsLeft(), 1, "rolls left");
            table.roll(cook);
            check(helper, table.lying(), 0, "left on the mat");
            check(helper, cook.getInventory().getItem(2).getDamageValue(), 1, "wear of the pin");
            helper.runAfterDelay(HANDED_OVER, () -> {
                int bread = cook.getInventory().countItem(Items.BREAD);
                helper.assertTrue(bread == 1 || bread == 2, "Three wheat gave " + bread + " bread");
                check(helper, cook.getInventory().countItem(Items.WHEAT), 2, "wheat left");
                check(helper, table.dropped(Items.BREAD), 0, "bread left lying");
                helper.succeed();
            });
        });
    }

    @GameTest(structure = FoundationTests.PLATFORM, maxTicks = FoundationTests.TICKS)
    public void matDoughGoesThroughItsStages(GameTestHelper outer) {
        withOurMat(outer, helper -> {
            MatTable table = new MatTable(helper);
            FakePlayer cook = table.cook(of(RAW_POLVORONE, 4), MatTable.pin());
            for (int i = 0; i < 4; i++) {
                table.put(cook, 1);
            }
            check(helper, table.rollsLeft(), 4, "rolls left at first");
            for (int i = 0; i < 4; i++) {
                int left = 3 - i;
                helper.runAfterDelay(1 + (long) i * NEXT_ROLL, () -> {
                    table.roll(cook);
                    check(helper, table.rollsLeft(), left, "rolls left");
                    helper.assertTrue(table.rolling() == left > 0, "The mat's own sign for dough is wrong with " + left + " left");
                    // Half-rolled dough must stay: neither back into the inventory nor something new on top.
                    table.take(cook);
                    check(helper, table.lying(), left > 0 ? 1 : 0, "pieces on the mat");
                });
            }
            helper.runAfterDelay(1 + 3 * NEXT_ROLL + HANDED_OVER, () -> {
                int made = cook.getInventory().countItem(MatTable.item(POLVORONE));
                helper.assertTrue(made == 4 || made == 6, "Four raw polvorone gave " + made);
                check(helper, table.everywhere(MatTable.item(RAW_POLVORONE), cook), 0, "raw polvorone left");
                helper.succeed();
            });
        });
    }

    @GameTest(structure = FoundationTests.PLATFORM, maxTicks = FoundationTests.TICKS)
    public void matDropsRollsThatAreTooFast(GameTestHelper outer) {
        withOurMat(outer, helper -> {
            MatTable table = new MatTable(helper);
            FakePlayer cook = table.cook(of(RAW_POLVORONE, 4), MatTable.pin());
            for (int i = 0; i < 4; i++) {
                table.put(cook, 1);
            }
            for (int i = 0; i < 10; i++) {
                table.roll(cook);
            }
            check(helper, table.rollsLeft(), 3, "rolls left after ten at once");
            check(helper, cook.getInventory().getItem(2).getDamageValue(), 1, "wear of the pin");
            helper.succeed();
        });
    }

    @GameTest(structure = FoundationTests.PLATFORM, maxTicks = FoundationTests.TICKS)
    public void matNeedsARollingPin(GameTestHelper outer) {
        withOurMat(outer, helper -> {
            MatTable table = new MatTable(helper);
            FakePlayer cook = table.cook(new ItemStack(Items.WHEAT, 3), of("farmersdelight:iron_knife", 1), new ItemStack(Items.STICK));
            for (int i = 0; i < 3; i++) {
                table.put(cook, 1);
            }
            table.roll(cook);
            check(helper, table.lying(), 3, "wheat still on the mat");
            check(helper, table.dropped(Items.BREAD), 0, "bread without a pin");
            helper.succeed();
        });
    }

    @GameTest(structure = FoundationTests.PLATFORM, maxTicks = FoundationTests.TICKS)
    public void matTakesOnlyWhatItHasRecipesFor(GameTestHelper outer) {
        withOurMat(outer, helper -> {
            MatTable table = new MatTable(helper);
            FakePlayer cook = table.cook(new ItemStack(Items.COBBLESTONE, 3), new ItemStack(Items.WHEAT, 12));
            table.put(cook, 1);
            table.put(cook, -1);
            table.put(cook, 36);
            table.put(cook, 9999);
            check(helper, table.lying(), 0, "things on the mat");
            for (int i = 0; i < 12; i++) {
                table.put(cook, 2);
            }
            check(helper, table.lying(), 9, "wheat on a full mat");
            check(helper, table.everywhere(Items.WHEAT, cook), 12, "wheat in all");
            check(helper, table.everywhere(Items.COBBLESTONE, cook), 3, "cobblestone in all");
            // Nine wheat match nothing: nothing may happen to them.
            cook.getInventory().setItem(3, MatTable.pin());
            table.roll(cook);
            check(helper, table.lying(), 9, "wheat after a roll that matches nothing");
            check(helper, cook.getInventory().getItem(3).getDamageValue(), 0, "wear of the pin");
            helper.succeed();
        });
    }

    @GameTest(structure = FoundationTests.PLATFORM, maxTicks = FoundationTests.TICKS)
    public void matTakesFromTheCursorAndGivesBack(GameTestHelper outer) {
        withOurMat(outer, helper -> {
            MatTable table = new MatTable(helper);
            FakePlayer cook = table.cook();
            cook.inventoryMenu.setCarried(new ItemStack(Items.WHEAT, 2));
            table.putFromCursor(cook);
            table.putFromCursor(cook);
            table.putFromCursor(cook);
            check(helper, table.lying(), 2, "wheat on the mat");
            helper.assertTrue(cook.inventoryMenu.getCarried().isEmpty(), "The cursor is empty");
            table.take(cook);
            table.take(cook);
            table.take(cook);
            check(helper, table.lying(), 0, "wheat on the mat after taking it back");
            check(helper, cook.getInventory().countItem(Items.WHEAT), 2, "wheat given back");
            check(helper, table.everywhere(Items.WHEAT, cook), 2, "wheat in all");
            helper.succeed();
        });
    }

    @GameTest(structure = FoundationTests.PLATFORM, maxTicks = FoundationTests.TICKS)
    public void matWithAGapStillGivesBack(GameTestHelper outer) {
        withOurMat(outer, helper -> {
            MatTable table = new MatTable(helper);
            FakePlayer cook = table.cook(new ItemStack(Items.WHEAT, 3));
            for (int i = 0; i < 3; i++) {
                table.put(cook, 1);
            }
            check(helper, table.drainFirstPlace().getCount(), 1, "wheat for the hopper");
            table.take(cook);
            table.take(cook);
            check(helper, cook.getInventory().countItem(Items.WHEAT), 2, "wheat given back");
            helper.succeed();
        });
    }

    @GameTest(structure = FoundationTests.PLATFORM, maxTicks = FoundationTests.TICKS)
    public void matLosesNothingWithAFullInventory(GameTestHelper outer) {
        withOurMat(outer, helper -> {
            MatTable table = new MatTable(helper);
            FakePlayer cook = table.cook(new ItemStack(Items.WHEAT, 4), MatTable.pin());
            for (int i = 0; i < 4; i++) {
                table.put(cook, 1);
            }
            cook.getInventory().setItem(0, new ItemStack(Items.COBBLESTONE, 64));
            cook.getInventory().setItem(1, new ItemStack(Items.COBBLESTONE, 64));
            fillWithStones(cook, 3);
            table.take(cook);
            check(helper, table.lying(), 3, "wheat on the mat");
            check(helper, table.dropped(Items.WHEAT), 1, "wheat at the player's feet");
            table.roll(cook);
            helper.runAfterDelay(HANDED_OVER, () -> {
                int bread = table.dropped(Items.BREAD);
                helper.assertTrue(bread == 1 || bread == 2, "The bread that does not fit stays in the world, got " + bread);
                check(helper, table.everywhere(Items.WHEAT, cook), 1, "wheat in all");
                helper.succeed();
            });
        });
    }

    /** In creative mode a full inventory swallows what it is given: the bread must wait for room. */
    @GameTest(structure = FoundationTests.PLATFORM, maxTicks = FoundationTests.TICKS)
    public void matKeepsTheBreadForAFullCreativePlayer(GameTestHelper outer) {
        withOurMat(outer, helper -> {
            MatTable table = new MatTable(helper);
            FakePlayer cook = table.cook(new ItemStack(Items.WHEAT, 3), MatTable.pin());
            cook.setGameMode(GameType.CREATIVE);
            for (int i = 0; i < 3; i++) {
                table.put(cook, 1);
            }
            cook.getInventory().setItem(0, new ItemStack(Items.COBBLESTONE, 64));
            fillWithStones(cook, 3);
            table.roll(cook);
            helper.runAfterDelay(HANDED_OVER, () -> {
                int bread = table.dropped(Items.BREAD);
                helper.assertTrue(bread == 1 || bread == 2, "The bread that does not fit stays in the world, got " + bread);
                cook.getInventory().setItem(0, ItemStack.EMPTY);
            });
            helper.runAfterDelay(HANDED_OVER + NEXT_ROLL, () -> {
                int bread = cook.getInventory().countItem(Items.BREAD);
                helper.assertTrue(bread == 1 || bread == 2, "The bread comes as soon as there is room, got " + bread);
                check(helper, table.dropped(Items.BREAD), 0, "bread left lying");
                helper.succeed();
            });
        });
    }

    @GameTest(structure = FoundationTests.PLATFORM, maxTicks = FoundationTests.TICKS)
    public void matGivesTheBucketBack(GameTestHelper outer) {
        withOurMat(outer, helper -> {
            MatTable table = new MatTable(helper);
            FakePlayer cook = table.cook(new ItemStack(Items.WATER_BUCKET), new ItemStack(Items.WHEAT, 3), MatTable.pin());
            table.put(cook, 1);
            for (int i = 0; i < 3; i++) {
                table.put(cook, 2);
            }
            table.roll(cook);
            helper.runAfterDelay(HANDED_OVER, () -> {
                Item dough = MatTable.item("farmersdelight:wheat_dough");
                int made = cook.getInventory().countItem(dough);
                helper.assertTrue(made == 3 || made == 4, "Water and three wheat gave " + made + " dough");
                check(helper, table.everywhere(Items.BUCKET, cook), 1, "empty buckets");
                check(helper, table.everywhere(Items.WATER_BUCKET, cook), 0, "full buckets");
                helper.succeed();
            });
        });
    }

    @GameTest(structure = FoundationTests.PLATFORM, maxTicks = FoundationTests.TICKS)
    public void matSharedByTwoPlayers(GameTestHelper outer) {
        withOurMat(outer, helper -> {
            MatTable table = new MatTable(helper);
            FakePlayer first = table.cook(new ItemStack(Items.WHEAT, 2), MatTable.pin());
            FakePlayer second = table.cook(new ItemStack(Items.WHEAT, 2), MatTable.pin());
            table.put(first, 1);
            table.put(second, 1);
            table.put(first, 1);
            // Both reach for the last piece at the same moment: one gets it, the other the one under it.
            table.take(first);
            table.take(second);
            check(helper, table.everywhere(Items.WHEAT, first, second), 4, "wheat in all");
            table.fill(second, "ubesdelight:baking_mat/none");
            check(helper, table.lying(), 1, "wheat on the mat");
            table.put(first, first.getInventory().findSlotMatchingItem(new ItemStack(Items.WHEAT)));
            table.put(second, second.getInventory().findSlotMatchingItem(new ItemStack(Items.WHEAT)));
            check(helper, table.lying(), 3, "wheat on the mat before both roll");
            table.roll(first);
            table.roll(second);
            helper.runAfterDelay(HANDED_OVER, () -> {
                int bread = table.everywhere(Items.BREAD, first, second);
                helper.assertTrue(bread == 1 || bread == 2, "Two rolls at once gave " + bread + " bread");
                check(helper, table.everywhere(Items.WHEAT, first, second), 1, "wheat in all");
                helper.succeed();
            });
        });
    }

    @GameTest(structure = FoundationTests.PLATFORM, maxTicks = FoundationTests.TICKS)
    public void matCreativePlayerKeepsTheirThings(GameTestHelper outer) {
        withOurMat(outer, helper -> {
            MatTable table = new MatTable(helper);
            FakePlayer cook = table.cook(new ItemStack(Items.WHEAT, 3), MatTable.pin());
            FakePlayer other = table.cook(new ItemStack(Items.EGG, 1), new ItemStack(Items.WHEAT, 1));
            cook.setGameMode(GameType.CREATIVE);
            table.put(cook, 1);
            table.put(cook, 1);
            check(helper, cook.getInventory().countItem(Items.WHEAT), 3, "wheat of a creative player");
            table.take(cook);
            check(helper, cook.getInventory().countItem(Items.WHEAT), 4, "wheat of a creative player after taking one back");
            // What somebody else laid down is really given, also when the creative player has the same already.
            table.put(other, 1);
            table.take(cook);
            check(helper, table.everywhere(Items.EGG, cook, other), 1, "eggs in all");
            table.put(other, 2);
            int wheat = table.everywhere(Items.WHEAT, cook, other);
            table.take(cook);
            check(helper, table.lying(), 1, "wheat on the mat after taking the other player's");
            check(helper, table.everywhere(Items.WHEAT, cook, other), wheat, "wheat in all after taking the other player's");
            table.put(cook, 1);
            table.put(cook, 1);
            table.roll(cook);
            check(helper, cook.getInventory().getItem(2).getDamageValue(), 0, "wear of a creative player's pin");
            helper.runAfterDelay(HANDED_OVER, () -> {
                helper.assertTrue(cook.getInventory().countItem(Items.BREAD) > 0, "A creative player gets the bread too");
                helper.succeed();
            });
        });
    }

    @GameTest(structure = FoundationTests.PLATFORM, maxTicks = FoundationTests.TICKS)
    public void matBookLaysARecipeOrNothing(GameTestHelper outer) {
        withOurMat(outer, helper -> {
            MatTable table = new MatTable(helper);
            FakePlayer cook = table.cook(new ItemStack(Items.WHEAT, 4), new ItemStack(Items.EGG, 1));
            table.fill(cook, "ubesdelight:baking_mat/bread_from_baking_mat");
            check(helper, table.lying(), 3, "wheat laid for bread");
            // Another recipe first clears the mat into the inventory.
            table.fill(cook, "ubesdelight:baking_mat/raw_pasta_from_egg_from_baking_mat");
            check(helper, table.lying(), 3, "things laid for pasta");
            check(helper, cook.getInventory().countItem(Items.EGG), 0, "eggs left");
            table.fill(cook, "ubesdelight:baking_mat/pumpkin_pie_from_baking_mat");
            check(helper, table.lying(), 0, "things laid with some missing");
            check(helper, cook.getInventory().countItem(Items.WHEAT), 4, "wheat given back");
            check(helper, cook.getInventory().countItem(Items.EGG), 1, "eggs given back");
            helper.succeed();
        });
    }

    /** What already lies on the mat needs no room in the inventory to be laid again. */
    @GameTest(structure = FoundationTests.PLATFORM, maxTicks = FoundationTests.TICKS)
    public void matBookUsesWhatLiesThereWithAFullInventory(GameTestHelper outer) {
        withOurMat(outer, helper -> {
            MatTable table = new MatTable(helper);
            FakePlayer cook = table.cook(new ItemStack(Items.WHEAT, 3));
            for (int i = 0; i < 3; i++) {
                table.put(cook, 1);
            }
            fillWithStones(cook, 0);
            table.fill(cook, "ubesdelight:baking_mat/bread_from_baking_mat");
            check(helper, table.lying(), 3, "wheat laid again for bread");
            check(helper, table.dropped(Items.WHEAT), 0, "wheat on the floor");
            // Two wheat stay, the egg's place is free for the third.
            cook.getInventory().setItem(1, new ItemStack(Items.EGG));
            table.fill(cook, "ubesdelight:baking_mat/raw_pasta_from_egg_from_baking_mat");
            check(helper, table.lying(), 3, "things laid for pasta");
            check(helper, cook.getInventory().countItem(Items.EGG), 0, "eggs left");
            check(helper, cook.getInventory().countItem(Items.WHEAT), 1, "wheat given back");
            check(helper, table.everywhere(Items.WHEAT, cook), 3, "wheat in all");
            // A creative player's own wheat never runs out, what lay on the mat is still laid only once.
            cook.setGameMode(GameType.CREATIVE);
            table.fill(cook, "ubesdelight:baking_mat/bread_from_baking_mat");
            check(helper, table.lying(), 3, "wheat laid by a creative player");
            check(helper, table.everywhere(Items.EGG, cook), 1, "eggs in all");
            check(helper, cook.getInventory().countItem(Items.WHEAT), 1, "wheat a creative player keeps");
            helper.succeed();
        });
    }

    @GameTest(structure = FoundationTests.PLATFORM, maxTicks = FoundationTests.TICKS)
    public void matPinBreaksAfterItsLastRoll(GameTestHelper outer) {
        withOurMat(outer, helper -> {
            MatTable table = new MatTable(helper);
            ItemStack pin = MatTable.pin();
            pin.setDamageValue(pin.getMaxDamage() - 1);
            FakePlayer cook = table.cook(new ItemStack(Items.WHEAT, 3), pin);
            for (int i = 0; i < 3; i++) {
                table.put(cook, 1);
            }
            table.roll(cook);
            helper.assertTrue(cook.getInventory().getItem(2).isEmpty(), "The pin is gone");
            check(helper, table.lying(), 0, "wheat on the mat");
            helper.assertTrue(table.dropped(Items.BREAD) > 0, "Its last roll still counts");
            helper.succeed();
        });
    }
}
