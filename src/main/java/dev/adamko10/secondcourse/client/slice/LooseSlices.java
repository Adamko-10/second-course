package dev.adamko10.secondcourse.client.slice;

import com.mojang.blaze3d.vertex.PoseStack;
import com.pockyl.diegesis.api.client.NodeView;
import com.pockyl.diegesis.api.client.SceneBuffers;
import com.pockyl.diegesis.api.client.StationView;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.RandomSource;
import org.joml.Vector3f;

/** Slices that have just been cut: each slides out of the dish and is gone; Diegesis shows the item flying to the inventory. */
final class LooseSlices {
    private static final int NODES = 4;
    private static final float SLIDE = 4;
    private static final float SLIDE_SECONDS = 0.3F;
    private static final float REST_SECONDS = 0.12F;
    private static final float LIFT = 5;
    private static final float LIFT_SECONDS = 0.25F;

    /** Every block gives its model parts by chance; the same seed gives the same ones in each frame. */
    private static final long SEED = 42;
    private static final int[] NO_TINTS = {};

    private final List<Loose> loose = new ArrayList<>();
    private int next;

    private static final class Loose {
        final NodeView node;
        final Vector3f rest;
        float age;
        boolean lifted;

        Loose(NodeView node, Vector3f rest) {
            this.node = node;
            this.rest = rest;
        }
    }

    void add(StationView view, CutPlan plan) {
        NodeView node = view.node("slice_" + next).orElse(null);
        next = (next + 1) % NODES;
        if (node == null) {
            return;
        }
        loose.removeIf(other -> other.node == node);
        node.setPainter((pose, buffers, light) -> paint(plan, pose, buffers, light));
        Vector3f start = plan.middle();
        Vector3f rest = new Vector3f(plan.outward()).mul(SLIDE).add(start);
        node.scaleTo(1, 0);
        node.moveTo(start.x, start.y, start.z, 0);
        node.setVisible(true);
        node.moveTo(rest.x, rest.y, rest.z, SLIDE_SECONDS);
        loose.add(new Loose(node, rest));
    }

    void frame(float seconds) {
        for (Loose slice : loose) {
            slice.age += seconds;
            if (!slice.lifted && slice.age > SLIDE_SECONDS + REST_SECONDS) {
                slice.lifted = true;
                slice.node.moveTo(slice.rest.x, slice.rest.y + LIFT, slice.rest.z, LIFT_SECONDS);
                slice.node.scaleTo(0, LIFT_SECONDS);
            }
        }
        loose.removeIf(slice -> {
            boolean over = slice.age > SLIDE_SECONDS + REST_SECONDS + LIFT_SECONDS;
            if (over) {
                slice.node.setVisible(false);
            }
            return over;
        });
    }

    private static void paint(CutPlan plan, PoseStack pose, SceneBuffers buffers, int light) {
        pose.pushPose();
        pose.mulPose(plan.pose());
        List<BlockStateModelPart> parts = new ArrayList<>();
        Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(plan.single()).collectParts(RandomSource.create(SEED), parts);
        buffers.submits().submitBlockModel(pose, Sheets.cutoutBlockItemSheet(), parts, NO_TINTS, light, OverlayTexture.NO_OVERLAY, 0);
        pose.popPose();
    }
}
