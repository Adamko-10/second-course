package dev.adamko10.secondcourse.client.slice;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * From the block's own space (0 to 1, as the world has it) to the scene's pixels. The scene is turned towards the cook and the
 * block is not, so shapes and models read from the block have to be turned the other way.
 */
final class SceneFrame {
    private static final float BLOCK = 16;
    private static final float MIDDLE = 8;

    private final Matrix4f matrix;

    /** How the scene lies in the world: {@code StationView.toWorld}. */
    @FunctionalInterface
    interface ToWorld {
        Vec3 at(float x, float y, float z);
    }

    SceneFrame(BlockPos pos, ToWorld toWorld) {
        Vec3 middle = toWorld.at(MIDDLE, 0, MIDDLE);
        Vec3 alongX = toWorld.at(MIDDLE + BLOCK, 0, MIDDLE).subtract(middle);
        Vec3 alongZ = toWorld.at(MIDDLE, 0, MIDDLE + BLOCK).subtract(middle);
        Vec3 offset = Vec3.atLowerCornerOf(pos).subtract(middle);
        matrix = new Matrix4f(
                BLOCK * (float) alongX.x, 0, BLOCK * (float) alongZ.x, 0,
                0, BLOCK, 0, 0,
                BLOCK * (float) alongX.z, 0, BLOCK * (float) alongZ.z, 0,
                MIDDLE + BLOCK * (float) offset.dot(alongX), BLOCK * (float) offset.y, MIDDLE + BLOCK * (float) offset.dot(alongZ), 1);
    }

    Matrix4f matrix() {
        return new Matrix4f(matrix);
    }

    Vector3f toScene(double x, double y, double z) {
        return matrix.transformPosition(new Vector3f((float) x, (float) y, (float) z));
    }

    Vector3f directionToScene(double x, double y, double z) {
        return matrix.transformDirection(new Vector3f((float) x, (float) y, (float) z)).normalize();
    }
}
