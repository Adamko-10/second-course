package dev.adamko10.secondcourse.gametest;

import com.chefmooon.ubesdelight.common.block.entity.neoforge.BakingMatBlockEntityImpl;
import dev.adamko10.secondcourse.SecondCourse;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Our recipes for the doughs of other mods, rolled at the mat itself: they count for every station there, ours or Hands-On
 * Delight's. Without the mods a test passes at once.
 */
@GameTestHolder(SecondCourse.MOD_ID)
@PrefixGameTestTemplate(false)
public final class AddonDoughTests {
    private static final BlockPos TABLE = new BlockPos(4, 1, 4);
    private static final String WOODEN_PIN = "ubesdelight:rolling_pin_wood";

    private AddonDoughTests() {
    }

    @GameTest(template = FoundationTests.PLATFORM)
    public static void tortillaWithRiceDelightsPin(GameTestHelper helper) {
        roll(helper, "rice_delight", "rice_delight:pin", "rice_delight:raw_wrap", 1, "farmersdelight:wheat_dough");
    }

    /** Rice Delight's pin is a rolling pin for the other recipes too. */
    @GameTest(template = FoundationTests.PLATFORM)
    public static void sobaDough(GameTestHelper helper) {
        String pin = ModList.get().isLoaded("rice_delight") ? "rice_delight:pin" : WOODEN_PIN;
        roll(helper, "newyearsdelight", pin, "newyearsdelight:soba_dough", 1,
                "newyearsdelight:soba_flour", "newyearsdelight:soba_flour", "newyearsdelight:soba_flour", "minecraft:water_bucket");
    }

    @GameTest(template = FoundationTests.PLATFORM)
    public static void sobaDoughWithWheat(GameTestHelper helper) {
        roll(helper, "newyearsdelight", WOODEN_PIN, "newyearsdelight:soba_dough", 1,
                "newyearsdelight:soba_flour", "newyearsdelight:soba_flour", "farmersdelight:wheat_dough");
    }

    @GameTest(template = FoundationTests.PLATFORM)
    public static void bourekSheets(GameTestHelper helper) {
        roll(helper, "ramadandelight", WOODEN_PIN, "ramadandelight:bourek_sheet", 3, "farmersdelight:wheat_dough", "minecraft:water_bucket");
    }

    @GameTest(template = FoundationTests.PLATFORM)
    public static void croissantDough(GameTestHelper helper) {
        roll(helper, "frenchdelight", WOODEN_PIN, "frenchdelight:butter_wheat_dough", 1, "frenchdelight:butter", "farmersdelight:wheat_dough");
    }

    @GameTest(template = FoundationTests.PLATFORM)
    public static void baguetteDough(GameTestHelper helper) {
        roll(helper, "frenchdelight", WOODEN_PIN, "frenchdelight:long_wheat_dough", 3, "minecraft:wheat", "minecraft:wheat", "minecraft:wheat",
                "minecraft:wheat", "minecraft:wheat", "minecraft:wheat", "minecraft:water_bucket");
    }

    @GameTest(template = FoundationTests.PLATFORM)
    public static void gingerbreadDough(GameTestHelper helper) {
        String mod = "farmers_delight_christmas_editon";
        roll(helper, mod, WOODEN_PIN, mod + ":raw_gingerbread_dough", 2, "minecraft:honeycomb", "minecraft:sugar", "minecraft:wheat", "minecraft:egg");
    }

    private static void roll(GameTestHelper helper, String mod, String pin, String result, int count, String... ingredients) {
        if (ModList.get().isLoaded(mod) && ModList.get().isLoaded("ubesdelight")) {
            Mat.roll(helper, pin, result, count, ingredients);
        }
        helper.succeed();
    }

    /** Apart, because it names a class of Ube's Delight, which may be missing. */
    private static final class Mat {
        static void roll(GameTestHelper helper, String pin, String result, int count, String... ingredients) {
            helper.setBlock(TABLE, BuiltInRegistries.BLOCK.get(ResourceLocation.parse("ubesdelight:baking_mat_bamboo")));
            var mat = (BakingMatBlockEntityImpl) helper.getLevel().getBlockEntity(helper.absolutePos(TABLE));
            for (String ingredient : ingredients) {
                helper.assertTrue(mat.addItem(new ItemStack(item(ingredient))), "The mat does not take " + ingredient);
            }
            FakePlayer cook = TestPlayers.at(helper, TABLE);
            helper.assertTrue(mat.processItemUsingTool(new ItemStack(item(pin)), cook), pin + " rolls nothing");
            helper.assertTrue(mat.isEmpty(), "Something is left on the mat");
            check(helper, result, count);
            check(helper, "minecraft:bucket", List.of(ingredients).contains("minecraft:water_bucket") ? 1 : 0);
        }

        private static void check(GameTestHelper helper, String id, int wanted) {
            Item item = item(id);
            int found = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(TABLE)).inflate(4)).stream()
                    .map(ItemEntity::getItem).filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
            helper.assertTrue(found == wanted, id + ": wanted " + wanted + ", got " + found);
        }

        private static Item item(String id) {
            Item item = BuiltInRegistries.ITEM.get(ResourceLocation.parse(id));
            if (item == Items.AIR) {
                throw new IllegalArgumentException("No item " + id);
            }
            return item;
        }
    }
}
