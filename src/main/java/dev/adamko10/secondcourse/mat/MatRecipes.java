package dev.adamko10.secondcourse.mat;

import com.chefmooon.ubesdelight.common.block.BakingMatBlock;
import com.chefmooon.ubesdelight.common.block.entity.forge.BakingMatBlockEntityImpl;
import com.chefmooon.ubesdelight.common.crafting.forge.BakingMatRecipeImpl;
import com.chefmooon.ubesdelight.common.registry.forge.UbesDelightRecipeTypesImpl;
import com.mojang.datafixers.util.Pair;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.Level;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.wrapper.RecipeWrapper;

/** What can be rolled, read from the recipe manager each time, so data packs and other mods count too. */
public final class MatRecipes {
    /**
     * What the mat is making.
     *
     * @param result one stack of what comes out for certain
     * @param left   how many rolls it still takes, the last one included
     */
    public record Work(BakingMatRecipeImpl recipe, ItemStack result, int left) {
    }

    private MatRecipes() {
    }

    public static List<BakingMatRecipeImpl> all(Level level) {
        return level.getRecipeManager().getAllRecipesFor(UbesDelightRecipeTypesImpl.BAKING_MAT.get());
    }

    /** Whether both hold the very same recipes. A recipe that /reload changed still equals its old self, because only the names count. */
    public static boolean areSame(List<? extends Recipe<?>> some, List<? extends Recipe<?>> others) {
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
    public static boolean isRolling(BakingMatBlockEntityImpl mat) {
        return mat.getBlockState().getValue(BakingMatBlock.PROCESSING);
    }

    /** Nothing lies on the mat. Its own isEmpty looks at the first place only, which a hopper may have cleared alone. */
    public static boolean isBare(BakingMatBlockEntityImpl mat) {
        return contents(mat).isEmpty();
    }

    /** What lies on the mat, without the gaps. */
    public static List<ItemStack> contents(BakingMatBlockEntityImpl mat) {
        return mat.getItems().stream().filter(stack -> !stack.isEmpty()).toList();
    }

    /**
     * What the next roll works on, or empty when nothing matches.
     *
     * @param last the recipe of the roll before, tried first as the mat itself does; may be null
     */
    public static Optional<Work> work(Level level, BakingMatBlockEntityImpl mat, BakingMatRecipeImpl last) {
        if (isBare(mat)) {
            return Optional.empty();
        }
        // The mat hands out its inventory as one that can only be read, and a recipe asks for more: so it gets a list of what lies there.
        RecipeWrapper lying = new RecipeWrapper(new ItemStackHandler(mat.getItems()));
        return level.getRecipeManager()
                .getRecipeFor(UbesDelightRecipeTypesImpl.BAKING_MAT.get(), lying, level, last == null ? null : last.getId())
                .map(Pair::getSecond)
                .filter(recipe -> !recipe.getResultList().isEmpty())
                .map(recipe -> new Work(recipe, recipe.getResultList().get(0).copy(), rollsLeft(recipe, mat)));
    }

    /** The first roll makes the first stage, each further one the next stage, and one more the finished thing. */
    private static int rollsLeft(BakingMatRecipeImpl recipe, BakingMatBlockEntityImpl mat) {
        List<Ingredient> stages = recipe.getProcessStages();
        if (!isRolling(mat)) {
            return stages.size() + 1;
        }
        ItemStack dough = contents(mat).get(0);
        for (int stage = 0; stage < stages.size(); stage++) {
            if (stages.get(stage).test(dough)) {
                return stages.size() - stage;
            }
        }
        return 1;
    }

    public static boolean isIngredient(Level level, ItemStack stack) {
        return !stack.isEmpty() && all(level).stream()
                .anyMatch(recipe -> recipe.getIngredients().stream().anyMatch(ingredient -> ingredient.test(stack)));
    }

    /** Whether some recipe needs everything in {@code lying} and more: the player is on the way to something. */
    public static boolean isBeginning(Level level, List<ItemStack> lying) {
        return all(level).stream().map(recipe -> recipe.getIngredients())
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
