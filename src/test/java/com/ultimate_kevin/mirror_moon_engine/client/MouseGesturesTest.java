package com.ultimate_kevin.mirror_moon_engine.client;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MouseGesturesTest {
    private final MouseGestures gestures = new MouseGestures();

    @Test
    void quickClickAllowsSmallHandJitterAndFiresOnlyOnceOnRelease() {
        gestures.press(MouseGestures.LEFT, 100, 100, 1000);
        gestures.move(103, 102, 1080);
        assertFalse(gestures.isDragging());
        assertTrue(gestures.release(MouseGestures.LEFT, 102, 101, 1150));
        assertFalse(gestures.release(MouseGestures.LEFT, 102, 101, 1151));
    }

    @Test
    void fastDragDoesNotWaitForTheHoldTimerOrClickOnRelease() {
        gestures.press(MouseGestures.LEFT, 100, 100, 1000);
        gestures.move(106, 100, 1001);
        assertTrue(gestures.isDragging(MouseGestures.LEFT));
        assertFalse(gestures.release(MouseGestures.LEFT, 106, 100, 1010));
        assertFalse(gestures.isDragging());
    }

    @Test
    void draggingBackToThePressLocationCannotBecomeAClick() {
        gestures.press(MouseGestures.LEFT, 10, 10, 0);
        gestures.move(30, 10, 10);
        gestures.move(10, 10, 20);
        assertFalse(gestures.release(MouseGestures.LEFT, 10, 10, 30));
    }

    @Test
    void longPressWithoutAnyCursorEventEntersDragAtTheBoundary() {
        gestures.press(MouseGestures.RIGHT, 10, 10, 1000);
        gestures.advanceTime(1199);
        assertFalse(gestures.isDragging());
        gestures.advanceTime(1200);
        assertTrue(gestures.isDragging(MouseGestures.RIGHT));
        assertFalse(gestures.release(MouseGestures.RIGHT, 10, 10, 1200));
    }

    @Test
    void releaseChecksDistanceAndTimeEvenWithoutIntermediateEvents() {
        gestures.press(MouseGestures.RIGHT, 0, 0, 0);
        assertFalse(gestures.release(MouseGestures.RIGHT, 4, 5, 20));
        gestures.press(MouseGestures.RIGHT, 0, 0, 1000);
        assertFalse(gestures.release(MouseGestures.RIGHT, 0, 0, 1400));
    }

    @Test
    void chordedButtonsNeverGenerateClicksRegardlessOfReleaseOrder() {
        for (int first : new int[]{MouseGestures.LEFT, MouseGestures.RIGHT}) {
            gestures.press(MouseGestures.LEFT, 0, 0, 0);
            gestures.press(MouseGestures.RIGHT, 0, 0, 1);
            assertTrue(gestures.isDragging(MouseGestures.RIGHT));
            assertFalse(gestures.release(first, 0, 0, 2));
            assertTrue(gestures.isDragging(1 - first));
            assertFalse(gestures.release(1 - first, 0, 0, 3));
            assertFalse(gestures.isDragging());
        }
    }

    @Test
    void focusOrModeResetDiscardsTheOldGestureAndAllowsANewClick() {
        gestures.press(MouseGestures.LEFT, 0, 0, 0);
        gestures.move(80, 0, 5);
        gestures.reset();
        assertFalse(gestures.isDragging());
        assertFalse(gestures.release(MouseGestures.LEFT, 0, 0, 10));
        gestures.press(MouseGestures.LEFT, 0, 0, 20);
        assertTrue(gestures.release(MouseGestures.LEFT, 0, 0, 30));
    }

    @Test
    void middleCameraChordSuppressesPendingClicks() {
        gestures.press(MouseGestures.LEFT, 0, 0, 0);
        gestures.cancelClicks();
        assertFalse(gestures.release(MouseGestures.LEFT, 0, 0, 20));
    }

    @Test
    void duplicatePressCannotRestartTheTimer() {
        gestures.press(MouseGestures.RIGHT, 10, 10, 0);
        gestures.press(MouseGestures.RIGHT, 10, 10, 150);
        assertFalse(gestures.release(MouseGestures.RIGHT, 10, 10, 200));
    }
}
