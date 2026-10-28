package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3TimerGeometry;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class Jx3TimerGeometryTest {
    private static double cross(Jx3TimerGeometry.Point a,Jx3TimerGeometry.Point b,Jx3TimerGeometry.Point c){
        return (b.x()-a.x())*(c.y()-a.y())-(b.y()-a.y())*(c.x()-a.x());
    }
    private static double area(float width,float height,double elapsed){
        return Jx3TimerGeometry.remaining(width,height,elapsed).stream().mapToDouble(t->Math.abs(cross(t.a(),t.b(),t.c()))*.5).sum();
    }
    private static boolean covered(float x,float y,double elapsed){
        var p=new Jx3TimerGeometry.Point(x,y);
        return Jx3TimerGeometry.remaining(22,22,elapsed).stream().anyMatch(t->{
            double a=cross(t.a(),t.b(),p),b=cross(t.b(),t.c(),p),c=cross(t.c(),t.a(),p);
            return a<=0&&b<=0&&c<=0;
        });
    }
    @Test void elapsedQuarterRevealsTopRightAndRetainsOtherThreeQuadrants(){
        assertFalse(covered(18,4,.25));assertTrue(covered(18,18,.25));
        assertTrue(covered(4,18,.25));assertTrue(covered(4,4,.25));
        assertEquals(363,area(22,22,.25),.0001);
    }
    @Test void halfAndThreeQuartersKeepTheCounterclockwisePrefix(){
        assertFalse(covered(18,18,.5));assertTrue(covered(4,18,.5));
        assertFalse(covered(4,18,.75));assertTrue(covered(4,4,.75));
        assertEquals(242,area(22,22,.5),.0001);assertEquals(121,area(22,22,.75),.0001);
    }
    @Test void zeroAndFinishedCooldownCoverWholeRectangleAndNothing(){
        assertEquals(484,area(22,22,0),.0001);assertEquals(484,area(22,22,-2),.0001);
        assertTrue(Jx3TimerGeometry.remaining(22,22,1).isEmpty());
        assertTrue(Jx3TimerGeometry.remaining(22,22,2).isEmpty());
        assertTrue(Jx3TimerGeometry.remaining(0,22,0).isEmpty());
    }
    @Test void rectangularControlsIntersectTheirEdgesWithoutCroppingOrOvershoot(){
        for(double elapsed:new double[]{0,.01,.1,.25,.4,.5,.6,.75,.9,.99}){
            var triangles=Jx3TimerGeometry.remaining(44,17,elapsed);
            for(var t:triangles)for(var p:java.util.List.of(t.a(),t.b(),t.c())){
                assertTrue(p.x()>=0&&p.x()<=44&&p.y()>=0&&p.y()<=17);
                assertTrue(cross(t.a(),t.b(),t.c())<=.0001);
            }
        }
        assertEquals(748,area(44,17,0),.0001);assertEquals(374,area(44,17,.5),.0001);
    }
    @Test void invalidGeometryDoesNotSendNanVerticesToGpu(){
        assertThrows(IllegalArgumentException.class,()->Jx3TimerGeometry.remaining(-1,22,0));
        assertThrows(IllegalArgumentException.class,()->Jx3TimerGeometry.remaining(Float.NaN,22,0));
        assertThrows(IllegalArgumentException.class,()->Jx3TimerGeometry.remaining(22,22,Double.NaN));
    }

    @Test void chargeRevealsRightTopLeftThenBottomFromOriginal135DegreeStart(){
        float[][] points={{20,11},{11,2},{2,11},{11,20}};
        for(int quarter=0;quarter<=4;quarter++){
            var triangles=Jx3TimerGeometry.charge(22,22,quarter*.25);
            for(int index=0;index<points.length;index++){
                var p=new Jx3TimerGeometry.Point(points[index][0],points[index][1]);
                boolean inside=triangles.stream().anyMatch(t->cross(t.a(),t.b(),p)<=0&&cross(t.b(),t.c(),p)<=0&&cross(t.c(),t.a(),p)<=0);
                assertEquals(index<quarter,inside,"charge quarter="+quarter+" edge="+index);
            }
            assertEquals(121*quarter,triangles.stream().mapToDouble(t->Math.abs(cross(t.a(),t.b(),t.c()))*.5).sum(),.0001);
        }
    }

    @Test void chargeRectanglesAndEndpointsStayFiniteAndInsideBox(){
        for(double progress:new double[]{0,.01,.125,.25,.4,.5,.6,.75,.9,.99,1,2}){
            for(var t:Jx3TimerGeometry.charge(44,17,progress))for(var p:java.util.List.of(t.a(),t.b(),t.c())){
                assertTrue(p.x()>=0&&p.x()<=44&&p.y()>=0&&p.y()<=17);
                assertTrue(cross(t.a(),t.b(),t.c())<=.0001);
            }
        }
        assertTrue(Jx3TimerGeometry.charge(22,22,-1).isEmpty());
        assertTrue(Jx3TimerGeometry.charge(0,22,1).isEmpty());
        assertThrows(IllegalArgumentException.class,()->Jx3TimerGeometry.charge(-1,22,0));
        assertThrows(IllegalArgumentException.class,()->Jx3TimerGeometry.charge(22,22,Double.NaN));
    }
}
