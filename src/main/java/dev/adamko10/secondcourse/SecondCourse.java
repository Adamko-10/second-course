package dev.adamko10.secondcourse;

import dev.adamko10.secondcourse.feast.FeastStation;
import dev.adamko10.secondcourse.mat.MatStation;
import dev.adamko10.secondcourse.slice.SliceStation;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.ResourceLocation;

/** Entry point of both sides: the config and the three stations. */
public final class SecondCourse implements ModInitializer {
    public static final String MOD_ID = "second_course";
    private static final String UBES_DELIGHT = "ubesdelight";

    @Override
    public void onInitialize() {
        ConfigSync.register();
        // Classes of the mat packages name classes of Ube's Delight, so without that mod they must never be loaded.
        if (hasUbesDelight()) {
            MatStation.register();
        }
        FeastStation.register();
        SliceStation.register();
    }

    public static boolean hasUbesDelight() {
        return FabricLoader.getInstance().isModLoaded(UBES_DELIGHT);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
