package dev.adamko10.secondcourse.slice;

import net.minecraft.util.Prediction;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import vectorwing.farmersdelight.common.tag.ModTags;

/** The knife a player cuts with: on the cursor, in a hand, or anywhere in the inventory. */
public final class Knives {
    private static final int ON_CURSOR = -1;
    private static final int NONE = -2;

    private Knives() {
    }

    /** The very question the pies and the cake ask here before they let themselves be cut. */
    public static boolean isKnife(ItemStack stack) {
        return stack.is(ModTags.Items.KNIVES);
    }

    /** The knife the player would cut with, or an empty stack. */
    public static ItemStack find(Player player) {
        int slot = slot(player);
        return slot == NONE ? ItemStack.EMPTY : slot == ON_CURSOR ? player.inventoryMenu.getCarried() : player.getInventory().getItem(slot);
    }

    /**
     * Runs {@code work} with the player's knife in the main hand, where the blocks look for it. Whatever lies in the two places
     * afterwards is swapped back, so nothing the work changes there can be lost.
     *
     * @return false when the player has no knife; nothing ran then
     */
    static boolean withKnifeInHand(Player player, Runnable work) {
        int slot = slot(player);
        if (slot == NONE) {
            return false;
        }
        int hand = player.getInventory().getSelectedSlot();
        swap(player, slot, hand);
        try {
            work.run();
        } finally {
            swap(player, slot, hand);
        }
        return true;
    }

    /** Runs {@code work} with an empty main hand, as a normal bite is taken, and puts the item back after it. */
    static void withEmptyHand(Player player, Runnable work) {
        Inventory inventory = player.getInventory();
        int hand = inventory.getSelectedSlot();
        ItemStack held = inventory.getItem(hand);
        inventory.setItem(hand, ItemStack.EMPTY);
        try {
            work.run();
        } finally {
            ItemStack received = inventory.getItem(hand);
            inventory.setItem(hand, held);
            if (!received.isEmpty()) {
                inventory.placeItemBackInInventory(received, Prediction.SERVER_ONLY);
            }
        }
    }

    private static void swap(Player player, int slot, int hand) {
        Inventory inventory = player.getInventory();
        if (slot == hand) {
            return;
        }
        ItemStack inHand = inventory.getItem(hand);
        if (slot == ON_CURSOR) {
            inventory.setItem(hand, player.inventoryMenu.getCarried());
            player.inventoryMenu.setCarried(inHand);
        } else {
            inventory.setItem(hand, inventory.getItem(slot));
            inventory.setItem(slot, inHand);
        }
    }

    private static int slot(Player player) {
        Inventory inventory = player.getInventory();
        if (isKnife(player.inventoryMenu.getCarried())) {
            return ON_CURSOR;
        }
        if (isKnife(inventory.getSelectedItem())) {
            return inventory.getSelectedSlot();
        }
        if (isKnife(inventory.getItem(Inventory.SLOT_OFFHAND))) {
            return Inventory.SLOT_OFFHAND;
        }
        for (int slot = 0; slot < Inventory.INVENTORY_SIZE; slot++) {
            if (isKnife(inventory.getItem(slot))) {
                return slot;
            }
        }
        return NONE;
    }
}
