package com.ultimate_kevin.mirror_moon_engine.rpg.model;

/** RPG stats supplement vanilla health/armor without changing camera-only players. */
public final class CombatStats {
    public double attack = 6, spell = 6, defense = 0;
    public double constitution, strength, agility, intellect, spirit;
    public double critChance = 0.05, critMultiplier = 1.75, critResistance = 0;
    public double playerResistance, fixedAttack, bossBonus, haste, tenacity;
    public double physicalDefense, magicDefense, healingPower, maxHealthBonus;
    public Jx3EquipmentRatings nativeRatings;
    public int level = 1;
    public int gcdTicks = 30;
    public double power(SkillDefinition.DamageKind kind,RpgRules rules) {
        return switch(kind) {
            case PHYSICAL -> attack+strength*rules.strengthToAttack;
            case SPELL -> spell+intellect*rules.intellectToSpell;
            case FIXED -> fixedAttack;
        };
    }
    public double criticalChance(RpgRules rules) {return criticalChance(rules,Jx3EquipmentRatings.School.PHYSICAL);}
    public double criticalChance(RpgRules rules,Jx3EquipmentRatings.School school) {return clamp(critChance+agility*rules.agilityToCrit+spirit*rules.spiritToCrit+(nativeRatings==null?0:nativeRatings.critical(school,level)),0,1);}
    public double criticalMultiplier(Jx3EquipmentRatings.School school){return critMultiplier+(nativeRatings==null?0:nativeRatings.criticalDamage(school,level));}
    public double overcome(Jx3EquipmentRatings.School school){return nativeRatings==null?0:nativeRatings.overcome(school,level);}
    public double strain(){return nativeRatings==null?0:nativeRatings.strain(level);}
    public double defense(SkillDefinition.DamageKind kind){return Math.max(0,defense+(kind==SkillDefinition.DamageKind.PHYSICAL?physicalDefense:magicDefense));}
    public static double clamp(double value,double min,double max) { return Math.max(min,Math.min(max,value)); }
    public void validate() {
        if(nativeRatings!=null)nativeRatings.validate();
        for(double n:new double[]{attack,spell,defense,constitution,strength,agility,intellect,spirit,fixedAttack,haste})EconomyRules.check(n,0,1000000);
        for(double n:new double[]{physicalDefense,magicDefense,healingPower,maxHealthBonus})EconomyRules.check(n,-1000000,1000000);
        for(double n:new double[]{critChance,critResistance,playerResistance,tenacity})EconomyRules.check(n,0,1);
        EconomyRules.check(critMultiplier,1,10);EconomyRules.check(bossBonus,0,10);EconomyRules.check(level,1,10000);
        EconomyRules.check(gcdTicks,6,200);
    }
}
