package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3NavigatorGeometry;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class Jx3NavigatorGeometryTest {
    @Test void visibleDestinationRemainsAtItsProjectedPosition(){
        var p=Jx3NavigatorGeometry.place(960,540,.2,.1,1);
        assertFalse(p.edge());assertEquals(576,p.x(),1e-6);assertEquals(243,p.y(),1e-6);
    }
    @Test void offscreenAndBehindDestinationsStayInsideTheSafeBorder(){
        for(double w:new double[]{-1,0,1})for(double x:new double[]{-10,0,10})for(double y:new double[]{-10,0,10}){
            var p=Jx3NavigatorGeometry.place(960,540,x,y,w);
            assertTrue(Double.isFinite(p.angle()));assertTrue(p.x()>=73.75&&p.x()<=886.25);assertTrue(p.y()>=38.75&&p.y()<=416.25);
            if(w<=0)assertTrue(p.edge());
        }
    }
    @Test void directlyBehindUsesBottomAndRightBehindPointsRight(){
        var behind=Jx3NavigatorGeometry.place(960,540,0,0,-1);assertEquals(480,behind.x(),1e-6);assertEquals(416.25,behind.y(),1e-6);
        assertTrue(Jx3NavigatorGeometry.place(960,540,1,0,-1).x()>480);
    }
}
