package com.ultimate_kevin.mirror_moon_engine.rpg.model;

import java.util.*;

/** Resolve trusted authored selections to original point indices for quoting, never for granting skills. */
public final class NativeTalentCosts {
    private NativeTalentCosts() {}
    /** Quote a complete pool request; mixed retained-membership fees do not depend on slot order. */
    public static long quoteChosen(SkillDefinition heart,Map<String,String> before,List<SkillDefinition> chosen,
                                   Map<String,SkillDefinition> library,Jx3TalentRules rules) {
        var pools=new LinkedHashMap<String,List<SkillDefinition>>();
        for(var skill:chosen){
            if(skill==null||skill.growth.talentGroup.isEmpty())throw new IllegalArgumentException("奇穴定义已改变");
            pools.computeIfAbsent(skill.growth.talentKey(),unused->new ArrayList<>()).add(skill);
        }
        var after=new LinkedHashMap<>(before);
        for(var entry:pools.entrySet()){
            int count=entry.getValue().get(0).growth.talentChoices;
            if(entry.getValue().size()!=count||entry.getValue().stream().anyMatch(s->s.growth.talentChoices!=count)
                    ||entry.getValue().stream().map(s->s.id).distinct().count()!=count)throw new IllegalArgumentException("奇穴池选择不完整或重复");
            after.remove(entry.getKey());for(int index=0;index<3;index++)after.remove(entry.getKey()+"#"+index);
            for(int index=0;index<count;index++)after.put(entry.getKey()+(count==1?"":"#"+index),entry.getValue().get(index).id);
        }
        return quote(heart,before,after,library,rules);
    }
    public static long quote(SkillDefinition heart, Map<String,String> before, Map<String,String> after,
                             Map<String,SkillDefinition> library, Jx3TalentRules rules) {
        boolean linked = java.util.stream.Stream.concat(before.values().stream(),after.values().stream())
                .map(library::get).filter(Objects::nonNull).anyMatch(s -> s.ui.originalSkillId > 0);
        if (!linked) return 0;
        if (heart == null || !heart.kungfu.heart() || rules.heart(heart.kungfu.mountId) == null)
            throw new IllegalArgumentException("当前心法缺少原奇穴费用映射");
        return rules.changeCost(heart.kungfu.mountId, indices(heart,before,library,rules),indices(heart,after,library,rules));
    }
    private static Map<Integer,Integer> indices(SkillDefinition heart, Map<String,String> selections,
                                                Map<String,SkillDefinition> library, Jx3TalentRules rules) {
        var points = rules.forHeart(heart.kungfu.mountId);
        var mixed = points.stream().filter(Jx3TalentRules.Point::mixed).toList();
        var result = new LinkedHashMap<Integer,Integer>();
        var mixedIndices=new HashSet<Integer>();
        for (var entry : selections.entrySet()) {
            var skill = library.get(entry.getValue());
            if (skill == null || skill.ui.originalSkillId == 0) continue;
            if(skill.ui.schoolId!=heart.ui.schoolId||skill.ui.mountKungfuId!=heart.kungfu.mountId
                    ||!skill.kungfu.required.isEmpty()&&!skill.kungfu.required.equals(heart.id))
                throw new IllegalArgumentException("原奇穴费用关联不属于当前心法");
            if (!skill.growth.talentGroup.isEmpty() && TalentKey.matches(entry.getKey(),skill)) {
                List<Jx3TalentRules.Point> candidates;
                if (skill.growth.talentChoices == 3) {
                    int slot = entry.getKey().equals(skill.growth.talentKey()) ? 0 : Integer.parseInt(entry.getKey().substring(entry.getKey().lastIndexOf('#')+1));
                    if (mixed.size() != 3 || slot < 0 || slot >= 3) throw new IllegalArgumentException("原混选点位配置无效");
                    candidates = List.of(mixed.get(slot));
                } else candidates = points.stream().filter(p -> !p.mixed() && p.choices().stream().anyMatch(c -> c.skillId() == skill.ui.originalSkillId)).toList();
                if (candidates.size()!=1) throw new IllegalArgumentException("原奇穴点位关联不唯一");
                var point=candidates.get(0);
                var choices=point.choices().stream().filter(c -> c.skillId()==skill.ui.originalSkillId).toList();
                if(choices.size()!=1 || result.putIfAbsent(point.id(),choices.get(0).index())!=null)
                    throw new IllegalArgumentException("原奇穴选项关联不完整或重复");
                if(point.mixed()&&!mixedIndices.add(choices.get(0).index()))throw new IllegalArgumentException("原混选选项关联重复");
            } else throw new IllegalArgumentException("奇穴保存位置与定义不符");
        }
        return result;
    }
    private static final class TalentKey {
        static boolean matches(String key,SkillDefinition skill) {
            String pool=skill.growth.talentKey();if(pool.equals(key))return true;
            for(int i=0;i<skill.growth.talentChoices;i++)if((pool+"#"+i).equals(key))return true;
            return false;
        }
    }
}
