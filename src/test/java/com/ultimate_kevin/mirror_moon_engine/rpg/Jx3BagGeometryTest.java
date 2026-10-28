package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3BagGeometry;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class Jx3BagGeometryTest {
    @Test void originalCompactModeKeepsGroupIdentityAndExcludesSwitchedOffBags(){
        var compact=Jx3BagGeometry.original(330,45,true,List.of(60,32,12),List.of(false,true,false));
        assertEquals(32,compact.cells().size());assertTrue(compact.cells().stream().allMatch(cell->cell.bag()==1));
        assertEquals(0,compact.cells().get(0).index());assertEquals(31,compact.cells().get(31).index());
        assertTrue(Jx3BagGeometry.original(330,45,true,List.of(60,32,12),List.of(false,false,false)).cells().isEmpty());
    }
    @Test void originalNormalBagUsesActualContentInsetAndExpandedOrCollapsedSpacing() {
        var open=Jx3BagGeometry.original(330,45,false,List.of(24,32),List.of(true,true));
        assertEquals(7,open.columns());assertEquals(10,open.cells().get(0).x());assertEquals(30,open.cells().get(0).y());
        assertEquals(228,open.headers().get(1).y());
        var closed=Jx3BagGeometry.original(330,45,false,List.of(24,32),List.of(false,true));
        assertEquals(45,closed.headers().get(1).y());assertEquals(75,closed.cells().get(0).y());
    }
    @Test void compactKeepsEveryBagCellInOneContinuousGrid() {
        var result=Jx3BagGeometry.arrange(330,45,25,true,List.of(24,12),List.of(false,false));
        assertEquals(36,result.cells().size());
        assertEquals(7,result.columns());
        assertTrue(result.headers().isEmpty());
        assertEquals(270,result.height());
        assertEquals(new Jx3BagGeometry.Cell(1,0,135,135),result.cells().get(24));
    }
    @Test void collapsingOneBagKeepsItsHeaderAndOtherBagContents() {
        var result=Jx3BagGeometry.arrange(330,45,25,false,List.of(24,12),List.of(false,true));
        assertEquals(2,result.headers().size());
        assertEquals(12,result.cells().size());
        assertEquals(30,result.headers().get(1).y());
        assertEquals(55,result.cells().get(0).y());
        assertTrue(result.cells().stream().allMatch(cell->cell.bag()==1));
    }
    @Test void resizingChangesColumnsWithoutLosingBagCellIdentity() {
        var narrow=Jx3BagGeometry.arrange(330,45,25,true,List.of(24,48,0,16),List.of(true,true,true,true));
        var wide=Jx3BagGeometry.arrange(510,45,25,true,List.of(24,48,0,16),List.of(true,true,true,true));
        assertEquals(narrow.cells().stream().map(cell->List.of(cell.bag(),cell.index())).toList(),
                wide.cells().stream().map(cell->List.of(cell.bag(),cell.index())).toList());
        assertTrue(wide.height()<narrow.height());
    }
}
