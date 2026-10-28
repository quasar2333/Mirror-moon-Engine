package com.ultimate_kevin.mirror_moon_engine.rpg.model;

/** CharInfoMore.lua (9976): level curve and rating units, statically read from its closures. */
public final class Jx3RatingRules {
    public static final String SOURCE="UI/Config/Default/CharInfoMore.lua";
    public static final String SHA256="39660c283ba909628d513ec59381f25ec3d58001749c5d46a5bfdd4ee712298f";
    public static final double CRITICAL=9.985,CRITICAL_DAMAGE=3.679,OVERCOME=11.412,STRAIN=6.734,HASTE=10.61;
    private Jx3RatingRules(){}
    public static double levelFactor(int level){
        if(level<1||level>10000)throw new IllegalArgumentException("Invalid original rating level");
        if(level<=15)return 50;
        if(level<=90)return 4d*level-10;
        if(level<=95)return 85d*level-7300;
        if(level<=100)return 185d*level-16800;
        if(level<=110)return 205d*level-18800;
        if(level<=120)return 450d*level-45750;
        return 1155d*level-130350;
    }
    public static double ratio(double rating,double coefficient,int level){return Math.max(0,rating)/(coefficient*levelFactor(level));}
    public static double critical(double rating,int level){return ratio(rating,CRITICAL,level);}
    public static double criticalDamageBonus(double rating,int level){return Math.min(1.25,ratio(rating,CRITICAL_DAMAGE,level));}
    public static double overcome(double rating,int level){return ratio(rating,OVERCOME,level);}
    public static double strain(double rating,int level){return ratio(rating,STRAIN,level);}
    /** Original base-haste tooltip cap. Clock quantization and extra haste remain separate. */
    public static double haste(double rating,int level){return Math.min(.25,ratio(rating,HASTE,level));}
}
