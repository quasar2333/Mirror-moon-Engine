package com.ultimate_kevin.mirror_moon_engine.client;

import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3d;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class TargetingProjectionTest {
    private static final float NEAR = 0.05F;
    private static final float FAR = 1000.0F;
    private static final Vector3d CAMERA_POSITION = new Vector3d(25.0, 71.0, -83.0);

    @Test
    void perspectivePickingMatchesMinecraftViewMatrixAtDifferentCameraAngles() {
        verifyProjection(false);
    }

    @Test
    void orthographicPickingMatchesMinecraftViewMatrixAndNearPlane() {
        verifyProjection(true);
    }

    private static void verifyProjection(boolean orthographic) {
        int width = 1280;
        int height = 720;
        float aspect = (float) width / height;
        float halfHeight = 6.0F;
        float fov = 63.0F;
        Matrix4f projection = orthographic
                ? new Matrix4f().setOrtho(-halfHeight * aspect, halfHeight * aspect,
                        -halfHeight, halfHeight, NEAR, FAR)
                : new Matrix4f().setPerspective((float) Math.toRadians(fov), aspect, NEAR, FAR);

        for (float yaw : new float[]{-180, -90, 0, 45, 179}) {
            for (float pitch : new float[]{10, 45, 85}) {
                // Camera#setRotation and GameRenderer#renderWorld use different-looking bases.
                // Compare against the actual view matrix rather than reversing cursorRay's formula.
                Quaternionf rotation = new Quaternionf().rotationYXZ(
                        (float) Math.toRadians(-yaw), (float) Math.toRadians(pitch), 0.0F);
                Matrix4f view = new Matrix4f()
                        .rotateX((float) Math.toRadians(pitch))
                        .rotateY((float) Math.toRadians(yaw + 180.0F))
                        .translate((float) -CAMERA_POSITION.x, (float) -CAMERA_POSITION.y, (float) -CAMERA_POSITION.z);
                Matrix4f viewProjection = new Matrix4f(projection).mul(view);
                for (double mouseX : new double[]{0, width / 2.0, width - 1}) {
                    for (double mouseY : new double[]{0, height / 2.0, height - 1}) {
                        var ray = TargetingMath.cursorRay(mouseX, mouseY, width, height, aspect, fov,
                                orthographic ? halfHeight : 0);
                        assertNotNull(ray);
                        Vector3d origin = rotation.transform(new Vector3d(ray.origin())).add(CAMERA_POSITION);
                        Vector3d direction = rotation.transform(new Vector3d(ray.direction()));
                        Vector3d worldPoint = new Vector3d(direction).mul(30).add(origin);
                        Vector3f projected = viewProjection.transformProject(new Vector3f(
                                (float) worldPoint.x, (float) worldPoint.y, (float) worldPoint.z));
                        String context = "yaw=" + yaw + ", pitch=" + pitch + ", cursor=" + mouseX + "," + mouseY;
                        assertEquals(2 * mouseX / width - 1, projected.x, 0.0001, context);
                        assertEquals(1 - 2 * mouseY / height, projected.y, 0.0001, context);

                        if (orthographic) {
                            Vector3f nearPoint = viewProjection.transformProject(new Vector3f(
                                    (float) origin.x, (float) origin.y, (float) origin.z));
                            assertEquals(-1.0, nearPoint.z, 0.000001, context);
                        }
                    }
                }
            }
        }
    }
}
