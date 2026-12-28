package dev.adamko10.secondcourse.gametest;

import com.mojang.authlib.GameProfile;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/** Players for tests: each has its own id, so tests that run at the same time don't share an inventory. */
public final class TestPlayers {
    /** Those that {@link dev.adamko10.secondcourse.mixin.test.CakeClicksMixin} does not take for machines. */
    public static final Set<UUID> PEOPLE = ConcurrentHashMap.newKeySet();

    private TestPlayers() {
    }

    /** A survival player standing one block north of {@code block} (a position relative to the test) and looking at it. */
    public static FakePlayer at(GameTestHelper helper, BlockPos block) {
        FakePlayer player = FakePlayer.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "SecondCourseTest"));
        player.setGameMode(GameType.SURVIVAL);
        Vec3 feet = Vec3.atBottomCenterOf(helper.absolutePos(block).north());
        player.snapTo(feet.x, feet.y, feet.z, 0, 0);
        return player;
    }

    /** The same, but taken for a person. The others count as the hand of a machine, which matters at the vanilla cake. */
    public static FakePlayer person(GameTestHelper helper, BlockPos block) {
        FakePlayer player = at(helper, block);
        PEOPLE.add(player.getUUID());
        return player;
    }
}
