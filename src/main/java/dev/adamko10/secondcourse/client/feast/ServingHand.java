package dev.adamko10.secondcourse.client.feast;

import com.pockyl.diegesis.api.client.DiegesisSounds;
import com.pockyl.diegesis.api.client.StationView;
import com.pockyl.diegesis.api.scene.Visual;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Vector3f;

/**
 * The container over the dish: the one on the cursor, or for an empty cursor a see-through one from the inventory, so a click needs
 * no trip to the drawer. It follows the mouse, dips into the food on a click, and is away for a moment while the full one goes to
 * the player.
 */
final class ServingHand {
    private static final String NODE = "hand";
    private static final float PIXELS = 16;
    /** Where the scene file puts the hand node, along x and z. */
    private static final float MIDDLE = 8;
    /** How high the container's middle waits over the food, and how far it goes down. */
    private static final float HOVER = 5;
    private static final float DIP_DEPTH = 4.5F;
    private static final float DIP_SECONDS = 0.26F;
    private static final float AWAY_SECONDS = 0.3F;
    /** How fast it follows the mouse, a share per second. */
    private static final float FOLLOW = 22;
    /** It tips a little into the food. */
    private static final float TIP_DEGREES = 28;
    private static final int SOLID = 0xFFFFFFFF;
    private static final int OFFERED = 0xA8FFFFFF;
    private static final float NO_DIP = -1;

    private final Vector3f at = new Vector3f();
    private ItemStack offered = ItemStack.EMPTY;
    private Item drawn;
    private int drawnTint;
    private boolean visible;
    /** Seconds since the dip began. */
    private float dip = NO_DIP;
    private boolean touched;
    private boolean full;
    private float away;

    void reset(StationView view) {
        offered = ItemStack.EMPTY;
        drawn = null;
        dip = NO_DIP;
        full = false;
        away = 0;
        hide(view);
    }

    void offer(ItemStack container) {
        offered = container;
    }

    void dip() {
        dip = 0;
        touched = false;
        full = false;
    }

    /** The server served: the container leaves full as soon as it has touched the food. */
    void filled() {
        if (dip == NO_DIP) {
            // The answer took longer than the dip, over a slow connection.
            away = AWAY_SECONDS;
        } else {
            full = true;
        }
    }

    /** {@code carried}: the container on the cursor, empty if it holds none; {@code freeHand}: the cursor holds nothing at all. */
    void frame(StationView view, float dt, boolean overDish, ItemStack carried, boolean freeHand) {
        advance(view, dt);
        boolean carries = !carried.isEmpty();
        // Ours is drawn in place of the one the library draws at the cursor.
        view.setCarriedHidden(overDish && carries);
        ItemStack container = carries ? carried : freeHand ? offered : ItemStack.EMPTY;
        Vector3f cursor = overDish && away <= 0 && !container.isEmpty() ? view.cursorOn(foodTop(view) + HOVER).orElse(null) : null;
        if (cursor == null) {
            hide(view);
            return;
        }
        if (visible) {
            at.lerp(cursor, Math.clamp(dt * FOLLOW, 0, 1));
        } else {
            at.set(cursor);
        }
        draw(view, container.getItem(), carries ? SOLID : OFFERED);
    }

    private void advance(StationView view, float dt) {
        away = Math.max(0, away - dt);
        if (dip == NO_DIP) {
            return;
        }
        dip += dt;
        if (!touched && dip >= DIP_SECONDS / 2) {
            touched = true;
            view.playSound(DiegesisSounds.PUT_DOWN, "dish", 0.4F, 1.2F);
        }
        if (full && touched) {
            full = false;
            dip = NO_DIP;
            away = AWAY_SECONDS;
        } else if (dip >= DIP_SECONDS) {
            dip = NO_DIP;
        }
    }

    private void draw(StationView view, Item item, int tint) {
        float down = dip == NO_DIP ? 0 : Mth.sin(Mth.PI * Math.clamp(dip / DIP_SECONDS, 0, 1));
        view.node(NODE).ifPresent(node -> {
            if (item != drawn || tint != drawnTint) {
                node.setVisual(Visual.ofItem(item).withAnchor(PortionRow.ITEM_MIDDLE).withTint(tint));
                drawn = item;
                drawnTint = tint;
            }
            node.moveTo(at.x - MIDDLE, at.y - down * DIP_DEPTH, at.z - MIDDLE, 0);
            node.rotateTo(-down * TIP_DEGREES, 0, 0, 0);
            node.setVisible(true);
        });
        visible = true;
    }

    private void hide(StationView view) {
        visible = false;
        view.node(NODE).ifPresent(node -> node.setVisible(false));
    }

    /** The top of the dish as it stands now, scene pixels. */
    private static float foodTop(StationView view) {
        VoxelShape shape = view.level().getBlockState(view.pos()).getShape(view.level(), view.pos());
        return shape.isEmpty() ? 0 : (float) shape.max(Direction.Axis.Y) * PIXELS;
    }
}
