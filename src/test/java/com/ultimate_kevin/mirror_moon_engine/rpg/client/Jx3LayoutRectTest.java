package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class Jx3LayoutRectTest {
    @Test void originalSpacingKeepsFractionalValuesAndRejectsNonfiniteNumbers(){
        var source=Jx3Layout.read(("[Root]\n._WndType=WndFrame\nWidth=10\nHeight=10\n"
                +"[Text]\nRowSpacing=-1.25\nFontSpacing=NaN\n").getBytes(java.nio.charset.StandardCharsets.US_ASCII));
        assertEquals(-1.25,source.decimal("Text","RowSpacing",0));
        assertEquals(.75,source.decimal("Text","Missing",.75));
        assertThrows(IllegalArgumentException.class,()->source.decimal("Text","FontSpacing",0));
    }
    @Test void adjacentOddPanelsCloseAtTheOriginalRootBoundary(){
        var title=new Jx3Layout.Rect(0,0,960,33).scaled(.5);
        var body=new Jx3Layout.Rect(0,33,960,591).scaled(.5);
        assertEquals(title.y()+title.height(),body.y());
        assertEquals(312,body.y()+body.height());assertEquals(480,body.width());assertEquals(295,body.height());
    }
    @Test void smallerCanvasKeepsSharedEdgesAndNegativeOriginsConsistent(){
        var first=new Jx3Layout.Rect(-33,-33,33,33).scaled(.25);
        var second=new Jx3Layout.Rect(0,0,591,591).scaled(.25);
        assertEquals(second.x(),first.x()+first.width());assertEquals(second.y(),first.y()+first.height());
        assertEquals(148,second.width());assertEquals(148,second.height());
    }
    @Test void rejectsUndefinedOrZeroScale(){
        var rect=new Jx3Layout.Rect(0,0,10,10);
        assertThrows(IllegalArgumentException.class,()->rect.scaled(Double.NaN));
        assertThrows(IllegalArgumentException.class,()->rect.scaled(0));
    }
}
