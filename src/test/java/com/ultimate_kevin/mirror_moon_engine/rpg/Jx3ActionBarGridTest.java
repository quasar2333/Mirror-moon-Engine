package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import org.junit.jupiter.api.Test;
import java.util.HashSet;
import static org.junit.jupiter.api.Assertions.*;

class Jx3ActionBarGridTest {
    @Test void sixteenCellsOnThreeRequestedLinesEndsWithFourCells() {
        var grid=new Jx3ActionBarGrid(16,3);
        assertEquals(6,grid.columns());assertEquals(3,grid.rows());
        assertEquals(140,grid.width());assertEquals(72,grid.height());assertEquals(4,grid.rowCount(2));
        assertEquals(12,grid.indexAt(12.5,60));assertEquals(15,grid.indexAt(81.5,60));
        assertEquals(-1,grid.indexAt(104.5,60));assertEquals(-1,grid.indexAt(127.5,60));
        assertEquals(-1,grid.indexAt(24,60));assertEquals(-1,grid.indexAt(12.5,48));
    }
    @Test void extraRequestedLinesDoNotCreateEmptyRows() {
        var grid=new Jx3ActionBarGrid(7,16);
        assertEquals(1,grid.columns());assertEquals(7,grid.rows());assertEquals(25,grid.width());assertEquals(168,grid.height());
        assertEquals(6,grid.indexAt(12.5,156));assertEquals(-1,grid.indexAt(12.5,180));
        assertThrows(IllegalArgumentException.class,()->grid.row(7));
    }
    @Test void everySupportedShapeMapsVisibleCellsOnceAndExcludesCapsAndRowGaps() {
        for(int count=1;count<=16;count++)for(int lines=1;lines<=16;lines++){
            var grid=new Jx3ActionBarGrid(count,lines);var hits=new HashSet<Integer>();
            for(int row=0;row<grid.rows();row++){
                assertEquals(-1,grid.indexAt(0,row*24+12));
                assertEquals(-1,grid.indexAt(1+grid.rowCount(row)*23,row*24+12));
                for(int column=0;column<grid.columns();column++){
                    int hit=grid.indexAt(12.5+column*23,row*24+12);
                    if(hit>=0){assertTrue(hits.add(hit));assertTrue(hit<count);assertEquals(row,grid.row(hit));assertEquals(column,grid.column(hit));}
                    assertEquals(-1,grid.indexAt(12.5+column*23,row*24+23.5));
                }
            }
            assertEquals(count,hits.size());
        }
    }
    @Test void oldPreferencesKeepDefaultShapeAndIndependentSettingsSurviveRoundTrip() {
        for(String json:new String[]{"{}","{\"customBar1\":null,\"customBar2\":null}"}){
            var layout=HudLayoutMigration.read(json);assertEquals(new Jx3ActionBarGrid(16,1),layout.customBar1.grid());assertEquals(layout.customBar1.grid(),layout.customBar2.grid());
        }
        var layout=HudLayoutMigration.read("{\"customBar1\":{\"count\":11,\"lines\":3},\"customBar2\":{\"count\":7,\"lines\":16}}");
        var saved=HudLayoutMigration.read(SkillCodec.GSON.toJson(layout));assertEquals(new Jx3ActionBarGrid(11,3),saved.customBar1.grid());assertEquals(new Jx3ActionBarGrid(7,16),saved.customBar2.grid());
        saved.reset();assertEquals(new Jx3ActionBarGrid(16,1),saved.customBar1.grid());
        for(String field:new String[]{"count","lines"})for(int value:new int[]{0,17,-1})
            assertThrows(IllegalArgumentException.class,()->HudLayoutMigration.read("{\"customBar1\":{\""+field+"\":"+value+"}}"));
    }
}
