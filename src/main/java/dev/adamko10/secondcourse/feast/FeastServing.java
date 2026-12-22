package dev.adamko10.secondcourse.feast;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Serves a portion by using the block exactly as the game would with the container in the player's hand. Everything that is taken,
 * given, dropped or played is the block's own doing, so an addon that changes any of it still works.
 */
public final class FeastServing {
    /** The container is on the player's cursor. */
    public static final int CURSOR = -1;
    /** The container is looked for in the hands and the inventory. */
    public static final int ANYWHERE = -2;
    private static final int NOWHERE = -3;

    enum Outcome {
        SERVED,
        /** Nothing left, or no feast there any more: another player was faster. */
        NOTHING_LEFT,
        NO_CONTAINER,
        /** The block did not serve although it had all that a feast needs. */
        OWN_WAY
    }

    private FeastServing() {
    }

    /** One portion. The block is read anew each time, so nobody gets a portion that was served to somebody else. */
    static Outcome serve(Level level, BlockPos pos, Player player, int source) {
        Feast feast = Feast.read(level.getBlockState(pos)).orElse(null);
        if (feast == null || !feast.hasPortions()) {
            return Outcome.NOTHING_LEFT;
        }
        int from = feast.needsContainer() ? findContainer(player, feast, source) : player.getInventory().getSelectedSlot();
        if (from == NOWHERE) {
            return Outcome.NO_CONTAINER;
        }
        return use(level, pos, player, from) ? Outcome.SERVED : Outcome.OWN_WAY;
    }

    /** Clears away an empty dish, as a click on it does: it breaks and drops its leftovers. False if there was nothing to clear. */
    static boolean clear(Level level, BlockPos pos, Player player) {
        boolean empty = Feast.read(level.getBlockState(pos)).filter(feast -> !feast.hasPortions()).isPresent();
        return empty && use(level, pos, player, player.getInventory().getSelectedSlot());
    }

    static boolean hasRoomFor(Player player, ItemStack portion) {
        Inventory inventory = player.getInventory();
        return inventory.getFreeSlot() >= 0 || inventory.getSlotWithRemainingSpace(portion) >= 0;
    }

    private static int findContainer(Player player, Feast feast, int source) {
        Inventory inventory = player.getInventory();
        if (source == CURSOR) {
            return feast.isContainer(player.inventoryMenu.getCarried()) ? CURSOR : NOWHERE;
        }
        if (source != ANYWHERE) {
            boolean usable = source >= 0 && source < Inventory.INVENTORY_SIZE && feast.isContainer(inventory.getItem(source));
            return usable ? source : NOWHERE;
        }
        if (feast.isContainer(inventory.getSelectedItem())) {
            return inventory.getSelectedSlot();
        }
        if (feast.isContainer(inventory.getItem(Inventory.SLOT_OFFHAND))) {
            return Inventory.SLOT_OFFHAND;
        }
        for (int slot = 0; slot < Inventory.INVENTORY_SIZE; slot++) {
            if (feast.isContainer(inventory.getItem(slot))) {
                return slot;
            }
        }
        return NOWHERE;
    }

    /**
     * Uses the block with the stack at {@code from} in the main hand; true if the block changed. The two stacks trade places before
     * and after, and nothing is copied, so whatever the block does with the hand or the inventory, no item can appear or vanish.
     */
    private static boolean use(Level level, BlockPos pos, Player player, int from) {
        BlockState before = level.getBlockState(pos);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        int hand = player.getInventory().getSelectedSlot();
        trade(player, hand, from);
        try {
            InteractionResult result = before.useItemOn(player.getMainHandItem(), level, player, InteractionHand.MAIN_HAND, hit);
            // The game's own second step, for a feast that serves there.
            if (result instanceof InteractionResult.TryEmptyHandInteraction) {
                before.useWithoutItem(level, player, hit);
            }
        } finally {
            trade(player, hand, from);
        }
        return level.getBlockState(pos) != before;
    }

    private static void trade(Player player, int hand, int other) {
        if (hand == other) {
            return;
        }
        Inventory inventory = player.getInventory();
        ItemStack fromHand = orEmpty(inventory.getItem(hand));
        ItemStack fromOther = orEmpty(other == CURSOR ? player.inventoryMenu.getCarried() : inventory.getItem(other));
        inventory.setItem(hand, fromOther);
        if (other == CURSOR) {
            player.inventoryMenu.setCarried(fromHand);
        } else {
            inventory.setItem(other, fromHand);
        }
    }

    /** A used up stack still knows its item; the empty stack is the one to put away. */
    private static ItemStack orEmpty(ItemStack stack) {
        return stack.isEmpty() ? ItemStack.EMPTY : stack;
    }
}
