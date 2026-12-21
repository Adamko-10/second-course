package dev.adamko10.secondcourse.client.feast;

import com.pockyl.diegesis.api.client.NodeView;
import com.pockyl.diegesis.api.client.StationView;
import com.pockyl.diegesis.api.scene.Visual;
import dev.adamko10.secondcourse.feast.Feast;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/** The portions of a dish as a row of small pictures in front of it: those left in full colour, those taken as faint shadows. */
final class PortionRow {
    /** Item pictures stand and turn about their middle. */
    static final Vector3fc ITEM_MIDDLE = new Vector3f(8, 8, 8);
    /** As many places as the scene has; a dish with more shows only its number. */
    private static final int PLACES = 10;
    /** Pixels between two portions. */
    private static final float STEP = 3.4F;
    private static final int LEFT = 0xFFFFFFFF;
    private static final int TAKEN = 0x48202020;

    void show(StationView view, Feast feast) {
        int most = feast == null || feast.most() > PLACES ? 0 : feast.most();
        for (int place = 0; place < PLACES; place++) {
            NodeView node = view.node("portion_" + place).orElse(null);
            if (node == null) {
                continue;
            }
            ItemStack portion = place < most ? feast.portionAt(place + 1) : ItemStack.EMPTY;
            node.setVisible(!portion.isEmpty());
            if (portion.isEmpty()) {
                continue;
            }
            // +x is the screen's left, so the row is filled from there and gets shorter from the right.
            node.moveTo(((most - 1) / 2F - place) * STEP, 0, 0, 0);
            int tint = place < feast.servings() ? LEFT : TAKEN;
            node.setVisual(Visual.ofItem(portion.getItem()).withAnchor(ITEM_MIDDLE).withTint(tint));
            node.setOnTop(true);
        }
    }
}
