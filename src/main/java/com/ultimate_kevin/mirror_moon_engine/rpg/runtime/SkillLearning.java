package com.ultimate_kevin.mirror_moon_engine.rpg.runtime;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;

/** Progression calculations shared by UI snapshots and authoritative requests. */
public final class SkillLearning {
    private SkillLearning(){}
    public static int rank(PlayerProgress.Character c,SkillDefinition s){return Math.max(0,Math.min(s.growth.maxRank,c.skillRanks.getOrDefault(s.id,s.growth.initiallyLearned?1:0)));}
    public static String learnFailure(PlayerProgress.Character c,SkillDefinition s,SkillRequirements.Context context){
        int next=rank(c,s)+1;
        if(next>s.growth.maxRank)return "已达最高重数";
        if(c.stats.level<s.growth.levelFor(next))return "需要角色等级 "+s.growth.levelFor(next);
        if(c.mastery.getOrDefault(s.id,0)<s.growth.masteryFor(next))return "需要熟练度 "+s.growth.masteryFor(next);
        if(c.cultivation<s.growth.costFor(next))return "需要修为 "+s.growth.costFor(next);
        return s.growth.unlock.failure(context);
    }
    public static boolean active(PlayerProgress.Character c,SkillDefinition s){return (s.kungfu.heart()?s.id.equals(c.activeKungfu):s.kungfu.required.isEmpty()||s.kungfu.required.equals(c.activeKungfu))&&TalentSelections.active(c.talents,s);}
    public static String castFailure(PlayerProgress.Character c,SkillDefinition s){
        if(s.kungfu.heart())return "请在武学界面启用此心法";
        if(rank(c,s)==0)return "尚未学习「"+s.name+"」";
        if(c.stats.level<s.growth.minimumLevel)return "需要角色等级 "+s.growth.minimumLevel;
        if(!s.kungfu.required.isEmpty()&&!s.kungfu.required.equals(c.activeKungfu))return "请先启用所属心法";
        return active(c,s)?"":"请先启用此奇穴";
    }
}
