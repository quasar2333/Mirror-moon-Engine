package com.ultimate_kevin.mirror_moon_engine.rpg.runtime;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import java.util.*;

/** Read-only projection of the heart and talent portion of an atomic combined preset. */
public final class CombatPresetTalents {
    private CombatPresetTalents() {}
    public record Quote(long cost,String failure) { public boolean valid(){return failure.isEmpty();} }
    private record Projection(PlayerProgress.Character character,long cost,String failure) {}

    private static PlayerProgress.Character copy(PlayerProgress.Character c) {
        var result=new PlayerProgress.Character();result.activeKungfu=c.activeKungfu;result.talentPlan=c.talentPlan;
        result.stats.level=c.stats.level;result.cultivation=c.cultivation;result.skillRanks.putAll(c.skillRanks);
        result.talents.putAll(c.talents);c.talentPlans.forEach((n,plan)->result.talentPlans.put(n,new LinkedHashMap<>(plan)));
        c.heartTalentPlans.forEach((heart,book)->{
            var target=new HeartTalentPlans.Book();target.current=book.current;
            book.plans.forEach((n,plan)->target.plans.put(n,new LinkedHashMap<>(plan)));result.heartTalentPlans.put(heart,target);
        });return result;
    }
    private static String stamp(PlayerProgress.Character c) {
        return SkillCodec.GSON.toJson(List.of(c.activeKungfu,c.talentPlan,c.talents,c.talentPlans,c.heartTalentPlans,
                c.skillRanks,c.stats.level,c.cultivation));
    }
    private static String planFailure(PlayerProgress.Character c,Map<String,String> plan,Map<String,SkillDefinition> library) {
        if(!TalentSelections.validPlan(c,plan,library))return "武学方案中有未学习或已变更的奇穴";
        var counts=new HashMap<String,Integer>();plan.values().forEach(id->counts.merge(library.get(id).growth.talentKey(),1,Integer::sum));
        return plan.values().stream().map(library::get).anyMatch(s->s.growth.talentChoices==3&&counts.get(s.growth.talentKey())!=3)
                ?"混选方案需要三个不同招式":"";
    }
    private static String ownPlanFailure(PlayerProgress.Character c,String heart,Map<String,String> plan,Map<String,SkillDefinition> library) {
        String failure=planFailure(c,plan,library);
        if(!failure.isEmpty())return failure;
        return plan.values().stream().anyMatch(id->!HeartTalentPlans.belongs(library.get(id),heart,library))
                ?"武学方案中有不属于此心法的奇穴":"";
    }
    public static String referenceFailure(PlayerProgress.Character c,String heart,int number,
                                          Map<String,SkillDefinition> library,Jx3TalentRules rules) {
        if(number<0||number>5)return "方案为1至5";
        if(number>0&&c.stats.level<rules.desktopLevel())return "需要角色等级 "+rules.desktopLevel();
        try{
            int selected=number==0?HeartTalentPlans.current(c,heart,library):number;
            String failure=ownPlanFailure(c,heart,HeartTalentPlans.preview(c,heart,selected,library),library);
            if(!failure.isEmpty())return failure;
            // Preserve explicit unscoped choices from pre-heart saves without importing another heart.
            var legacy=c.talentPlans.get(selected);
            if(legacy!=null)return planFailure(c,HeartTalentPlans.filter(legacy,"",library),library);
            return "";
        }catch(IllegalArgumentException invalid){return invalid.getMessage();}
    }
    private static Projection project(PlayerProgress.Character c,String heart,int number,
                                      Map<String,SkillDefinition> library,Jx3TalentRules rules) {
        String failure=referenceFailure(c,heart,number,library,rules);
        if(!failure.isEmpty())return new Projection(null,0,failure);
        var definition=library.get(heart);
        if(definition==null||!definition.kungfu.heart()||SkillLearning.rank(c,definition)<1||c.stats.level<definition.growth.minimumLevel)
            return new Projection(null,0,"尚未满足此心法的学习和等级条件");
        var future=copy(c);
        try{
            int current=HeartTalentPlans.current(c,heart,library);
            failure=ownPlanFailure(c,heart,HeartTalentPlans.preview(c,heart,current,library),library);
            if(!failure.isEmpty())return new Projection(null,0,failure);
            HeartTalentPlans.activate(future,heart,library);long cost=0;
            if(number>0&&number!=future.talentPlan){
                var quote=TalentPlanChanges.quote(future,heart,number,library,id->0,rules);
                if(!quote.valid())return new Projection(null,quote.cost(),quote.failure());
                cost=quote.cost();HeartTalentPlans.enable(future,heart,number,quote.selections(),library);
            }
            if(number>0){
                var book=c.heartTalentPlans.get(heart);var legacy=c.talentPlans.get(number);
                if(legacy!=null&&(book==null||!book.plans.containsKey(number))){
                    var globals=HeartTalentPlans.filter(legacy,"",library);
                    if(!globals.isEmpty()){
                        future.talents.entrySet().removeIf(e->HeartTalentPlans.belongs(library.get(e.getValue()),"",library));
                        future.talents.putAll(globals);
                    }
                }
            }
            failure=planFailure(future,future.talents,library);
            if(!failure.isEmpty())return new Projection(null,0,failure);
            future.cultivation-=cost;HeartTalentPlans.capture(future,library);return new Projection(future,cost,"");
        }catch(IllegalArgumentException|IllegalStateException invalid){return new Projection(null,0,"武学方案资料已改变，请重新打开");}
    }
    public static Quote quote(PlayerProgress.Character c,String heart,int number,Map<String,SkillDefinition> library,Jx3TalentRules rules) {
        var result=project(c,heart,number,library,rules);return new Quote(result.cost(),result.failure());
    }
    public static final class Prepared {
        private final Projection projection;
        private final String expected,heart;
        private final int number;
        private final Map<String,SkillDefinition> library;
        private final Jx3TalentRules rules;
        private boolean committed;
        private Prepared(PlayerProgress.Character c,String heart,int number,Map<String,SkillDefinition> library,Jx3TalentRules rules) {
            this.heart=heart;this.number=number;this.library=library;this.rules=rules;
            projection=project(c,heart,number,library,rules);expected=stamp(c);
        }
        public boolean valid(){return projection.failure().isEmpty();}
        public String failure(){return projection.failure();}
        public long cost(){return projection.cost();}
        /** Validate before committing equipment; the returned action only installs the prepared data. */
        Runnable commitAction(PlayerProgress.Character c) {
            var latest=project(c,heart,number,library,rules);
            if(!valid()||committed||!expected.equals(stamp(c))||!latest.failure().isEmpty()
                    ||latest.cost()!=cost()||!stamp(projection.character()).equals(stamp(latest.character())))
                throw new IllegalStateException("战斗预设的武学方案已改变");
            return ()->{
                if(committed)throw new IllegalStateException("战斗预设的武学方案已提交");
                var future=projection.character();c.activeKungfu=future.activeKungfu;c.talentPlan=future.talentPlan;c.cultivation=future.cultivation;
                c.talents.clear();c.talents.putAll(future.talents);c.talentPlans.clear();c.talentPlans.putAll(future.talentPlans);
                c.heartTalentPlans.clear();c.heartTalentPlans.putAll(future.heartTalentPlans);committed=true;
            };
        }
        public void commit(PlayerProgress.Character c) {
            commitAction(c).run();
        }
    }
    public static Prepared prepare(PlayerProgress.Character c,String heart,int number,Map<String,SkillDefinition> library,Jx3TalentRules rules) {
        return new Prepared(c,heart,number,library,rules);
    }
}
