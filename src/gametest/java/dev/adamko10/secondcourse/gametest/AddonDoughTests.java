package dev.adamko10.secondcourse.gametest;

import chefmooon.ubesdelight.common.block.entity.BakingMatBlockEntity;
import java.util.List;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;

/**
 * Our recipes for the doughs of other mods, rolled at the mat itself: they count for every station there, ours or Hands-On
 * Delight's. Without the mods a test passes at once.
 */
public final class AddonDoughTests {
    private static final BlockPos TABLE = new BlockPos(4, 1, 4);

    @GameTest(structure = FoundationTests.PLATFORM, maxTicks = FoundationTests.TICKS)
    public void sobaDough(GameTestHelper helper) {
        roll(helper, "newyearsdelight", "newyearsdelight:soba_dough", 1,
                "newyearsdelight:soba_flour", "newyearsdelight:soba_flour", "newyearsdelight:soba_flour", "minecraft:water_bucket");
    }

    @GameTest(structure = FoundationTests.PLATFORM, maxTicks = FoundationTests.TICKS)
    public void sobaDoughWithWheat(GameTestHelper helper) {
        roll(helper, "newyearsdelight", "newyearsdelight:soba_dough", 1,
                "newyearsdelight:soba_flour", "newyearsdelight:soba_flour", "farmersdelight:wheat_dough");
    }

    @GameTest(structure = FoundationTests.PLATFORM, maxTicks = FoundationTests.TICKS)
    public void gingerbreadDough(GameTestHelper helper) {
        roll(helper, "farmers_delight_christmas_editon", "farmers_delight_christmas_editon:raw_gingerbread_dough", 2,
                "minecraft:honeycomb", "minecraft:sugar", "minecraft:wheat", "minecraft:egg");
    }

    private static void roll(GameTestHelper helper, String mod, String result, int count, String... ingredients) {
        if (FabricLoader.getInstance().isModLoaded(mod) && FabricLoader.getInstance().isModLoaded("ubesdelight")) {
            Mat.roll(helper, result, count, ingredients);
        }
        helper.succeed();
    }

    /** Apart, because it names a class of Ube's Delight, which may be missing. */
    private static final class Mat {
        static void roll(GameTestHelper helper, String result, int count, String... ingredients) {
            helper.setBlock(TABLE, BuiltInRegistries.BLOCK.getValue(Identifier.parse("ubesdelight:baking_mat_bamboo")));
            var mat = (BakingMatBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(TABLE));
            for (String ingredient : ingredients) {
                helper.assertTrue(mat.addItem(new ItemStack(MatTable.item(ingredient))), "The mat does not take " + ingredient);
            }
            FakePlayer cook = TestPlayers.at(helper, TABLE);
            helper.assertTrue(mat.processItemUsingTool(MatTable.pin(), cook), "The pin rolls nothing");
            helper.assertTrue(mat.isEmpty(), "Something is left on the mat");
            check(helper, result, count);
            check(helper, "minecraft:bucket", List.of(ingredients).contains("minecraft:water_bucket") ? 1 : 0);
        }

        private static void check(GameTestHelper helper, String id, int wanted) {
            Item item = MatTable.item(id);
            int found = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(TABLE)).inflate(4)).stream()
                    .map(ItemEntity::getItem).filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
            helper.assertTrue(found == wanted, id + ": wanted " + wanted + ", got " + found);
        }
    }
}
