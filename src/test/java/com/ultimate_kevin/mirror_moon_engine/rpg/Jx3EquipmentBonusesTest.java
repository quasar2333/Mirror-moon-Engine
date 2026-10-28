package com.ultimate_kevin.mirror_moon_engine.rpg;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.CombatMath;
import org.junit.jupiter.api.Test;
import java.nio.file.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class Jx3EquipmentBonusesTest {
    private static Jx3EquipmentAttributes.Attribute bonus(String type,double value){return new Jx3EquipmentAttributes.Attribute(type,true,1,value,value,0,0);}
    @Test void originalArmorAddsDerivedPrimaryValuesWithoutMutatingSavedBase()throws Exception{
        String directory=System.getenv("JX3_MATERIAL_RESOURCES");assumeTrue(directory!=null);var root=Path.of(directory);
        var catalog=new Jx3EquipmentCatalog(path->Files.newInputStream(root.resolve(path)));
        var attributes=new Jx3EquipmentAttributes(path->Files.newInputStream(root.resolve(path)));
        var base=new CombatStats();base.strength=5;String saved=SkillCodec.GSON.toJson(base);
        for(int n=0;n<12;n++){
            var result=Jx3EquipmentBonuses.derive(base,attributes.resolve(catalog.find(7,1)).attributes());
            assertEquals(348,result.stats().constitution);assertEquals(76,result.stats().strength);assertEquals(71,result.stats().intellect);
            assertEquals(36,result.stats().physicalDefense);assertEquals(36,result.stats().magicDefense);assertEquals(saved,SkillCodec.GSON.toJson(base));
        }
        assertEquals(saved,SkillCodec.GSON.toJson(Jx3EquipmentBonuses.derive(base,List.of()).stats()));
    }
    @Test void therapyBoostChangesHealingWithoutIncreasingMagicDamageOrSharingDefenses(){
        var rules=new RpgRules();var base=new CombatStats();base.critChance=0;
        var stats=Jx3EquipmentBonuses.derive(base,List.of(bonus("atTherapyPowerBase",25),bonus("atPhysicsShieldBase",100),bonus("atMagicShield",300))).stats();
        var effect=new SkillDefinition.Effect();effect.amount=0;effect.coefficient=1;effect.canCrit=false;effect.damageKind=SkillDefinition.DamageKind.SPELL;
        assertEquals(31,CombatMath.heal(effect,stats,rules,0,1).amount());assertEquals(6,CombatMath.damage(effect,stats,new CombatStats(),rules,false,false,1).amount());
        effect.coefficient=0;effect.amount=100;
        assertEquals(25,CombatMath.damage(effect,base,stats,rules,false,false,1).amount());
        effect.damageKind=SkillDefinition.DamageKind.PHYSICAL;assertEquals(50,CombatMath.damage(effect,base,stats,rules,false,false,1).amount());
    }
    @Test void ratingUnitsStaySeparateFromSavedChanceAndRandomRangesRemainExplicit(){
        var rating=bonus("atPhysicsCriticalStrike",499);var range=new Jx3EquipmentAttributes.Attribute("atStrengthBase",true,2,3,7,0,0);
        var result=Jx3EquipmentBonuses.derive(new CombatStats(),List.of(rating,range));
        assertEquals(.05,result.stats().critChance);assertEquals(0,result.stats().strength);assertEquals(499,result.stats().nativeRatings.critical[0]);assertEquals(1,result.stats().criticalChance(new RpgRules()));
        assertEquals(Set.of("atStrengthBase"),result.pending());
    }
    @Test void flatHealthAndHasteKeepTheirOwnUnitsRatherThanChangingConstitution(){
        var base=new CombatStats();var result=Jx3EquipmentBonuses.derive(base,List.of(bonus("atMaxLifeBase",40),bonus("atHasteBase",200))).stats();
        assertEquals(0,result.constitution);assertEquals(40,result.maxHealthBonus);assertEquals(200,result.haste);assertEquals(26,new RpgRules().gcd(result));
    }
}
