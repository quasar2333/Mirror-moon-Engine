package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.CombatMath;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class Jx3EquipmentRatingsTest {
    private static Jx3EquipmentAttributes.Attribute bonus(String type,double value){return new Jx3EquipmentAttributes.Attribute(type,true,1,value,value,0,0);}
    private static CombatStats base(){var b=new CombatStats();b.level=130;b.critChance=0;return b;}
    private static SkillDefinition.Effect effect(){var e=new SkillDefinition.Effect();e.amount=100;e.coefficient=0;e.damageKind=SkillDefinition.DamageKind.PHYSICAL;return e;}
    private static RpgRules rules(){var r=new RpgRules();r.levelCompression=0;return r;}
    @Test void originalLevelBoundariesAndRateUnitsMatchTheSourceCurve(){
        int[] levels={1,15,16,90,91,95,96,100,101,110,111,120,121,130};
        double[] expected={50,50,54,350,435,775,960,1700,1905,3750,4200,8250,9405,19800};
        for(int i=0;i<levels.length;i++)assertEquals(expected[i],Jx3RatingRules.levelFactor(levels[i]));
        assertEquals(1,Jx3RatingRules.critical(197703,130),1e-12);assertEquals(1,Jx3RatingRules.overcome(225957.6,130),1e-12);
        assertEquals(1,Jx3RatingRules.strain(133333.2,130),1e-12);assertEquals(.25,Jx3RatingRules.haste(1000000,130));
        assertThrows(IllegalArgumentException.class,()->Jx3RatingRules.levelFactor(0));
    }
    @Test void physicalCriticalRatingCannotTurnMagicOrHealingIntoCriticalHits(){
        var b=base();String saved=SkillCodec.GSON.toJson(b);var s=Jx3EquipmentBonuses.derive(b,List.of(bonus("atPhysicsCriticalStrike",197703),bonus("atPhysicsCriticalDamagePowerBase",145688.4))).stats();
        var e=effect();assertEquals(300,CombatMath.damage(e,s,new CombatStats(),rules(),false,false,.99).amount(),1e-9);
        e.damageKind=SkillDefinition.DamageKind.SPELL;assertEquals(100,CombatMath.damage(e,s,new CombatStats(),rules(),false,false,.5).amount());
        assertEquals(100,CombatMath.heal(e,s,rules(),0,.5).amount());assertEquals(saved,SkillCodec.GSON.toJson(b));
        assertNull(Jx3EquipmentBonuses.derive(b,List.of()).stats().nativeRatings);
    }
    @Test void magicCommonAndSolarLunarRatingsCombineOnlyInTheirActualSchools(){
        var s=Jx3EquipmentBonuses.derive(base(),List.of(bonus("atMagicCriticalStrike",19770.3),bonus("atSolarAndLunarCriticalStrike",39540.6),bonus("atPoisonCriticalStrike",59310.9))).stats();
        var r=rules();assertEquals(0,s.criticalChance(r,Jx3EquipmentRatings.School.PHYSICAL));assertEquals(.1,s.criticalChance(r,Jx3EquipmentRatings.School.MAGIC),1e-12);
        assertEquals(.3,s.criticalChance(r,Jx3EquipmentRatings.School.SOLAR),1e-12);assertEquals(.3,s.criticalChance(r,Jx3EquipmentRatings.School.LUNAR),1e-12);
        assertEquals(.1,s.criticalChance(r,Jx3EquipmentRatings.School.NEUTRAL),1e-12);assertEquals(.4,s.criticalChance(r,Jx3EquipmentRatings.School.POISON),1e-12);
        var e=effect();e.damageKind=SkillDefinition.DamageKind.SPELL;e.magicSchool=SkillDefinition.MagicSchool.POISON;
        assertTrue(CombatMath.damage(e,s,new CombatStats(),r,false,false,.35).critical());e.magicSchool=SkillDefinition.MagicSchool.SOLAR;
        assertFalse(CombatMath.damage(e,s,new CombatStats(),r,false,false,.35).critical());
    }
    @Test void overcomeIsTypeSpecificAndStrainOnlyIncreasesBossDamage(){
        var s=Jx3EquipmentBonuses.derive(base(),List.of(bonus("atPhysicsOvercomeBase",225957.6),bonus("atStrainBase",133333.2))).stats();var e=effect();e.canCrit=false;var r=rules();
        assertEquals(200,CombatMath.damage(e,s,new CombatStats(),r,false,false,1).amount(),1e-9);
        assertEquals(400,CombatMath.damage(e,s,new CombatStats(),r,false,true,1).amount(),1e-9);
        assertEquals(200,CombatMath.damage(e,s,new CombatStats(),r,true,true,1).amount(),1e-9);
        e.damageKind=SkillDefinition.DamageKind.SPELL;assertEquals(100,CombatMath.damage(e,s,new CombatStats(),r,false,false,1).amount());
        e.damageKind=SkillDefinition.DamageKind.FIXED;assertEquals(100,CombatMath.damage(e,s,new CombatStats(),r,false,false,1).amount());assertEquals(0,CombatMath.damage(e,s,new CombatStats(),r,true,true,1).amount());
    }
    @Test void sourceGateAndUnknownRangesRemainExplicitAndOldSkillJsonKeepsGenericMagic(){
        var result=Jx3EquipmentBonuses.derive(base(),List.of(bonus("atPhysicsCriticalStrike",197703)),false);
        assertNull(result.stats().nativeRatings);assertEquals(Set.of("atPhysicsCriticalStrike"),result.pending());
        var old=SkillCodec.GSON.fromJson("{\"damageKind\":\"SPELL\",\"amount\":12}",SkillDefinition.Effect.class);assertEquals(SkillDefinition.MagicSchool.GENERIC,old.magicSchool);
        var raw=new Jx3EquipmentRatings();raw.critical=new double[2];assertThrows(IllegalArgumentException.class,raw::validate);
    }
}
