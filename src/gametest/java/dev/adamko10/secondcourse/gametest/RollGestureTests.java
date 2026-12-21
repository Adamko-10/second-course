package dev.adamko10.secondcourse.gametest;

import dev.adamko10.secondcourse.SecondCourse;
import dev.adamko10.secondcourse.client.mat.RollGesture;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Which ways of the hand count as rolls. The gesture is plain arithmetic, so the server can test it. */
@GameTestHolder(SecondCourse.MOD_ID)
@PrefixGameTestTemplate(false)
public final class RollGestureTests {
    private static final float STEP = 0.25F;

    private RollGestureTests() {
    }

    /** Moves in small steps, as a mouse does, through all {@code points}, and counts the rolls. */
    private static int rolls(float... points) {
        RollGesture gesture = new RollGesture();
        float at = points[0];
        gesture.begin(at);
        int rolls = 0;
        for (float point : points) {
            while (Math.abs(point - at) > STEP) {
                at += Math.copySign(STEP, point - at);
                rolls += gesture.moveTo(at) ? 1 : 0;
            }
        }
        return rolls;
    }

    private static void check(GameTestHelper helper, int is, int wanted, String what) {
        helper.assertTrue(is == wanted, what + ": wanted " + wanted + " rolls, got " + is);
    }

    @GameTest(template = FoundationTests.PLATFORM)
    public static void onlyRealStrokesRoll(GameTestHelper helper) {
        check(helper, rolls(2, 14), 1, "one long stroke away");
        check(helper, rolls(14, 2), 1, "one long stroke back");
        check(helper, rolls(2, 14, 2, 14), 3, "there, back and there again");
        check(helper, rolls(8, 10, 8, 10, 8, 10, 8, 10), 0, "wiggling in the middle");
        check(helper, rolls(2, 5, 4.6F, 9), 1, "a stroke with a shaking hand");
        check(helper, rolls(8), 0, "a press without moving");
        helper.succeed();
    }
}
