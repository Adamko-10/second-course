package dev.adamko10.secondcourse.client.slice;

import com.pockyl.diegesis.api.client.StationView;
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

    SceneFrame(StationView view) {
        Vec3 corner = Vec3.atLowerCornerOf(view.pos());
        Vec3 middle = view.toWorld(MIDDLE, 0, MIDDLE);
        Vec3 alongX = view.toWorld(MIDDLE + BLOCK, 0, MIDDLE).subtract(middle);
        Vec3 alongZ = view.toWorld(MIDDLE, 0, MIDDLE + BLOCK).subtract(middle);
        Vec3 offset = corner.subtract(middle);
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
