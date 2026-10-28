package com.ultimate_kevin.mirror_moon_engine.rpg.model;

import java.util.Map;

/** Original 9976 equipment base score; native strengthening and gems are separate systems. */
public final class Jx3EquipmentScore {
    private static final double[] QUALITY={0,.8,1.4,1.6,1.8,2};
    private static final double[] SUBTYPE={1.2,.6,1,.9,.5,.5,.7,.5,1,.7,.7,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0};
    public record Result(boolean available,int base,int strength) {
        public Result(boolean available,int base){this(available,base,0);}
        public int total(){return Math.addExact(base,strength);}
        public Map<String,Object> snapshot(){return Map.of("available",available,"base",base,"strength",strength,"mounts",0,"total",total(),"badgeFrame",badgeFrame(total()));}
    }
    private Jx3EquipmentScore(){}
    /** SO3ItemHouseX64 KGItemInfoList::CalcEquipBaseScore, positive round-half-up. */
    public static int baseScore(Jx3EquipmentCatalog.Entry item){
        int genre=item.integer("Genre"),quality=item.integer("Quality"),subtype=item.integer("SubType"),level=item.integer("Level");
        if(genre!=0||quality<0||quality>=QUALITY.length||subtype<0||subtype>=SUBTYPE.length||level<0)throw new IllegalArgumentException("Unsupported original equipment score");
        double score=SUBTYPE[subtype]*QUALITY[quality]*level+.5;
        if(!Double.isFinite(score)||score>Integer.MAX_VALUE)throw new IllegalArgumentException("Original equipment score exceeds native integer range");
        return (int)score;
    }
    /** KItemList sums floats, then GetBaseEquipScore truncates once after all worn slots. */
    public static Result calculate(Map<Jx3EquipmentSlot,Jx3EquipmentCatalog.Entry> worn,boolean doubleWeapon,boolean available){
        return calculate(worn,Map.of(),doubleWeapon,available);
    }
    /** Native CalculateStrengthScore uses the unrounded subtype/quality/level product. */
    public static int strengthScore(Jx3EquipmentCatalog.Entry item,int level){
        baseScore(item);
        if(level<0||level>8||level>item.integer("MaxStrengthLevel"))throw new IllegalArgumentException("Invalid original strength score level");
        if(level==0)return 0;
        double value=SUBTYPE[item.integer("SubType")]*QUALITY[item.integer("Quality")]*item.integer("Level")
                *(.003*level+.007)*level*.5+.5;
        if(!Double.isFinite(value)||value>Integer.MAX_VALUE)throw new IllegalArgumentException("Original strength score exceeds native integer range");
        return (int)value;
    }
    public static Result calculate(Map<Jx3EquipmentSlot,Jx3EquipmentCatalog.Entry> worn,Map<Jx3EquipmentSlot,Integer> levels,boolean doubleWeapon,boolean available){
        float total=0,strength=0;
        for(var slot:Jx3EquipmentSlot.values()){
            var item=worn.get(slot);if(item==null||slot==Jx3EquipmentSlot.ARROW||slot==Jx3EquipmentSlot.BIG_SWORD&&!doubleWeapon)continue;
            if(!slot.accepts(item.table(),item.integer("SubType")))throw new IllegalArgumentException("Original score item is in a different position");
            int base=baseScore(item);
            float weight=(slot==Jx3EquipmentSlot.MELEE_WEAPON||slot==Jx3EquipmentSlot.BIG_SWORD)&&doubleWeapon?.5f:1f;
            total+=base*weight;
            strength+=strengthScore(item,levels.getOrDefault(slot,0))*weight;
        }
        if(total>Integer.MAX_VALUE||strength>Integer.MAX_VALUE||total+strength>Integer.MAX_VALUE)throw new IllegalArgumentException("Original character score exceeds native integer range");
        return new Result(available,(int)total,(int)strength);
    }
    /** Item.lua GetEquipScoresLevel's original seven image frames. */
    public static int badgeFrame(int score){
        if(score<0)throw new IllegalArgumentException("Negative original equipment score");
        int[] upper={1000,2000,3000,3500,4000,5000};
        for(int i=0;i<upper.length;i++)if(score<upper[i])return 17+i;
        return 23;
    }
}
