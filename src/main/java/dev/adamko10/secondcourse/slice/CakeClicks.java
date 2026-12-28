package dev.adamko10.secondcourse.slice;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.Event;

/**
 * Lets the station open at the vanilla cake. Farmer's Delight cuts that cake from the block-use event, before Diegesis gets to
 * open a station there. So for a click that opens the station the event is hidden from Farmer's Delight: cancelled just before its
 * listener and given back just after it.
 */
final class CakeClicks {
    /** The event being hidden. In singleplayer the client and the server fire theirs on two threads at once. */
    private static final ThreadLocal<Hidden> HIDDEN = new ThreadLocal<>();

    /** What the event allowed before: cancelling it also forbids the block and the item, and giving it back must undo that too. */
    private record Hidden(PlayerInteractEvent.RightClickBlock event, Event.Result useBlock, Event.Result useItem) {
    }

    private CakeClicks() {
    }

    /** Runs before Farmer's Delight. */
    static void hide(PlayerInteractEvent.RightClickBlock event) {
        HIDDEN.remove();
        if (opensStation(event)) {
            HIDDEN.set(new Hidden(event, event.getUseBlock(), event.getUseItem()));
            event.setCanceled(true);
        }
    }

    /** Runs after Farmer's Delight, and also hears cancelled events. */
    static void giveBack(PlayerInteractEvent.RightClickBlock event) {
        Hidden hidden = HIDDEN.get();
        if (hidden != null && hidden.event() == event) {
            HIDDEN.remove();
            event.setCanceled(false);
            event.setUseBlock(hidden.useBlock());
            event.setUseItem(hidden.useItem());
        }
    }

    private static boolean opensStation(PlayerInteractEvent.RightClickBlock event) {
        BlockState state = event.getLevel().getBlockState(event.getPos());
        return event.getHand() == InteractionHand.MAIN_HAND && state.is(Blocks.CAKE)
                && (event.getLevel().isClientSide() || isQuestion(event))
                && SliceStation.opens(event.getEntity(), event.getPos(), state);
    }

    /**
     * On the server Diegesis fires the event only to ask whether the player may use the block, always at the block's exact middle.
     * A real click there is one that opened no station, and it stays Farmer's Delight's. So does that of a machine: straight from
     * above it hits the top of a cake just there, and it can open no station.
     */
    private static boolean isQuestion(PlayerInteractEvent.RightClickBlock event) {
        return !(event.getEntity() instanceof FakePlayer) && event.getHitVec().getLocation().equals(Vec3.atCenterOf(event.getPos()));
    }
}
