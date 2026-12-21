package dev.adamko10.secondcourse.client.slice;

import dev.adamko10.secondcourse.SecondCourse;
import dev.adamko10.secondcourse.slice.Pastry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.joml.Vector3f;
import vectorwing.farmersdelight.common.block.PieBlock;

/** Where the knife has to go, worked out for every pie, every way it can lie, and every side a cook can stand on. */
@GameTestHolder(SecondCourse.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CutPlanTests {
    private static final String PLATFORM = "platform";
    private static final BlockPos TABLE = new BlockPos(4, 1, 4);
    private static final int[] PIE_CUTS = {2, 1, 1, 0};
    private static final float NEAR = 0.05F;
    private static final int SIDES = 4;

    private CutPlanTests() {
    }

    @GameTest(template = PLATFORM)
    public static void piesAreCutInQuarters(GameTestHelper helper) {
        for (PieBlock pie : BuiltInRegistries.BLOCK.stream().filter(PieBlock.class::isInstance).map(PieBlock.class::cast).toList()) {
            for (Direction facing : Direction.Plane.HORIZONTAL) {
                for (int gone = 0; gone < pie.getMaxBites(); gone++) {
                    for (int side = 0; side < SIDES; side++) {
                        CutPlan plan = plan(helper, pie.defaultBlockState().setValue(PieBlock.FACING, facing), gone, side);
                        helper.assertTrue(plan.marks().size() == PIE_CUTS[gone], pie + " needs " + plan.marks().size() + " cuts for slice " + gone);
                        for (CutPlan.Mark mark : plan.marks()) {
                            helper.assertTrue(Mth.equal(mark.length(), 6), "A pie's cut goes from the middle to the rim, not " + mark);
                            // One end at the rim, one in the middle; with half the pie gone the middle is an outside too.
                            boolean halfGone = gone == pie.getMaxBites() / 2;
                            helper.assertTrue(halfGone ? mark.fromRim() && mark.toRim() : mark.fromRim() != mark.toRim(), "Wrong rim: " + mark);
                        }
                        check(helper, plan);
                    }
                }
            }
        }
        helper.succeed();
    }

    @GameTest(template = PLATFORM)
    public static void cakesAreCutInStrips(GameTestHelper helper) {
        int total = Pastry.of(Blocks.CAKE.defaultBlockState()).orElseThrow().total();
        for (int gone = 0; gone < total; gone++) {
            for (int side = 0; side < SIDES; side++) {
                CutPlan plan = plan(helper, Blocks.CAKE.defaultBlockState(), gone, side);
                helper.assertTrue(plan.marks().size() == (gone < total - 1 ? 1 : 0), "Wrong number of cuts for slice " + gone);
                for (CutPlan.Mark mark : plan.marks()) {
                    helper.assertTrue(Math.abs(mark.length() - 14) < NEAR && mark.fromRim() && mark.toRim(), "Not across the cake: " + mark);
                }
                check(helper, plan);
            }
        }
        helper.succeed();
    }

    /** A knife put down at the other end cuts from there; it does not cut what lies between. */
    @GameTest(template = PLATFORM)
    public static void theKnifeDoesNotJump(GameTestHelper helper) {
        CutPlan plan = plan(helper, Blocks.CAKE.defaultBlockState(), 0, 0);
        CutProgress progress = new CutProgress(plan.marks());
        progress.comeDown(0, 0);
        progress.reach(0, 0);
        progress.reach(0, 3);
        progress.comeDown(0, 14);
        helper.assertFalse(progress.reach(0, 14), "Cut by touching both ends");
        progress.comeDown(0, 13.5F);
        helper.assertTrue(progress.reach(0, 1), "Not cut by the whole way");
        helper.succeed();
    }

    private static CutPlan plan(GameTestHelper helper, BlockState state, int gone, int side) {
        BlockPos pos = helper.absolutePos(TABLE);
        float turn = side * Mth.HALF_PI;
        SceneFrame frame = new SceneFrame(pos, (x, y, z) -> {
            Vector3f turned = new Vector3f(x - 8, y, z - 8).div(16).rotateY(turn);
            return Vec3.atBottomCenterOf(pos).add(turned.x, turned.y, turned.z);
        });
        return CutPlan.of(helper.getLevel(), pos, frame, Pastry.of(state).orElseThrow().with(gone));
    }

    /** The loose slice is drawn exactly where the slice is, and it slides away from the rest. */
    private static void check(GameTestHelper helper, CutPlan plan) {
        AABB single = plan.single().getShape(helper.getLevel(), helper.absolutePos(TABLE)).bounds();
        Vector3f drawn = plan.pose().transformPosition(single.getCenter().toVector3f());
        helper.assertTrue(Math.abs(drawn.x) < NEAR && Math.abs(drawn.z) < NEAR, "The slice is drawn beside its place: " + drawn);
        helper.assertTrue(Math.abs(plan.top() - plan.middle().y - single.getYsize() * 16) < NEAR, "Wrong height " + plan.top());
        for (CutPlan.Mark mark : plan.marks()) {
            Vector3f toSlice = new Vector3f(plan.middle()).sub(mark.at(mark.length() / 2));
            helper.assertTrue(toSlice.dot(plan.outward()) > 0, "The slice slides into the rest");
            helper.assertTrue(Math.abs(mark.from().y - plan.top()) < NEAR, "The line is not on top");
        }
    }
}
