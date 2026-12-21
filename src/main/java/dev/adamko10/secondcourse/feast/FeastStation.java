package dev.adamko10.secondcourse.feast;

import com.pockyl.diegesis.api.Diegesis;
import com.pockyl.diegesis.api.station.StationType;
import dev.adamko10.secondcourse.SecondCourse;
import dev.adamko10.secondcourse.SecondCourseConfig;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;

/** A feast of Farmer's Delight on the table: its portions are served by hand. */
public final class FeastStation {
    public static final ResourceLocation ID = SecondCourse.id("feast");

    // STUB: no block has this station yet.
    public static final StationType TYPE = Diegesis.station(ID)
            .blocks(List::of)
            .openWhen(FeastStation::opens)
            .build();

    private FeastStation() {
    }

    public static void register() {
        Diegesis.register(TYPE);
    }

    /** Sneaking, or the station switched off, leaves the block its own use. */
    public static boolean opens(Player player, BlockPos pos, BlockState state) {
        return SecondCourseConfig.feast() && !player.isSecondaryUseActive();
    }
}
