package dev.adamko10.secondcourse.client.mat;

/** Turns the way of the cursor over the mat into rolls: one for each real stroke, up or down. Lengths are scene pixels. */
public final class RollGesture {
    /** Nearly half the mat: a stroke that rolls the dough and not only touches it. */
    public static final float STROKE = 5.5F;
    /** A hand shakes: going back less than this is still the same stroke. */
    private static final float SHAKE = 0.6F;

    private float start;
    private float farthest;
    private boolean counted;
    private float travelled;
    private float last;

    public void begin(float z) {
        start = z;
        farthest = z;
        last = z;
        travelled = 0;
        counted = false;
    }

    /** The cursor is at {@code z} now. True once for each stroke, as soon as it is long enough. */
    public boolean moveTo(float z) {
        travelled += Math.abs(z - last);
        last = z;
        boolean away = farthest >= start;
        if (away ? z >= farthest : z <= farthest) {
            farthest = z;
        } else if (Math.abs(z - farthest) > SHAKE) {
            // Turned round: the next stroke starts where this one ended.
            start = farthest;
            farthest = z;
            counted = false;
        }
        if (counted || Math.abs(farthest - start) < STROKE) {
            return false;
        }
        counted = true;
        return true;
    }

    /** The whole way since {@link #begin}, there and back. */
    public float travelled() {
        return travelled;
    }
}
