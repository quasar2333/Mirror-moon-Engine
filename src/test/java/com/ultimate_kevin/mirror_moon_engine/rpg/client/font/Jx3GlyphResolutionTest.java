package com.ultimate_kevin.mirror_moon_engine.rpg.client.font;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class Jx3GlyphResolutionTest {
    @Test void coversMaximumSupportedUiScaleAtStandardAndRetinaDensities(){
        assertEquals(4,Jx3GlyphResolution.preferred(1));
        assertEquals(6,Jx3GlyphResolution.preferred(1.5));
        assertEquals(8,Jx3GlyphResolution.preferred(2));
    }
    @Test void largeFontEnvelopeKeepsAllFourOutlineRadiiInsideItsAtlas(){
        assertEquals(8,Jx3GlyphResolution.bounded(8,15,1.5));
        assertEquals(2,Jx3GlyphResolution.bounded(8,128,1.5));
        assertEquals(4,Jx3GlyphResolution.bounded(4,15,1.5));
    }
    @Test void rejectsNonfiniteAndInvalidResolutionInputs(){
        for(double value:new double[]{0,-1,Double.NaN,Double.POSITIVE_INFINITY})
            assertThrows(IllegalArgumentException.class,()->Jx3GlyphResolution.preferred(value));
        assertThrows(IllegalArgumentException.class,()->Jx3GlyphResolution.bounded(9,15,1));
        assertThrows(IllegalArgumentException.class,()->Jx3GlyphResolution.bounded(8,0,1));
        assertThrows(IllegalArgumentException.class,()->Jx3GlyphResolution.bounded(8,15,Double.NaN));
    }
}
