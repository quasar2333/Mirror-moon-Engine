package com.ultimate_kevin.mirror_moon_engine.rpg.runtime;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import java.util.*;
import java.util.function.ToIntFunction;

/** Prepare every plan, quote and shortcut before the server's single enable commit. */
public final class TalentPlanChanges {
    private TalentPlanChanges() {}
    public record Quote(Map<String,String> selections,long cost,Map<String,Integer> revisions,String failure) {
        public Quote { selections=Map.copyOf(selections);revisions=Map.copyOf(revisions); }
        public boolean valid(){return failure.isEmpty();}
    }
    public static Quote quote(PlayerProgress.Character c,String heart,int number,Map<String,SkillDefinition> library,
                              ToIntFunction<String> revision,Jx3TalentRules rules) {
        if(!c.activeKungfu.equals(heart))return failed("请先启用此心法");
        if(c.stats.level<rules.desktopLevel())return failed("需要角色等级 "+rules.desktopLevel());
        if(number<1||number>5||number==c.talentPlan)return failed("此奇穴方案已启用或编号无效");
        if(!heart.isEmpty()){
            var definition=library.get(heart);
            if(definition==null||!definition.kungfu.heart()||SkillLearning.rank(c,definition)<1)return failed("请先启用已学会的心法");
        }
        try{
            var target=HeartTalentPlans.preview(c,heart,number,library);
            if(!TalentSelections.validPlan(c,target,library)||target.values().stream().anyMatch(id->!HeartTalentPlans.belongs(library.get(id),heart,library)))
                return failed("方案中有未学习或已变更的奇穴");
            var counts=new HashMap<String,Integer>();target.values().forEach(id->counts.merge(library.get(id).growth.talentKey(),1,Integer::sum));
            if(target.values().stream().map(library::get).anyMatch(s->s.growth.talentChoices==3&&counts.get(s.growth.talentKey())!=3))
                return failed("混选方案需要三个不同招式");
            var current=HeartTalentPlans.filter(c.talents,heart,library);
            long cost=NativeTalentCosts.quote(library.get(heart),current,target,library,rules);
            var versions=new LinkedHashMap<String,Integer>();
            if(!heart.isEmpty())versions.put(heart,revision.applyAsInt(heart));
            for(String id:current.values())versions.put(id,revision.applyAsInt(id));
            for(String id:target.values())versions.put(id,revision.applyAsInt(id));
            return new Quote(target,cost,versions,cost>c.cultivation?"修为不足以启用此方案":"");
        }catch(IllegalArgumentException invalid){return failed(invalid.getMessage());}
    }
    private static Quote failed(String message){return new Quote(Map.of(),0,Map.of(),message);}
    public static final class Prepared {
        private final TalentPlanChange request;
        private final Quote quote;
        private final Map<String,SkillDefinition> library;
        private final List<String> loadout;
        private final List<String> expectedLoadout;
        private final Map<Integer,Jx3ItemShortcut> items;
        private final ToIntFunction<String> revision;
        private final Jx3TalentRules rules;
        private boolean committed;
        private Prepared(TalentPlanChange request,Quote quote,Map<String,SkillDefinition> library,List<String> loadout,PlayerProgress.Character c,
                         ToIntFunction<String> revision,Jx3TalentRules rules){
            this.request=request;this.quote=quote;this.library=Map.copyOf(library);this.loadout=List.copyOf(loadout);
            expectedLoadout=List.copyOf(c.loadout);items=Map.copyOf(c.itemShortcuts);
            this.revision=revision;this.rules=rules;
        }
        public boolean valid(){return quote.valid();}
        public String failure(){return quote.failure();}
        public long cost(){return quote.cost();}
        public void commit(PlayerProgress.Character c){
            var latest=TalentPlanChanges.quote(c,request.heart(),request.to(),library,revision,rules);
            if(!valid()||committed||!request.heart().equals(c.activeKungfu)||request.from()!=c.talentPlan||c.cultivation<quote.cost()
                    ||!request.current().equals(TalentRecommendation.fingerprint(c.talents))
                    ||!request.target().equals(TalentRecommendation.fingerprint(HeartTalentPlans.preview(c,request.heart(),request.to(),library)))
                    ||!c.loadout.equals(expectedLoadout)||!c.itemShortcuts.equals(items)||!latest.valid()
                    ||latest.cost()!=quote.cost()||!request.revisions().equals(latest.revisions()))
                throw new IllegalStateException("奇穴方案准备结果已失效");
            HeartTalentPlans.enable(c,request.heart(),request.to(),quote.selections(),library);
            c.loadout.clear();c.loadout.addAll(loadout);c.cultivation-=quote.cost();committed=true;
        }
    }
    public static Prepared prepare(PlayerProgress.Character c,TalentPlanChange request,Map<String,SkillDefinition> library,
                                   ToIntFunction<String> revision,Jx3TalentRules rules){
        Quote value;
        if(!request.heart().equals(c.activeKungfu)||request.from()!=c.talentPlan
                ||!request.current().equals(TalentRecommendation.fingerprint(c.talents)))value=failed("当前心法或奇穴方案已改变，请重新确认");
        else{
            value=quote(c,request.heart(),request.to(),library,revision,rules);
            if(value.valid()&&(!request.target().equals(TalentRecommendation.fingerprint(value.selections()))
                    ||request.cost()!=value.cost()||!request.revisions().equals(value.revisions())))value=failed("方案或费用资料已更新，请重新确认");
        }
        var slots=new ArrayList<>(c.loadout);
        if(value.valid()&&slots.size()!=Jx3ActionBarSlots.TOTAL)value=failed("快捷栏资料无效");
        if(value.valid()&&request.replaceShortcuts()){
            var before=HeartTalentPlans.filter(c.talents,request.heart(),library);var replacements=new HashMap<String,String>();
            var pools=new LinkedHashSet<String>();before.values().forEach(id->pools.add(library.get(id).growth.talentKey()));
            for(String pool:pools){
                var old=TalentSelections.selected(before,pool);var next=TalentSelections.selected(value.selections(),pool);
                var removed=old.stream().filter(id->!next.contains(id)).toList();var added=next.stream().filter(id->!old.contains(id)).toList();
                for(int i=0;i<Math.min(removed.size(),added.size());i++)replacements.put(removed.get(i),added.get(i));
            }
            for(int slot=0;slot<slots.size();slot++)if(!c.itemShortcuts.containsKey(slot)&&replacements.containsKey(slots.get(slot)))slots.set(slot,replacements.get(slots.get(slot)));
        }
        return new Prepared(request,value,library,slots,c,revision,rules);
    }
}
