package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3EquipmentSlot.*;
import static org.junit.jupiter.api.Assertions.*;

class Jx3SocketRulesTest {
    private Jx3EquipmentCatalog.Entry equipment(int quality, int attribute) {
        return new Jx3EquipmentCatalog.Entry(7,100,1,Map.of("Level",Integer.toString(quality),"DiamondAttributeID1",Integer.toString(attribute)),Map.of());
    }
    @Test void everyOriginalOrdinaryStoneHasItsOwnEnchantJoinAndLevelComesFromOther() throws Exception {
        var rules=Jx3SocketRules.bundled();assertEquals(106,rules.diamondCount());
        for(var item:Jx3StoneCatalog.bundled().all())if(item.refinable()){
            int enchant=Integer.parseInt(item.effective().get("EnchantID"));
            assertEquals(item,rules.diamond(enchant));assertFalse(rules.enchant(enchant).isEmpty());
        }
        // Enchant's legacy name differs from Other's real DetailType. Do not infer levels from that label.
        assertEquals("五行石（二级）",rules.enchant(6211).get("Name"));
        assertEquals(1,rules.diamond(6211).level());assertEquals(24423,rules.diamond(6211).id());
        assertEquals(1,rules.diamond(6210).level());assertEquals(24442,rules.diamond(6210).id());
    }
    @Test void currentSeasonRejectsSameAndLowerLevelsButOldSeasonCanRenewWithALowerStone() throws Exception {
        var rules=Jx3SocketRules.bundled();
        var empty=Jx3SocketState.EMPTY;
        var sixth=rules.prepare(CHEST,0,empty,24447);
        assertEquals(43900,sixth.quality());assertEquals(6,rules.diamond(sixth.enchant()).level());
        assertThrows(IllegalArgumentException.class,()->rules.prepare(CHEST,0,sixth,24442));
        assertThrows(IllegalArgumentException.class,()->rules.prepare(CHEST,0,sixth,24428));
        var seventh=rules.prepare(CHEST,0,sixth,24448);assertEquals(7,rules.diamond(seventh.enchant()).level());
        var renewal=rules.prepare(CHEST,0,new Jx3SocketState.Progress(sixth.enchant(),22000),24442);
        assertEquals(new Jx3SocketState.Progress(6210,43900),renewal);
        assertEquals(renewal,rules.prepare(CHEST,0,new Jx3SocketState.Progress(sixth.enchant(),0),24442));
    }
    @Test void nativeHolesExcludeRingsArrowAndFaultyMaterials() throws Exception {
        var rules=Jx3SocketRules.bundled();assertEquals(43900,rules.socket(BIG_SWORD,2).maximumQuality());
        assertThrows(IllegalArgumentException.class,()->rules.prepare(LEFT_RING,0,Jx3SocketState.EMPTY,24442));
        assertThrows(IllegalArgumentException.class,()->rules.prepare(RIGHT_RING,0,Jx3SocketState.EMPTY,24442));
        assertThrows(IllegalArgumentException.class,()->rules.prepare(ARROW,0,Jx3SocketState.EMPTY,24442));
        assertThrows(IllegalArgumentException.class,()->rules.prepare(CHEST,2,Jx3SocketState.EMPTY,24442));
        assertThrows(IllegalArgumentException.class,()->rules.prepare(CHEST,0,Jx3SocketState.EMPTY,6413));
    }
    @Test void storedBoxProgressAppliesOnlyWhenTheActualWornItemHasAnEligibleSocket() throws Exception {
        var rules=Jx3SocketRules.bundled();var progress=new Jx3SocketState.Progress(6223,43900);
        assertEquals(6,rules.effectiveLevel(equipment(43900,729),0,progress));
        assertEquals(0,rules.effectiveLevel(equipment(43901,729),0,progress));
        assertEquals(0,rules.effectiveLevel(equipment(43900,0),0,progress));
        assertEquals(0,rules.effectiveLevel(equipment(43900,729),0,Jx3SocketState.EMPTY));
        assertEquals(43900,progress.quality());assertEquals(6223,progress.enchant());
    }
    @Test void unavailableSavedSourceCannotBeSilentlyReplaced() throws Exception {
        assertThrows(IllegalArgumentException.class,()->Jx3SocketRules.bundled().prepare(CHEST,0,new Jx3SocketState.Progress(999999,43900),24442));
    }
}
