package dev.adamko10.secondcourse.slice;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Catches the items a block throws out while it is cut, so that they go to the cook instead of onto the floor. The block itself
 * decides what comes out: this way every addon's pie gives its own slice, and an item is either caught or dropped, never both.
 */
public final class DropCatcher {
    /** How far from the block's middle a slice may appear, blocks. */
    private static final double REACH = 1.5;

    private static Level level;
    private static BlockPos pos;
    private static List<ItemStack> caught;

    private DropCatcher() {
    }

    /** Runs {@code work} and puts every item thrown out at {@code at} meanwhile into {@code into}. */
    static void during(Level in, BlockPos at, List<ItemStack> into, Runnable work) {
        level = in;
        pos = at;
        caught = into;
        try {
            work.run();
        } finally {
            level = null;
            pos = null;
            caught = null;
        }
    }

    /** Whether a cut at {@code at} is being made right now. */
    static boolean isCutting(Level in, BlockPos at) {
        return level != null && level == in && at.equals(pos);
    }

    /** Asked for everything about to join a world (ItemDropMixin); true for what is caught and must not join it. */
    public static boolean takes(Level joined, Entity entity) {
        if (level == null || joined != level || !(entity instanceof ItemEntity item)
                || !item.position().closerThan(pos.getCenter(), REACH)) {
            return false;
        }
        if (!item.getItem().isEmpty()) {
            caught.add(item.getItem().copy());
        }
        return true;
    }
}
