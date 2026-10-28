package com.ultimate_kevin.mirror_moon_engine.rpg.runtime;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import java.util.*;

/** Server-owned talent pools. Qualified slots retain the existing character/plan map format. */
public final class TalentSelections {
    private TalentSelections() {}
    private static String slot(String pool,int index){return pool+"#"+index;}
    public static boolean keyMatches(String key,SkillDefinition skill){
        String pool=skill.growth.talentKey();
        if(pool.isEmpty())return false;
        if(pool.equals(key))return true; // Existing single choices survive opting into a mixed pool.
        if(skill.growth.talentChoices>1)for(int i=0;i<skill.growth.talentChoices;i++)if(slot(pool,i).equals(key))return true;
        return false;
    }
    public static List<String> selected(Map<String,String> values,String pool){
        var result=new LinkedHashSet<String>();
        if(values.containsKey(pool))result.add(values.get(pool));
        for(int i=0;i<3;i++)if(values.containsKey(slot(pool,i)))result.add(values.get(slot(pool,i)));
        return List.copyOf(result);
    }
    public static boolean active(Map<String,String> values,SkillDefinition skill){
        if(skill.growth.talentGroup.isEmpty())return true;
        String pool=skill.growth.talentKey();if(skill.id.equals(values.get(pool)))return true;
        if(skill.growth.talentChoices>1)for(int i=0;i<skill.growth.talentChoices;i++)if(skill.id.equals(values.get(slot(pool,i))))return true;
        return false;
    }
    public static void replace(Map<String,String> values,String pool,List<String> ids){
        values.remove(pool);for(int i=0;i<3;i++)values.remove(slot(pool,i));
        for(int i=0;i<ids.size();i++)values.put(slot(pool,i),ids.get(i));
    }
    public static boolean activate(Map<String,String> values,SkillDefinition skill){
        if(skill.growth.talentChoices==1){values.entrySet().removeIf(e->skill.id.equals(e.getValue())&&!e.getKey().equals(skill.growth.talentKey()));values.put(skill.growth.talentKey(),skill.id);return true;}
        var chosen=new ArrayList<>(selected(values,skill.growth.talentKey()));
        if(chosen.contains(skill.id))return true;
        if(chosen.size()>=3)return false;
        chosen.add(skill.id);replace(values,skill.growth.talentKey(),chosen);return true;
    }
    public static boolean validPlan(PlayerProgress.Character c,Map<String,String> plan,Map<String,SkillDefinition> library){
        var ids=new HashSet<String>();var counts=new HashMap<String,Integer>();
        for(var entry:plan.entrySet()){
            var s=library.get(entry.getValue());
            if(s==null||!keyMatches(entry.getKey(),s)||!ids.add(s.id)||SkillLearning.rank(c,s)<1||c.stats.level<s.growth.minimumLevel)return false;
            counts.merge(s.growth.talentKey(),1,Integer::sum);
        }
        for(var entry:counts.entrySet()){
            var members=library.values().stream().filter(s->s.growth.talentKey().equals(entry.getKey())).toList();
            var first=members.get(0);int limit=first.growth.talentChoices;
            if(entry.getValue()>limit||members.stream().anyMatch(s->s.growth.talentChoices!=limit))return false;
            if(limit==3&&members.stream().anyMatch(s->s.ui.talentKind!=SkillUi.TalentKind.MIXED||s.ui.page!=first.ui.page||s.ui.schoolId!=first.ui.schoolId||s.ui.mountKungfuId!=first.ui.mountKungfuId))return false;
        }
        return true;
    }
    public record Prepared(String failure,long cost,Map<String,Integer> ranks,Map<String,String> selections,Map<String,Integer> buffs){
        public boolean valid(){return failure.isEmpty();}
        public void commit(PlayerProgress.Character c){if(!valid())throw new IllegalStateException(failure);c.cultivation-=cost;c.skillRanks.putAll(ranks);c.talents.clear();c.talents.putAll(selections);}
    }
    private static Prepared failure(String text){return new Prepared(text,0,Map.of(),Map.of(),Map.of());}
    public static Prepared prepare(PlayerProgress.Character c,String pool,List<String> expected,List<String> chosen,
                                   Map<String,SkillDefinition> library,SkillRequirements.Context context){
        try{return prepare(c,pool,expected,chosen,library,context,Jx3TalentRules.bundled());}
        catch(java.io.IOException invalid){throw new IllegalStateException("内置奇穴费用规则无法读取",invalid);}
    }
    public static Prepared prepare(PlayerProgress.Character c,String pool,List<String> expected,List<String> chosen,
                                   Map<String,SkillDefinition> library,SkillRequirements.Context context,Jx3TalentRules rules){
        if(pool==null||pool.length()>60||chosen==null||chosen.size()!=3||expected==null||expected.size()>3
                ||new HashSet<>(chosen).size()!=chosen.size()||new HashSet<>(expected).size()!=expected.size())return failure("混选奇穴必须选择三个不同招式");
        if(!new HashSet<>(selected(c.talents,pool)).equals(new HashSet<>(expected)))return failure("奇穴已改变，请重新打开混选池");
        var members=library.values().stream().filter(s->s.growth.talentKey().equals(pool)).toList();
        if(members.isEmpty()||members.stream().anyMatch(s->s.growth.talentChoices!=3||s.ui.talentKind!=SkillUi.TalentKind.MIXED))return failure("混选奇穴池配置不一致");
        var first=members.get(0);
        if(members.stream().anyMatch(s->s.ui.page!=first.ui.page||s.ui.schoolId!=first.ui.schoolId||s.ui.mountKungfuId!=first.ui.mountKungfuId))return failure("混选池不能跨越门派或心法");
        long cost=0;var ranks=new LinkedHashMap<String,Integer>();var buffs=new LinkedHashMap<String,Integer>();
        for(String id:chosen){
            var s=library.get(id);
            if(s==null||!s.growth.talentKey().equals(pool))return failure("不能选择其他奇穴池的招式");
            if(c.stats.level<s.growth.minimumLevel)return failure("尚未达到混选奇穴等级");
            if(SkillLearning.rank(c,s)==0){
                String why=SkillLearning.learnFailure(c,s,context);if(!why.isEmpty())return failure(why);
                cost+=s.growth.costFor(1);ranks.put(id,1);
                s.growth.unlock.consumedBuffs(context).forEach((key,n)->buffs.merge(key,n,Integer::sum));
            }
        }
        var selections=new LinkedHashMap<>(c.talents);replace(selections,pool,chosen);
        try{cost=Math.addExact(cost,NativeTalentCosts.quote(library.get(c.activeKungfu),c.talents,selections,library,rules));}
        catch(IllegalArgumentException invalid){return failure(invalid.getMessage());}
        if(cost>c.cultivation)return failure("修为不足以学习并更换混选奇穴");
        for(var entry:buffs.entrySet())if(context.buffStacks(entry.getKey())<entry.getValue())return failure("学习所需状态层数不足");
        return new Prepared("",cost,Map.copyOf(ranks),Map.copyOf(selections),Map.copyOf(buffs));
    }
}
