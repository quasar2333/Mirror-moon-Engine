package com.ultimate_kevin.mirror_moon_engine.rpg.model;

import java.util.*;

/** Defaults preserve previously playable skills; authors opt into learning and talent choices. */
public final class SkillGrowth {
    public boolean initiallyLearned=true;
    public int maxRank=1,minimumLevel=1,levelPerRank=0,masteryPerRank=0,masteryPerCast=1;
    public long learnCost,rankCost;
    public double damagePerRank,healingPerRank,cooldownReductionPerRank;
    public String talentGroup="",talentLabel="";
    public int talentTier=1;
    public int talentChoices=1;
    public SkillRequirements unlock=new SkillRequirements();
    public String talentKey(){return talentGroup.isEmpty()?"":talentGroup+(talentTier==1?"":":"+talentTier);}
    public int levelFor(int rank){return minimumLevel+Math.max(0,rank-1)*levelPerRank;}
    public int masteryFor(int rank){return Math.max(0,rank-1)*masteryPerRank;}
    public long costFor(int rank){return rank==1?learnCost:rankCost;}
    public List<String> validate(){
        var errors=new ArrayList<String>();
        if(maxRank<1||maxRank>10||minimumLevel<1||minimumLevel>10000||levelPerRank<0||levelPerRank>1000)errors.add("招式重数为 1–10，学习等级为 1–10000");
        if(masteryPerRank<0||masteryPerRank>1000000||masteryPerCast<0||masteryPerCast>10000||learnCost<0||learnCost>1000000000L||rankCost<0||rankCost>1000000000L)errors.add("熟练度或修为消耗无效");
        for(double v:new double[]{damagePerRank,healingPerRank,cooldownReductionPerRank})if(!Double.isFinite(v)||v<0||v>10)errors.add("每重增益应为 0–10");
        if(talentGroup==null||!talentGroup.matches("[a-z0-9_/-]{0,48}")||talentTier<1||talentTier>10)errors.add("奇穴组标识或层级无效");
        if(talentLabel==null||talentLabel.length()>48||talentLabel.codePoints().anyMatch(Character::isISOControl))errors.add("奇穴名称无效");
        if(talentChoices!=1&&talentChoices!=3)errors.add("普通奇穴单选，混选奇穴选择三项");
        if(unlock==null)errors.add("缺少学习条件");else errors.addAll(unlock.validate("学习："));
        return errors;
    }
    public static SkillDefinition atRank(SkillDefinition base,int rank) {
        if(rank<=1)return base;
        var copy=SkillCodec.copy(base);int extra=Math.min(rank,base.growth.maxRank)-1;
        for(var fx:copy.effects){
            double multiplier=switch(fx.type){case DAMAGE,DOT,PROJECTILE->1+extra*base.growth.damagePerRank;case HEAL,HOT->1+extra*base.growth.healingPerRank;default->1;};
            fx.amount=Math.min(100000,fx.amount*multiplier);fx.coefficient=Math.min(100,fx.coefficient*multiplier);fx.fixedCoefficient=Math.min(100,fx.fixedCoefficient*multiplier);
        }
        copy.cooldownTicks=(int)Math.max(0,Math.round(base.cooldownTicks*(1-Math.min(.95,extra*base.growth.cooldownReductionPerRank))));
        return copy;
    }
}
