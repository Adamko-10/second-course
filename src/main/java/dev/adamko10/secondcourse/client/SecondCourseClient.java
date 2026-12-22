package dev.adamko10.secondcourse.client;

import com.pockyl.diegesis.api.client.DiegesisClient;
import dev.adamko10.secondcourse.ConfigSync;
import dev.adamko10.secondcourse.SecondCourse;
import dev.adamko10.secondcourse.SecondCourseConfig;
import dev.adamko10.secondcourse.client.feast.FeastBehavior;
import dev.adamko10.secondcourse.client.mat.MatBehavior;
import dev.adamko10.secondcourse.client.slice.SliceBehavior;
import dev.adamko10.secondcourse.feast.FeastStation;
import dev.adamko10.secondcourse.mat.MatStation;
import dev.adamko10.secondcourse.slice.SliceStation;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

/** Client entry point: what the stations look like and how the mouse works them. */
public final class SecondCourseClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        followServerConfig();
        if (SecondCourse.hasUbesDelight()) {
            DiegesisClient.registerBehavior(MatStation.ID, MatBehavior::new);
        }
        DiegesisClient.registerBehavior(FeastStation.ID, FeastBehavior::new);
        DiegesisClient.registerBehavior(SliceStation.ID, SliceBehavior::new);
    }

    /** On somebody else's server its switches count. Until they arrive all is off: a server without this mod never sends any. */
    private static void followServerConfig() {
        ClientPlayConnectionEvents.INIT.register((handler, client) -> {
            if (!client.hasSingleplayerServer()) {
                SecondCourseConfig.use(SecondCourseConfig.Switches.ALL_OFF);
            }
        });
        ClientPlayNetworking.registerGlobalReceiver(ConfigSync.TYPE, (packet, player, sender) -> SecondCourseConfig.use(packet.switches()));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> SecondCourseConfig.load());
    }
}
