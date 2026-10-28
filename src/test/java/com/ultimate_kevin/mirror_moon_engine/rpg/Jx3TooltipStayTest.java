package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3TooltipStay;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class Jx3TooltipStayTest {
    @Test void holdsTheVisibleEligibleTipAcrossOtherHoverAndOnlyReleasesAfterBothShiftKeys() {
        var state = new Jx3TooltipStay<String>();
        var owner = new Object(); var skin = new Object();
        state.begin(owner, skin, 800, 600);
        assertFalse(state.offer("skill A", true, 0)); state.end();
        state.key(true, true);
        state.begin(owner, skin, 800, 600);
        assertTrue(state.offer("skill B", true, 0)); state.end();
        assertEquals("skill A", state.held());
        state.key(false, true); state.key(true, false);
        assertEquals("skill A", state.held());
        state.key(false, false);
        assertNull(state.held());
    }

    @Test void absentAndIneligibleTipsCannotBeHeldButFirstEligibleTipCanOpenWhileShiftIsDown() {
        var state = new Jx3TooltipStay<String>();
        var skin = new Object();
        state.begin(null, skin, 800, 600); state.offer("gone", true, 0); state.end();
        state.begin(null, skin, 800, 600); state.end();
        state.key(true, true);
        assertNull(state.held());
        assertFalse(state.offer("plain item", false, 0));
        assertTrue(state.offer("skill", true, 0));
        assertEquals("skill", state.held());
    }

    @Test void keepsGlobalContentAcrossScenesAndResizeButClearsOnResourceOrFocusChanges() {
        var state = new Jx3TooltipStay<String>();
        var owner = new Object(); var skin = new Object();
        state.begin(owner, skin, 800, 600); state.offer("long skill", true, 125); state.key(true, true);
        assertTrue(state.scroll(-100)); assertEquals(125, state.offset());
        assertTrue(state.begin(owner, skin, 400, 300));
        state.replaceHeld("rewrapped skill", 90); assertEquals(90, state.offset());
        state.scroll(100); assertEquals(0, state.offset());
        var other = new Object(); state.begin(other, skin, 400, 300);
        assertEquals("rewrapped skill", state.held()); assertTrue(state.owns(other));
        state.offer("new scene", true, 0); assertEquals("rewrapped skill", state.held());
        state.begin(owner, new Object(), 400, 300); assertNull(state.held());
        state.offer("new resources", true, 0); state.focusLost();
        assertNull(state.held()); assertFalse(state.shiftDown());
    }
}
