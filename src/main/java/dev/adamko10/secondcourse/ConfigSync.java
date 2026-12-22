package dev.adamko10.secondcourse;

import dev.adamko10.secondcourse.SecondCourseConfig.Switches;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * The server's switches on their way to the players. Diegesis asks the client first and holds back the block's own use, so a client
 * that thinks a station is on while the server has it off would leave the block without any use.
 */
public record ConfigSync(Switches switches) implements CustomPacketPayload {
    public static final Type<ConfigSync> TYPE = new Type<>(SecondCourse.id("config"));
    private static final StreamCodec<RegistryFriendlyByteBuf, ConfigSync> CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, sync -> sync.switches().mat(),
            ByteBufCodecs.BOOL, sync -> sync.switches().feast(),
            ByteBufCodecs.BOOL, sync -> sync.switches().slice(),
            (mat, feast, slice) -> new ConfigSync(new Switches(mat, feast, slice)));

    @Override
    public Type<ConfigSync> type() {
        return TYPE;
    }

    static void register() {
        SecondCourseConfig.load();
        PayloadTypeRegistry.clientboundPlay().register(TYPE, CODEC);
        ServerLifecycleEvents.SERVER_STARTING.register(server -> SecondCourseConfig.load());
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> tell(handler.getPlayer()));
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
