package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3ScrollGeometry;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class Jx3ScrollGeometryTest {
    private static Jx3ScrollGeometry menu(int position) {
        return Jx3ScrollGeometry.vertical(199, 20, 1, 130, 20, 10, position, true, true, 13);
    }

    @Test void proportionalThumbReachesBothEndsWithoutLosingGrabPoint() {
        var start = menu(0);
        assertEquals(130d / 3, start.thumb().height(), 1e-9);
        assertEquals(20, start.thumb().y());
        var end = menu(20);
        assertEquals(150, end.thumb().y() + end.thumb().height(), 1e-9);
        assertEquals(10, start.draggedPosition(20 + (130 - 130d / 3) / 2 + 7, 7));
        assertEquals(10, start.draggedPosition(20 + (130 - 130d / 3) * .525 + 7, 7));
        assertEquals(0, end.draggedPosition(-1000, 7));
        assertEquals(20, start.draggedPosition(1000, 7));
    }

    @Test void trackClickPagesAndClampsRatherThanJumpingThumbToPointer() {
        var middle = menu(10);
        assertEquals(0, middle.pagedPosition(20));
        assertEquals(20, middle.pagedPosition(149));
        assertEquals(10, middle.pagedPosition(middle.thumb().y() + 1));
        assertEquals(20, menu(17).pagedPosition(149));
    }

    @Test void hiddenAndFullTrackThumbsHaveNoDivisionByZero() {
        var hidden = Jx3ScrollGeometry.vertical(0, 0, 1, 80, 0, 8, 7, true, true, 13);
        assertNull(hidden.thumb());
        assertEquals(0, hidden.position());
        assertEquals(0, hidden.draggedPosition(50, 1));
        var full = Jx3ScrollGeometry.vertical(0, 0, 1, 80, 0, 0, 0, false, true, 13);
        assertEquals(80, full.thumb().height());
        assertEquals(0, full.draggedPosition(50, 1));
    }

    @Test void fractionalScaleKeepsNarrowHitRegionAndThumbInSameCoordinates() {
        var thumb = menu(10).thumb().scaled(.75);
        assertEquals(.75, thumb.width());
        assertTrue(thumb.contains(thumb.x() + .375, thumb.y() + 2));
        assertFalse(thumb.contains(thumb.x() + .75, thumb.y() + 2));
        assertEquals(199d * .75, thumb.x());
    }

    @Test void zeroPageUsesOriginalFallbackAndFixedThumbCanBeKept() {
        assertEquals(10, Jx3ScrollGeometry.vertical(0, 0, 2, 100, 10, 0, 0, false, true, 26).thumb().height());
        assertEquals(26, Jx3ScrollGeometry.vertical(0, 0, 2, 100, 10, 8, 0, false, false, 26).thumb().height());
        assertThrows(IllegalArgumentException.class, () -> Jx3ScrollGeometry.vertical(0, 0, 2, Double.NaN, 10, 8, 0, true, true, 26));
    }
}
