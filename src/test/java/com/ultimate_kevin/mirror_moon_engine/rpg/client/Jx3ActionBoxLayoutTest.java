package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class Jx3ActionBoxLayoutTest {
    @Test void fortyFourPixelBoxAndTwoPixelGapKeepHalfPixelOrigin(){
        assertEquals(new Jx3ControlLayout.Box(1.5,1,22,22),Jx3ActionBoxLayout.object(0));
        assertEquals(new Jx3ControlLayout.Box(24.5,1,22,22),Jx3ActionBoxLayout.object(1));
        assertEquals(0,Jx3ActionBoxLayout.column(1.5,1,16));
        assertEquals(0,Jx3ActionBoxLayout.column(23.499,22.999,16));
        assertEquals(-1,Jx3ActionBoxLayout.column(23.5,12,16));
        assertEquals(-1,Jx3ActionBoxLayout.column(24.499,12,16));
        assertEquals(1,Jx3ActionBoxLayout.column(24.5,12,16));
        assertEquals(-1,Jx3ActionBoxLayout.column(2,.999,16));
        assertEquals(-1,Jx3ActionBoxLayout.column(2,23,16));
        assertEquals(-1,Jx3ActionBoxLayout.column(368.5,12,16));
    }
    @Test void keyCountAndCooldownHaveSeparateOriginalBounds(){
        assertEquals(new Jx3ControlLayout.Box(1.5,1,22,10),Jx3ActionBoxLayout.key(0));
        assertEquals(new Jx3ControlLayout.Box(1.5,14,22,10),Jx3ActionBoxLayout.count(0));
        assertEquals(new Jx3ControlLayout.Box(2,1.5,22,22),Jx3ActionBoxLayout.cooldownText(0));
    }
    @Test void finalFourSecondsFlashOnlyDuringSecondHalfOfEachSecond(){
        assertEquals(23,Jx3ActionBoxLayout.cooldownFont(80));
        assertEquals(235,Jx3ActionBoxLayout.cooldownFont(79.99));
        assertEquals(23,Jx3ActionBoxLayout.cooldownFont(70));
        assertEquals(235,Jx3ActionBoxLayout.cooldownFont(70.01));
        assertEquals(23,Jx3ActionBoxLayout.cooldownFont(60));
        assertEquals(235,Jx3ActionBoxLayout.cooldownFont(19));
        assertEquals(23,Jx3ActionBoxLayout.cooldownFont(10));
        assertEquals(23,Jx3ActionBoxLayout.cooldownFont(0));
    }
}
