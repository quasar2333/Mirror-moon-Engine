package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class Jx3TextSpacingTest {
    @Test void onlyGapsBetweenVisibleGlyphsContributeToExtent() {
        assertEquals(0,Jx3TextSpacing.width(0,0,2));
        assertEquals(6,Jx3TextSpacing.width(6,1,2));
        assertEquals(22,Jx3TextSpacing.width(18,3,2));
    }
    @Test void negativeGapCanFitMoreGlyphsThanTheUnspacedFontWidth() {
        String text="ABC";
        assertEquals("AB",Jx3TextSpacing.prefix(text,2.5,List.of(1,2,3),
                v->Jx3TextSpacing.width(v.length()*1.5,v.length(),-.5)));
    }
    @Test void firstOverflowStopsFittingEvenWhenLaterNegativeGapsCouldReduceTheTotal() {
        assertEquals("",Jx3TextSpacing.prefix("AB",.5,List.of(1,2),
                v->Jx3TextSpacing.width(v.length(),v.length(),-2)));
    }
    @Test void sourceRoundingHandlesNegativeHalfTiesBeforeEnteringTheHalfSizeCanvas() {
        assertEquals(0,Jx3TextSpacing.sourceGap(-.5));
        assertEquals(-.5,Jx3TextSpacing.sourceGap(-1));
        assertEquals(.5,Jx3TextSpacing.sourceGap(.5));
    }
    @Test void suppliedVisibleBoundariesPreserveSupplementaryCharactersAndStylePrefixes() {
        assertEquals("\ud83d\ude00A",Jx3TextSpacing.prefix("\ud83d\ude00AB",2,List.of(2,3,4),
                v->v.codePointCount(0,v.length())));
        assertEquals("\u00a7aA",Jx3TextSpacing.prefix("\u00a7aAB",1,List.of(3,4),v->v.length()-2));
    }
    @Test void undefinedMetricsAndInvalidGlyphBoundariesAreRejected() {
        assertThrows(IllegalArgumentException.class,()->Jx3TextSpacing.sourceGap(Double.NaN));
        assertThrows(IllegalArgumentException.class,()->Jx3TextSpacing.width(1,-1,0));
        assertThrows(IllegalArgumentException.class,()->Jx3TextSpacing.prefix("A",1,List.of(2),String::length));
    }
}
