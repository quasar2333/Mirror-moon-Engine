package com.ultimate_kevin.mirror_moon_engine.client;

import org.joml.Vector3d;

/** Projection math kept independent of the running game for regression tests. */
public final class TargetingMath {
    private TargetingMath() {}

    public record Ray(Vector3d origin, Vector3d direction) {}

    public static Ray cursorRay(double mouseX, double mouseY, int windowWidth, int windowHeight,
                                double framebufferAspect, double fovDegrees, double orthoHalfHeight) {
        if (windowWidth <= 0 || windowHeight <= 0 || !Double.isFinite(mouseX) || !Double.isFinite(mouseY)
                || mouseX < 0 || mouseY < 0 || mouseX >= windowWidth || mouseY >= windowHeight
                || !Double.isFinite(framebufferAspect) || framebufferAspect <= 0) {
            return null;
        }
        // GLFW gives window coordinates, not framebuffer pixels (notably on Retina displays).
        double horizontal = 2.0 * mouseX / windowWidth - 1.0;
        double vertical = 1.0 - 2.0 * mouseY / windowHeight;
        if (orthoHalfHeight > 0) {
            return new Ray(new Vector3d(-horizontal * orthoHalfHeight * framebufferAspect,
                    vertical * orthoHalfHeight, 0.05), new Vector3d(0, 0, 1));
        }
        double tangent = Math.tan(Math.toRadians(fovDegrees) / 2.0);
        return new Ray(new Vector3d(),
                new Vector3d(-horizontal * framebufferAspect * tangent, vertical * tangent, 1).normalize());
    }

    public static boolean withinReach(double distanceSquared, double reach) {
        return Double.isFinite(distanceSquared) && Double.isFinite(reach) && distanceSquared >= 0
                && reach >= 0 && distanceSquared <= reach * reach;
    }
}
