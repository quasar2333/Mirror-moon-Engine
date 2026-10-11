package com.ultimate_kevin.mirror_moon_engine.client;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PrimaryActionStateTest {
    @Test
    void noActionExistsUntilTheSeparateActionKeyIsPressed() {
        var state = new PrimaryActionState<String>();
        assertNull(state.target());
        assertFalse(state.canMine());
    }

    @Test
    void clearingSelectionDuringAnAttackHoldDoesNotStartMining() {
        var state = new PrimaryActionState<String>();
        String selection = "creature A";
        state.begin(selection);
        selection = null;
        assertEquals("creature A", state.target());
        assertFalse(state.canMine());
        state.end();
        assertFalse(state.canMine());
        state.begin(selection);
        assertTrue(state.canMine());
    }

    @Test
    void selectingAnotherCreatureOnlyChangesTheNextActionPress() {
        var state = new PrimaryActionState<String>();
        state.begin("creature A");
        String nextSelection = "creature B";
        assertEquals("creature A", state.target());
        state.end();
        state.begin(nextSelection);
        assertEquals("creature B", state.target());
        assertFalse(state.canMine());
    }

    @Test
    void endingMiningClearsTheIntentAcrossMenuAndCameraTransitions() {
        var state = new PrimaryActionState<String>();
        state.begin(null);
        assertTrue(state.canMine());
        state.end();
        assertFalse(state.canMine());
        assertNull(state.target());
    }
}
