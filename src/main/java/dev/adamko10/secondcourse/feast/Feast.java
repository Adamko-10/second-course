package dev.adamko10.secondcourse.feast;

import com.mojang.logging.LogUtils;
import dev.adamko10.secondcourse.StagedDish;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import org.slf4j.Logger;
import vectorwing.farmersdelight.common.block.FeastBlock;

/**
 * What a feast on the table says about itself, read once from its block state.
 *
 * @param servings  portions left; 0 means only the leftovers are there
 * @param most      portions of a full dish
 * @param portion   the portion that comes next, empty when none is left
 * @param container what a portion is served in, empty when it is taken by hand
 */
public record Feast(BlockState state, int servings, int most, ItemStack portion, ItemStack container) {
    private static final Logger LOGGER = LogUtils.getLogger();
    /** Feasts that did not serve the usual way: they keep their own use until the game restarts. */
    private static final Set<Block> LEFT_ALONE = ConcurrentHashMap.newKeySet();

    /** Empty for a block that is no feast, or a feast of another mod that can't be read. */
    public static Optional<Feast> read(BlockState state) {
        Optional<StagedDish> dish = StagedDish.feast(state.getBlock());
        if (dish.isPresent()) {
            return dish.map(staged -> readStaged(state, staged));
        }
        if (!(state.getBlock() instanceof FeastBlock block)) {
            return Optional.empty();
        }
        try {
            IntegerProperty property = block.getServingsProperty();
            if (!state.hasProperty(property)) {
                return Optional.empty();
            }
            int servings = state.getValue(property);
            // Some feasts look the next portion up by the number left and have none for 0.
            ItemStack portion = servings > 0 ? block.getServingItem(state) : ItemStack.EMPTY;
            ItemStack container = portion.hasCraftingRemainingItem() ? portion.getCraftingRemainingItem() : ItemStack.EMPTY;
            return Optional.of(new Feast(state, servings, block.getMaxServings(), portion, container));
        } catch (RuntimeException e) {
            if (leaveAlone(state.getBlock())) {
                LOGGER.warn("The feast {} can't be read, it keeps its own use", state, e);
            }
            return Optional.empty();
        }
    }

    private static Feast readStaged(BlockState state, StagedDish dish) {
        int gone = dish.gone(state);
        ItemStack portion = gone < dish.total() ? new ItemStack(dish.portion(gone)) : ItemStack.EMPTY;
        ItemStack container = !portion.isEmpty() && dish.needsBowl() ? new ItemStack(Items.BOWL) : ItemStack.EMPTY;
        return new Feast(state, dish.total() - gone, dish.total(), portion, container);
    }

    public boolean hasPortions() {
        return servings > 0;
    }

    public boolean needsContainer() {
        return !container.isEmpty();
    }

    /** Whether the next portion can be served in {@code stack}: the same test as the block's own. */
    public boolean isContainer(ItemStack stack) {
        return needsContainer() && !stack.isEmpty() && ItemStack.isSameItem(stack, container);
    }

    /** The portion that is served when {@code left} are left: a dish may hold different ones. */
    public ItemStack portionAt(int left) {
        Optional<StagedDish> dish = StagedDish.feast(state.getBlock());
        if (dish.isPresent()) {
            return left > 0 && left <= most ? new ItemStack(dish.get().portion(most - left)) : ItemStack.EMPTY;
        }
        FeastBlock block = (FeastBlock) state.getBlock();
        IntegerProperty property = block.getServingsProperty();
        if (left <= 0 || !property.getPossibleValues().contains(left)) {
            return ItemStack.EMPTY;
        }
        return block.getServingItem(state.setValue(property, left));
    }

    /** Gives the feast back its own use; false if that was done before. */
    public static boolean leaveAlone(Block block) {
        return LEFT_ALONE.add(block);
    }

    public static boolean isLeftAlone(Block block) {
        return LEFT_ALONE.contains(block);
    }
}
