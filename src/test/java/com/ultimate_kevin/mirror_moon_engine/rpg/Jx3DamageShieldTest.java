package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.google.gson.JsonParser;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3DamageShield;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class Jx3DamageShieldTest {
    private Jx3DamageShield resolve(double health,String buffs) {
        return Jx3DamageShield.resolve(health,20,JsonParser.parseString(buffs).getAsJsonArray());
    }
    @Test void noShieldKeepsNormalHealthScale() {
        var value=resolve(13,"[]");assertFalse(value.visible());assertEquals(.65,value.healthFraction());
    }
    @Test void partialShieldFillsAfterHealthWithoutRescalingBelowMaximum() {
        var value=resolve(10,"[{type:'SHIELD',remaining:100,value:5,stacks:1}]");
        assertEquals(.5,value.healthFraction());assertEquals(.75,value.combinedFraction());assertEquals(5,value.remaining());
    }
    @Test void overMaximumHealthAndShieldShareTheExtendedScale() {
        var value=resolve(20,"[{type:'SHIELD',remaining:100,value:20}]");
        assertEquals(.5,value.healthFraction());assertEquals(1,value.combinedFraction());
    }
    @Test void separateShieldsAccumulateWithoutMultiplyingStackCount() {
        var value=resolve(10,"[{type:'SHIELD',remaining:100,value:3,stacks:4},{type:'SHIELD',remaining:100,value:2}]");
        assertEquals(5,value.remaining());assertEquals(.75,value.combinedFraction());
    }
    @Test void expiredDepletedAndUnrelatedEffectsCannotLeaveAGhostShield() {
        var value=resolve(13,"[{type:'SHIELD',remaining:0,value:80},{type:'SHIELD',remaining:2,value:0},{type:'SHIELD',remaining:5,value:-2},{type:'RESISTANCE',remaining:30,value:40}]");
        assertFalse(value.visible());assertEquals(.65,value.healthFraction());
    }
    @Test void invalidMaximumCannotCreateNaNGeometry() {
        var value=Jx3DamageShield.resolve(0,0,null);
        assertEquals(0,value.healthFraction());assertEquals(0,value.combinedFraction());assertFalse(value.visible());
    }
}
