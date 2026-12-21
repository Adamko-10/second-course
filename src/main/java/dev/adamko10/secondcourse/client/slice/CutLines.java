package dev.adamko10.secondcourse.client.slice;

import com.pockyl.diegesis.api.client.MeshShape;
import net.minecraft.resources.ResourceLocation;
import org.joml.Vector3f;

/** The dashed line where the knife should go, and the dark groove where it has been, as flat strips on the pastry. */
final class CutLines {
    static final ResourceLocation GUIDE_TEXTURE = ResourceLocation.withDefaultNamespace("block/white_concrete");
    static final ResourceLocation GROOVE_TEXTURE = ResourceLocation.withDefaultNamespace("block/brown_concrete");

    private static final float DASH = 0.7F;
    private static final float GAP = 0.5F;
    private static final float GUIDE_WIDTH = 0.3F;
    /** The dark edge round every dash, so that it is seen on a white cake as well as on a dark pie. */
    private static final float EDGE = 0.14F;
    private static final float GROOVE_WIDTH = 0.4F;
    /** How far the strips float over the surface, so that the two never flicker with it or with each other. */
    private static final float EDGE_LIFT = 0.04F;
    private static final float GUIDE_LIFT = 0.07F;
    private static final float GROOVE_LIFT = 0.1F;
    private static final Vector3f UP = new Vector3f(0, 1, 0);

    private CutLines() {
    }

    /** Dashes over every mark that is not cut yet; null when there is nothing to show. */
    static MeshShape guide(CutPlan plan, CutProgress progress) {
        return dashes(plan, progress, 0, GUIDE_LIFT);
    }

    /** The dark edge under the dashes of {@link #guide}. */
    static MeshShape guideEdge(CutPlan plan, CutProgress progress) {
        return dashes(plan, progress, EDGE, EDGE_LIFT);
    }

    private static MeshShape dashes(CutPlan plan, CutProgress progress, float wider, float lift) {
        MeshShape.Builder builder = MeshShape.builder();
        boolean any = false;
        for (int i = 0; i < plan.marks().size(); i++) {
            CutPlan.Mark mark = plan.marks().get(i);
            if (progress.isDone(i)) {
                continue;
            }
            any = true;
            for (float along = 0; along < mark.length(); along += DASH + GAP) {
                flat(builder, mark, along - wider, Math.min(mark.length(), along + DASH) + wider, GUIDE_WIDTH + 2 * wider, lift);
            }
        }
        return any ? builder.build() : null;
    }

    /** The cut so far, running down the outside where it reaches the rim; null while there is none. */
    static MeshShape groove(CutPlan plan, CutProgress progress) {
        MeshShape.Builder builder = MeshShape.builder();
        boolean any = false;
        for (int i = 0; i < plan.marks().size(); i++) {
            CutPlan.Mark mark = plan.marks().get(i);
            float from = progress.from(i);
            float to = progress.to(i);
            if (Float.isNaN(from) || to <= from) {
                continue;
            }
            any = true;
            flat(builder, mark, from, to, GROOVE_WIDTH, GROOVE_LIFT);
            float depth = (plan.top() - plan.middle().y) * progress.share(i);
            Vector3f way = mark.at(1).sub(mark.from());
            if (mark.fromRim() && from < DASH) {
                upright(builder, mark.from(), new Vector3f(way).negate(), depth);
            }
            if (mark.toRim() && to > mark.length() - DASH) {
                upright(builder, mark.to(), way, depth);
            }
        }
        return any ? builder.build() : null;
    }

    private static void flat(MeshShape.Builder builder, CutPlan.Mark mark, float from, float to, float width, float lift) {
        Vector3f side = mark.at(1).sub(mark.from()).cross(UP).mul(width / 2);
        Vector3f a = mark.at(from).add(0, lift, 0);
        Vector3f b = mark.at(to).add(0, lift, 0);
        face(builder, UP, new Vector3f(a).sub(side), new Vector3f(a).add(side), new Vector3f(b).add(side), new Vector3f(b).sub(side));
    }

    private static void upright(MeshShape.Builder builder, Vector3f top, Vector3f normal, float depth) {
        Vector3f side = new Vector3f(normal).cross(UP).mul(GROOVE_WIDTH / 2);
        Vector3f a = new Vector3f(normal).mul(GROOVE_LIFT).add(top);
        Vector3f b = new Vector3f(a).sub(0, depth, 0);
        face(builder, normal, new Vector3f(a).sub(side), new Vector3f(b).sub(side), new Vector3f(b).add(side), new Vector3f(a).add(side));
    }

    /** One four-cornered face; its corners are put into the order that shows it from the side {@code normal} points to. */
    private static void face(MeshShape.Builder builder, Vector3f normal, Vector3f a, Vector3f b, Vector3f c, Vector3f d) {
        boolean turned = new Vector3f(b).sub(a).cross(new Vector3f(c).sub(a)).dot(normal) < 0;
        corner(builder, a, normal, 0, 0);
        corner(builder, turned ? d : b, normal, 0, 1);
        corner(builder, c, normal, 1, 1);
        corner(builder, turned ? b : d, normal, 1, 0);
    }

    private static void corner(MeshShape.Builder builder, Vector3f at, Vector3f normal, float u, float v) {
        builder.corner(at.x, at.y, at.z, u, v, normal.x, normal.y, normal.z);
    }
}
