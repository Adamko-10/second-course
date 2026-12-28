package dev.adamko10.secondcourse.gametest;

import chefmooon.ubesdelight.common.block.entity.BakingMatBlockEntity;
import dev.adamko10.secondcourse.mat.MatRecipes;
import dev.adamko10.secondcourse.mat.MatStation;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.fabricmc.fabric.impl.recipe.sync.RecipeSyncImpl;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.phys.AABB;

/** A mat with players at it. Apart from {@link MatTests}, because it names classes of Ube's Delight, which may be missing. */
final class MatTable {
    private static final BlockPos TABLE = new BlockPos(4, 1, 4);

    private final GameTestHelper helper;
    private final BlockPos pos;

    MatTable(GameTestHelper helper) {
        this.helper = helper;
        helper.setBlock(TABLE, BuiltInRegistries.BLOCK.getValue(Identifier.parse("ubesdelight:baking_mat_bamboo")));
        pos = helper.absolutePos(TABLE);
    }

    static Item item(String id) {
        return BuiltInRegistries.ITEM.getOptional(Identifier.parse(id)).orElseThrow(() -> new IllegalArgumentException("No item " + id));
    }

    static ItemStack pin() {
        return new ItemStack(item("ubesdelight:rolling_pin_wood"));
    }

    /** A player working at the mat, with an empty main hand (hotbar slot 0) and {@code items} from slot 1 on. */
    FakePlayer cook(ItemStack... items) {
        FakePlayer cook = TestPlayers.at(helper, TABLE);
        for (int i = 0; i < items.length; i++) {
            cook.getInventory().setItem(i + 1, items[i]);
        }
        helper.assertTrue(TestStations.open(cook, pos), "The mat did not open");
        return cook;
    }

    boolean opensFor(FakePlayer player) {
        return MatStation.opens(player, pos, helper.getLevel().getBlockState(pos));
    }

    FakePlayer passerBy() {
        return TestPlayers.at(helper, TABLE);
    }

    void put(FakePlayer cook, int slot) {
        CompoundTag data = new CompoundTag();
        data.putInt(MatStation.FROM, slot);
        TestStations.act(cook, pos, MatStation.ACTION_PUT, data);
    }

    void putFromCursor(FakePlayer cook) {
        TestStations.act(cook, pos, MatStation.ACTION_PUT, new CompoundTag());
    }

    void take(FakePlayer cook) {
        TestStations.act(cook, pos, MatStation.ACTION_TAKE, new CompoundTag());
    }

    void roll(FakePlayer cook) {
        TestStations.act(cook, pos, MatStation.ACTION_ROLL, new CompoundTag());
    }

    void fill(FakePlayer cook, String recipe) {
        CompoundTag data = new CompoundTag();
        data.putString(MatStation.RECIPE, recipe);
        TestStations.act(cook, pos, MatStation.ACTION_FILL, data);
    }

    private BakingMatBlockEntity mat() {
        return MatStation.matAt(helper.getLevel(), pos);
    }

    /** What a hopper under the mat does to its first place. */
    ItemStack drainFirstPlace() {
        return mat().getInventory().extractItem(0, 1, false);
    }

    int lying() {
        return mat().getItemsQuantity();
    }

    boolean rolling() {
        return MatRecipes.isRolling(mat());
    }

    int rollsLeft() {
        return MatRecipes.work(helper.getLevel(), mat(), null).map(MatRecipes.Work::left).orElse(0);
    }

    /** How many of {@code item} there are in all: on the mat, in the world round it, with the players. */
    int everywhere(Item item, Player... players) {
        int count = MatRecipes.contents(mat()).stream().filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
        count += dropped(item);
        for (Player player : players) {
            count += player.getInventory().countItem(item);
            ItemStack carried = player.inventoryMenu.getCarried();
            count += carried.is(item) ? carried.getCount() : 0;
        }
        return count;
    }

    int dropped(Item item) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(4)).stream()
                .map(ItemEntity::getItem).filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
    }

    /** The recipes whose own ingredients the station does not know, or takes for another thing. */
    List<String> recipesNotFound() {
        List<String> wrong = new ArrayList<>();
        for (var recipe : MatRecipes.all(helper.getLevel())) {
            mat().clearInventory();
            for (var ingredient : recipe.value().getIngredients()) {
                ItemStack piece = new ItemStack(ingredient.items().findFirst().orElseThrow());
                if (!MatRecipes.isIngredient(helper.getLevel(), piece)) {
                    wrong.add(recipe.id().identifier() + " needs " + piece);
                }
                mat().addItem(piece);
            }
            var work = MatRecipes.work(helper.getLevel(), mat(), null);
            boolean right = work.isPresent() && ItemStack.isSameItem(work.get().result(), recipe.value().getResultList().getFirst().create())
                    && work.get().left() == recipe.value().getProcessStages().size() + 1;
            if (!right) {
                wrong.add(recipe.id().identifier().toString());
            }
        }
        mat().clearInventory();
        return wrong;
    }

    /** Whether the mat works with the recipe as it is now, although the last roll still knew it from before a reload. */
    boolean worksWithReloadedRecipe() {
        var now = MatRecipes.work(helper.getLevel(), mat(), null).orElseThrow().recipe();
        var old = new RecipeHolder<>(now.id(), now.value());
        return MatRecipes.work(helper.getLevel(), mat(), old).orElseThrow().recipe() == now;
    }

    /** Whether a reload is noticed: it makes every recipe anew, under the same name. */
    boolean noticesReload() {
        var now = MatRecipes.all(helper.getLevel());
        var reloaded = now.stream().map(recipe -> new RecipeHolder<>(recipe.id(), recipe.value())).toList();
        return MatRecipes.areSame(now, MatRecipes.all(helper.getLevel())) && !MatRecipes.areSame(now, reloaded);
    }

    int recipes() {
        return MatRecipes.all(helper.getLevel()).size();
    }

    /** Without this the book is empty and the mat shows no result: a client knows only the recipes it is sent. */
    boolean recipesReachTheClient() {
        return MatRecipes.all(helper.getLevel()).stream().allMatch(recipe -> RecipeSyncImpl.isSynced(recipe.value().getSerializer()));
    }
}
