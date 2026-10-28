package com.ultimate_kevin.mirror_moon_engine.rpg.model;

import java.util.LinkedHashMap;
import java.util.Map;

/** Tunable examples where the design sheet defines relationships, but no coefficients. */
public final class RpgRules {
    public static final int MAX_RESOURCES=5;
    public static final long MAX_CULTIVATION=1_000_000_000L;
    public int[] hasteThresholds = {100, 200, 400, 700};
    public double constitutionToHealth = 1;
    public double strengthToAttack = 0.5;
    public double intellectToSpell = 0.5;
    public double primaryToPenetration = 0.2;
    public double agilityToCrit = 0.001;
    public double spiritToCrit = 0.001;
    public double armorConstant = 100;
    public double vanillaArmorToDefense = 4;
    public double levelCompression = 0.01;
    public Map<String, Resource> resources = new LinkedHashMap<>();
    public LightfootRules lightfoot=new LightfootRules();
    public boolean friendlyFire = false;
    public int maximumLevel=130,experienceBase=100,experienceStep=25,killExperience=5,killCultivation=1;
    public long experienceForLevel(int level){return (long)experienceBase+Math.max(0,level-1)*(long)experienceStep;}
    public RpgRules() {
        resources.put("mana", new Resource("内力",100,100,2));
        resources.put("energy", new Resource("战意",5,0,0));
        resources.put("stamina",new Resource("气力",100,100,12));
        resources.put("mounted_stamina",new Resource("坐骑气力",100,100,12));
    }
    public record Resource(String name,double maximum,double initial,double regenerationPerSecond) {}
    public int hasteTier(double haste) {
        int tier=0;
        for(int threshold:hasteThresholds) if(haste>=threshold) tier++;
        return tier;
    }
    public int gcd(CombatStats stats) {
        // Four GCD durations include the un-hasted base tier. Extra haste still speeds periodic effects.
        return Math.max(1,stats.gcdTicks-Math.min(3,hasteTier(stats.haste))*2);
    }
    public int pulseInterval(int base,double haste) { return Math.max(1,base-hasteTier(haste)*2); }
    public void validate() {
        EconomyRules.check(maximumLevel,1,10000);EconomyRules.check(experienceBase,1,1000000);EconomyRules.check(experienceStep,0,1000000);EconomyRules.check(killExperience,0,1000000);EconomyRules.check(killCultivation,0,1000000);
        if(hasteThresholds==null||hasteThresholds.length!=4)throw new IllegalArgumentException("需要四个加速阈值（前三个用于公共冷却，第四个仅用于持续效果）");
        for(int i=0;i<4;i++)EconomyRules.check(hasteThresholds[i],i==0?1:hasteThresholds[i-1]+1,1000000);
        for(double n:new double[]{constitutionToHealth,strengthToAttack,intellectToSpell,primaryToPenetration,agilityToCrit,spiritToCrit,vanillaArmorToDefense})EconomyRules.check(n,0,1000);
        EconomyRules.check(armorConstant,1,10000000);EconomyRules.check(levelCompression,0,1);
        if(resources==null||resources.isEmpty()||resources.size()>MAX_RESOURCES)throw new IllegalArgumentException("每个规则集需要 1–5 种资源");
        for(var entry:resources.entrySet()) {
            var r=entry.getValue();if(!entry.getKey().matches("[a-z0-9_]{1,32}")||r==null||r.name==null||r.name.isBlank()||r.name.length()>20)throw new IllegalArgumentException("资源定义无效");
            EconomyRules.check(r.maximum,1,100000);EconomyRules.check(r.initial,0,r.maximum);EconomyRules.check(r.regenerationPerSecond,0,r.maximum);
        }
        if(lightfoot==null)throw new IllegalArgumentException("缺少轻功操作配置");lightfoot.validate(resources);
    }
}
