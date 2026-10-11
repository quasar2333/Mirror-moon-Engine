package com.ultimate_kevin.mirror_moon_engine.client;

import org.joml.Quaternionf;
import org.joml.Vector3d;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TargetingMathTest {
    @Test
    void centerRayFacesIntoTheCameraProjection() {
        var ray = TargetingMath.cursorRay(400, 300, 800, 600, 4.0 / 3.0, 60, 0);
        assertEquals(new Vector3d(), ray.origin());
        assertEquals(0, ray.direction().x, 1E-10);
        assertEquals(0, ray.direction().y, 1E-10);
        assertEquals(1, ray.direction().z, 1E-10);
    }

    @Test
    void retinaScalingDoesNotMoveThePickedPoint() {
        var normal = TargetingMath.cursorRay(600, 150, 800, 600, 800.0 / 600, 60, 0);
        var retina = TargetingMath.cursorRay(600, 150, 800, 600, 1600.0 / 1200, 60, 0);
        assertEquals(normal.direction(), retina.direction());
        assertTrue(retina.direction().x < 0);
        assertTrue(retina.direction().y > 0);
    }

    @Test
    void perspectiveRayProjectsBackToTheCursor() {
        var ray = TargetingMath.cursorRay(900, 600, 1200, 800, 1.5, 70, 0);
        double tangent = Math.tan(Math.toRadians(70) / 2);
        assertEquals(0.5, ray.direction().x / -ray.direction().z / (1.5 * tangent), 1E-10);
        assertEquals(-0.5, ray.direction().y / ray.direction().z / tangent, 1E-10);
    }

    @Test
    void orthographicRaysStayParallelAndMatchZoomedScreenExtents() {
        var center = TargetingMath.cursorRay(400, 300, 800, 600, 4.0 / 3, 60, 6);
        var corner = TargetingMath.cursorRay(0, 0, 800, 600, 4.0 / 3, 60, 6);
        assertEquals(center.direction(), corner.direction());
        assertEquals(8, corner.origin().x, 1E-10);
        assertEquals(6, corner.origin().y, 1E-10);
        assertEquals(0.05, corner.origin().z, 1E-10);
    }

    @Test
    void cameraRotationRotatesDirectionAndOrthoOriginTogether() {
        var rotation = new Quaternionf().rotationY((float) Math.PI / 2);
        var ray = TargetingMath.cursorRay(0, 300, 800, 600, 4.0 / 3, 60, 6);
        rotation.transform(ray.direction());
        rotation.transform(ray.origin());
        assertEquals(1, ray.direction().x, 1E-6);
        assertEquals(-8, ray.origin().z, 1E-5);
    }

    @Test
    void rejectsOffWindowAndMinimizedCoordinates() {
        assertNull(TargetingMath.cursorRay(10, 10, 0, 0, 1, 60, 0));
        assertNull(TargetingMath.cursorRay(-1, 10, 800, 600, 1, 60, 0));
        assertNull(TargetingMath.cursorRay(800, 10, 800, 600, 1, 60, 0));
        assertNull(TargetingMath.cursorRay(Double.NaN, 10, 800, 600, 1, 60, 0));
    }

    @Test
    void visibilityDoesNotExtendSurvivalOrCreativeReach() {
        assertTrue(TargetingMath.withinReach(9, 3));
        assertFalse(TargetingMath.withinReach(9.0001, 3));
        assertTrue(TargetingMath.withinReach(20.25, 4.5));
        assertFalse(TargetingMath.withinReach(20.26, 4.5));
        assertTrue(TargetingMath.withinReach(36, 6));
        assertFalse(TargetingMath.withinReach(36.01, 6));
        assertFalse(TargetingMath.withinReach(Double.NaN, 3));
        assertFalse(TargetingMath.withinReach(-1, 3));
    }
}
