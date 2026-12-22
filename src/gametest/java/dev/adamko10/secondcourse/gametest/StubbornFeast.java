package dev.adamko10.secondcourse.gametest;

import dev.adamko10.secondcourse.SecondCourse;
import net.fabricmc.api.ModInitializer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import vectorwing.farmersdelight.common.block.FeastBlock;

/** Stands in for an addon's feast that does not serve the usual way: a stew in a bowl that no bowl gets out. */
public final class StubbornFeast extends FeastBlock {
    private static final ResourceKey<Block> KEY = ResourceKey.create(Registries.BLOCK, SecondCourse.id("stubborn_feast"));
    static final Block BLOCK = new StubbornFeast();

    private StubbornFeast() {
        super(BlockBehaviour.Properties.of().setId(KEY), () -> Items.MUSHROOM_STEW, true);
    }

    /** Entry point of the test mod. */
    public static final class Registration implements ModInitializer {
        @Override
        public void onInitialize() {
            Registry.register(BuiltInRegistries.BLOCK, KEY, BLOCK);
            ClaimedLand.register();
        }
    }

    @Override
    protected InteractionResult takeServing(LevelAccessor level, BlockPos pos, BlockState state, Player player, InteractionHand hand) {
        return InteractionResult.TRY_WITH_EMPTY_HAND;
    }
}
