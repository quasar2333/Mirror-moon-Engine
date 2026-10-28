package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3EquipmentSlot.*;
import static org.junit.jupiter.api.Assertions.*;

class Jx3SocketSummaryTest {
    private Jx3EquipmentCatalog.Entry equipment(int quality, int first, int second, int third) {
        return new Jx3EquipmentCatalog.Entry(6, 1, 1, Map.of("Level",Integer.toString(quality),
                "DiamondAttributeID1",Integer.toString(first),"DiamondAttributeID2",Integer.toString(second),
                "DiamondAttributeID3",Integer.toString(third)),Map.of());
    }
    @Test void unwornSavedSocketsDoNotIncreaseTheVisibleActivationTotals() throws Exception {
        var state=new Jx3SocketState();var rules=Jx3RefiningRules.bundled();
        state.replace(rules,CHEST,0,0,new Jx3SocketState.Progress(6223,43900));
        assertEquals(new Jx3SocketSummary.Total(0,0),Jx3SocketSummary.calculate(Jx3SocketRules.bundled(),Map.of(),state,false));
        assertEquals(new Jx3SocketSummary.Total(1,6),Jx3SocketSummary.calculate(Jx3SocketRules.bundled(),Map.of(CHEST,equipment(43900,729,0,0)),state,false));
        assertEquals(new Jx3SocketSummary.Total(0,0),Jx3SocketSummary.calculate(Jx3SocketRules.bundled(),Map.of(CHEST,equipment(43901,729,0,0)),state,false));
        assertEquals(new Jx3SocketSummary.Total(0,0),Jx3SocketSummary.calculate(Jx3SocketRules.bundled(),Map.of(CHEST,equipment(43900,0,0,0)),state,false));
    }
    @Test void lightAndHeavySwordShareSavedSocketsButOnlyTheActiveWornSwordIsCounted() throws Exception {
        var state=new Jx3SocketState();var rules=Jx3RefiningRules.bundled();
        state.replace(rules,MELEE_WEAPON,0,0,new Jx3SocketState.Progress(6223,43900));
        state.replace(rules,MELEE_WEAPON,1,1,new Jx3SocketState.Progress(6210,43900));
        var worn=Map.of(MELEE_WEAPON,equipment(43900,729,729,0),BIG_SWORD,equipment(43901,729,729,0));
        assertEquals(new Jx3SocketSummary.Total(2,7),Jx3SocketSummary.calculate(Jx3SocketRules.bundled(),worn,state,false));
        assertEquals(new Jx3SocketSummary.Total(0,0),Jx3SocketSummary.calculate(Jx3SocketRules.bundled(),worn,state,true));
        assertEquals(new Jx3SocketSummary.Total(0,0),Jx3SocketSummary.calculate(Jx3SocketRules.bundled(),Map.of(BIG_SWORD,equipment(1,729,729,0)),state,false));
        assertEquals(new Jx3SocketSummary.Total(2,7),Jx3SocketSummary.calculate(Jx3SocketRules.bundled(),Map.of(BIG_SWORD,equipment(1,729,729,0)),state,true));
    }
}
