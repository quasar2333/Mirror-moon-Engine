package com.ultimate_kevin.mirror_moon_engine.rpg.model;

import java.util.*;

/** Values transcribed from 经济系统参数表.xlsx; simulations never mint money or infer account ownership. */
public final class EconomyRules {
    public int seasonDays=120;
    public double dailyGold=1000,activeCharacters=1.5,averageActivityFactor=1;
    public record Activity(String id,String name,int goldCap,double goldShare,int activity,int activityCap) {}
    public List<Activity> activities=new ArrayList<>(List.of(
        new Activity("daily","日常任务",10,.2,3,10),new Activity("normal","普通副本",3,.3,5,3),
        new Activity("heroic","英雄副本",2,.25,10,2),new Activity("boss","世界首领",1,.15,15,2),
        new Activity("random","随机事件",4,.1,0,0),new Activity("login","每日登录",0,0,1,1),
        new Activity("gather","世界采集",0,0,2,10),new Activity("elite","野外精英",0,0,2,20)));
    public record Recycling(String item,double unitPrice,int dailyCap) {}
    public List<Recycling> recycling=new ArrayList<>(List.of(new Recycling("minecraft:coal",.01,1000),
        new Recycling("minecraft:iron_ingot",.02,500),new Recycling("minecraft:gold_ingot",.05,200),
        new Recycling("minecraft:diamond",.2,50),new Recycling("minecraft:emerald",.1,100)));
    public int activityUnlock=30,activityFull=80;
    public int[] streakDays={1,3,7,14};
    public double[] streakMultipliers={1,1.2,1.5,2};
    public int energyMaximum=1000,energyDaily=100,energyActivityDaily=50,potionsWeekly=10;
    public int gatherEnergy=20,potionCraftEnergy=100,potionRestores=80;
    public double potionCatalystGold=5;
    public boolean potionTradable=true;
    public int[] stoneValues={1,4,16,64,256,1024,4096,16384};
    public double stoneGoldFactor=.06,stoneLevelRatio=4;
    public double[] synthesisChances={.4,.8,1.2};
    /** -1 means not specified in the source workbook; do not invent a live cost. */
    public int[] synthesisEnergy={0,5,-1,-1,-1,-1,-1,-1};
    public Map<String,Integer> equipmentCapacity=new LinkedHashMap<>();
    public int[] refineMultipliers={1,3,9,27,81,243,729,2187};
    public int[] refineEnergy={20,40,60,80,100,120,140,160};
    public double refineGoldFactor=.03,refineFailureDowngrade=.5;
    public int maxRefineStones=16,maxRefineLevel=8;
    public EconomyRules() {
        String[] names={"头盔","胸甲","腰带","武器","副武器","护腕","裤子","鞋","腰坠","吊坠","戒指1","戒指2"};
        int[] values={48,54,36,64,32,36,54,36,28,28,28,28};for(int i=0;i<names.length;i++)equipmentCapacity.put(names[i],values[i]);
    }
    public long perRun(Activity a){return a.goldCap==0?0:Math.round(dailyGold*a.goldShare/a.goldCap);}
    public double activityGold(){return activities.stream().mapToDouble(a->perRun(a)*a.goldCap).sum();}
    public int maximumActivity(){return activities.stream().mapToInt(a->a.activity*a.activityCap).sum();}
    public int weeklyEnergy(){return (energyDaily+energyActivityDaily)*7;}
    public double recycleGold(){return recycling.stream().mapToDouble(r->r.unitPrice*r.dailyCap).sum();}
    public double activityFactor(int points,int streak) {
        if(points<activityUnlock)return 0;
        // The workbook specifies linear interpolation but not a positive starting quota: zero at unlock is explicit here.
        double base=Math.min(1,Math.max(0,(points-activityUnlock)/(double)Math.max(1,activityFull-activityUnlock))),mult=1;
        for(int i=0;i<streakDays.length;i++)if(streak>=streakDays[i])mult=streakMultipliers[i];return base*mult;
    }
    public double seasonGold(){return (activityGold()+recycleGold()*averageActivityFactor)*seasonDays*activeCharacters;}
    public record Synthesis(double gold,double success,double jump,int energy,boolean energySpecified) {}
    public Synthesis synthesis(int currentLevel,int materials) {
        if(currentLevel<1||currentLevel>=stoneValues.length||materials<1||materials>synthesisChances.length)throw new IllegalArgumentException("合成等级或材料数无效");
        double chance=synthesisChances[materials-1];
        // Explicit simulation convention: overflow / value ratio. It is not an asserted missing spreadsheet formula.
        return new Synthesis(materials*stoneValues[currentLevel-1]*stoneGoldFactor,Math.min(1,chance),
                currentLevel+2<=stoneValues.length?Math.max(0,chance-1)/stoneLevelRatio:0,
                synthesisEnergy[currentLevel],synthesisEnergy[currentLevel]>=0);
    }
    public record Refinement(double required,double success,double gold,int energy,double downgrade) {}
    public Refinement refine(String equipment,int currentLevel,int stoneLevel,int count) {
        if(!equipmentCapacity.containsKey(equipment)||currentLevel<0||currentLevel>=maxRefineLevel||stoneLevel<1||stoneLevel>stoneValues.length||count<1||count>maxRefineStones)throw new IllegalArgumentException("精炼参数无效");
        double required=(double)equipmentCapacity.get(equipment)*refineMultipliers[currentLevel],given=(double)stoneValues[stoneLevel-1]*count;
        double success=Math.min(1,given/required);
        return new Refinement(required,success,given*refineGoldFactor,refineEnergy[currentLevel],currentLevel==0?0:(1-success)*refineFailureDowngrade);
    }
    public void validate() {
        check(seasonDays,1,10000);check(dailyGold,0,10000000);check(activeCharacters,0,100);check(averageActivityFactor,0,10);
        check(activityUnlock,0,100000);check(activityFull,activityUnlock+1,100000);
        if(activities==null||activities.isEmpty()||activities.size()>32||recycling==null||recycling.size()>64||equipmentCapacity==null||equipmentCapacity.isEmpty()||equipmentCapacity.size()>32)throw bad();
        double share=0;Set<String> ids=new HashSet<>();
        for(var a:activities){if(a==null||a.id==null||!a.id.matches("[a-z0-9_]{1,32}")||!ids.add(a.id)||a.name==null||a.name.length()>32)throw bad();check(a.goldCap,0,10000);check(a.goldShare,0,1);check(a.activity,0,10000);check(a.activityCap,0,10000);if(a.goldCap==0&&a.goldShare>0)throw bad();share+=a.goldShare;}
        if(Math.abs(share-1)>.000001)throw new IllegalArgumentException("产金占比合计需要为 100%");
        for(var r:recycling){if(r==null||r.item==null||!r.item.matches("[a-z0-9_]+:[a-z0-9_/]+"))throw bad();check(r.unitPrice,0,1000000);check(r.dailyCap,0,1000000);}
        if(streakDays==null||streakMultipliers==null||streakDays.length!=4||streakMultipliers.length!=4)throw bad();
        for(int i=0;i<4;i++){check(streakDays[i],i==0?1:streakDays[i-1]+1,10000);check(streakMultipliers[i],0,10);}
        for(int value:new int[]{energyMaximum,energyDaily,energyActivityDaily,potionsWeekly,gatherEnergy,potionCraftEnergy,potionRestores})check(value,0,100000);
        check(potionCatalystGold,0,1000000);
        if(stoneValues==null||stoneValues.length!=8||synthesisEnergy==null||synthesisEnergy.length!=8||synthesisChances==null||synthesisChances.length!=3||refineMultipliers==null||refineMultipliers.length!=8||refineEnergy==null||refineEnergy.length!=8||maxRefineLevel!=8)throw bad();
        for(int i=0;i<8;i++){check(stoneValues[i],1,10000000);check(synthesisEnergy[i],-1,100000);check(refineMultipliers[i],1,1000000);check(refineEnergy[i],0,100000);}
        for(double p:synthesisChances)check(p,0,2);check(stoneGoldFactor,0,100);check(stoneLevelRatio,1,100);check(refineGoldFactor,0,100);check(refineFailureDowngrade,0,1);check(maxRefineStones,1,64);
        for(var e:equipmentCapacity.entrySet()){if(e.getKey()==null||e.getKey().length()>32||e.getValue()==null)throw bad();check(e.getValue(),1,10000);}
    }
    public static void check(double n,double min,double max){if(!Double.isFinite(n)||n<min||n>max)throw bad();}
    private static IllegalArgumentException bad(){return new IllegalArgumentException("数值规则含空值、越界值或不支持的结构");}
}
