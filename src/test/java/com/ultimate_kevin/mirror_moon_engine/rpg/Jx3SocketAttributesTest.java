package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class Jx3SocketAttributesTest {
    @Test void actualWornSocketJoinsItsOriginalModifierAndUsesTheOriginalUnknownPlaceholder() throws Exception {
        var assets=Jx3EquipmentAssets.installed();var item=assets.catalog().find(7,144);
        var value=assets.attributes().socketBase(item,0);assertNotNull(value);assertEquals("atTherapyPowerBase",value.type());assertEquals(156,value.minimum());
        assertEquals("治疗成效提高？",assets.attributes().describeUnknown(value,"？").get(0).text());
        assertEquals(288,Jx3SocketAttributes.apply(Jx3RefiningRules.bundled(),value,6).minimum());
        assertNull(assets.attributes().socketBase(item,1));
    }
    private Jx3EquipmentAttributes.Attribute attribute(String type, double first, double second) {
        return new Jx3EquipmentAttributes.Attribute(type, true, 1, first, first, second, second);
    }
    @Test void nativeTwoPieceFormulaUsesTruncationAndTheOriginal43900Over27800Ratio() throws Exception {
        var rules=Jx3RefiningRules.bundled();var base=attribute("atVitalityBase",100,0);
        int[] expected={0,30,61,92,123,153,184,277,410};
        for(int level=0;level<=8;level++)assertEquals(expected[level],Jx3SocketAttributes.apply(rules,base,level).minimum());
        assertEquals(100,base.minimum());
        assertNotEquals(Jx3RefiningAttributes.apply(rules,base,6),Jx3SocketAttributes.apply(rules,base,6));
    }
    @Test void nativeConversionTruncatesNegativeValuesTowardZero() throws Exception {
        assertEquals(-30,Jx3SocketAttributes.apply(Jx3RefiningRules.bundled(),attribute("atStrengthBase",-100,0),1).minimum());
        assertEquals(-184,Jx3SocketAttributes.apply(Jx3RefiningRules.bundled(),attribute("atStrengthBase",-100,0),6).minimum());
    }
    @Test void originalSharedFlagsScaleOnlyTheirDeclaredParameters() throws Exception {
        var rules=Jx3RefiningRules.bundled();var threat=Jx3SocketAttributes.apply(rules,attribute("atActiveThreatCoefficient",100,100),6);
        assertEquals(100,threat.minimum());assertEquals(184,threat.secondMinimum());
        var unsupported=attribute("atUnsupportedNativeField",100,100);
        assertSame(unsupported,Jx3SocketAttributes.apply(rules,unsupported,6));
        var base=new Jx3EquipmentAttributes.Attribute("atVitalityBase",false,1,100,100,0,0);
        assertEquals(184,Jx3SocketAttributes.apply(rules,base,6).minimum());
    }
    @Test void originalRangesRemainRangesRatherThanInventingARolledAttribute() throws Exception {
        var value=new Jx3EquipmentAttributes.Attribute("atStrengthBase",true,729,100,200,0,0);
        var scaled=Jx3SocketAttributes.apply(Jx3RefiningRules.bundled(),value,6);
        assertEquals(184,scaled.minimum());assertEquals(369,scaled.maximum());assertFalse(scaled.fixed());assertEquals(729,scaled.originalId());
    }
    @Test void malformedLevelsFractionalNativeIntegersAndOverflowAreRejected() throws Exception {
        var rules=Jx3RefiningRules.bundled();
        assertThrows(IllegalArgumentException.class,()->Jx3SocketAttributes.coefficient(-1));
        assertThrows(IllegalArgumentException.class,()->Jx3SocketAttributes.coefficient(11));
        assertThrows(IllegalArgumentException.class,()->Jx3SocketAttributes.apply(rules,attribute("atVitalityBase",.5,0),6));
        assertThrows(IllegalArgumentException.class,()->Jx3SocketAttributes.apply(rules,attribute("atVitalityBase",Integer.MAX_VALUE,0),8));
    }
}
