package dev.adamko10.secondcourse.gametest;

import dev.adamko10.secondcourse.SecondCourse;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.RegisterEvent;
import vectorwing.farmersdelight.common.block.FeastBlock;

/** Stands in for an addon's feast that does not serve the usual way: a stew in a bowl that no bowl gets out. */
@Mod.EventBusSubscriber(modid = SecondCourse.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class StubbornFeast extends FeastBlock {
    static Block BLOCK;

    private StubbornFeast() {
        super(BlockBehaviour.Properties.of(), () -> Items.MUSHROOM_STEW, true);
    }

    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(Registries.BLOCK, helper -> {
            BLOCK = new StubbornFeast();
            helper.register(new ResourceLocation(SecondCourse.MOD_ID, "stubborn_feast"), BLOCK);
        });
    }

    @Override
    protected InteractionResult takeServing(Level level, BlockPos pos, BlockState state, Player player, InteractionHand hand) {
        return InteractionResult.PASS;
    }
}
