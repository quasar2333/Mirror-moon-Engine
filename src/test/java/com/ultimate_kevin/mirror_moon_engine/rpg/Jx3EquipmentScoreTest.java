package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3EquipmentSlot.*;

class Jx3EquipmentScoreTest {
    @Test void originalFourteenSlotDefinitionsProduceActualScoreAndRingRemoval()throws Exception{
        var catalog=Jx3EquipmentAssets.installed().catalog();var worn=new EnumMap<Jx3EquipmentSlot,Jx3EquipmentCatalog.Entry>(Jx3EquipmentSlot.class);
        for(var slot:Jx3EquipmentSlot.values()){
            int table=switch(slot){case HELM,CHEST,PANTS,BOOTS,BANGLE,WAIST->7;case AMULET,PENDANT,LEFT_RING,RIGHT_RING->8;default->6;};
            int id=switch(slot){case HELM->261;case CHEST,MELEE_WEAPON,BIG_SWORD->1;case PANTS->2;case BOOTS->3;case WAIST->4;case BANGLE->5;case AMULET->254;case PENDANT->125;case LEFT_RING,RIGHT_RING->370;case RANGE_WEAPON->177;case ARROW->100;};
            worn.put(slot,catalog.find(table,id));
        }
        assertEquals(8034,Jx3EquipmentScore.calculate(worn,true,true).base());worn.remove(LEFT_RING);
        assertEquals(7975,Jx3EquipmentScore.calculate(worn,true,true).total());
        worn.put(LEFT_RING,catalog.find(8,370));worn.put(MELEE_WEAPON,catalog.find(6,613));
        assertEquals(8898,Jx3EquipmentScore.calculate(worn,true,true).base());assertEquals(9762,Jx3EquipmentScore.calculate(worn,false,true).base());
    }
    @Test void twoWeaponHalvesAccumulateBeforeTheOriginalGetterTruncates(){
        var odd=new Jx3EquipmentCatalog.Entry(6,1,0,Map.of("Genre","0","SubType","0","Quality","1","Level","1"),Map.of());
        assertEquals(1,Jx3EquipmentScore.baseScore(odd));
        assertEquals(1,Jx3EquipmentScore.calculate(Map.of(MELEE_WEAPON,odd,BIG_SWORD,odd),true,true).base());
        assertEquals(0,Jx3EquipmentScore.calculate(Map.of(MELEE_WEAPON,odd),true,true).base());
        assertFalse(Jx3EquipmentScore.calculate(Map.of(MELEE_WEAPON,odd),true,false).available());
        assertEquals(0,Jx3EquipmentScore.calculate(Map.of(),false,true).total());
    }
    @Test void originalBadgeBoundariesAndInvalidDefinitionsAreExplicit(){
        int[] scores={0,999,1000,1999,2000,2999,3000,3499,3500,3999,4000,4999,5000,8034,451026};
        int[] frames={17,17,18,18,19,19,20,20,21,21,22,22,23,23,23};
        for(int i=0;i<scores.length;i++)assertEquals(frames[i],Jx3EquipmentScore.badgeFrame(scores[i]));
        var invalid=new Jx3EquipmentCatalog.Entry(7,1,0,Map.of("Genre","0","SubType","3","Quality","6","Level","42"),Map.of());
        assertThrows(IllegalArgumentException.class,()->Jx3EquipmentScore.baseScore(invalid));
        assertThrows(IllegalArgumentException.class,()->Jx3EquipmentScore.badgeFrame(-1));
    }
}
