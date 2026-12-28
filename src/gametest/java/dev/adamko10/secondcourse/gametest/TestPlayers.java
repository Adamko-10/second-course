package dev.adamko10.secondcourse.gametest;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;

/** Players for tests: each has its own id, so tests that run at the same time don't share an inventory. */
public final class TestPlayers {
    private TestPlayers() {
    }

    /** A survival player standing one block north of {@code block} (a position relative to the test) and looking at it. */
    public static FakePlayer at(GameTestHelper helper, BlockPos block) {
        return place(new FakePlayer(helper.getLevel(), profile()), helper, block);
    }

    /** The same, but taken for a person: Forge knows the hand of a machine by its class, which matters at the vanilla cake. */
    public static ServerPlayer person(GameTestHelper helper, BlockPos block) {
        return place(personIn(helper.getLevel()), helper, block);
    }

    private static GameProfile profile() {
        return new GameProfile(UUID.randomUUID(), "SecondCourseTest");
    }

    private static <P extends ServerPlayer> P place(P player, GameTestHelper helper, BlockPos block) {
        player.setGameMode(GameType.SURVIVAL);
        Vec3 feet = Vec3.atBottomCenterOf(helper.absolutePos(block).north());
        player.moveTo(feet.x, feet.y, feet.z, 0, 0);
        return player;
    }

    private static ServerPlayer personIn(ServerLevel level) {
        ServerPlayer person = new ServerPlayer(level.getServer(), level, profile());
        // Nobody listens at the other end of a fake player's connection.
        person.connection = new FakePlayer(level, profile()).connection;
        return person;
    }
}
