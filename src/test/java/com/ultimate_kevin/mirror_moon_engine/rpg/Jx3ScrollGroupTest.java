package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3PopupGeometry;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3ScrollGroup;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class Jx3ScrollGroupTest {
    @Test void dividerHeightsAccumulateInSourcePixelsWithoutPerRowRounding() {
        var group = new Jx3ScrollGroup(new int[]{24,17,24,17,24}, 106, 10);
        assertEquals(106, group.totalHeight());
        assertEquals(41, group.rowTop(2));
        assertEquals(82, group.rowTop(4));
        assertEquals(1, group.rowAt(24));
        assertEquals(2, group.rowAt(41));
    }

    @Test void scrollingKeepsStableIndicesAndClipsBothEdgeItems() {
        var group = new Jx3ScrollGroup(new int[]{24,17,24,17,24}, 60, 10).atStep(1);
        assertEquals(-10, group.rowTop(0));
        assertEquals(0, group.rowAt(0));
        assertEquals(1, group.rowAt(14));
        assertEquals(2, group.rowAt(31));
        assertEquals(3, group.rowAt(59));
        assertTrue(group.visible(0));
        assertTrue(group.visible(3));
        assertFalse(group.visible(4));
        assertEquals(-1, group.rowAt(60));
    }

    @Test void ceilingRangeRetainsOriginalShortEmptyTailWithoutAFalseClick() {
        var group = new Jx3ScrollGroup(new int[]{24,17,24}, 40, 10).atStep(99);
        assertEquals(3, group.maximum());
        assertEquals(30, group.sourceOffset());
        assertEquals(2, group.rowAt(34.9));
        assertEquals(-1, group.rowAt(35));
    }

    @Test void callerArraysCannotChangeStoredGeometryAndEmptyMenusStayBounded() {
        int[] heights = {24,17};
        var group = new Jx3ScrollGroup(heights, 20, 10);
        heights[0] = 1;
        assertEquals(24, group.rowHeight(0));
        assertEquals(0, group.position());
        assertEquals(3, group.atStep(3).position());
        var empty = new Jx3ScrollGroup(new int[0], 100, 10);
        assertEquals(0, empty.maximum());
        assertEquals(-1, empty.rowAt(0));
    }

    @Test void popupContentUsesOriginalAvailableSpaceOnEitherSide() {
        assertEquals(90, Jx3PopupGeometry.contentHeight(100, 500, true, 300));
        assertEquals(185, Jx3PopupGeometry.contentHeight(100, 500, false, 300));
        assertEquals(240, Jx3PopupGeometry.contentHeight(250, 500, false, 300));
        assertEquals(24, Jx3PopupGeometry.contentHeight(100, 24, false, 300));
        assertEquals(0, Jx3PopupGeometry.contentHeight(0, 24, true, 300));
    }

    @Test void invalidHeightsAndOverflowAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new Jx3ScrollGroup(new int[]{0}, 10, 10));
        assertThrows(IllegalArgumentException.class, () -> new Jx3ScrollGroup(new int[]{Integer.MAX_VALUE}, 10, 10));
        assertThrows(IllegalArgumentException.class, () -> new Jx3ScrollGroup(new int[]{24}, -1, 10));
    }
}
