package com.ultimate_kevin.mirror_moon_engine.rpg.model;

import java.util.*;

/** Derived original equipment ratings. These arrays never replace the saved authored base stats. */
public final class Jx3EquipmentRatings {
    public enum School { PHYSICAL, MAGIC, SOLAR, NEUTRAL, LUNAR, POISON }
    public double[] critical=new double[6],criticalDamage=new double[6],overcome=new double[6],criticalBaseRate=new double[6];
    public double strain;
    private static final School[] MAGIC={School.MAGIC,School.SOLAR,School.NEUTRAL,School.LUNAR,School.POISON};
    private static final School[] SOLAR_LUNAR={School.SOLAR,School.LUNAR};
    public static School school(SkillDefinition.MagicSchool school){return switch(school){
        case GENERIC->School.MAGIC;case SOLAR->School.SOLAR;case NEUTRAL->School.NEUTRAL;case LUNAR->School.LUNAR;case POISON->School.POISON;};}
    public static School school(SkillDefinition.Effect effect){return effect.damageKind==SkillDefinition.DamageKind.PHYSICAL?School.PHYSICAL:school(effect.magicSchool);}
    public boolean add(String type,double value){
        if(type.equals("atStrainBase")){strain+=value;return true;}
        String family=null,suffix=null;
        for(String candidate:List.of("AllType","SolarAndLunar","Physics","Magic","Solar","Neutral","Lunar","Poison"))
            if(type.startsWith("at"+candidate)){family=candidate;suffix=type.substring(candidate.length()+2);break;}
        if(family==null)return false;
        double[] destination=switch(suffix){
            case "CriticalStrike"->critical;case "CriticalDamagePowerBase"->criticalDamage;
            case "OvercomeBase"->overcome;case "Overcome"->family.equals("Magic")?overcome:null;
            case "CriticalStrikeBaseRate"->criticalBaseRate;default->null;};
        if(destination==null)return false;
        School[] targets=switch(family){
            case "AllType"->School.values();case "Magic"->MAGIC;case "SolarAndLunar"->SOLAR_LUNAR;
            case "Physics"->new School[]{School.PHYSICAL};case "Solar"->new School[]{School.SOLAR};
            case "Neutral"->new School[]{School.NEUTRAL};case "Lunar"->new School[]{School.LUNAR};default->new School[]{School.POISON};};
        for(var target:targets)destination[target.ordinal()]+=value;return true;
    }
    public boolean empty(){return strain==0&&java.util.stream.Stream.of(critical,criticalDamage,overcome,criticalBaseRate).flatMapToDouble(Arrays::stream).allMatch(value->value==0);}
    public void validate(){
        for(var array:new double[][]{critical,criticalDamage,overcome,criticalBaseRate}){
            if(array==null||array.length!=6)throw new IllegalArgumentException("Invalid original rating schools");
            for(double n:array)EconomyRules.check(n,-1e12,1e12);
        }EconomyRules.check(strain,-1e12,1e12);
    }
    public double critical(School school,int level){int i=school.ordinal();return Jx3RatingRules.critical(critical[i],level)+criticalBaseRate[i]/10000d;}
    public double criticalDamage(School school,int level){return Jx3RatingRules.criticalDamageBonus(criticalDamage[school.ordinal()],level);}
    public double overcome(School school,int level){return Jx3RatingRules.overcome(overcome[school.ordinal()],level);}
    public double strain(int level){return Jx3RatingRules.strain(strain,level);}
}
