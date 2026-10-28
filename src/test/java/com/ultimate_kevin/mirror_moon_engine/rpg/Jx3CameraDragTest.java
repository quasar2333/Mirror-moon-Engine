package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3CameraDrag;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class Jx3CameraDragTest {
    @Test void smallBackgroundClickDoesNotMoveTheCamera() {
        var drag=new Jx3CameraDrag();assertTrue(drag.press(1,100,50,0));
        assertEquals(new Jx3CameraDrag.Delta(0,0),drag.move(103,52,100));
        assertFalse(drag.dragging());assertTrue(drag.release(1));assertFalse(drag.held());
    }
    @Test void crossingTheThresholdRetainsTheFirstMotionAndThenUsesDeltas() {
        var drag=new Jx3CameraDrag();drag.press(0,100,50,0);drag.move(103,50,1);
        assertEquals(new Jx3CameraDrag.Delta(7,0),drag.move(107,50,2));
        assertTrue(drag.dragging());assertEquals(new Jx3CameraDrag.Delta(2,-3),drag.move(109,47,3));
    }
    @Test void cursorCaptureRebasesWithoutTurningBackOnTheWarp() {
        var drag=new Jx3CameraDrag();drag.press(2,40,60,0);drag.move(48,60,1);drag.rebase(40,60);
        assertEquals(new Jx3CameraDrag.Delta(0,0),drag.move(40,60,2));
        assertEquals(new Jx3CameraDrag.Delta(-5,8),drag.move(35,68,3));
    }
    @Test void anotherButtonCannotEndTheDragAndContextLossClearsIt() {
        var drag=new Jx3CameraDrag();drag.press(1,0,0,0);
        assertFalse(drag.press(0,0,0,1));drag.move(0,2,201);assertTrue(drag.dragging());
        assertFalse(drag.release(0));assertTrue(drag.held());drag.reset();
        assertFalse(drag.held());assertFalse(drag.dragging());assertEquals(new Jx3CameraDrag.Delta(0,0),drag.move(40,50,300));
    }
}
