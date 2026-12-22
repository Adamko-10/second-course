package dev.adamko10.secondcourse.mat;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

/** Which rolling pin a player works with. Client and server ask here, so both mean the same pin. */
public final class RollingPins {
    /** The tag the mat's recipes on Forge name as their tool. */
    private static final TagKey<Item> PINS = ItemTags.create(new ResourceLocation("forge", "tools/rolling_pins"));

    private RollingPins() {
    }

    public static boolean isPin(ItemStack stack) {
        return stack.is(PINS);
    }

    /**
     * The player's own stack, not a copy: the one on the cursor, in the hands, then the first in the inventory. Empty when there is
     * none that {@code tool} takes.
     */
    public static ItemStack find(Player player, Ingredient tool) {
        ItemStack[] nearest = {player.inventoryMenu.getCarried(), player.getMainHandItem(), player.getOffhandItem()};
        for (ItemStack stack : nearest) {
            if (isPin(stack) && tool.test(stack)) {
                return stack;
            }
        }
        for (ItemStack stack : player.getInventory().items) {
            if (isPin(stack) && tool.test(stack)) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }
}
