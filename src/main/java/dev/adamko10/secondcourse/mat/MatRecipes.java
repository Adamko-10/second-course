package dev.adamko10.secondcourse.mat;

import chefmooon.ubesdelight.common.block.BakingMatBlock;
import chefmooon.ubesdelight.common.block.entity.BakingMatBlockEntity;
import chefmooon.ubesdelight.common.crafting.BakingMatRecipe;
import chefmooon.ubesdelight.common.registry.UbesDelightRecipeTypes;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import vectorwing.farmersdelight.refabricated.inventory.RecipeWrapper;

/**
 * What can be rolled, read from the game's recipes each time, so data packs and other mods count too. Since Minecraft 1.21.2 a client
 * knows no recipes by itself; those of the mat are sent by Fabric, because Ube's Delight asks for it.
 */
public final class MatRecipes {
    /**
     * What the mat is making.
     *
     * @param result one stack of what comes out for certain
     * @param left   how many rolls it still takes, the last one included
     */
    public record Work(RecipeHolder<BakingMatRecipe> recipe, ItemStack result, int left) {
    }

    private MatRecipes() {
    }

    public static List<RecipeHolder<BakingMatRecipe>> all(Level level) {
        if (level instanceof ServerLevel server) {
            return server.recipeAccess().getRecipes().stream().filter(recipe -> recipe.value() instanceof BakingMatRecipe)
                    .map(MatRecipes::ofTheMat).toList();
        }
        return List.copyOf(level.recipeAccess().getSynchronizedRecipes().getAllOfType(UbesDelightRecipeTypes.BAKING_MAT.get()));
    }

    @SuppressWarnings("unchecked")
    private static RecipeHolder<BakingMatRecipe> ofTheMat(RecipeHolder<?> recipe) {
        return (RecipeHolder<BakingMatRecipe>) recipe;
    }

    /** Whether both hold the very same recipes. A recipe that /reload changed still equals its old self, because only the names count. */
    public static boolean areSame(List<? extends RecipeHolder<?>> some, List<? extends RecipeHolder<?>> others) {
        if (some.size() != others.size()) {
            return false;
        }
        for (int i = 0; i < some.size(); i++) {
            if (some.get(i) != others.get(i)) {
                return false;
            }
        }
        return true;
    }

    /** Half-rolled dough lies on the mat: the mat then neither takes nor gives anything until it is done. */
    public static boolean isRolling(BakingMatBlockEntity mat) {
        return mat.getBlockState().getValue(BakingMatBlock.PROCESSING);
    }

    /** Nothing lies on the mat. Its own isEmpty looks at the first place only, which a hopper may have cleared alone. */
    public static boolean isBare(BakingMatBlockEntity mat) {
        return contents(mat).isEmpty();
    }

    /** What lies on the mat, without the gaps. */
    public static List<ItemStack> contents(BakingMatBlockEntity mat) {
        return mat.getItems().stream().filter(stack -> !stack.isEmpty()).toList();
    }

    /**
     * What the next roll works on, or empty when nothing matches.
     *
     * @param last the recipe of the roll before, tried first as the mat itself does; may be null
     */
    public static Optional<Work> work(Level level, BakingMatBlockEntity mat, RecipeHolder<BakingMatRecipe> last) {
        if (isBare(mat)) {
            return Optional.empty();
        }
        return find(level, new RecipeWrapper(mat.getInventory()), asItIsNow(level, last))
                .filter(recipe -> !recipe.value().getResultList().isEmpty())
                .map(recipe -> new Work(recipe, recipe.value().getResultList().getFirst().create(), rollsLeft(recipe.value(), mat)));
    }

    /** The recipe of that name as it is now: after /reload {@code last} would still be the old one, and it would match first. */
    private static RecipeHolder<BakingMatRecipe> asItIsNow(Level level, RecipeHolder<BakingMatRecipe> last) {
        return last == null ? null : all(level).stream().filter(recipe -> recipe.id().equals(last.id())).findFirst().orElse(null);
    }

    private static Optional<RecipeHolder<BakingMatRecipe>> find(Level level, RecipeWrapper lying, RecipeHolder<BakingMatRecipe> last) {
        var type = UbesDelightRecipeTypes.BAKING_MAT.get();
        return level instanceof ServerLevel server ? server.recipeAccess().getRecipeFor(type, lying, level, last)
                : level.recipeAccess().getSynchronizedRecipes().getFirstMatch(type, lying, level, last);
    }

    /** The first roll makes the first stage, each further one the next stage, and one more the finished thing. */
    private static int rollsLeft(BakingMatRecipe recipe, BakingMatBlockEntity mat) {
        List<Ingredient> stages = recipe.getProcessStages();
        if (!isRolling(mat)) {
            return stages.size() + 1;
        }
        ItemStack dough = contents(mat).getFirst();
        for (int stage = 0; stage < stages.size(); stage++) {
            if (stages.get(stage).test(dough)) {
                return stages.size() - stage;
            }
        }
        return 1;
    }

    public static boolean isIngredient(Level level, ItemStack stack) {
        return !stack.isEmpty() && all(level).stream()
                .anyMatch(recipe -> recipe.value().getIngredients().stream().anyMatch(ingredient -> ingredient.test(stack)));
    }

    /** Whether some recipe needs everything in {@code lying} and more: the player is on the way to something. */
    public static boolean isBeginning(Level level, List<ItemStack> lying) {
        return all(level).stream().map(recipe -> recipe.value().getIngredients())
                .anyMatch(wanted -> wanted.size() > lying.size() && eachHasPlace(lying, new ArrayList<>(wanted), 0));
    }

    /** Whether every stack from {@code index} on can be a different one of the {@code free} ingredients. */
    private static boolean eachHasPlace(List<ItemStack> lying, List<Ingredient> free, int index) {
        if (index == lying.size()) {
            return true;
        }
        for (int i = 0; i < free.size(); i++) {
            if (free.get(i).test(lying.get(index))) {
                Ingredient tried = free.remove(i);
                if (eachHasPlace(lying, free, index + 1)) {
                    return true;
                }
                free.add(i, tried);
            }
        }
        return false;
    }
}
