package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3PopupGeometry;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class Jx3PopupGeometryTest {
    @Test void lowerRightMenuReversesAroundItsAnchor() {
        var menu = Jx3PopupGeometry.place(780, 590, 30, 10, 12, 3, false, 800, 600);
        assertEquals(740, menu.x()); assertEquals(544, menu.y());
        assertEquals(40, menu.width()); assertEquals(46, menu.height());
    }

    @Test void topFacingToolMenuUsesItsActualHeight() {
        var menu = Jx3PopupGeometry.place(200, 300, 36, 10, 12, 4, true, 800, 600);
        assertEquals(242, menu.y()); assertEquals(200, menu.x()); assertEquals(12, menu.rowHeight());
    }

    @Test void paddingAndExactRowBoundaryCannotDispatchAnAdjacentAction() {
        var menu = Jx3PopupGeometry.place(100, 100, 30, 10, 12, 3, false, 800, 600);
        assertEquals(-1, menu.itemAt(104, 111)); assertEquals(-1, menu.itemAt(105, 104.999));
        assertEquals(0, menu.itemAt(105, 116.999)); assertEquals(1, menu.itemAt(105, 117));
        assertEquals(-1, menu.itemAt(135, 120)); assertEquals(-1, menu.itemAt(110, 141));
    }

    @Test void minimumWidthAndSmallViewportFallbackRetainReachableRows() {
        var menu = Jx3PopupGeometry.place(20, 20, 30, 70, 12, 3, false, 80, 60);
        assertEquals(10, menu.x()); assertEquals(14, menu.y()); assertEquals(70, menu.width());
        assertEquals(2, menu.itemAt(60, 45));
    }
}
