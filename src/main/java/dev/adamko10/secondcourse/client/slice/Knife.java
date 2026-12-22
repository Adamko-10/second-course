package dev.adamko10.secondcourse.client.slice;

import com.pockyl.diegesis.api.client.StationView;
import com.pockyl.diegesis.api.scene.Visual;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector3f;

/** The player's knife over the pastry: where it is, how it is turned, and how deep it is in. */
final class Knife {
    /** How fast the knife goes along a mark by itself, pixels a second. */
    static final float OWN_SPEED = 26;

    /** The knife catches up with the mouse this fast: the higher, the closer it follows. */
    private static final float FOLLOW = 24;
    private static final float HOVER = 2.5F;
    /** Nearer than this to a mark the knife stands right over it. */
    private static final float SNAP = 2.5F;
    /** The edge goes this deep at once, and at most so deep that the back of the blade and the handle are still seen. */
    private static final float FIRST_BITE = 0.8F;
    private static final float DEEPEST = 1.2F;
    /** Never lower than this over the table. */
    private static final float OVER_TABLE = 0.4F;
    /** The knife cuts from this depth on. */
    private static final float IN = 0.3F;
    /** From the icon's middle, which the scene moves, down to the edge and along to the middle of the blade. */
    private static final float TO_EDGE = 1.6F;
    private static final float TO_BLADE = 1.8F;
    private static final Vector3f ITEM_MIDDLE = new Vector3f(8, 8, 8);

    private final Vector3f position = new Vector3f();
    private float angle;
    private boolean visible;
    private boolean in;
    private Item item;

    /** The middle of the blade's edge, scene pixels. */
    Vector3f position() {
        return new Vector3f(position);
    }

    boolean isIn() {
        return in;
    }

    void show(StationView view, ItemStack stack) {
        view.setHandItem(stack);
        if (!visible || stack.getItem() != item) {
            item = stack.getItem();
            view.node("knife").ifPresent(node -> {
                node.setVisual(Visual.ofItem(item).withAnchor(ITEM_MIDDLE));
                node.setVisible(true);
            });
        }
    }

    void hide(StationView view) {
        if (visible) {
            view.node("knife").ifPresent(node -> node.setVisible(false));
            if (view.isFocused()) {
                view.setHandItem(ItemStack.EMPTY);
            }
        }
        visible = false;
        in = false;
    }

    /** The scene was built anew: what was shown before is gone from it. */
    void forget() {
        visible = false;
        in = false;
        item = null;
    }

    /** Over the pastry, with nothing pressed: at the mouse, or right over a mark close to it. {@code mark} may be null. */
    void hover(StationView view, CutPlan plan, CutPlan.Mark mark, Vector3f cursor, float seconds) {
        Vector3f to = new Vector3f(cursor);
        if (mark != null && mark.distance(cursor) < SNAP) {
            to.set(mark.at(mark.along(cursor)));
        }
        to.y = plan.top() + HOVER;
        in = false;
        move(view, to, mark == null ? 0 : mark.angle(), seconds);
    }

    /**
     * In the pastry, towards {@code along} of {@code mark}; the further the cut has come ({@code share}), the deeper.
     *
     * @return how far the knife moved along the mark, pixels
     */
    float cut(StationView view, CutPlan plan, CutPlan.Mark mark, float along, float share, float seconds) {
        float before = mark.along(position);
        float bottom = Math.max(plan.top() - DEEPEST, plan.middle().y + OVER_TABLE);
        Vector3f to = mark.at(along);
        to.y = Mth.lerp(share, plan.top() - FIRST_BITE, bottom);
        boolean wasIn = in;
        move(view, to, mark.angle(), seconds);
        in = position.y < plan.top() - IN && mark.distance(position) < 1;
        return in && wasIn ? Math.abs(mark.along(position) - before) : 0;
    }

    private void move(StationView view, Vector3f to, float toAngle, float seconds) {
        if (visible) {
            float share = 1 - (float) Math.exp(-FOLLOW * seconds);
            position.lerp(to, share);
            angle += Mth.wrapDegrees((toAngle - angle) * Mth.RAD_TO_DEG) * Mth.DEG_TO_RAD * share;
        } else {
            // It appears where it belongs instead of flying in from where it was last seen.
            position.set(to);
            angle = toAngle;
            visible = true;
        }
        view.node("knife_turn").ifPresent(node -> {
            node.moveTo(position.x - Mth.cos(angle) * TO_BLADE, position.y + TO_EDGE, position.z - Mth.sin(angle) * TO_BLADE, 0);
            node.rotateTo(0, -angle * Mth.RAD_TO_DEG, 0, 0);
        });
    }
}
