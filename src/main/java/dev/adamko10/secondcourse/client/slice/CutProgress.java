package dev.adamko10.secondcourse.client.slice;

import java.util.Arrays;
import java.util.List;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/** How much of each mark the knife has gone over. The knife may saw back and forth, stop, and go on later. */
final class CutProgress {
    /** This share of a mark is enough: nobody has to hit its very ends. */
    private static final float ENOUGH = 0.86F;
    /** A knife that comes down this near to the cut goes on with it, pixels. */
    private static final float NEXT_TO = 1;

    private final List<CutPlan.Mark> marks;
    private final float[] from;
    private final float[] to;
    private final boolean[] done;

    CutProgress(List<CutPlan.Mark> marks) {
        this.marks = marks;
        from = new float[marks.size()];
        to = new float[marks.size()];
        done = new boolean[marks.size()];
        Arrays.fill(from, Float.NaN);
    }

    /** The knife comes down at {@code along} of mark {@code index}. Away from the cut so far a new one starts: it never jumps the gap. */
    void comeDown(int index, float along) {
        if (!done[index] && !Float.isNaN(from[index]) && (along < from[index] - NEXT_TO || along > to[index] + NEXT_TO)) {
            from[index] = Float.NaN;
        }
    }

    /** The knife stands at {@code along} of mark {@code index}; true when that finished the mark. */
    boolean reach(int index, float along) {
        if (done[index]) {
            return false;
        }
        boolean fresh = Float.isNaN(from[index]);
        from[index] = fresh ? along : Math.min(from[index], along);
        to[index] = fresh ? along : Math.max(to[index], along);
        if (share(index) < ENOUGH) {
            return false;
        }
        finish(index);
        return true;
    }

    void finish(int index) {
        from[index] = 0;
        to[index] = marks.get(index).length();
        done[index] = true;
    }

    float share(int index) {
        return Float.isNaN(from[index]) ? 0 : Mth.clamp((to[index] - from[index]) / marks.get(index).length(), 0, 1);
    }

    boolean isDone(int index) {
        return done[index];
    }

    /** Start and end of the cut made in mark {@code index}; the start is not a number while there is none. */
    float from(int index) {
        return from[index];
    }

    float to(int index) {
        return to[index];
    }

    /** The unfinished mark nearest to {@code point}, or -1 when all are cut. */
    int nearest(Vector3f point) {
        int best = -1;
        for (int i = 0; i < done.length; i++) {
            if (!done[i] && (best < 0 || marks.get(i).distance(point) < marks.get(best).distance(point))) {
                best = i;
            }
        }
        return best;
    }
}
