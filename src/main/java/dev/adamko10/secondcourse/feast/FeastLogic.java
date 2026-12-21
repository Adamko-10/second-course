package dev.adamko10.secondcourse.feast;

import com.pockyl.diegesis.api.Diegesis;
import com.pockyl.diegesis.api.station.StationContext;
import com.pockyl.diegesis.api.station.StationLogic;
import dev.adamko10.secondcourse.feast.FeastServing.Outcome;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;

/** The server's side of a feast: who is served, and what to do with a feast that has its own way. */
public final class FeastLogic implements StationLogic {
    private boolean closing;

    public FeastLogic(StationContext station) {
    }

    @Override
    public void onCustomAction(StationContext station, Player player, String action, CompoundTag data) {
        if (!station.level().mayInteract(player, station.pos())) {
            return;
        }
        switch (action) {
            case FeastStation.ACTION_SERVE -> serve(station, player, source(data), data.getBoolean(FeastStation.ALL));
            case FeastStation.ACTION_CLEAR -> FeastServing.clear(station.level(), station.pos(), player);
            default -> { }
        }
    }

    private static int source(CompoundTag data) {
        return data.contains(FeastStation.FROM, Tag.TAG_INT) ? data.getInt(FeastStation.FROM) : FeastServing.ANYWHERE;
    }

    private static void serve(StationContext station, Player player, int source, boolean all) {
        Feast feast = Feast.read(station.blockState()).orElse(null);
        if (feast == null) {
            return;
        }
        Block block = feast.state().getBlock();
        int wanted = all ? feast.servings() : 1;
        int served = 0;
        Outcome outcome = Outcome.SERVED;
        while (served < wanted && outcome == Outcome.SERVED) {
            // One portion may fall at the player's feet, as at the block itself; a whole dish should not.
            if (served > 0 && !FeastServing.hasRoomFor(player, feast.portionAt(feast.servings() - served))) {
                break;
            }
            outcome = FeastServing.serve(station.level(), station.pos(), player, source);
            if (outcome == Outcome.SERVED) {
                served++;
            }
        }
        if (served > 0) {
            tell(station, player, FeastStation.EFFECT_SERVED);
        } else if (outcome == Outcome.NO_CONTAINER) {
            tell(station, player, FeastStation.EFFECT_NO_CONTAINER);
        } else if (outcome == Outcome.OWN_WAY) {
            Feast.leaveAlone(block);
        }
    }

    private static void tell(StationContext station, Player player, ResourceLocation effect) {
        CompoundTag data = new CompoundTag();
        data.putInt(FeastStation.PLAYER, player.getId());
        station.effect(effect, null, data);
    }

    /** A feast with its own way is given back: the clients learn it, then everybody leaves. */
    @Override
    public void tick(StationContext station) {
        if (closing || !Feast.isLeftAlone(station.blockState().getBlock()) || !(station.level() instanceof ServerLevel level)) {
            return;
        }
        closing = true;
        station.effect(FeastStation.EFFECT_OWN_WAY, null);
        List<? extends Player> users = List.copyOf(station.users());
        // Not from inside the station's own tick, which still goes through its players.
        level.getServer().tell(new TickTask(level.getServer().getTickCount(), () -> users.forEach(FeastLogic::giveBack)));
    }

    private static void giveBack(Player player) {
        if (player instanceof ServerPlayer serverPlayer) {
            Diegesis.close(serverPlayer);
            serverPlayer.displayClientMessage(Component.translatable("second_course.feast.own_way"), true);
        }
    }
}
