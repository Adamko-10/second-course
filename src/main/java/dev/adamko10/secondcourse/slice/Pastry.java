package dev.adamko10.secondcourse.slice;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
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
import vectorwing.farmersdelight.common.block.PieBlock;

/** A pie or cake as its block state tells it: how many slices it had, and how many are gone. */
public record Pastry(BlockState state, IntegerProperty bites, int total) {
    /**
     * More blocks that a knife cuts when it is used on them, for packs and addons. Not every cake of another mod can be in here by
     * itself: Farmer's Delight lets a knife cut only the vanilla cake, and on the others a knife may do nothing.
     */
    public static final TagKey<Block> SLICEABLE = TagKey.create(Registries.BLOCK, SecondCourse.id("sliceable"));
    /** What vanilla and Farmer's Delight both call the number of eaten slices. */
    private static final String BITES = "bites";

    /** Every pie made with Farmer's Delight's pie block, by any mod, and the vanilla cake. */
    static Collection<Block> blocks() {
        List<Block> pies = BuiltInRegistries.BLOCK.stream().filter(PieBlock.class::isInstance).toList();
        return java.util.stream.Stream.concat(pies.stream(), java.util.stream.Stream.of(Blocks.CAKE)).toList();
    }

    public static Optional<Pastry> of(BlockState state) {
        for (Property<?> property : state.getProperties()) {
            if (property instanceof IntegerProperty bites && BITES.equals(property.getName())) {
                int most = bites.getPossibleValues().stream().mapToInt(Integer::intValue).max().orElse(0) + 1;
                int total = state.getBlock() instanceof PieBlock pie ? Math.min(most, pie.getMaxBites()) : most;
                return Optional.of(new Pastry(state, bites, total));
            }
        }
        return Optional.empty();
    }

    /** How many slices are gone; it also names the next slice, so two players never mean the same one. */
    public int gone() {
        return state.getValue(bites);
    }

    public boolean isLastSlice() {
        return gone() >= total - 1;
    }

    /** The same pastry with {@code gone} slices missing. */
    public Pastry with(int gone) {
        return new Pastry(state.setValue(bites, Mth.clamp(gone, 0, total - 1)), bites, total);
    }
}
