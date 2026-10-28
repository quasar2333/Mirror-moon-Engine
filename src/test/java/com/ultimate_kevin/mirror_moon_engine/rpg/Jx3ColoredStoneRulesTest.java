package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class Jx3ColoredStoneRulesTest {
    private Jx3EquipmentCatalog.Entry weapon(int quality){return new Jx3EquipmentCatalog.Entry(6,367,0,Map.of("SubType","0","Level",Integer.toString(quality)),Map.of());}
    private Jx3ColoredStoneState state(int item)throws Exception{var s=new Jx3ColoredStoneState();s.mount(1,0,Jx3ColoredStoneRules.prepare(item));s.bind(1,1,new Jx3ColoredStoneState.Binding(6,367,1));return s;}
    @Test void eachCurrentStoneAttributeHasItsOwnCountAndIntensityThreshold() throws Exception {
        var s=state(75298);
        assertEquals(List.of(false,false,false),Jx3ColoredStoneRules.activation(s,weapon(43900),new Jx3SocketSummary.Total(13,108)).active());
        assertEquals(List.of(true,false,false),Jx3ColoredStoneRules.activation(s,weapon(43900),new Jx3SocketSummary.Total(14,50)).active());
        assertEquals(List.of(true,true,false),Jx3ColoredStoneRules.activation(s,weapon(43900),new Jx3SocketSummary.Total(18,107)).active());
        var result=Jx3ColoredStoneRules.activation(s,weapon(43900),new Jx3SocketSummary.Total(18,108));assertEquals(List.of(true,true,true),result.active());
        assertEquals(List.of(397d,2925d,5850d),result.attributes().stream().map(Jx3EquipmentAttributes.Attribute::minimum).toList());
    }
    @Test void missingOrOverQualityWeaponsCannotReceiveTheSavedPlanBonus() throws Exception {
        var s=state(75298);var total=new Jx3SocketSummary.Total(18,108);
        assertEquals(List.of(false,false,false),Jx3ColoredStoneRules.activation(s,weapon(43901),total).active());
        assertTrue(Jx3ColoredStoneRules.activation(s,null,total).attributes().isEmpty());
        s.bind(1,2,new Jx3ColoredStoneState.Binding(6,367,0));assertEquals(0,Jx3ColoredStoneRules.activation(s,weapon(1),total).plan());
    }
    @Test void oldSpecificColorConditionsArePreservedAsPendingInsteadOfBeingTreatedAsAllStones() throws Exception {
        var result=Jx3ColoredStoneRules.activation(state(8853),weapon(1),new Jx3SocketSummary.Total(100,1000));
        assertEquals(Set.of(2,4),result.pendingDiamondTypes());assertEquals(List.of(true,false,false),result.active());
        assertEquals(1,result.attributes().size());
    }
    @Test void originalComparisonLabelsMapToTheFourBoundedRelations() {
        assertTrue(Jx3ColoredStoneRules.compare(5,1,5));assertFalse(Jx3ColoredStoneRules.compare(6,1,5));
        assertTrue(Jx3ColoredStoneRules.compare(5,2,5));assertFalse(Jx3ColoredStoneRules.compare(6,2,5));
        assertTrue(Jx3ColoredStoneRules.compare(6,3,5));assertFalse(Jx3ColoredStoneRules.compare(4,3,5));
        assertTrue(Jx3ColoredStoneRules.compare(6,4,5));assertFalse(Jx3ColoredStoneRules.compare(5,4,5));
    }
    @Test void originalFixedPairsFeedOneScalarIntoTheExistingSkillBackendWithoutChangingSourceTextValues() throws Exception {
        var source=Jx3ColoredStoneAttributes.resolve(3670).get(0).attribute();assertEquals(118,source.minimum());assertEquals(118,source.secondMinimum());
        var activation=Jx3ColoredStoneRules.activation(state(15241),weapon(100),new Jx3SocketSummary.Total(5,10));
        var base=new CombatStats();var result=Jx3EquipmentBonuses.derive(base,activation.attributes());assertEquals(base.healingPower+118,result.stats().healingPower);
        assertEquals(118,source.secondMinimum());
        var twoParameters=new Jx3EquipmentAttributes.Attribute("atTherapyPowerBase",true,0,118,118,4,4);
        assertEquals(twoParameters,Jx3ColoredStoneAttributes.forSkillBackend(twoParameters));
    }
}
