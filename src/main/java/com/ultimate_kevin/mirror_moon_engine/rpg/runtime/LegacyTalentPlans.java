package com.ultimate_kevin.mirror_moon_engine.rpg.runtime;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import java.util.*;

/** Compatibility for packet15; it may save a copy, but cannot bypass current heart books or fees. */
public final class LegacyTalentPlans {
    private LegacyTalentPlans() {}
    public static final class Prepared {
        private final String failure,expected;
        private final int number;
        private final long cost;
        private final Map<String,String> selections;
        private final Map<String,SkillDefinition> library;
        private final CombatPresetTalents.Prepared heart;
        private boolean committed;
        private Prepared(PlayerProgress.Character c,int number,String failure,long cost,Map<String,String> selections,
                         Map<String,SkillDefinition> library,CombatPresetTalents.Prepared heart){
            this.number=number;this.failure=failure;this.cost=cost;this.selections=Map.copyOf(selections);this.library=library;this.heart=heart;expected=stamp(c);
        }
        public boolean valid(){return failure.isEmpty();}
        public String failure(){return failure;}
        public long cost(){return cost;}
        public void commit(PlayerProgress.Character c){
            if(!valid()||committed||!expected.equals(stamp(c))||c.cultivation<cost)throw new IllegalStateException("武学方案资料已改变");
            if(heart!=null)heart.commit(c);
            else{HeartTalentPlans.enable(c,c.activeKungfu,number,selections,library);c.cultivation-=cost;}
            committed=true;
        }
    }
    private static String stamp(PlayerProgress.Character c){
        return SkillCodec.GSON.toJson(List.of(c.activeKungfu,c.talentPlan,c.talents,c.talentPlans,c.heartTalentPlans,c.skillRanks,c.stats.level,c.cultivation));
    }
    private static Prepared failed(PlayerProgress.Character c,int number,String message,Map<String,SkillDefinition> library){return new Prepared(c,number,message,0,Map.of(),library,null);}
    public static Prepared prepare(PlayerProgress.Character c,int number,boolean save,Map<String,SkillDefinition> library,Jx3TalentRules rules){
        if(number<1||number>5)return failed(c,number,"方案为1至5",library);
        if(c.stats.level<rules.desktopLevel())return failed(c,number,"需要角色等级 "+rules.desktopLevel(),library);
        if(!save&&!c.activeKungfu.isEmpty()){
            var value=CombatPresetTalents.prepare(c,c.activeKungfu,number,library,rules);
            return new Prepared(c,number,value.failure(),value.cost(),Map.of(),library,value);
        }
        try{
            var selections=save?HeartTalentPlans.filter(c.talents,c.activeKungfu,library):HeartTalentPlans.preview(c,c.activeKungfu,number,library);
            if(!TalentSelections.validPlan(c,save?c.talents:selections,library))return failed(c,number,"方案中有未学习、暂缺或已变更的奇穴",library);
            long cost=save?0:NativeTalentCosts.quote(library.get(c.activeKungfu),HeartTalentPlans.filter(c.talents,c.activeKungfu,library),selections,library,rules);
            if(cost>c.cultivation)return failed(c,number,"修为不足以启用此方案",library);
            return new Prepared(c,number,"",cost,selections,library,null);
        }catch(IllegalArgumentException|IllegalStateException invalid){return failed(c,number,"武学方案资料已改变，请重新打开",library);}
    }
}
