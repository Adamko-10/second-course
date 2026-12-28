package dev.adamko10.secondcourse.feast;

import com.pockyl.diegesis.api.Diegesis;
import com.pockyl.diegesis.api.station.StationType;
import dev.adamko10.secondcourse.SecondCourse;
import dev.adamko10.secondcourse.SecondCourseConfig;
import dev.adamko10.secondcourse.StagedDish;
import java.util.Collection;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import vectorwing.farmersdelight.common.block.FeastBlock;

/**
 * A feast of Farmer's Delight on the table: its portions are served by hand. The station keeps nothing itself, the block stays the
 * only owner of its portions, so two players can work at one dish.
 */
public final class FeastStation {
    public static final ResourceLocation ID = SecondCourse.id("feast");

    /** Serves a portion. {@link #FROM} says what the container is taken from, {@link #ALL} goes on while there are containers. */
    public static final String ACTION_SERVE = "serve";
    /** Clears away the leftovers of an empty dish. */
    public static final String ACTION_CLEAR = "clear";
    public static final String FROM = "from";
    public static final String ALL = "all";

    /** A portion was served to the player {@link #PLAYER}. */
    public static final ResourceLocation EFFECT_SERVED = SecondCourse.id("feast_served");
    /** The player {@link #PLAYER} has no container for this dish. */
    public static final ResourceLocation EFFECT_NO_CONTAINER = SecondCourse.id("feast_no_container");
    /** This feast does not serve the usual way: from now on it keeps its own use. */
    public static final ResourceLocation EFFECT_OWN_WAY = SecondCourse.id("feast_own_way");
    public static final String PLAYER = "player";

    public static final StationType TYPE = Diegesis.station(ID)
            .blocks(FeastStation::feasts)
            .logic(FeastLogic::new)
            // The block's own model stays as it stands; only what we lay round it turns to the player.
            .orientation(StationType.Orientation.PLAYER)
            .openWhen(FeastStation::opens)
            .build();

    private FeastStation() {
    }

    public static void register() {
        Diegesis.register(TYPE);
    }

    /** Found by class, so the feasts of every addon are there; those built in another way are listed. Null asks Diegesis to look again later. */
    private static Collection<Block> feasts() {
        List<Block> found = Stream.concat(BuiltInRegistries.BLOCK.stream().filter(FeastBlock.class::isInstance), StagedDish.feasts().stream()).toList();
        return found.isEmpty() ? null : found;
    }

    /**
     * Opens with an empty hand, the dish's container or one of its portions. Sneaking, anything else in the hand, an empty dish, or
     * the station switched off leaves the block its own use.
     */
    public static boolean opens(Player player, BlockPos pos, BlockState state) {
        if (!SecondCourseConfig.feast() || player.isSecondaryUseActive()) {
            return false;
        }
        // Only the client may refuse here: a server's refusal comes too late, the client has already held back the block's own
        // use. So a server that knows better lets the player in and tells the client (FeastLogic.tick).
        if (player.level().isClientSide && Feast.isLeftAlone(state.getBlock())) {
            return false;
        }
        ItemStack held = player.getMainHandItem();
        return Feast.read(state)
                .filter(Feast::hasPortions)
                .filter(feast -> held.isEmpty() || feast.isContainer(held) || ItemStack.isSameItem(held, feast.portion()))
                .isPresent();
    }
}
