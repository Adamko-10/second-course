package dev.adamko10.secondcourse.client;

import com.pockyl.diegesis.api.client.DiegesisClient;
import dev.adamko10.secondcourse.SecondCourse;
import dev.adamko10.secondcourse.client.feast.FeastBehavior;
import dev.adamko10.secondcourse.client.mat.MatBehavior;
import dev.adamko10.secondcourse.client.slice.SliceBehavior;
import dev.adamko10.secondcourse.feast.FeastStation;
import dev.adamko10.secondcourse.mat.MatStation;
import dev.adamko10.secondcourse.slice.SliceStation;
import net.minecraftforge.client.ConfigScreenHandler.ConfigScreenFactory;
import net.minecraftforge.fml.ModLoadingContext;

/** Client entry point: what the stations look like and how the mouse works them. */
public final class SecondCourseClient {
    private SecondCourseClient() {
    }

    @SuppressWarnings("removal")
    public static void init() {
        ModLoadingContext.get().registerExtensionPoint(ConfigScreenFactory.class,
                () -> new ConfigScreenFactory((minecraft, before) -> new SettingsScreen(before)));
        if (SecondCourse.hasUbesDelight()) {
            DiegesisClient.registerBehavior(MatStation.ID, MatBehavior::new);
        }
        DiegesisClient.registerBehavior(FeastStation.ID, FeastBehavior::new);
        DiegesisClient.registerBehavior(SliceStation.ID, SliceBehavior::new);
    }
}
