package com.ultimate_kevin.mirror_moon_engine.rpg.runtime;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import java.util.*;

/** Prepare single-skill learning and its automatic talent selection before spending either fee. */
public final class TalentLearning {
    private TalentLearning() {}
    public record Quote(long cost,String failure) {}
    private static String stamp(PlayerProgress.Character c){
        return SkillCodec.GSON.toJson(List.of(c.activeKungfu,c.talentPlan,c.talents,c.skillRanks,c.stats.level,c.cultivation));
    }
    public static final class Prepared {
        private final String failure,expected;
        private final long cost;
        private final Map<String,Integer> ranks,buffs;
        private final Map<String,String> selections;
        private boolean committed;
        private Prepared(PlayerProgress.Character c,String failure,long cost,Map<String,Integer> ranks,Map<String,String> selections,Map<String,Integer> buffs,boolean capture){
            this.failure=failure;this.cost=cost;this.ranks=Map.copyOf(ranks);this.selections=Map.copyOf(selections);this.buffs=Map.copyOf(buffs);expected=capture?stamp(c):null;
        }
        public String failure(){return failure;}
        public boolean valid(){return failure.isEmpty();}
        public long cost(){return cost;}
        public Map<String,Integer> buffs(){return buffs;}
        public void commit(PlayerProgress.Character c){
            if(!valid()||committed||expected==null||!expected.equals(stamp(c))||c.cultivation<cost)throw new IllegalStateException("学习或奇穴资料已改变");
            c.cultivation-=cost;c.skillRanks.putAll(ranks);c.talents.clear();c.talents.putAll(selections);committed=true;
        }
    }
    private static Prepared failed(PlayerProgress.Character c,String reason){return new Prepared(c,reason,0,Map.of(),Map.of(),Map.of(),false);}
    public static Prepared prepare(PlayerProgress.Character c,SkillDefinition skill,boolean select,Map<String,SkillDefinition> library,
                                   SkillRequirements.Context context,Jx3TalentRules rules){
        return prepare(c,skill,select,library,context,rules,true);
    }
    public static Quote quote(PlayerProgress.Character c,SkillDefinition skill,boolean select,Map<String,SkillDefinition> library,
                              SkillRequirements.Context context,Jx3TalentRules rules){
        var result=prepare(c,skill,select,library,context,rules,false);return new Quote(result.cost(),result.failure());
    }
    private static Prepared prepare(PlayerProgress.Character c,SkillDefinition skill,boolean select,Map<String,SkillDefinition> library,
                                    SkillRequirements.Context context,Jx3TalentRules rules,boolean capture){
        if(skill==null)return failed(c,"招式定义已不存在");
        int rank=SkillLearning.rank(c,skill);long cost=0;var ranks=new LinkedHashMap<String,Integer>();var buffs=new LinkedHashMap<String,Integer>();
        if(select){
            if(rank<1||skill.growth.talentGroup.isEmpty()||c.stats.level<skill.growth.minimumLevel)return failed(c,"请先满足等级并学习此奇穴");
        }else{
            String failure=SkillLearning.learnFailure(c,skill,context);if(!failure.isEmpty())return failed(c,failure);
            cost=skill.growth.costFor(rank+1);ranks.put(skill.id,rank+1);buffs.putAll(skill.growth.unlock.consumedBuffs(context));
        }
        var selections=new LinkedHashMap<>(c.talents);
        if(!skill.growth.talentGroup.isEmpty()){
            boolean activated=TalentSelections.activate(selections,skill);
            if(!activated&&(select||skill.ui.originalSkillId>0))return failed(c,"混选池已满，请在武学界面整体更换");
            if(skill.ui.originalSkillId>0&&skill.growth.talentChoices==3&&TalentSelections.selected(selections,skill.growth.talentKey()).size()!=3)
                return failed(c,"请在混选池整体选择三个奇穴");
            if(!selections.equals(c.talents))try{
                cost=Math.addExact(cost,NativeTalentCosts.quote(library.get(c.activeKungfu),c.talents,selections,library,rules));
            }catch(IllegalArgumentException invalid){return failed(c,invalid.getMessage());}
        }
        if(cost>c.cultivation)return new Prepared(c,"修为不足以学习并启用此奇穴",cost,ranks,selections,buffs,false);
        return new Prepared(c,"",cost,ranks,selections,buffs,capture);
    }
}
