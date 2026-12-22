package dev.adamko10.secondcourse.gametest;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * A test of {@link TestFunctions}. Fabric API's own annotation can't be read outside a development run on Minecraft 1.21.11: its default
 * rotation is named as in development.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface GameTest {
}
