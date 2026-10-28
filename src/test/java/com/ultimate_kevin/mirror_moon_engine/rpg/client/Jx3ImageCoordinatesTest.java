package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import org.joml.Matrix4f;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class Jx3ImageCoordinatesTest {
    private static final int[] VIEWPORT = {0, 0, 2880, 1642};
    private static Matrix4f projection() {
        return new Matrix4f().setOrtho(0, 1440, 821, 0, -1000, 1000);
    }
    private static Jx3ImageCoordinates.Mapping portrait(float y, float scale) {
        return Jx3ImageCoordinates.project(projection().scale(2, 2, 1).translate(0, y, 0).scale(scale, scale, 1),
                10, 16, 37.5f, 43.5f, VIEWPORT, 8);
    }
    @Test void translatingOriginalFiftySixTexelPortraitKeepsEveryLocalPixelIdentical() {
        var a = portrait(0, 1); var b = portrait(90, 1);
        assertEquals(new Jx3ImageCoordinates.Mapping(40, 1578, 110, -110), a);
        assertEquals(new Jx3ImageCoordinates.Mapping(40, 1218, 110, -110), b);
        for (int row = 0; row < 110; row++) {
            float actual = 296 + ((a.y() - row - .5f) - a.y()) / a.height() * 56;
            float translated = 296 + ((b.y() - row - .5f) - b.y()) / b.height() * 56;
            assertEquals(actual, translated);
            if (row == 82) assertEquals(338, actual);
        }
    }
    @Test void originalHalfPixelEdgesSurviveOneAndAQuarterUiScale() {
        assertEquals(new Jx3ImageCoordinates.Mapping(50, 1562, 137.5f, -137.5f), portrait(0, 1.25f));
    }
    @Test void mirroredOrthographicImagesRetainSignedExtentAndViewportOrigin() {
        var mapped = Jx3ImageCoordinates.project(projection().scale(-2, 2, 1),
                10, 16, 37.5f, 43.5f, new int[]{100, 20, 2880, 1642}, 8);
        assertEquals(new Jx3ImageCoordinates.Mapping(60, 1598, -110, -110), mapped);
    }
    @Test void perspectiveRotationAndDegenerateQuadsKeepExistingInterpolatedUvPath() {
        assertNull(Jx3ImageCoordinates.project(projection().rotateZ(.3f), 0, 0, 20, 20, VIEWPORT, 8));
        assertNull(Jx3ImageCoordinates.project(new Matrix4f().perspective(1, 1, .1f, 100).rotateY(.3f).translate(0, 0, -5),
                0, 0, 1, 1, VIEWPORT, 8));
        assertNull(Jx3ImageCoordinates.project(projection(), 10, 10, 10, 20, VIEWPORT, 8));
    }
}
