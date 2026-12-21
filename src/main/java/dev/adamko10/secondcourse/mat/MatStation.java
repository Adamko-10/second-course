package dev.adamko10.secondcourse.mat;

import com.pockyl.diegesis.api.Diegesis;
import com.pockyl.diegesis.api.station.StationType;
import dev.adamko10.secondcourse.SecondCourse;
import dev.adamko10.secondcourse.SecondCourseConfig;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;

/** The baking mat of Ube's Delight: dough is rolled out by hand. */
public final class MatStation {
    public static final ResourceLocation ID = SecondCourse.id("mat");

    // STUB: no block has this station yet.
    public static final StationType TYPE = Diegesis.station(ID)
            .blocks(List::of)
            .openWhen(MatStation::opens)
            .build();

    private MatStation() {
    }

    public static void register() {
        Diegesis.register(TYPE);
    }

    /** Sneaking, or the station switched off, leaves the block its own use. */
    public static boolean opens(Player player, BlockPos pos, BlockState state) {
        return SecondCourseConfig.mat() && !player.isSecondaryUseActive();
    }
}
