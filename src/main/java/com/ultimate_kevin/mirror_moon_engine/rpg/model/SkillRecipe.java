package com.ultimate_kevin.mirror_moon_engine.rpg.model;

import java.util.*;

/** An authored secret-page modifier for one existing skill; no independent cast or loadout slot. */
public final class SkillRecipe {
    public String id="",name="",description="",group="招式效果";
    public int iconId=245,minimumLevel=1;
    public long learnCost;
    public boolean initiallyLearned=false;
    public SkillRequirements unlock=new SkillRequirements();
    public double damageBonus,healingBonus,criticalChanceBonus,costReduction,rangeBonus;
    public int cooldownReduction,castReduction,durationBonus,maxTargetsBonus;

    public static boolean identifier(String id){return id!=null&&id.matches("[a-z0-9_/-]{1,48}");}
    public static List<String> validate(List<SkillRecipe> recipes){
        var errors=new ArrayList<String>();var ids=new HashSet<String>();
        if(recipes==null||recipes.size()>32){errors.add("每招最多配置32本秘籍");return errors;}
        for(var recipe:recipes){
            if(recipe==null){errors.add("秘籍定义缺失");continue;}
            if(!identifier(recipe.id)||!ids.add(recipe.id))errors.add("秘籍标识无效或重复");
            if(!text(recipe.name,96)||!text(recipe.group,48)||recipe.description==null||recipe.description.length()>2048)errors.add("秘籍名称、分组或说明无效");
            if(recipe.iconId<1||recipe.iconId>999999||recipe.minimumLevel<1||recipe.minimumLevel>10000||recipe.learnCost<0||recipe.learnCost>RpgRules.MAX_CULTIVATION)errors.add("秘籍图标、等级或修为无效");
            if(!range(recipe.damageBonus,0,10)||!range(recipe.healingBonus,0,10)||!range(recipe.criticalChanceBonus,0,1)
                    ||!range(recipe.costReduction,0,1)||!range(recipe.rangeBonus,0,64)||recipe.cooldownReduction<0||recipe.cooldownReduction>72000
                    ||recipe.castReduction<0||recipe.castReduction>1200||recipe.durationBonus<0||recipe.durationBonus>12000||recipe.maxTargetsBonus<0||recipe.maxTargetsBonus>31)errors.add("秘籍效果参数无效");
            if(recipe.unlock==null)errors.add("秘籍学习条件缺失");else errors.addAll(recipe.unlock.validate("秘籍："));
        }
        return errors;
    }
    private static boolean text(String value,int max){return value!=null&&!value.isBlank()&&value.length()<=max&&value.codePoints().noneMatch(Character::isISOControl);}
    private static boolean range(double v,double min,double max){return Double.isFinite(v)&&v>=min&&v<=max;}

    public List<String> effectText(){
        var lines=new ArrayList<String>();
        if(damageBonus>0)lines.add("伤害提高 "+number(damageBonus*100)+"%");
        if(healingBonus>0)lines.add("治疗提高 "+number(healingBonus*100)+"%");
        if(criticalChanceBonus>0)lines.add("会心几率提高 "+number(criticalChanceBonus*100)+"%");
        if(costReduction>0)lines.add("资源消耗降低 "+number(costReduction*100)+"%");
        if(rangeBonus>0)lines.add("施展距离增加 "+number(rangeBonus)+"尺");
        if(cooldownReduction>0)lines.add("调息时间减少 "+number(cooldownReduction/20d)+"秒");
        if(castReduction>0)lines.add("运功时间减少 "+number(castReduction/20d)+"秒");
        if(durationBonus>0)lines.add("持续效果延长 "+number(durationBonus/20d)+"秒");
        if(maxTargetsBonus>0)lines.add("影响目标增加 "+maxTargetsBonus+"个");
        return List.copyOf(lines);
    }
    private static String number(double value){return java.math.BigDecimal.valueOf(value).stripTrailingZeros().toPlainString();}

    /** Add selected bonuses once to a rank-adjusted copy; never mutate the published definition. */
    public static SkillDefinition apply(SkillDefinition ranked,Collection<String> selected){
        if(selected==null||selected.isEmpty()||ranked.recipes.isEmpty())return ranked;
        var ids=new LinkedHashSet<>(selected);double damage=0,heal=0,critical=0,cost=0,distance=0;int cooldown=0,cast=0,duration=0,targets=0,count=0;
        for(var recipe:ranked.recipes)if(ids.contains(recipe.id)&&count++<SkillRecipeState.MAX_ACTIVE){
            damage+=recipe.damageBonus;heal+=recipe.healingBonus;critical+=recipe.criticalChanceBonus;cost+=recipe.costReduction;distance+=recipe.rangeBonus;
            cooldown+=recipe.cooldownReduction;cast+=recipe.castReduction;duration+=recipe.durationBonus;targets+=recipe.maxTargetsBonus;
        }
        if(count==0)return ranked;
        var result=SkillCodec.copy(ranked);
        result.cooldownTicks=Math.max(0,result.cooldownTicks-cooldown);
        result.castTicks=Math.max(result.castMode==SkillDefinition.CastMode.CAST?1:0,result.castTicks-cast);
        result.range=Math.min(64,result.range+distance);result.maxTargets=Math.min(32,result.maxTargets+targets);
        final double multiplier=1-Math.min(1,cost);result.costs.replaceAll((key,value)->value*multiplier);
        for(var effect:result.effects){
            double bonus=switch(effect.type){case DAMAGE,DOT,PROJECTILE->damage;case HEAL,HOT->heal;default->0;};
            effect.amount=Math.min(100000,effect.amount*(1+bonus));effect.coefficient=Math.min(100,effect.coefficient*(1+bonus));effect.fixedCoefficient=Math.min(100,effect.fixedCoefficient*(1+bonus));
            if(switch(effect.type){case DAMAGE,DOT,PROJECTILE,HEAL,HOT->true;default->false;})effect.criticalChanceBonus=Math.min(1,effect.criticalChanceBonus+critical);
            if(effect.duration>0&&switch(effect.type){case DOT,HOT,BUFF,SHIELD->true;default->false;})effect.duration=Math.min(12000,effect.duration+duration);
        }
        return result;
    }
}
