package dev.adamko10.secondcourse.gametest;

import com.pockyl.diegesis.impl.action.StationAction;
import com.pockyl.diegesis.impl.network.Packets;
import com.pockyl.diegesis.impl.server.StationManager;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;

/**
 * What a player's client would send, for tests. This is the only class that touches Diegesis's internals: its public API refuses
 * players without a real client, and names these very methods as the way for game tests. The mod itself keeps to the public API.
 */
public final class TestStations {
    private TestStations() {
    }

    /** Opens the station at {@code pos} (a position in the world), asking every condition a real click would. */
    public static boolean open(ServerPlayer player, BlockPos pos) {
        return StationManager.get(player.level().getServer()).openWithoutChannelCheck(player, pos);
    }

    /** Sends a custom action to the station the player works at, through the same checks as a real one. */
    public static void act(ServerPlayer player, BlockPos pos, String action, CompoundTag data) {
        StationManager.get(player.level().getServer()).handle(player, new Packets.Action(pos, new StationAction.Custom(action, data)));
    }
}
