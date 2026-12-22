package dev.adamko10.secondcourse.gametest;

import dev.adamko10.secondcourse.SecondCourse;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionResult;

/** Stands in for a mod that protects places: it refuses the use of the blocks named here. */
final class ClaimedLand {
    static final Set<BlockPos> BLOCKS = ConcurrentHashMap.newKeySet();

    private ClaimedLand() {
    }

    static void register() {
        // Before Farmer's Delight, whose own listener would cut the cake first.
        ResourceLocation first = SecondCourse.id("claims");
        UseBlockCallback.EVENT.addPhaseOrdering(first, Event.DEFAULT_PHASE);
        UseBlockCallback.EVENT.register(first, (player, level, hand, hit) ->
                BLOCKS.contains(hit.getBlockPos()) ? InteractionResult.FAIL : InteractionResult.PASS);
    }
}
