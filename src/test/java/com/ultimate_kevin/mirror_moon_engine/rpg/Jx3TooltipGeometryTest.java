package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3TooltipGeometry;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class Jx3TooltipGeometryTest {
    @Test void usesOriginalContentWidthAndRuntimeBorderAddition(){
        assertEquals(200,Jx3TooltipGeometry.wrapWidth(true,960));assertEquals(115,Jx3TooltipGeometry.wrapWidth(false,960));
        var r=Jx3TooltipGeometry.place(100,50,20,200,100,960,600);
        assertEquals(new Jx3TooltipGeometry.Rect(120,50,212,112),r);assertEquals(125,r.contentX());assertEquals(56,r.contentY());
    }
    @Test void slotAnchorFlipsLeftAndClampsBothEdges(){
        assertEquals(new Jx3TooltipGeometry.Rect(678,488,212,112),Jx3TooltipGeometry.place(890,590,20,200,100,960,600));
        assertEquals(new Jx3TooltipGeometry.Rect(0,0,100,80),Jx3TooltipGeometry.place(0,0,20,200,900,100,80));
        assertEquals(1,Jx3TooltipGeometry.wrapWidth(true,5));
    }
}
