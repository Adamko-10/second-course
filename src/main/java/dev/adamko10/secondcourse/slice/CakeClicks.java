package dev.adamko10.secondcourse.slice;

import net.minecraft.core.BlockPos;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Lets the station open at the vanilla cake. Farmer's Delight cuts that cake from the block-use event, before Diegesis gets to
 * open a station there. So for a click that opens the station its listener is told to let the click pass (CakeClickMixin); every
 * other mod still hears of it.
 * <p>Refabricated for 1.20.1 looks for the cake where the player stands, not where the click went. So our cut also tells it where to
 * look, and clicks that open the station at a pie pass it too, or it would cut a cake under the player's feet.
 */
public final class CakeClicks {
    private CakeClicks() {
    }

    public static boolean opensStation(Player player, Level level, InteractionHand hand, BlockHitResult hit) {
        BlockState state = level.getBlockState(hit.getBlockPos());
        return hand == InteractionHand.MAIN_HAND && Pastry.of(state).isPresent()
                && (level.isClientSide() || isQuestion(player, hit))
                && SliceStation.opens(player, hit.getBlockPos(), state);
    }

    /** Where Farmer's Delight should look for the cake: at the dish while we cut it, else where it looks by itself. */
    public static BlockPos cakeOf(Level level, BlockHitResult hit, BlockPos feet) {
        return DropCatcher.isCutting(level, hit.getBlockPos()) ? hit.getBlockPos() : feet;
    }

    /**
     * On the server Diegesis fires the event only to ask whether the player may use the block, always at the block's exact middle.
     * A real click there is one that opened no station, and it stays Farmer's Delight's. So does that of a machine: straight from
     * above it hits the top of a cake just there, and it can open no station.
     */
    private static boolean isQuestion(Player player, BlockHitResult hit) {
        return !isMachine(player) && hit.getLocation().equals(Vec3.atCenterOf(hit.getBlockPos()));
    }

    /** Apart, so that a test can pass its player off as a person. */
    private static boolean isMachine(Player player) {
        return player instanceof FakePlayer;
    }
}
