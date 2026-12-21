package dev.adamko10.secondcourse.client.mat;

import com.pockyl.diegesis.api.client.StationView;
import com.pockyl.diegesis.api.scene.Visual;
import dev.adamko10.secondcourse.SecondCourse;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

/** The rolling pin in the scene: where it is, and that it turns exactly as far as it rolls. Lengths are scene pixels. */
final class RollingPinView {
    /** How far the pin's middle may go, so the barrel stays on the mat. */
    static final float NEAR = 1.6F;
    static final float FAR = 14.4F;
    /** The pin's middle while it presses on the dough. */
    static final float DOWN = 2.9F;
    private static final float LIFTED = 5;
    /** Where it waits, on the edge nearest to the player. */
    private static final float WAITS_Z = 0.2F;
    private static final float WAITS_Y = 2.4F;

    private static final String NODE = "pin";
    private static final float NODE_Z = 8;
    /** The barrel of rolling_pin.obj. */
    private static final float RADIUS = 1.35F;
    /** How quickly the pin follows, per second: higher is stiffer. */
    private static final float FOLLOW = 24;
    private static final float LIFT = 16;

    private static final ResourceLocation MESH = SecondCourse.id("rolling_pin");
    private static final String UBES_DELIGHT = "ubesdelight";
    private static final ResourceLocation WOOD = ResourceLocation.fromNamespaceAndPath(UBES_DELIGHT, "item/rolling_pin_wood_3d");

    private final StationView view;
    private ResourceLocation texture;
    private float y = WAITS_Y;
    private float z = WAITS_Z;
    private float angle;

    RollingPinView(StationView view) {
        this.view = view;
    }

    float z() {
        return z;
    }

    /** Shows the pin the player really has; none for an empty stack. */
    void show(ItemStack pin) {
        view.node(NODE).ifPresent(node -> {
            node.setVisible(!pin.isEmpty());
            ResourceLocation wanted = textureOf(pin);
            if (!pin.isEmpty() && !wanted.equals(texture)) {
                texture = wanted;
                node.setVisual(Visual.ofMesh(MESH, wanted));
            }
        });
    }

    /** Ube's Delight has one sheet for each of its pins, all laid out alike. A pin of another mod is shown as the wooden one. */
    private static ResourceLocation textureOf(ItemStack pin) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(pin.getItem());
        return id.getNamespace().equals(UBES_DELIGHT) ? id.withPath("item/" + id.getPath() + "_3d") : WOOD;
    }

    /** The scene was loaded again: its nodes know nothing of before. */
    void forget() {
        texture = null;
    }

    void waitAtEdge(float seconds) {
        go(WAITS_Z, WAITS_Y, seconds, false);
    }

    void hover(float toZ, float seconds) {
        go(toZ, LIFTED, seconds, false);
    }

    void press(float toZ, float seconds) {
        go(toZ, DOWN, seconds, true);
    }

    private void go(float toZ, float toY, float seconds, boolean rolls) {
        float before = z;
        z += (toZ - z) * share(FOLLOW, seconds);
        y += (toY - y) * share(LIFT, seconds);
        if (rolls) {
            angle = (angle + (z - before) / RADIUS * Mth.RAD_TO_DEG) % 360;
        }
        view.node(NODE).ifPresent(node -> {
            node.moveTo(0, y, z - NODE_Z, 0);
            node.rotateTo(angle, 0, 0, 0);
        });
    }

    /** The share of the way covered in {@code seconds}, the same at every frame rate. */
    private static float share(float perSecond, float seconds) {
        return 1 - (float) Math.exp(-perSecond * seconds);
    }
}
