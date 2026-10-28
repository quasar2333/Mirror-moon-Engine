package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3TextMetrics;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class Jx3TextMetricsTest {
    @Test void centeredTextSnapsAfterCanvasAndPanelTransformsWithinHalfAPhysicalPixel() {
        for (float scale : new float[]{.375f, .5f, .75f, 1, 1.25f}) {
            for (int gui : new int[]{1, 2, 3, 4, 6}) {
                for (float translation : new float[]{0, 3.5f, 28.25f}) {
                    float coordinate = 17.375f;
                    float snapped = Jx3TextMetrics.snap(coordinate, scale, translation, gui);
                    double before = (coordinate * (double) scale + translation) * gui;
                    double after = (snapped * (double) scale + translation) * gui;
                    assertEquals(Math.rint(after), after, .0001);
                    assertTrue(Math.abs(after - before) <= .5001);
                }
            }
        }
    }
    @Test void pixelAlignedTextDoesNotMoveWithGuiScale() {
        assertEquals(12, Jx3TextMetrics.snap(12, .5f, 3, 4));
        assertEquals(12, Jx3TextMetrics.snap(12, 1, 6, 2));
    }

    @Test void originalBaselineRemainsOnThePhysicalPixelGridAfterEveryCanvasTransform() {
        float ascent=6.73828125f,baseline=7,coordinate=17.375f;
        for(float scale:new float[]{.375f,.5f,.75f,1,1.25f})for(int gui:new int[]{1,2,3,4,6}){
            float origin=Jx3TextMetrics.baselineOrigin(coordinate,ascent,baseline,scale,3.5f,gui);
            double painted=((origin+ascent)*scale+3.5)*gui;
            double expected=((coordinate+baseline)*scale+3.5)*gui;
            assertEquals(Math.rint(painted),painted,.0001);
            assertTrue(Math.abs(painted-expected)<=.5001);
        }
    }

    @Test void nativeCeiledAscenderReplacesTheStbFractionalAscenderWithoutChangingHorizontalGeometry() {
        assertEquals(.26171875f,Jx3TextMetrics.baselineOrigin(0,6.73828125f,7,1,0,4));
        assertEquals(7,Jx3TextMetrics.baselineOrigin(0,6.73828125f,7,1,0,4)+6.73828125f);
        assertEquals(Jx3TextMetrics.snap(17.375f,.75f,3.5f,4),
                Jx3TextMetrics.baselineOrigin(17.375f,0,0,.75f,3.5f,4));
    }
}
