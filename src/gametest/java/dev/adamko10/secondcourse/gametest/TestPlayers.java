package dev.adamko10.secondcourse.gametest;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;

/** Players for tests: each has its own id, so tests that run at the same time don't share an inventory. */
public final class TestPlayers {
    private TestPlayers() {
    }

    /** A survival player standing one block north of {@code block} (a position relative to the test) and looking at it. */
    public static FakePlayer at(GameTestHelper helper, BlockPos block) {
        return place(new FakePlayer(helper.getLevel(), profile()), helper, block);
    }

    /** The same, but taken for a person. The others count as the hand of a machine, which matters at the vanilla cake. */
    public static FakePlayer person(GameTestHelper helper, BlockPos block) {
        return place(new Person(helper.getLevel()), helper, block);
    }

    private static GameProfile profile() {
        return new GameProfile(UUID.randomUUID(), "SecondCourseTest");
    }

    private static FakePlayer place(FakePlayer player, GameTestHelper helper, BlockPos block) {
        player.setGameMode(GameType.SURVIVAL);
        Vec3 feet = Vec3.atBottomCenterOf(helper.absolutePos(block).north());
        player.moveTo(feet.x, feet.y, feet.z, 0, 0);
        return player;
    }

    private static final class Person extends FakePlayer {
        /** Still false while the game sets the player up, so that it gets no advancements file as a real one would. */
        private final boolean ready;

        private Person(ServerLevel level) {
            super(level, profile());
            ready = true;
        }

        @Override
        public boolean isFakePlayer() {
            return !ready;
        }
    }
}
