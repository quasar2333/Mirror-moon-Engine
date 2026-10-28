package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class Jx3ForceNameColorTest {
    @Test void selfAndPartyPrecedeOtherForceRelations() {
        assertEquals(0xFFFFFF00,Jx3ForceNameColor.resolve(true,true,true,true,true,true,true));
        assertEquals(0xFF7E7EFF,Jx3ForceNameColor.resolve(false,true,true,true,true,true,true));
        assertEquals(0xFF00C848,Jx3ForceNameColor.resolve(false,false,true,true,true,true,true));
    }

    @Test void enemyPrecedesNeutralAndAllyAndOnlyHostileColorsUseSoftMode() {
        assertEquals(0xFFFF0000,Jx3ForceNameColor.resolve(false,false,false,true,true,true,false));
        assertEquals(0xFFFF5656,Jx3ForceNameColor.resolve(false,false,false,true,true,true,true));
        assertEquals(0xFFFFFF00,Jx3ForceNameColor.resolve(false,false,false,false,true,true,true));
        assertEquals(0xFF00C848,Jx3ForceNameColor.resolve(false,false,false,false,false,true,true));
        assertEquals(0xFFFF0000,Jx3ForceNameColor.resolve(false,false,false,false,false,false,false));
        assertEquals(0xFFFF5656,Jx3ForceNameColor.resolve(false,false,false,false,false,false,true));
    }
}
