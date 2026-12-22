package dev.adamko10.secondcourse.slice;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Lets the station open at the vanilla cake. Farmer's Delight cuts that cake from the block-use event, before Diegesis gets to
 * open a station there. So its listener lets a click pass that opens the station (CakeKnifeMixin); everybody else hears it as always.
 */
public final class CakeClicks {
    private CakeClicks() {
    }

    /** Whether this click on a block opens the station, so that Farmer's Delight must not cut. */
    public static boolean opensStation(Player player, Level level, InteractionHand hand, BlockHitResult hit) {
        BlockState state = level.getBlockState(hit.getBlockPos());
        return hand == InteractionHand.MAIN_HAND && state.is(Blocks.CAKE)
                && (level.isClientSide() || isQuestion(hit))
                && SliceStation.opens(player, hit.getBlockPos(), state);
    }

    /**
     * On the server Diegesis fires the event only to ask whether the player may use the block, always at the block's exact middle.
     * A real click there is one that opened no station, and it stays Farmer's Delight's.
     */
    private static boolean isQuestion(BlockHitResult hit) {
        return hit.getLocation().equals(Vec3.atCenterOf(hit.getBlockPos()));
    }
}
