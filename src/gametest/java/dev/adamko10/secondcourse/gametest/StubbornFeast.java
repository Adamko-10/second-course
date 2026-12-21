package dev.adamko10.secondcourse.gametest;

import dev.adamko10.secondcourse.SecondCourse;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;
import vectorwing.farmersdelight.common.block.FeastBlock;

/** Stands in for an addon's feast that does not serve the usual way: a stew in a bowl that no bowl gets out. */
@EventBusSubscriber(modid = SecondCourse.MOD_ID)
public final class StubbornFeast extends FeastBlock {
    static Block BLOCK;

    private StubbornFeast() {
        super(BlockBehaviour.Properties.of(), () -> Items.MUSHROOM_STEW, true);
    }

    @SubscribeEvent
    static void register(RegisterEvent event) {
        event.register(Registries.BLOCK, helper -> {
            BLOCK = new StubbornFeast();
            helper.register(ResourceLocation.fromNamespaceAndPath(SecondCourse.MOD_ID, "stubborn_feast"), BLOCK);
        });
    }

    @Override
    protected ItemInteractionResult takeServing(LevelAccessor level, BlockPos pos, BlockState state, Player player, InteractionHand hand) {
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }
}
