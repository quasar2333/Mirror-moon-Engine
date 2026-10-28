package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3PixelScroll;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class Jx3PixelScrollTest {
    private static Jx3PixelScroll menu(int step) { return new Jx3PixelScroll(30, 10, 24, 10, step); }

    @Test void oneSourceStepKeepsBothPartialRowsAndMatchesTheirHitRegions() {
        var scroll = menu(1);
        assertEquals(10, scroll.sourceOffset());
        assertEquals(0, scroll.firstRow());
        assertEquals(11, scroll.lastRowExclusive());
        assertEquals(-10, scroll.rowTop(0));
        assertEquals(0, scroll.rowAt(0));
        assertEquals(0, scroll.rowAt(13.99));
        assertEquals(1, scroll.rowAt(14));
        assertEquals(10, scroll.rowAt(239.99));
        assertEquals(-1, scroll.rowAt(240));
    }

    @Test void eightStepPageMovesEightySourcePixelsInsteadOfEightOrTenRows() {
        var scroll = menu(8);
        assertEquals(80, scroll.sourceOffset());
        assertEquals(3, scroll.firstRow());
        assertEquals(-8, scroll.rowTop(3));
        assertEquals(14, scroll.lastRowExclusive());
    }

    @Test void rangeUsesCeilingAndKeepsOriginalSmallEndRemainder() {
        var scroll = new Jx3PixelScroll(14, 7, 24, 10, 999);
        assertEquals(17, scroll.maximum());
        assertEquals(170, scroll.sourceOffset());
        assertEquals(7, scroll.firstRow());
        assertEquals(13, scroll.rowAt(165.9));
        assertEquals(-1, scroll.rowAt(166));
        assertEquals(-1, scroll.rowAt(167.9));
    }

    @Test void keyboardRevealFullyShowsSelectedRowWithoutDiscardingAnAlreadyVisibleOffset() {
        var scroll = menu(1);
        assertEquals(0, scroll.reveal(0).position());
        assertEquals(1, scroll.reveal(1).position());
        assertEquals(3, scroll.reveal(10).position());
        assertEquals(48, scroll.reveal(29).position());
        assertEquals(0, menu(48).reveal(0).position());
    }

    @Test void nativeOffsetChangesAndShortListsClampWithoutAnEmptyExtraRow() {
        assertEquals(7, menu(0).atNativeOffset(3).position());
        var whole = new Jx3PixelScroll(2, 2, 24, 10, 8);
        assertEquals(0, whole.maximum());
        assertEquals(0, whole.position());
        assertEquals(2, whole.lastRowExclusive());
        assertEquals(1, whole.rowAt(47.99));
    }

    @Test void invalidOrOverflowingContentIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new Jx3PixelScroll(1, 2, 24, 10, 0));
        assertThrows(IllegalArgumentException.class, () -> new Jx3PixelScroll(30, 10, 24, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new Jx3PixelScroll(Integer.MAX_VALUE, 10, 24, 10, 0));
    }
}
