package dev.adamko10.secondcourse.slice;

import com.pockyl.diegesis.api.station.StationContext;
import com.pockyl.diegesis.api.station.StationLogic;
import dev.adamko10.secondcourse.StagedDish;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * The server's part: a cut is the use of a knife on the block, exactly as a normal click would do it. The block changes itself and
 * chooses its slice, its sound and what the knife suffers; only the way the slice takes, into the cook's inventory, is ours.
 */
public final class SliceLogic implements StationLogic {
    @Override
    public void onCustomAction(StationContext station, Player player, String action, CompoundTag data) {
        Optional<Pastry> pastry = Pastry.of(station.blockState());
        // The slice the player saw is gone already: somebody else was faster, or a second click came in late.
        if (pastry.isEmpty() || !data.contains(SliceStation.GONE, Tag.TAG_INT) || data.getInt(SliceStation.GONE) != pastry.get().gone()) {
            return;
        }
        boolean done = switch (action) {
            case SliceStation.ACTION_CUT -> cut(station, player);
            case SliceStation.ACTION_EAT -> eat(station, player);
            default -> false;
        };
        if (done) {
            CompoundTag which = new CompoundTag();
            which.putInt(SliceStation.GONE, pastry.get().gone());
            station.effect(SliceStation.ACTION_CUT.equals(action) ? SliceStation.EFFECT_CUT : SliceStation.EFFECT_EATEN, SliceStation.NODE_DISH, which);
        }
    }

    private static boolean cut(StationContext station, Player player) {
        return changesBlock(station, player, () -> Knives.withKnifeInHand(player,
                () -> useKnife(station.level(), station.pos(), player)));
    }

    private static boolean eat(StationContext station, Player player) {
        return changesBlock(station, player, () -> Knives.withEmptyHand(player, () -> useEmptyHand(station.level(), station.pos(), player)));
    }

    /** Runs {@code use}, hands the player what the block threw out, and tells whether the block changed. */
    private static boolean changesBlock(StationContext station, Player player, Runnable use) {
        BlockState before = station.blockState();
        List<ItemStack> thrownOut = new ArrayList<>();
        try {
            DropCatcher.during(station.level(), station.pos(), thrownOut, use);
        } finally {
            thrownOut.forEach(stack -> give(player, stack));
        }
        return station.level().getBlockState(station.pos()) != before;
    }

    private static void useKnife(Level level, BlockPos pos, Player player) {
        BlockHitResult hit = topOf(level, pos);
        if (clickGoesOn(pos, player, hit)) {
            BlockState state = level.getBlockState(pos);
            state.useItemOn(player.getMainHandItem(), level, player, InteractionHand.MAIN_HAND, hit);
            // These cut in the game's second step. On any other block that step is a bite, and nobody asked for one.
            if (StagedDish.pie(state.getBlock()).isPresent()) {
                state.useWithoutItem(level, player, hit);
            }
        }
    }

    private static void useEmptyHand(Level level, BlockPos pos, Player player) {
        BlockHitResult hit = topOf(level, pos);
        if (clickGoesOn(pos, player, hit)) {
            level.getBlockState(pos).useWithoutItem(level, player, hit);
        }
    }

    /**
     * The first step of any normal click: every mod hears of it. One that protects the place refuses here, and Farmer's Delight
     * cuts the vanilla cake here. False when nothing is left for the block itself to do.
     */
    private static boolean clickGoesOn(BlockPos pos, Player player, BlockHitResult hit) {
        PlayerInteractEvent.RightClickBlock event = CommonHooks.onRightClickBlock(player, InteractionHand.MAIN_HAND, pos, hit);
        return !event.isCanceled() && !event.getUseBlock().isFalse();
    }

    /** A click on the middle of the block's top face. */
    private static BlockHitResult topOf(Level level, BlockPos pos) {
        double height = level.getBlockState(pos).getShape(level, pos).max(Direction.Axis.Y);
        // A hair over the surface: the exact middle of the block, the top of a cake, means something else to CakeClicks.
        return new BlockHitResult(Vec3.upFromBottomCenterOf(pos, Math.max(0, height) + 0.001), Direction.UP, pos, false);
    }

    private static void give(Player player, ItemStack stack) {
        Inventory inventory = player.getInventory();
        // In creative mode a full inventory swallows what it is given; the slice falls to the floor instead.
        boolean room = inventory.getFreeSlot() >= 0 || inventory.getSlotWithRemainingSpace(stack) >= 0;
        if (!room || !inventory.add(stack)) {
            player.drop(stack, false);
        }
    }
}
