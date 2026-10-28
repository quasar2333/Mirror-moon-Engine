package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import java.util.function.IntFunction;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class Jx3TextLineTest {
    private static IntFunction<String> head(String text,double advance) {
        return limit -> text.substring(0,Math.min(text.length(),(int)(limit/advance)));
    }
    @Test void showAllKeepsEntireTextEvenAtZeroWidthAndOverridesEllipsis() {
        var fitted=Jx3TextLine.fit("ABCDE",0,true,true,head("ABCDE",1),String::length);
        assertEquals("ABCDE",fitted.text());assertEquals(5,fitted.alignmentWidth());
    }
    @Test void fractionalWidthKeepsGlyphThatFitsBeforeIntegerRounding() {
        var fitted=Jx3TextLine.fit("ABCDE",2.25,false,false,head("ABCDE",.75),v->v.length()*.75);
        assertEquals("ABC",fitted.text());assertEquals(2.25,fitted.alignmentWidth());
    }
    @Test void ellipsisReplacesLastFittedGlyphAndRetainsOriginalAlignmentWidth() {
        var fitted=Jx3TextLine.fit("ABCDE",4.5,false,true,head("ABCDE",1.5),v->v.length()*1.5);
        assertEquals("AB\u2026",fitted.text());assertEquals(4.5,fitted.alignmentWidth());
    }
    @Test void noFittingGlyphDoesNotInventAnEllipsis() {
        assertEquals("",Jx3TextLine.fit("AB",.5,false,true,head("AB",1),String::length).text());
        assertEquals("",Jx3TextLine.fit("AB",0,false,false,head("AB",1),String::length).text());
    }
    @Test void clippingAndEllipsisNeverLeaveHalfASurrogate() {
        String value="\ud83d\ude00AB";
        assertEquals("",Jx3TextLine.fit(value,1,false,false,n->value.substring(0,1),String::length).text());
        var fitted=Jx3TextLine.fit(value,2,false,true,n->value.substring(0,2),String::length);
        assertEquals("\u2026",fitted.text());
    }
    @Test void alignmentFloorsSourcePixelOriginAfterCenteringAndAllowsOverflow() {
        assertEquals(4.5f,Jx3TextLine.origin(3.25f,10.5f,7.75,1));
        assertEquals(6f,Jx3TextLine.origin(3.25f,10.5f,7.75,2));
        assertEquals(-2.5f,Jx3TextLine.origin(0,5,10,1));
        assertEquals(3f,Jx3TextLine.origin(3.25f,10,2,0));
    }
    @Test void invalidWidthIsRejectedInsteadOfChangingTextPolicy() {
        assertThrows(IllegalArgumentException.class,()->Jx3TextLine.fit("A",Double.NaN,true,false,head("A",1),String::length));
    }
}
