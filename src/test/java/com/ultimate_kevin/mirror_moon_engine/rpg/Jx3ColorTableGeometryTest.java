package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3ColorTableGeometry;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class Jx3ColorTableGeometryTest {
    @Test void eightColumnsKeepFractionalCellGapsAndRejectUnusedLastRowAndPreviewArea(){
        var bounds=Jx3ColorTableGeometry.place(100.5,50.5,121,120,500,300);
        var geometry=new Jx3ColorTableGeometry(bounds,3.5,5,13,13,14.5,14.5,8,43);
        for(int i=0;i<43;i++){
            var cell=geometry.cell(i);assertEquals(i,geometry.itemAt(cell.x()+6.5,cell.y()+6.5));
            assertEquals(-1,geometry.itemAt(cell.x()+13.25,cell.y()+6.5));
        }
        assertEquals(104,geometry.cell(0).x());assertEquals(205.5,geometry.cell(7).x());
        assertEquals(133,geometry.cell(42).x());assertEquals(128,geometry.cell(42).y());
        assertEquals(-1,geometry.itemAt(bounds.x()+3.5+7*14.5+6,bounds.y()+5+5*14.5+6));
        assertEquals(-1,geometry.itemAt(bounds.x()+10,bounds.y()+105));
        assertEquals(-1,geometry.itemAt(bounds.x()-1,bounds.y()));
    }

    @Test void edgesReverseAboutTheRequestedCornerBeforeUsingTheRemainingClientSpace(){
        var reversed=Jx3ColorTableGeometry.place(490,290,121,120,500,300);
        assertEquals(369,reversed.x());assertEquals(170,reversed.y());
        var small=Jx3ColorTableGeometry.place(10,20,121,120,100,100);
        assertEquals(-21,small.x());assertEquals(-20,small.y());
        var normal=Jx3ColorTableGeometry.place(100.5,80.5,121,120,500,300);
        assertEquals(100.5,normal.x());assertEquals(80.5,normal.y());
    }

    @Test void invalidGeometryAndCellIndicesCannotProduceASelection(){
        var bounds=new Jx3ColorTableGeometry.Rect(0,0,121,120);
        assertThrows(IllegalArgumentException.class,()->new Jx3ColorTableGeometry(bounds,0,0,13,13,12,14.5,8,43));
        assertThrows(IllegalArgumentException.class,()->Jx3ColorTableGeometry.place(Double.NaN,0,121,120,500,300));
        var geometry=new Jx3ColorTableGeometry(bounds,3.5,5,13,13,14.5,14.5,8,43);
        assertThrows(IndexOutOfBoundsException.class,()->geometry.cell(43));
        assertEquals(-1,geometry.itemAt(Double.NaN,0));
    }
}
