package dev.adamko10.secondcourse.gametest;

import dev.adamko10.secondcourse.client.slice.CutPlanTests;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Locale;
import net.fabricmc.api.ModInitializer;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;

/**
 * Makes every method marked {@link GameTest} known to the game. The file each one needs besides, with its room and its time, is written
 * by the build (writeTestFiles in build.gradle), under the same name.
 */
public final class TestFunctions implements ModInitializer {
    private static final List<Object> TESTS = List.of(new FoundationTests(), new ConfigTests(), new SceneTests(), new FeastTests(),
            new SliceTests(), new CutPlanTests(), new MatTests(), new RollGestureTests(), new AddonDoughTests());

    @Override
    public void onInitialize() {
        for (Object tests : TESTS) {
            for (Method method : tests.getClass().getMethods()) {
                if (method.isAnnotationPresent(GameTest.class)) {
                    String name = (tests.getClass().getSimpleName() + "/" + method.getName()).toLowerCase(Locale.ROOT);
                    Registry.register(BuiltInRegistries.TEST_FUNCTION, Identifier.fromNamespaceAndPath("second_course_tests", name),
                            helper -> run(tests, method, helper));
                }
            }
        }
    }

    private static void run(Object tests, Method method, GameTestHelper helper) {
        try {
            method.invoke(tests, helper);
        } catch (InvocationTargetException e) {
            // What a test finds wrong goes to the game as it is.
            if (e.getCause() instanceof RuntimeException found) {
                throw found;
            }
            throw new IllegalStateException(e.getCause());
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }
}
