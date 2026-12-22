package dev.adamko10.secondcourse.gametest;

import dev.adamko10.secondcourse.SecondCourse;
import net.fabricmc.api.ModInitializer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import vectorwing.farmersdelight.common.block.FeastBlock;

/** Stands in for an addon's feast that does not serve the usual way: a stew in a bowl that no bowl gets out. */
public final class StubbornFeast extends FeastBlock {
    static Block BLOCK;

    private StubbornFeast() {
        super(BlockBehaviour.Properties.of(), () -> Items.MUSHROOM_STEW, true);
    }

    /** The test mod's entry point. */
    public static final class Registration implements ModInitializer {
        @Override
        public void onInitialize() {
            BLOCK = Registry.register(BuiltInRegistries.BLOCK, SecondCourse.id("stubborn_feast"), new StubbornFeast());
            ClaimedLand.register();
        }
    }

    @Override
    protected ItemInteractionResult takeServing(LevelAccessor level, BlockPos pos, BlockState state, Player player, InteractionHand hand) {
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }
}
