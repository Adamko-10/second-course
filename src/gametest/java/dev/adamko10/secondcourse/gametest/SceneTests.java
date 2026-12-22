package dev.adamko10.secondcourse.gametest;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import com.pockyl.diegesis.api.scene.SceneDefinition;
import com.pockyl.diegesis.impl.scene.NodeTemplates;
import dev.adamko10.secondcourse.SecondCourse;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

/**
 * The scene files read as the client reads them. One mistake in a file and its station shows nothing, with only a line in the log, so
 * this finds it without starting a client. It needs Diegesis's own reader of node templates, which is not in its public API.
 */
public final class SceneTests {
    private static final String FOLDER = "/assets/second_course/diegesis/scenes/";

    @GameTest(structure = FoundationTests.PLATFORM, maxTicks = FoundationTests.TICKS)
    public void feastSceneIsRead(GameTestHelper helper) throws IOException {
        check(helper, "feast", "dish", "hand", "portion_0", "portion_9");
        helper.succeed();
    }

    @GameTest(structure = FoundationTests.PLATFORM, maxTicks = FoundationTests.TICKS)
    public void matSceneIsRead(GameTestHelper helper) throws IOException {
        check(helper, "mat", "mat", "catch", "pin", "result", "mark_0", "mark_5", "book_open");
        helper.succeed();
    }

    @GameTest(structure = FoundationTests.PLATFORM, maxTicks = FoundationTests.TICKS)
    public void sliceSceneIsRead(GameTestHelper helper) throws IOException {
        check(helper, "slice", "dish", "guide_edge", "guide", "groove", "knife_turn", "slice_0", "slice_3");
        helper.succeed();
    }

    private static void check(GameTestHelper helper, String name, String... nodes) throws IOException {
        SceneDefinition scene = read(helper, name);
        for (String node : nodes) {
            helper.assertTrue(scene.nodes().stream().anyMatch(found -> found.id().equals(node)), "The scene " + name + " has no node " + node);
        }
    }

    static SceneDefinition read(GameTestHelper helper, String name) throws IOException {
        try (InputStream file = SecondCourse.class.getResourceAsStream(FOLDER + name + ".json")) {
            helper.assertTrue(file != null, "No scene file " + name);
            try (Reader reader = new InputStreamReader(file, StandardCharsets.UTF_8)) {
                JsonElement json = JsonParser.parseReader(reader);
                // Our scenes use none of the ready made nodes, so there are no templates to look up.
                DataResult<SceneDefinition> scene = NodeTemplates.expand(json, id -> null)
                        .flatMap(expanded -> SceneDefinition.CODEC.parse(JsonOps.INSTANCE, expanded));
                helper.assertTrue(scene.error().isEmpty(), "The scene " + name + " is broken: " + scene.error());
                return scene.getOrThrow();
            }
        }
    }
}
