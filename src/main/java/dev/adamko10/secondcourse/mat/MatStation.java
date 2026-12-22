package dev.adamko10.secondcourse.mat;

import com.chefmooon.ubesdelight.common.block.entity.fabric.BakingMatBlockEntityImpl;
import com.chefmooon.ubesdelight.common.registry.fabric.UbesDelightRecipeSerializersImpl;
import com.pockyl.diegesis.api.Diegesis;
import com.pockyl.diegesis.api.state.SlotRules;
import com.pockyl.diegesis.api.state.StationSchema;
import com.pockyl.diegesis.api.station.StationType;
import dev.adamko10.secondcourse.SecondCourse;
import dev.adamko10.secondcourse.SecondCourseConfig;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.recipe.v1.sync.RecipeSynchronization;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The baking mat of Ube's Delight: dough is rolled out by hand. The mat keeps its own items and its own recipes; the station only
 * asks the mat to do what a click on it would do.
 */
public final class MatStation {
    public static final Identifier ID = SecondCourse.id("mat");

    /** A slot that never holds anything: it lets the scene catch a stack that is let go over the mat. */
    public static final String HAND = "hand";

    /** Lays one piece on the mat, from inventory slot {@link #FROM}, or from the cursor when it is left out. */
    public static final String ACTION_PUT = "put";
    /** Takes the last ingredient back. */
    public static final String ACTION_TAKE = "take";
    /** One stroke of the rolling pin. */
    public static final String ACTION_ROLL = "roll";
    /** Lays all ingredients of recipe {@link #RECIPE} on the mat. */
    public static final String ACTION_FILL = "fill";
    public static final String FROM = "from";
    public static final String RECIPE = "recipe";

    /** The pin went over the mat: {@link #PLAYER} rolled, with the pin {@link #STACK}. */
    public static final Identifier EFFECT_ROLLED = SecondCourse.id("mat_rolled");
    /** The dough is finished: {@link #STACK} came out for {@link #PLAYER}. */
    public static final Identifier EFFECT_DONE = SecondCourse.id("mat_done");
    /** Something did not work for {@link #PLAYER}: {@link #WHY} is the end of a lang key. */
    public static final Identifier EFFECT_REFUSED = SecondCourse.id("mat_refused");
    public static final String PLAYER = "player";
    public static final String STACK = "stack";
    public static final String WHY = "why";

    private static final Supplier<Block> BAKING_MAT =
            () -> BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath("ubesdelight", "baking_mat_bamboo"));

    public static final StationType TYPE = Diegesis.station(ID)
            .block(BAKING_MAT)
            .schema(StationSchema.builder().slots(HAND, 1, SlotRules.DEFAULT).build())
            .logic(MatLogic::new)
            .orientation(StationType.Orientation.BLOCK)
            .openWhen(MatStation::opens)
            .build();

    private MatStation() {
    }

    public static void register() {
        Diegesis.register(TYPE);
        // Since Minecraft 1.21.2 a client is sent no recipes, and here Ube's Delight asks for its own only next to JEI. Without them the
        // book would be empty and nobody could see what the mat is making.
        RecipeSynchronization.synchronizeRecipeSerializer(UbesDelightRecipeSerializersImpl.BAKING_MAT.get());
    }

    /**
     * With an empty hand, a rolling pin or something the mat has a recipe for. Sneaking, any other item, or the station switched off
     * leaves the block its own use.
     */
    public static boolean opens(Player player, BlockPos pos, BlockState state) {
        if (!SecondCourseConfig.mat() || player.isSecondaryUseActive() || matAt(player.level(), pos) == null) {
            return false;
        }
        ItemStack held = player.getMainHandItem();
        return held.isEmpty() || RollingPins.isPin(held) || MatRecipes.isIngredient(player.level(), held);
    }

    /** The mat at {@code pos}, or null. Asked anew each time, because the block may be gone by the next click. */
    public static BakingMatBlockEntityImpl matAt(Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof BakingMatBlockEntityImpl mat && !mat.isRemoved() ? mat : null;
    }
}
