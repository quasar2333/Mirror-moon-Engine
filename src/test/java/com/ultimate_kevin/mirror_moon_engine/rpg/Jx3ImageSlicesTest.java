package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3ImageSlices;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class Jx3ImageSlicesTest {
    @Test void percentageCropsTheOriginalGradientAndDestinationByTheSameFraction() {
        var half=Jx3ImageSlices.horizontalPercentage(131,5,99.5f,3,.5).get(0);
        assertEquals(65.5,half.sourceWidth());assertEquals(49.75,half.width());
        assertEquals(0,half.sourceX());assertEquals(0,half.x());
        assertEquals(5,half.sourceHeight());assertEquals(3,half.height());
    }

    @Test void fullPercentageRetainsTheWholeFrameAndOriginalOddWidth() {
        var full=Jx3ImageSlices.horizontalPercentage(131,5,99.5f,3,1).get(0);
        assertEquals(131,full.sourceWidth());assertEquals(99.5,full.width());
    }

    @Test void nativePercentageBoundsSaturateWithoutDrawingAnEmptyQuad() {
        assertTrue(Jx3ImageSlices.horizontalPercentage(131,5,99.5f,3,0).isEmpty());
        assertTrue(Jx3ImageSlices.horizontalPercentage(131,5,99.5f,3,-1).isEmpty());
        assertTrue(Jx3ImageSlices.horizontalPercentage(131,5,99.5f,3,Double.NEGATIVE_INFINITY).isEmpty());
        assertEquals(99.5,Jx3ImageSlices.horizontalPercentage(131,5,99.5f,3,Double.POSITIVE_INFINITY).get(0).width());
    }

    @Test void invalidPercentageAndDimensionsAreRejected() {
        assertThrows(IllegalArgumentException.class,()->Jx3ImageSlices.horizontalPercentage(131,5,99.5f,3,Double.NaN));
        assertThrows(IllegalArgumentException.class,()->Jx3ImageSlices.horizontalPercentage(0,5,99.5f,3,.5));
        assertThrows(IllegalArgumentException.class,()->Jx3ImageSlices.horizontalPercentage(131,5,Float.NaN,3,.5));
    }

    @Test void originalThirtyPixelFrameKeepsFivePixelCornersInTheHalfSizeCanvas() {
        var quads = Jx3ImageSlices.plan(10, 30, 30, 124, 40, .5f);
        assertEquals(9, quads.size());
        assertEquals(10, quads.get(0).sourceWidth());
        assertEquals(5, quads.get(0).width());
        assertEquals(5, quads.get(0).height());
        assertEquals(114, quads.get(4).width());
        assertEquals(30, quads.get(4).height());
    }

    @Test void smallControlsUseOneThirdRatherThanHalvingTheDestinationForBorders() {
        var quads = Jx3ImageSlices.plan(10, 30, 30, 6, 3, .5f);
        assertEquals(2, quads.get(0).width());
        assertEquals(1, quads.get(0).height());
        assertEquals(2, quads.get(4).width());
        assertEquals(1, quads.get(4).height());
    }

    @Test void horizontalAndVerticalModesStretchOnlyTheCorrespondingSourceThirds() {
        var horizontal = Jx3ImageSlices.plan(11, 24, 35, 189, 16, .5f);
        assertEquals(3, horizontal.size());
        assertEquals(4, horizontal.get(0).width());
        assertEquals(35, horizontal.get(0).sourceHeight());
        assertEquals(16, horizontal.get(0).height());
        var vertical = Jx3ImageSlices.plan(12, 35, 24, 16, 189, .5f);
        assertEquals(3, vertical.size());
        assertEquals(4, vertical.get(0).height());
        assertEquals(35, vertical.get(0).sourceWidth());
    }

    @Test void fractionalThirdsCoverTheSourceAndDestinationWithoutRoundingAwayPixels() {
        var quads = Jx3ImageSlices.plan(10, 31, 29, 133, 41, .5f);
        assertEquals(31 / 3f, quads.get(0).sourceWidth());
        assertEquals(31 * 29, quads.stream().mapToDouble(q -> q.sourceWidth() * q.sourceHeight()).sum(), .001);
        assertEquals(133 * 41, quads.stream().mapToDouble(q -> q.width() * q.height()).sum(), .001);
        assertTrue(quads.stream().allMatch(q -> q.width() > 0 && q.height() > 0));
        assertTrue(Jx3ImageSlices.plan(10, 30, 30, 0, 10, .5f).isEmpty());
    }
}
