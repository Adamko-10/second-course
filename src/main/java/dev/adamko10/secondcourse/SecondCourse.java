package dev.adamko10.secondcourse;

import dev.adamko10.secondcourse.client.SecondCourseClient;
import dev.adamko10.secondcourse.feast.FeastStation;
import dev.adamko10.secondcourse.mat.MatStation;
import dev.adamko10.secondcourse.slice.SliceStation;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;

/** Entry point of both sides: the config and the three stations. */
@Mod(SecondCourse.MOD_ID)
public final class SecondCourse {
    public static final String MOD_ID = "second_course";
    private static final String UBES_DELIGHT = "ubesdelight";

    // Forge 47 takes the contexts as constructor arguments only from its later versions on.
    @SuppressWarnings("removal")
    public SecondCourse() {
        // A server config, because Forge sends it to the players: Diegesis asks the client first and holds back the block's own
        // use, so a client that thinks a station is on while the server has it off would leave the block without any use.
        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, SecondCourseConfig.SPEC);
        // Classes of the mat packages name classes of Ube's Delight, so without that mod they must never be loaded.
        if (hasUbesDelight()) {
            MatStation.register();
        }
        FeastStation.register();
        SliceStation.register();
        FMLJavaModLoadingContext.get().getModEventBus()
                .addListener((FMLCommonSetupEvent event) -> event.enqueueWork(SliceStation::listen));
        if (FMLEnvironment.dist == Dist.CLIENT) {
            SecondCourseClient.init();
        }
    }

    public static boolean hasUbesDelight() {
        return ModList.get().isLoaded(UBES_DELIGHT);
    }

    // The constructor is marked for removal in newer Forge only; the replacement is missing in the first builds of Forge 47.
    @SuppressWarnings("removal")
    public static ResourceLocation id(String path) {
        return new ResourceLocation(MOD_ID, path);
    }
}
