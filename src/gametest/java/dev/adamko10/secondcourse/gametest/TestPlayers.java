package dev.adamko10.secondcourse.gametest;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;

/** Players for tests: each has its own id, so tests that run at the same time don't share an inventory. */
public final class TestPlayers {
    private TestPlayers() {
    }

    /** A survival player standing one block north of {@code block} (a position relative to the test) and looking at it. */
    public static FakePlayer at(GameTestHelper helper, BlockPos block) {
        FakePlayer player = new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), "SecondCourseTest"));
        player.setGameMode(GameType.SURVIVAL);
        Vec3 feet = Vec3.atBottomCenterOf(helper.absolutePos(block).north());
        player.moveTo(feet.x, feet.y, feet.z, 0, 0);
        return player;
    }
}
