package dev.adamko10.secondcourse.client.mat;

import com.pockyl.diegesis.api.client.StationView;
import com.pockyl.diegesis.api.client.book.BookPage;
import com.pockyl.diegesis.api.client.book.BookSource;
import dev.adamko10.secondcourse.SecondCourse;
import dev.adamko10.secondcourse.mat.MatRecipes;
import dev.adamko10.secondcourse.mat.MatStation;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;

/** The recipe book beside the mat: every rolling recipe of the game. A click on a result lays its ingredients on the mat. */
public final class MatBook implements BookSource {
    private List<? extends RecipeHolder<?>> read = List.of();
    private List<BookPage> pages = List.of();

    @Override
    public List<BookPage> pages(StationView view) {
        var recipes = MatRecipes.all(view.level());
        if (!MatRecipes.areSame(recipes, read)) {
            read = recipes;
            pages = recipes.stream()
                    .filter(recipe -> !recipe.value().getResultList().isEmpty())
                    .map(recipe -> new BookPage(recipe.id().identifier(), recipe.value().getResultList().getFirst().create(), recipe.value().getIngredients()))
                    .toList();
        }
        return pages;
    }

    @Override
    public List<ItemStack> inStation(StationView view) {
        var mat = MatStation.matAt(view.level(), view.pos());
        return mat == null || MatRecipes.isRolling(mat) ? List.of() : MatRecipes.contents(mat);
    }

    @Override
    public void picked(StationView view, BookPage page, boolean shift) {
        CompoundTag recipe = new CompoundTag();
        recipe.putString(MatStation.RECIPE, page.key().toString());
        view.sendAction(MatStation.ACTION_FILL, recipe);
    }

    @Override
    public String memory() {
        return SecondCourse.MOD_ID + ":mat";
    }

    @Override
    public boolean hasFilter() {
        return true;
    }
}
