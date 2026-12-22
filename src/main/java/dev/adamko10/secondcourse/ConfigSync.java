package dev.adamko10.secondcourse;

import dev.adamko10.secondcourse.SecondCourseConfig.Switches;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.FabricPacket;
import net.fabricmc.fabric.api.networking.v1.PacketType;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.S2CPlayChannelEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * The server's switches on their way to the players. Diegesis asks the client first and holds back the block's own use, so a client
 * that thinks a station is on while the server has it off would leave the block without any use.
 */
public record ConfigSync(Switches switches) implements FabricPacket {
    public static final PacketType<ConfigSync> TYPE = PacketType.create(SecondCourse.id("config"), ConfigSync::read);

    private static ConfigSync read(FriendlyByteBuf from) {
        return new ConfigSync(new Switches(from.readBoolean(), from.readBoolean(), from.readBoolean()));
    }

    @Override
    public void write(FriendlyByteBuf to) {
        to.writeBoolean(switches.mat());
        to.writeBoolean(switches.feast());
        to.writeBoolean(switches.slice());
    }

    @Override
    public PacketType<ConfigSync> getType() {
        return TYPE;
    }

    static void register() {
        SecondCourseConfig.load();
        ServerLifecycleEvents.SERVER_STARTING.register(server -> SecondCourseConfig.load());
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> tell(handler.getPlayer()));
        // A client may say only after joining that it understands us, for example behind a proxy. While it still logs in it is not in
        // the list, and JOIN does it.
        S2CPlayChannelEvents.REGISTER.register((handler, sender, server, channels) -> {
            ServerPlayer player = handler.getPlayer();
            if (channels.contains(TYPE.getId()) && server.getPlayerList().getPlayer(player.getUUID()) == player) {
                tell(player);
            }
        });
        // The file is not watched: /reload reads it again.
        ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((server, resources, success) -> {
            SecondCourseConfig.load();
            tellEverybody(server);
        });
    }

    public static void tellEverybody(MinecraftServer server) {
        PlayerLookup.all(server).forEach(ConfigSync::tell);
    }

    private static void tell(ServerPlayer player) {
        if (ServerPlayNetworking.canSend(player, TYPE)) {
            ServerPlayNetworking.send(player, new ConfigSync(SecondCourseConfig.switches()));
        }
    }
}
