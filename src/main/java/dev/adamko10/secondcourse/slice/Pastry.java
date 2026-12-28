package dev.adamko10.secondcourse.slice;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.function.IntFunction;
import java.util.stream.Stream;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import dev.adamko10.secondcourse.SecondCourse;
import dev.adamko10.secondcourse.StagedDish;
import vectorwing.farmersdelight.common.block.PieBlock;

/**
 * A pie or cake as its block state tells it.
 *
 * @param gone  how many slices are gone; it also names the next slice, so two players never mean the same one
 * @param total how many slices it had
 * @param steps the block state for each number of slices gone
 */
public record Pastry(BlockState state, int gone, int total, IntFunction<BlockState> steps) {
    /**
     * More blocks that a knife cuts when it is used on them, for packs and addons. Not every cake of another mod can be in here by
     * itself: Farmer's Delight lets a knife cut only the vanilla cake, and on the others a knife may do nothing.
     */
    public static final TagKey<Block> SLICEABLE = TagKey.create(Registries.BLOCK, SecondCourse.id("sliceable"));
    /** What vanilla and Farmer's Delight both call the number of eaten slices. */
    private static final String BITES = "bites";

    /** Every pie made with Farmer's Delight's pie block, by any mod, the listed pies of other mods, and the vanilla cake. */
    static Collection<Block> blocks() {
        List<Block> pies = BuiltInRegistries.BLOCK.stream().filter(PieBlock.class::isInstance).toList();
        return Stream.of(pies, StagedDish.pies(), List.of(Blocks.CAKE)).flatMap(Collection::stream).toList();
    }

    public static Optional<Pastry> of(BlockState state) {
        Optional<StagedDish> dish = StagedDish.pie(state.getBlock());
        if (dish.isPresent()) {
            return dish.map(pie -> new Pastry(state, pie.gone(state), pie.total(), gone -> pie.with(state, gone)));
        }
        for (Property<?> property : state.getProperties()) {
            if (property instanceof IntegerProperty bites && BITES.equals(property.getName())) {
                int most = bites.getPossibleValues().stream().mapToInt(Integer::intValue).max().orElse(0) + 1;
                int total = state.getBlock() instanceof PieBlock pie ? Math.min(most, pie.getMaxBites()) : most;
                return Optional.of(new Pastry(state, state.getValue(bites), total, gone -> state.setValue(bites, gone)));
            }
        }
        return Optional.empty();
    }

    /** Whether it looks whole until its last slice is gone, and can only be cut, not bitten into. */
    public boolean isWheel() {
        return StagedDish.pie(state.getBlock()).filter(StagedDish::isWheel).isPresent();
    }

    public boolean isLastSlice() {
        return gone >= total - 1;
    }

    /** The same pastry with {@code gone} slices missing. */
    public Pastry with(int gone) {
        int step = Mth.clamp(gone, 0, total - 1);
        return new Pastry(steps.apply(step), step, total, steps);
    }
}
