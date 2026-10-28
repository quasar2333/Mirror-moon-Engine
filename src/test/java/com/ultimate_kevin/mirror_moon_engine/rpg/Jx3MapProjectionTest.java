package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3MapProjection;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class Jx3MapProjectionTest {
    @Test void northAndEastMatchTheWorldAxesAndRoundTrip(){
        var map=new Jx3MapProjection(-37,92,128,200,200);
        assertEquals(new Jx3MapProjection.Point(-37,28),map.world(100,0));
        assertEquals(new Jx3MapProjection.Point(27,92),map.world(200,100));
        var world=map.world(63,172);var pixel=map.pixel(world.x(),world.z());
        assertEquals(63,pixel.x(),1e-8);assertEquals(172,pixel.z(),1e-8);
    }
    @Test void zoomKeepsCenterAndReducesTheCoveredWorldArea(){
        var normal=new Jx3MapProjection(0,0,128,200,200);
        var close=new Jx3MapProjection(0,0,64,200,200);
        assertEquals(normal.world(100,100),close.world(100,100));
        assertEquals(32,close.world(200,100).x());
        assertEquals(64,normal.world(200,100).x());
    }
}
