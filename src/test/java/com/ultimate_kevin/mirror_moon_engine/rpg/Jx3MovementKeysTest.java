package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3MovementKeys;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class Jx3MovementKeysTest {
    @Test void heldMovementSurvivesOpeningAndTypingInAWindowUntilReleased() {
        var keys=new Jx3MovementKeys();keys.press(87,17,false);keys.press(87,17,true);
        assertTrue(keys.down((key,scan)->key==87));
        keys.release(87,17);assertFalse(keys.down((key,scan)->key==87));
    }
    @Test void typedMovementLettersDoNotStartWalkingAfterTextFocusChanges() {
        var keys=new Jx3MovementKeys();keys.press(87,17,true);keys.press(87,17,false);
        assertFalse(keys.down((key,scan)->key==87));
        keys.release(87,17);keys.press(87,17,false);assertTrue(keys.down((key,scan)->key==87));
    }
    @Test void remappedAndScanCodeKeysRemainIndependentAndFocusLossClearsAll() {
        var keys=new Jx3MovementKeys();keys.press(65,30,false);keys.press(-1,77,false);
        assertTrue(keys.down((key,scan)->scan==77));keys.release(65,30);
        assertFalse(keys.down((key,scan)->key==65));assertTrue(keys.down((key,scan)->scan==77));
        keys.clear();assertFalse(keys.down((key,scan)->true));
    }
}
