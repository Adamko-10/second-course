package dev.adamko10.secondcourse.client;

import com.pockyl.diegesis.api.client.DiegesisClient;
import dev.adamko10.secondcourse.SecondCourse;
import dev.adamko10.secondcourse.client.feast.FeastBehavior;
import dev.adamko10.secondcourse.client.mat.MatBehavior;
import dev.adamko10.secondcourse.client.slice.SliceBehavior;
import dev.adamko10.secondcourse.feast.FeastStation;
import dev.adamko10.secondcourse.mat.MatStation;
import dev.adamko10.secondcourse.slice.SliceStation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

/** Client entry point: what the stations look like and how the mouse works them. */
@Mod(value = SecondCourse.MOD_ID, dist = Dist.CLIENT)
public final class SecondCourseClient {
    public SecondCourseClient(ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        if (SecondCourse.hasUbesDelight()) {
            DiegesisClient.registerBehavior(MatStation.ID, MatBehavior::new);
        }
        DiegesisClient.registerBehavior(FeastStation.ID, FeastBehavior::new);
        DiegesisClient.registerBehavior(SliceStation.ID, SliceBehavior::new);
    }
}
