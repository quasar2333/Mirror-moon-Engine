package com.ultimate_kevin.mirror_moon_engine.rpg.model;

import java.util.*;

/** Original fixed modifiers enter the existing authored skill rules as separate derived values. */
public final class Jx3EquipmentBonuses {
    private static final Set<String> SUPPORTED=Set.of("atVitalityBase","atSpiritBase","atStrengthBase","atAgilityBase","atSpunkBase","atBasePotentialAdd",
            "atPhysicsAttackPowerBase","atMagicAttackPowerBase","atAllTypeAttackPowerBase","atPhysicsShieldBase","atMagicShield","atHasteBase","atTherapyPowerBase","atMaxLifeBase");
    public record Result(CombatStats stats,Map<String,Double> applied,Set<String> pending) {
        public Result {applied=Map.copyOf(applied);pending=Set.copyOf(pending);}
    }
    private Jx3EquipmentBonuses() {}
    public static Result derive(CombatStats base,Collection<Jx3EquipmentAttributes.Attribute> attributes){
        return derive(base,attributes,true);
    }
    public static Result derive(CombatStats base,Collection<Jx3EquipmentAttributes.Attribute> attributes,boolean ratingsVerified){
        var applied=new TreeMap<String,Double>();var pending=new TreeSet<String>();var ratings=new Jx3EquipmentRatings();
        for(var attribute:attributes){
            if(!attribute.fixed()||attribute.secondMinimum()!=0){pending.add(attribute.type());continue;}
            if(!Double.isFinite(attribute.minimum())||Math.abs(attribute.minimum())>1e12)throw new IllegalArgumentException("Invalid original equipment modifier");
            boolean rated=ratingsVerified&&ratings.add(attribute.type(),attribute.minimum());
            if(!rated&&!SUPPORTED.contains(attribute.type())){pending.add(attribute.type());continue;}
            applied.merge(attribute.type(),attribute.minimum(),Double::sum);
        }
        var result=SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(base),CombatStats.class);result.nativeRatings=ratings.empty()?null:ratings;
        double all=applied.getOrDefault("atBasePotentialAdd",0d),both=applied.getOrDefault("atAllTypeAttackPowerBase",0d);
        result.constitution=Math.max(0,result.constitution+all+applied.getOrDefault("atVitalityBase",0d));
        result.spirit=Math.max(0,result.spirit+all+applied.getOrDefault("atSpiritBase",0d));
        result.strength=Math.max(0,result.strength+all+applied.getOrDefault("atStrengthBase",0d));
        result.agility=Math.max(0,result.agility+all+applied.getOrDefault("atAgilityBase",0d));
        result.intellect=Math.max(0,result.intellect+all+applied.getOrDefault("atSpunkBase",0d));
        result.attack=Math.max(0,result.attack+both+applied.getOrDefault("atPhysicsAttackPowerBase",0d));
        result.spell=Math.max(0,result.spell+both+applied.getOrDefault("atMagicAttackPowerBase",0d));
        result.physicalDefense+=applied.getOrDefault("atPhysicsShieldBase",0d);
        result.magicDefense+=applied.getOrDefault("atMagicShield",0d);
        result.healingPower+=applied.getOrDefault("atTherapyPowerBase",0d);
        result.haste=Math.max(0,result.haste+applied.getOrDefault("atHasteBase",0d));
        result.maxHealthBonus+=applied.getOrDefault("atMaxLifeBase",0d);
        return new Result(result,applied,pending);
    }
}
