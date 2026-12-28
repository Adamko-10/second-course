package dev.adamko10.secondcourse;

import com.pockyl.diegesis.api.Diegesis;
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
    private static final ResourceLocation HANDS_ON_MAT = ResourceLocation.fromNamespaceAndPath("handson_delight", "ubes_baking_mat");

    @Override
    public void onInitialize() {
        ConfigSync.register();
        // Classes of the mat packages name classes of Ube's Delight, so without that mod they must never be loaded.
        if (hasMat()) {
            MatStation.register();
        }
        FeastStation.register();
        SliceStation.register();
    }

    /**
     * Whether the baking mat is ours. Newer versions of Hands-On Delight have a station of their own there: two at one block would fight
     * for it, so ours steps aside. Hands-On Delight starts before us, so it is known by now.
     */
    public static boolean hasMat() {
        return FabricLoader.getInstance().isModLoaded(UBES_DELIGHT) && Diegesis.stationType(HANDS_ON_MAT).isEmpty();
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
