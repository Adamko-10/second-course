package dev.adamko10.secondcourse;

import dev.adamko10.secondcourse.feast.FeastStation;
import dev.adamko10.secondcourse.mat.MatStation;
import dev.adamko10.secondcourse.slice.SliceStation;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;

/** Entry point of both sides: the config and the three stations. */
@Mod(SecondCourse.MOD_ID)
public final class SecondCourse {
    public static final String MOD_ID = "second_course";
    private static final String UBES_DELIGHT = "ubesdelight";

    public SecondCourse(IEventBus modBus, ModContainer container) {
        // A server config, because NeoForge sends it to the players: Diegesis asks the client first and holds back the block's own
        // use, so a client that thinks a station is on while the server has it off would leave the block without any use.
        container.registerConfig(ModConfig.Type.SERVER, SecondCourseConfig.SPEC);
        // Classes of the mat packages name classes of Ube's Delight, so without that mod they must never be loaded.
        if (hasUbesDelight()) {
            MatStation.register();
        }
        FeastStation.register();
        SliceStation.register();
    }

    public static boolean hasUbesDelight() {
        return ModList.get().isLoaded(UBES_DELIGHT);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
