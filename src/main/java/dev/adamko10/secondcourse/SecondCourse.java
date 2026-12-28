package dev.adamko10.secondcourse;

import com.pockyl.diegesis.api.Diegesis;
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
    private static final ResourceLocation HANDS_ON_MAT = ResourceLocation.fromNamespaceAndPath("handson_delight", "ubes_baking_mat");

    public SecondCourse(IEventBus modBus, ModContainer container) {
        // A server config, because NeoForge sends it to the players: Diegesis asks the client first and holds back the block's own
        // use, so a client that thinks a station is on while the server has it off would leave the block without any use.
        container.registerConfig(ModConfig.Type.SERVER, SecondCourseConfig.SPEC);
        // Classes of the mat packages name classes of Ube's Delight, so without that mod they must never be loaded.
        if (hasMat()) {
            MatStation.register();
        }
        FeastStation.register();
        SliceStation.register();
    }

    /**
     * Whether the baking mat is ours. Hands-On Delight has a station of its own there since 1.11: two at one block would fight for
     * it, so ours steps aside. Hands-On Delight starts before us, so it is known by now.
     */
    public static boolean hasMat() {
        return ModList.get().isLoaded(UBES_DELIGHT) && Diegesis.stationType(HANDS_ON_MAT).isEmpty();
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
