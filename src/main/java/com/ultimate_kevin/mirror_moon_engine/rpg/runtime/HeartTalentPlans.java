package com.ultimate_kevin.mirror_moon_engine.rpg.runtime;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import java.util.*;

/** Per-heart plan books with lazy, non-destructive import of existing global plan maps. */
public final class HeartTalentPlans {
    private HeartTalentPlans() {}
    public static final class Book {
        public int current=1;
        public Map<Integer,Map<String,String>> plans=new LinkedHashMap<>();
    }
    public static boolean belongs(SkillDefinition skill,String heartId,Map<String,SkillDefinition> library) {
        if(skill==null||skill.kungfu.heart()||skill.growth.talentGroup.isEmpty())return false;
        if(heartId.isEmpty())return skill.kungfu.required.isEmpty()&&skill.ui.page==SkillUi.Page.SCHOOL&&skill.ui.mountKungfuId==0;
        var heart=library.get(heartId);
        return heart!=null&&heart.kungfu.heart()&&skill.ui.page==SkillUi.Page.SCHOOL
                &&skill.ui.schoolId==heart.ui.schoolId&&skill.ui.mountKungfuId==heart.kungfu.mountId
                &&(skill.kungfu.required.isEmpty()||skill.kungfu.required.equals(heartId));
    }
    public static Map<String,String> filter(Map<String,String> values,String heart,Map<String,SkillDefinition> library) {
        var result=new LinkedHashMap<String,String>();
        values.forEach((key,id)->{if(belongs(library.get(id),heart,library))result.put(key,id);});return result;
    }
    private static Map<String,String> importSelections(Map<String,String> values,String heart,Map<String,SkillDefinition> library) {
        var result=filter(values,heart,library);
        // An unavailable definition has no trustworthy heart binding. Retain it and reject activation,
        // rather than interpreting an old nonempty plan as an empty one and overwriting it.
        values.forEach((key,id)->{if(!library.containsKey(id))result.put(key,id);});return result;
    }
    private static void validateHeart(String heart,Map<String,SkillDefinition> library){
        if(!heart.isEmpty()&&!SkillKungfu.identifier(heart))throw new IllegalArgumentException("无效心法方案标识");
        if(!heart.isEmpty()&&(library.get(heart)==null||!library.get(heart).kungfu.heart()))throw new IllegalArgumentException("此心法定义已不存在");
    }
    private static Book imported(PlayerProgress.Character c,String heart,Map<String,SkillDefinition> library) {
        validateHeart(heart,library);
        var value=new Book();value.current=heart.equals(c.activeKungfu)?c.talentPlan:1;
        c.talentPlans.forEach((number,selections)->{
            var own=importSelections(selections,heart,library);if(!own.isEmpty())value.plans.put(number,own);
        });
        if(!heart.equals(c.activeKungfu)&&value.plans.containsKey(c.talentPlan))value.current=c.talentPlan;
        var live=filter(c.talents,heart,library);
        if(!heart.equals(c.activeKungfu)&&!live.isEmpty()){value.current=c.talentPlan;value.plans.put(value.current,live);}
        if(heart.equals(c.activeKungfu))value.plans.put(value.current,filter(c.talents,heart,library));
        return value;
    }
    private static Book read(PlayerProgress.Character c,String heart,Map<String,SkillDefinition> library) {
        validateHeart(heart,library);
        var existing=c.heartTalentPlans.get(heart);return existing==null?imported(c,heart,library):existing;
    }
    private static Book book(PlayerProgress.Character c,String heart,Map<String,SkillDefinition> library) {
        validateHeart(heart,library);
        return c.heartTalentPlans.computeIfAbsent(heart,key->imported(c,key,library));
    }
    private static boolean preserveLegacyHeartPlans(PlayerProgress.Character c,Map<String,SkillDefinition> library) {
        var hearts=new ArrayList<String>();hearts.add("");
        library.values().stream().filter(s->s.kungfu.heart()).map(s->s.id).forEach(hearts::add);
        boolean changed=false;
        for(String heart:hearts)if(!c.heartTalentPlans.containsKey(heart)&&c.talentPlans.values().stream()
                .anyMatch(plan->plan.values().stream().anyMatch(id->belongs(library.get(id),heart,library)))){
            c.heartTalentPlans.put(heart,imported(c,heart,library));changed=true;
        }return changed;
    }
    /** Saving the active plan is automatic. Legacy maps remain readable by old APIs/presets. */
    public static boolean capture(PlayerProgress.Character c,Map<String,SkillDefinition> library) {
        boolean changed=preserveLegacyHeartPlans(c,library);
        changed|=!c.heartTalentPlans.containsKey(c.activeKungfu);
        var book=book(c,c.activeKungfu,library);var own=filter(c.talents,c.activeKungfu,library);
        if(book.current!=c.talentPlan){book.current=c.talentPlan;changed=true;}
        own=retainUnknown(book.plans.getOrDefault(book.current,Map.of()),own,library);
        if(!own.equals(book.plans.get(book.current))){book.plans.put(book.current,own);changed=true;}
        var legacy=retainUnknown(c.talentPlans.getOrDefault(c.talentPlan,Map.of()),c.talents,library);
        if(!legacy.equals(c.talentPlans.get(c.talentPlan))){c.talentPlans.put(c.talentPlan,legacy);changed=true;}
        return changed;
    }
    private static Map<String,String> retainUnknown(Map<String,String> previous,Map<String,String> current,Map<String,SkillDefinition> library) {
        var result=new LinkedHashMap<String,String>();previous.forEach((key,id)->{if(!library.containsKey(id))result.put(key,id);});result.putAll(current);return result;
    }
    public static int current(PlayerProgress.Character c,String heart,Map<String,SkillDefinition> library) {
        validateHeart(heart,library);
        return heart.equals(c.activeKungfu)?c.talentPlan:read(c,heart,library).current;
    }
    public static Map<String,String> preview(PlayerProgress.Character c,String heart,int number,Map<String,SkillDefinition> library) {
        validateHeart(heart,library);
        if(number<1||number>5)throw new IllegalArgumentException("方案为1至5");
        if(heart.equals(c.activeKungfu)&&number==c.talentPlan)return Map.copyOf(filter(c.talents,heart,library));
        var book=read(c,heart,library);var plan=book.plans.get(number);
        // Old preset APIs and authoring tools may add a legacy plan after this heart was first opened.
        return Map.copyOf(plan!=null?plan:importSelections(c.talentPlans.getOrDefault(number,Map.of()),heart,library));
    }
    private static void replace(PlayerProgress.Character c,String heart,Map<String,String> own,Map<String,SkillDefinition> library) {
        c.talents.entrySet().removeIf(e->belongs(library.get(e.getValue()),heart,library));c.talents.putAll(own);
    }
    public static void enable(PlayerProgress.Character c,String heart,int number,Map<String,String> selections,Map<String,SkillDefinition> library) {
        if(!heart.equals(c.activeKungfu))throw new IllegalStateException("当前心法已改变");
        if(number<1||number>5||selections==null||selections.entrySet().stream().anyMatch(e->!belongs(library.get(e.getValue()),heart,library))
                ||!TalentSelections.validPlan(c,selections,library))throw new IllegalArgumentException("目标奇穴方案无效");
        capture(c,library);var book=book(c,heart,library);replace(c,heart,selections,library);
        book.current=number;book.plans.put(number,new LinkedHashMap<>(selections));c.talentPlan=number;capture(c,library);
    }
    /** Heart activation restores that heart's own current plan, without resetting skill clocks or wallets. */
    public static void activate(PlayerProgress.Character c,String heart,Map<String,SkillDefinition> library) {
        var next=read(c,heart,library);var selections=preview(c,heart,next.current,library);capture(c,library);
        c.heartTalentPlans.putIfAbsent(heart,next);
        String previous=c.activeKungfu;
        // Unscoped legacy talents remain global when a player first adopts a heart.
        if(!previous.isEmpty())c.talents.entrySet().removeIf(e->belongs(library.get(e.getValue()),previous,library));
        c.activeKungfu=heart;c.talentPlan=next.current;replace(c,heart,selections,library);capture(c,library);
    }
    public static void sanitize(PlayerProgress.Character c) {
        if(c.heartTalentPlans==null)c.heartTalentPlans=new LinkedHashMap<>();
        c.heartTalentPlans.entrySet().removeIf(e->e.getKey()==null||!e.getKey().isEmpty()&&!SkillKungfu.identifier(e.getKey())||e.getValue()==null);
        for(var book:c.heartTalentPlans.values()){
            book.current=Math.max(1,Math.min(5,book.current));
            var clean=new LinkedHashMap<Integer,Map<String,String>>();
            if(book.plans!=null)book.plans.forEach((number,plan)->{
                if(number!=null&&number>=1&&number<=5&&plan!=null){
                    var values=new LinkedHashMap<>(plan);values.entrySet().removeIf(e->e.getKey()==null||e.getKey().length()>96||!SkillKungfu.identifier(e.getValue()));
                    clean.put(number,values);
                }
            });book.plans=clean;
        }
    }
}
