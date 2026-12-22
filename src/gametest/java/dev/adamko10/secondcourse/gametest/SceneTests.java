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
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * The scene files read as the client reads them. One mistake in a file and its station shows nothing, with only a line in the log, so
 * this finds it without starting a client. It needs Diegesis's own reader of node templates, which is not in its public API.
 */
@GameTestHolder(SecondCourse.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SceneTests {
    private static final String FOLDER = "/assets/second_course/diegesis/scenes/";

    private SceneTests() {
    }

    @GameTest(template = FoundationTests.PLATFORM)
    public static void feastSceneIsRead(GameTestHelper helper) throws IOException {
        SceneDefinition scene = read(helper, "feast");
        for (String node : new String[] {"dish", "hand", "portion_0", "portion_9"}) {
            helper.assertTrue(scene.nodes().stream().anyMatch(found -> found.id().equals(node)), "The scene has no node " + node);
        }
        helper.succeed();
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
                return scene.result().orElseThrow();
            }
        }
    }
}
