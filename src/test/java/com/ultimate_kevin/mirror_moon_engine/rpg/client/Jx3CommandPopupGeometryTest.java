package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class Jx3CommandPopupGeometryTest {
    @Test void reversesAtRightEdgeAndKeepsSourcePaddingAboveInput(){
        var box=Jx3CommandPopup.place(190,170,60,12,3,200,200);
        assertNotNull(box);assertEquals(120,box.x());assertEquals(124,box.y());
        assertEquals(70,box.width());assertEquals(46,box.height());assertEquals(5,box.padding());
        assertEquals(0,box.itemAt(126,130));assertEquals(2,box.itemAt(126,155));assertEquals(-1,box.itemAt(121,130));
    }
    @Test void longLabelsAndManyRowsStayInsideSmallViewport(){
        var box=Jx3CommandPopup.place(30,30,2000,12,50,120,100);
        assertNotNull(box);assertEquals(120,box.width());assertEquals(7,box.rows());
        assertTrue(box.x()>=0&&box.y()>=0);assertTrue(box.x()+box.width()<=120&&box.y()+box.height()<=100);
    }
    @Test void hidesWhenNoCompleteOriginalRowCanFit(){
        assertNull(Jx3CommandPopup.place(0,0,50,12,3,19,100));
        assertNull(Jx3CommandPopup.place(0,0,50,12,3,100,21));
    }
}
