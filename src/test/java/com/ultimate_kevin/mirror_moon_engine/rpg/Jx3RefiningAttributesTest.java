package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class Jx3RefiningAttributesTest {
    private static Jx3EquipmentAttributes.Attribute attribute(String type,boolean magic,double first,double second) {
        return new Jx3EquipmentAttributes.Attribute(type,magic,1,first,first,second,second);
    }
    private static Jx3EquipmentCatalog.Entry equipment(int maximum,int itemLevel) {
        return new Jx3EquipmentCatalog.Entry(6,1,1,Map.of("Genre","0","SubType","0","Quality","4",
                "Level",Integer.toString(itemLevel),"MaxStrengthLevel",Integer.toString(maximum)),Map.of());
    }
    @Test void actualMagicPathUsesItsOwnNineCoefficientsAndNativeHalfUpRounding() throws Exception {
        var rules=Jx3RefiningRules.bundled();var original=attribute("atVitalityBase",true,100,0);
        double[] expected={100,101,101,102,104,106,108,110,112};
        for(int level=0;level<expected.length;level++)assertEquals(expected[level],Jx3RefiningAttributes.apply(rules,original,level).minimum());
        assertEquals(100,original.minimum());
        assertEquals(-107,Jx3RefiningAttributes.apply(rules,attribute("atStrengthBase",true,-100,0),6).minimum());
    }
    @Test void flagsApplyIndependentlyAndNativeBaseAttributesRemainUntouched() throws Exception {
        var rules=Jx3RefiningRules.bundled();var base=attribute("atPhysicsShieldBase",false,100,0);
        assertSame(base,Jx3RefiningAttributes.apply(rules,base,6));
        var threat=Jx3RefiningAttributes.apply(rules,attribute("atActiveThreatCoefficient",true,100,100),6);
        assertEquals(100,threat.minimum());assertEquals(108,threat.secondMinimum());
        var unsupported=attribute("atUnsupportedNativeField",true,100,100);
        assertSame(unsupported,Jx3RefiningAttributes.apply(rules,unsupported,6));
    }
    @Test void originalRangesRemainRangesAndIntegerBoundsAreEnforced() throws Exception {
        var rules=Jx3RefiningRules.bundled();
        var range=new Jx3EquipmentAttributes.Attribute("atStrengthBase",true,1,100,200,0,0);
        var result=Jx3RefiningAttributes.apply(rules,range,6);
        assertEquals(108,result.minimum());assertEquals(215,result.maximum());assertFalse(result.fixed());
        assertThrows(IllegalArgumentException.class,()->Jx3RefiningAttributes.apply(rules,range,9));
        assertThrows(IllegalArgumentException.class,()->Jx3RefiningAttributes.apply(rules,attribute("atStrengthBase",true,.1,0),6));
        assertThrows(IllegalArgumentException.class,()->Jx3RefiningAttributes.apply(rules,attribute("atStrengthBase",true,Integer.MAX_VALUE,0),8));
    }
    @Test void existingSlotQualityAppliesToEligibleOldEquipmentAndClampsToItemMaximum() {
        var item=equipment(6,7000);
        assertEquals(6,Jx3RefiningAttributes.effectiveLevel(item,new Jx3RefiningRules.Progress(8,27800),0));
        assertEquals(0,Jx3RefiningAttributes.effectiveLevel(item,new Jx3RefiningRules.Progress(8,6999),0));
        assertEquals(3,Jx3RefiningAttributes.effectiveLevel(item,new Jx3RefiningRules.Progress(2,43900),3));
        assertThrows(IllegalArgumentException.class,()->Jx3RefiningAttributes.effectiveLevel(item,new Jx3RefiningRules.Progress(8,43900),7));
    }
    @Test void originalStrengthScoreUsesTheRawProductAndBothWeaponHalves() {
        var item=equipment(8,42500);
        assertEquals(11383,Jx3EquipmentScore.strengthScore(item,8));
        var worn=Map.of(Jx3EquipmentSlot.MELEE_WEAPON,item,Jx3EquipmentSlot.BIG_SWORD,item);
        var levels=Map.of(Jx3EquipmentSlot.MELEE_WEAPON,8,Jx3EquipmentSlot.BIG_SWORD,8);
        var score=Jx3EquipmentScore.calculate(worn,levels,true,true);
        assertEquals(91800,score.base());assertEquals(11383,score.strength());assertEquals(103183,score.total());
        assertEquals(11383,score.snapshot().get("strength"));
        assertThrows(IllegalArgumentException.class,()->Jx3EquipmentScore.strengthScore(item,9));
    }
    @Test void originalAttributeTextUsesDefaultAndSecondParameterStrengthExpressions() throws Exception {
        var attributes=Jx3EquipmentAssets.installed().attributes();var rules=Jx3RefiningRules.bundled();
        var vitality=attribute("atVitalityBase",true,19105,0);
        assertEquals("1433",attributes.strengthDifference(vitality,Jx3RefiningAttributes.apply(rules,vitality,6)));
        var threat=attribute("atActiveThreatCoefficient",true,100,100);
        assertEquals("0.8%",attributes.strengthDifference(threat,Jx3RefiningAttributes.apply(rules,threat,6)));
        assertEquals("",attributes.strengthDifference(vitality,vitality));
    }
}
