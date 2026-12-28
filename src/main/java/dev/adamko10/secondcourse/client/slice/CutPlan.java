package dev.adamko10.secondcourse.client.slice;

import com.pockyl.diegesis.api.client.StationView;
import dev.adamko10.secondcourse.slice.Pastry;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Where the next slice of a pie or cake lies and where the knife must go to free it, in scene pixels. All of it is read from the
 * block's own shapes: what the shape loses with the next bite is the slice, and every side it shares with the rest is a cut.
 *
 * @param marks   the cuts; none for the last slice, which is free on all sides
 * @param top     the height of the slice's top
 * @param middle  the middle of the slice at its bottom
 * @param outward the way it slides out, level and one pixel long
 * @param single  the block state that shows one slice alone (the last one)
 * @param pose    puts the model of {@code single} where this slice lies, seen from {@code middle}
 */
record CutPlan(Pastry pastry, List<Mark> marks, float top, Vector3f middle, Vector3f outward, BlockState single, Matrix4f pose) {
    /** How far beside an edge the shape is asked, blocks. */
    private static final double PROBE = 1 / 32.0;
    private static final double SAME = 0.01;
    private static final int QUARTERS = 4;

    /** One cut on the top of the pastry; the rim flags tell which ends lie at the outside. */
    record Mark(Vector3f from, Vector3f to, boolean fromRim, boolean toRim) {
        float length() {
            return from.distance(to);
        }

        Vector3f at(float along) {
            return new Vector3f(to).sub(from).normalize().mul(along).add(from);
        }

        /** How far along the mark the point nearest to {@code point} is, seen from above. */
        float along(Vector3f point) {
            Vector3f way = new Vector3f(to).sub(from).normalize();
            return Mth.clamp((point.x - from.x) * way.x + (point.z - from.z) * way.z, 0, length());
        }

        float distance(Vector3f point) {
            Vector3f nearest = at(along(point));
            return Mth.sqrt(Mth.square(point.x - nearest.x) + Mth.square(point.z - nearest.z));
        }

        /** The knife's angle along the mark, its point to the cook's left or away from the cook. */
        float angle() {
            float x = to.x - from.x;
            float z = to.z - from.z;
            boolean across = Math.abs(x) >= Math.abs(z);
            float sign = (across ? x : z) < 0 ? -1 : 1;
            return (float) Mth.atan2(z * sign, x * sign);
        }
    }

    static CutPlan of(StationView view, Pastry pastry) {
        return of(view.level(), view.pos(), new SceneFrame(view.pos(), view::toWorld), pastry);
    }

    static CutPlan of(Level level, BlockPos pos, SceneFrame frame, Pastry pastry) {
        VoxelShape before = shape(level, pos, pastry);
        VoxelShape after = pastry.isLastSlice() ? Shapes.empty() : pastry.isWheel()
                ? Shapes.join(before, quarter(pastry, before, pastry.gone() % QUARTERS), BooleanOp.ONLY_FIRST)
                : shape(level, pos, pastry.with(pastry.gone() + 1));
        VoxelShape lost = Shapes.join(before, after, BooleanOp.ONLY_FIRST);
        AABB slice = lost.isEmpty() ? new AABB(0, 0, 0, 1, 1, 1) : lost.bounds();

        List<Mark> marks = new ArrayList<>();
        Vec3 outward = Vec3.ZERO;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            Vec3 normal = Vec3.atLowerCornerOf(side.getNormal());
            if (!contains(after, sideMiddle(slice, normal).add(normal.scale(PROBE)))) {
                continue;
            }
            outward = outward.subtract(normal);
            marks.add(mark(frame, before, slice, side));
        }
        Vector3f away = outward.lengthSqr() < SAME ? new Vector3f(0, 0, -1) : frame.directionToScene(outward.x, 0, outward.z);
        Vector3f middle = frame.toScene(slice.getCenter().x, slice.minY, slice.getCenter().z);
        Pastry last = pastry.with(pastry.total() - 1);
        Matrix4f pose = new Matrix4f().translation(-middle.x, -middle.y, -middle.z).mul(frame.matrix())
                .mul(moveOnto(shape(level, pos, last), slice));
        float top = frame.toScene(0, slice.maxY, 0).y;
        return new CutPlan(pastry, List.copyOf(marks), top, middle, away, last.state(), pose);
    }

    /** What is left of the pastry. Some pies of other mods keep the outline of a whole one; what they show then tells their quarters. */
    static VoxelShape shape(Level level, BlockPos pos, Pastry pastry) {
        VoxelShape own = pastry.state().getShape(level, pos);
        if (pastry.gone() == 0 || pastry.total() != QUARTERS || pastry.isWheel()
                || Shapes.joinIsNotEmpty(own, pastry.with(0).state().getShape(level, pos), BooleanOp.NOT_SAME)) {
            return own;
        }
        VoxelShape left = Shapes.empty();
        for (int quarter = pastry.gone(); quarter < QUARTERS; quarter++) {
            left = Shapes.or(left, quarter(pastry, own, quarter));
        }
        return left;
    }

    /** The quarter that is cut as number {@code index}: clockwise, beginning left of the way the pastry faces. */
    private static VoxelShape quarter(Pastry pastry, VoxelShape whole, int index) {
        Direction facing = pastry.state().getOptionalValue(BlockStateProperties.HORIZONTAL_FACING).orElse(Direction.NORTH);
        int corner = (facing.get2DDataValue() + 2 + index) % QUARTERS;
        AABB box = whole.bounds();
        Vec3 middle = box.getCenter();
        boolean east = corner == 1 || corner == 2;
        boolean south = corner >= 2;
        return Shapes.create(new AABB(east ? middle.x : box.minX, box.minY, south ? middle.z : box.minZ,
                east ? box.maxX : middle.x, box.maxY, south ? box.maxZ : middle.z));
    }

    private static Mark mark(SceneFrame frame, VoxelShape before, AABB slice, Direction side) {
        Vec3 normal = Vec3.atLowerCornerOf(side.getNormal());
        Vec3 along = Vec3.atLowerCornerOf(side.getClockWise().getNormal());
        double half = side.getAxis() == Direction.Axis.X ? slice.getZsize() / 2 : slice.getXsize() / 2;
        Vec3 middle = sideMiddle(slice, normal);
        Vec3 from = middle.subtract(along.scale(half));
        Vec3 to = middle.add(along.scale(half));
        return new Mark(frame.toScene(from.x, slice.maxY, from.z), frame.toScene(to.x, slice.maxY, to.z),
                isRim(before, from.subtract(along.scale(PROBE)), normal), isRim(before, to.add(along.scale(PROBE)), normal));
    }

    /** Whether nothing of the pastry is on either side of the cut at {@code point}. */
    private static boolean isRim(VoxelShape before, Vec3 point, Vec3 normal) {
        return !contains(before, point.add(normal.scale(PROBE))) && !contains(before, point.subtract(normal.scale(PROBE)));
    }

    private static Vec3 sideMiddle(AABB box, Vec3 normal) {
        return box.getCenter().add(normal.x * box.getXsize() / 2, 0, normal.z * box.getZsize() / 2);
    }

    private static boolean contains(VoxelShape shape, Vec3 point) {
        return shape.toAabbs().stream().anyMatch(box -> box.contains(point));
    }

    /**
     * Brings the last slice's model to where {@code slice} lies: a quarter of a pie by turning it round the middle, a strip of a
     * cake by moving it along.
     */
    private static Matrix4f moveOnto(VoxelShape single, AABB slice) {
        if (single.isEmpty()) {
            return new Matrix4f();
        }
        AABB box = single.bounds();
        for (int quarter = 0; quarter < QUARTERS; quarter++) {
            Matrix4f turn = new Matrix4f().translate(0.5F, 0, 0.5F).rotateY(quarter * Mth.HALF_PI).translate(-0.5F, 0, -0.5F);
            Vector3f a = turn.transformPosition(new Vector3f((float) box.minX, 0, (float) box.minZ));
            Vector3f b = turn.transformPosition(new Vector3f((float) box.maxX, 0, (float) box.maxZ));
            AABB turned = new AABB(a.x, box.minY, a.z, b.x, box.maxY, b.z);
            if (turned.getCenter().closerThan(slice.getCenter(), SAME) && Math.abs(turned.getXsize() - slice.getXsize()) < SAME) {
                return turn;
            }
        }
        return new Matrix4f().translation((float) (slice.minX - box.minX), (float) (slice.minY - box.minY), (float) (slice.minZ - box.minZ));
    }
}
