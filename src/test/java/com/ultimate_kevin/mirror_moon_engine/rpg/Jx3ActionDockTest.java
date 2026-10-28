package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static com.ultimate_kevin.mirror_moon_engine.rpg.model.HudLayout.Part.*;

class Jx3ActionDockTest {
    @Test void topRowsGrowDownFromOriginalTenAndFiftyEightPixelAnchors() {
        assertEquals(5,Jx3ActionBarGeometry.primaryY(58,true));
        for(int width:new int[]{320,640,960})for(int height:new int[]{180,360,540})for(double size:new double[]{.5,1,1.25,1.75}){
            float scale=(float)Math.min(size,width/457d);var main=new HudLayout.Rect(0,10,(int)Math.ceil(457*scale),(int)Math.ceil(58*scale),scale);
            var second=Jx3ActionBarGeometry.secondary(main,16,scale,width,height,true);
            assertEquals(10+29*scale,second.y(),1);
            assertTrue(second.y()>=10+(5+24)*scale-1);
            assertTrue(second.y()+second.height()<=height);
            assertTrue(second.x()>=0&&second.x()+second.width()<=width);
            if(second.width()<width-30)assertEquals(main.width()*.5+13*scale,second.x()+second.width()*.5,1);
        }
    }
    @Test void restoredManualCoordinatesSelectTheNearestEdgeWithoutMovingDetachedRows() {
        var layout=HudLayoutMigration.read("{\"jx3LayoutVersion\":6,\"parts\":{\"PRIMARY\":{\"x\":0.2,\"y\":0.1},\"SECONDARY\":{\"x\":0.7,\"y\":0.9}}}");
        assertTrue(Jx3ActionBarGeometry.top(layout));
        var restored=HudLayoutMigration.read(SkillCodec.GSON.toJson(layout));assertTrue(Jx3ActionBarGeometry.top(restored));
        assertEquals(.7,restored.parts.get(SECONDARY).x);assertEquals(.9,restored.parts.get(SECONDARY).y);assertFalse(restored.parts.get(SECONDARY).originalAnchor);
        restored.parts.get(PRIMARY).y=.5;assertFalse(Jx3ActionBarGeometry.top(restored));
        restored.parts.get(PRIMARY).y=.1;restored.parts.get(PRIMARY).originalAnchor=true;assertFalse(Jx3ActionBarGeometry.top(restored));
        restored.reset();assertFalse(Jx3ActionBarGeometry.top(restored));
    }
    @Test void verticalDecorationFlipKeepsPositiveDestinationWindingAndSamplesOnlyItsOwnFrame() {
        var q=Jx3ImageSlices.flipVertical(157,63,78.5f,31.5f).get(0);
        assertEquals(78.5,q.width());assertEquals(31.5,q.height());assertEquals(0,q.x());assertEquals(0,q.y());
        // Destination top reads the source bottom, center stays centered, bottom reads source top.
        assertEquals(62.5,q.sourceY()+.5/63*q.sourceHeight(),.0001);
        assertEquals(31.5,q.sourceY()+.5*q.sourceHeight(),.0001);
        assertEquals(.5,q.sourceY()+62.5/63*q.sourceHeight(),.0001);
        assertTrue(Jx3ImageSlices.flipVertical(157,63,0,0).isEmpty());
        assertThrows(IllegalArgumentException.class,()->Jx3ImageSlices.flipVertical(157,63,-1,31.5f));
    }
}
