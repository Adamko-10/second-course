package dev.adamko10.secondcourse;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/**
 * A pie or feast of another mod that is not built on Farmer's Delight's blocks, so its class tells nothing. Each portion taken turns
 * it into the next of several blocks, or counts up a number of its own. They are listed here by id, so none of the mods is needed.
 *
 * @param blocks   the blocks from the full dish to the last portion; only one if {@code counter} counts
 * @param counter  the name of the number of portions gone, or null
 * @param portions what each step gives, in order
 */
public record StagedDish(List<ResourceLocation> blocks, String counter, List<ResourceLocation> portions) {
    private static final int PIE_SLICES = 4;
    private static final String COUNT_OF_WHEELS = "slices";

    /** Cut with a knife. */
    private static final Map<ResourceLocation, StagedDish> PIES = byBlock(
            pie("gobberdelight", "gooey_pie"),
            pie("gobberdelight", "nether_gooey_pie"),
            pie("gobberdelight", "ender_gooey_pie"),
            pie("undergardendelight", "blisterberry_pie"),
            pie("undergardendelight", "droopfruit_pie"),
            pie("undergardendelight", "gloomgourd_pie"),
            pie("tinkersdelight", "honey_pie"),
            pie("tinkersdelight", "cheesecake"),
            wheel("cheese_wheel", "cheese", 4),
            wheel("parmesan_wheel", "parmesan", 4),
            wheel("cheddar_wheel", "cheddar", 8),
            wheel("pizza", "pizza_slice", 8));

    /** Served in a bowl. */
    private static final Map<ResourceLocation, StagedDish> BOWL_FEASTS = byBlock(
            new StagedDish(ids("undergardendelight", "stuffed_gloomgourd", "stuffed_gloomgourd_1", "stuffed_gloomgourd_2", "stuffed_gloomgourd_3"),
                    null, ids("undergardendelight", "stuffed_gloomgourd_bowl", "stuffed_gloomgourd_bowl", "stuffed_gloomgourd_bowl",
                            "stuffed_gloomgourd_bowl")),
            new StagedDish(ids("unusual_delight", "dragon_loaf", "dragonloaf_2", "dragonloaf_3"),
                    null, ids("unusual_delight", "bowl_of_dragon_loaf", "bowl_of_dragon_loaf", "bowl_of_dragon_loaf")),
            new StagedDish(ids("unusual_delight", "snow_head", "snowhead_2", "snowhead_3", "snowhead_4", "snowhead_5"),
                    null, ids("unusual_delight", "pumpkin_mousse_bowl", "bowl_of_snow_head", "bowl_of_snow_head", "bowl_of_snow_head",
                            "pumpkin_mousse_bowl")));

    /** Taken by hand. */
    private static final Map<ResourceLocation, StagedDish> HAND_FEASTS = byBlock(
            platter("legendary_roll_medley", "mushroom_roll_slice", "amazing_salmon_roll_slice", "tobiko_roll"),
            platter("mythical_roll_medley", "ancient_roll_slice", "golden_roll_slice", "nether_roll"));

    public static Optional<StagedDish> pie(Block block) {
        return Optional.ofNullable(PIES.get(BuiltInRegistries.BLOCK.getKey(block)));
    }

    public static Optional<StagedDish> feast(Block block) {
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
        return Optional.ofNullable(BOWL_FEASTS.getOrDefault(id, HAND_FEASTS.get(id)));
    }

    /** The blocks of all pies whose mods are there. */
    public static Collection<Block> pies() {
        return present(PIES.keySet().stream());
    }

    public static Collection<Block> feasts() {
        return present(Stream.concat(BOWL_FEASTS.keySet().stream(), HAND_FEASTS.keySet().stream()));
    }

    /** Whether a portion of this feast needs a bowl. */
    public boolean needsBowl() {
        return BOWL_FEASTS.containsKey(blocks.get(0));
    }

    public int total() {
        return portions.size();
    }

    /** One of Cheese Delight's wheels: it looks whole until its last slice is gone, and nobody can bite into it. */
    public boolean isWheel() {
        return COUNT_OF_WHEELS.equals(counter);
    }

    /** How many portions are gone; as many as there were when only an empty platter is left. */
    public int gone(BlockState state) {
        return counter == null ? blocks.indexOf(BuiltInRegistries.BLOCK.getKey(state.getBlock())) : state.getValue(number(state).orElseThrow());
    }

    /** The same dish, turned the same way, with {@code gone} portions missing. */
    public BlockState with(BlockState state, int gone) {
        return counter == null ? BuiltInRegistries.BLOCK.get(blocks.get(gone)).withPropertiesOf(state)
                : state.setValue(number(state).orElseThrow(), gone);
    }

    /** The portion that comes after {@code gone} others. */
    public Item portion(int gone) {
        return BuiltInRegistries.ITEM.get(portions.get(gone));
    }

    private Optional<IntegerProperty> number(BlockState state) {
        return state.getBlock().getStateDefinition().getProperty(counter) instanceof IntegerProperty number ? Optional.of(number)
                : Optional.empty();
    }

    private static Collection<Block> present(Stream<ResourceLocation> blocks) {
        return blocks.filter(BuiltInRegistries.BLOCK::containsKey).map(BuiltInRegistries.BLOCK::get).toList();
    }

    private static StagedDish pie(String mod, String name) {
        return new StagedDish(ids(mod, name, name + "_1", name + "_2", name + "_3"), null,
                Collections.nCopies(PIE_SLICES, id(mod, name + "_slice")));
    }

    private static StagedDish wheel(String name, String slice, int slices) {
        return new StagedDish(ids("cheesedelight", name), COUNT_OF_WHEELS, Collections.nCopies(slices, id("cheesedelight", slice)));
    }

    /** Roll Delight's platters: three pieces of each of the first two rolls, then two of the last. */
    private static StagedDish platter(String name, String first, String second, String last) {
        return new StagedDish(ids("roll_delight", name), "blockstate",
                ids("roll_delight", first, first, first, second, second, second, last, last));
    }

    private static Map<ResourceLocation, StagedDish> byBlock(StagedDish... dishes) {
        Map<ResourceLocation, StagedDish> map = new LinkedHashMap<>();
        for (StagedDish dish : dishes) {
            dish.blocks.forEach(block -> map.put(block, dish));
        }
        return map;
    }

    private static List<ResourceLocation> ids(String mod, String... names) {
        return Stream.of(names).map(name -> id(mod, name)).toList();
    }

    private static ResourceLocation id(String mod, String name) {
        return ResourceLocation.fromNamespaceAndPath(mod, name);
    }
}
