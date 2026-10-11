package com.ultimate_kevin.mirror_moon_engine.rpg.model;

import java.util.*;

/** The same predicates govern learning, casting and event execution. Groups are ANDed. */
public final class SkillRequirements {
    public enum Kind { BUFF, RESOURCE, HEALTH, LEVEL, SKILL_RANK, TAG, HELD_ITEM, DISTANCE }
    public enum Match { ALL, ANY }
    public static final class Group {
        public Match match = Match.ALL;
        public List<Predicate> predicates = new ArrayList<>();
    }
    public static final class Predicate {
        public Kind kind = Kind.BUFF;
        public String key = "";
        public double minimum = 1, maximum = 1000000;
        public boolean negate, consume;
    }
    public List<Group> groups = new ArrayList<>();
    public interface Context {
        int buffStacks(String key);
        double resource(String key);
        double healthRatio();
        int level();
        int rank(String skill);
        boolean tag(String key);
        String heldItem();
        double distance();
    }
    public boolean matches(Context c) { return groups.stream().allMatch(g -> g.match == Match.ALL
            ? g.predicates.stream().allMatch(p -> test(p,c)) : g.predicates.stream().anyMatch(p -> test(p,c))); }
    public static boolean test(Predicate p,Context c) {
        double value = switch(p.kind) {
            case BUFF -> c.buffStacks(p.key); case RESOURCE -> c.resource(p.key);
            case HEALTH -> c.healthRatio()*100; case LEVEL -> c.level();
            case SKILL_RANK -> c.rank(p.key); case TAG -> c.tag(p.key)?1:0;
            case HELD_ITEM -> p.key.equals(c.heldItem())?1:0; case DISTANCE -> c.distance();
        };
        boolean pass=value>=p.minimum && value<=p.maximum;
        return p.negate ? !pass : pass;
    }
    public String failure(Context c) {
        for(var g:groups) {
            if(g.match==Match.ALL)for(var p:g.predicates)if(!test(p,c))return describe(p);
            if(g.match==Match.ANY && g.predicates.stream().noneMatch(p->test(p,c)))
                return "满足任一条件："+String.join(" / ",g.predicates.stream().map(SkillRequirements::describe).toList());
        }
        return "";
    }
    /** ANY pays only the first satisfied alternative, in the order chosen by the author. */
    public Map<String,Integer> consumedBuffs(Context c) {
        Map<String,Integer> result=new LinkedHashMap<>();if(!matches(c))return result;
        for(var g:groups){for(var p:g.predicates){if(!test(p,c))continue;
            if(p.consume&&p.kind==Kind.BUFF&&!p.negate)result.merge(p.key,(int)Math.ceil(p.minimum),Math::max);
            if(g.match==Match.ANY)break;
        }}return result;
    }
    public static String kindName(Kind kind) { return switch(kind) {
        case BUFF->"状态层数"; case RESOURCE->"资源数值"; case HEALTH->"生命百分比";
        case LEVEL->"角色等级"; case SKILL_RANK->"招式重数"; case TAG->"实体标签";
        case HELD_ITEM->"手持物品"; case DISTANCE->"目标距离";
    }; }
    public static String describe(Predicate p) {
        String name=kindName(p.kind)+(p.key.isEmpty()?"":"「"+p.key+"」");
        String range=p.kind==Kind.TAG||p.kind==Kind.HELD_ITEM?"":p.maximum>=1000000?" ≥ "+number(p.minimum):" "+number(p.minimum)+"–"+number(p.maximum);
        return (p.negate?"不满足：":"需要：")+name+range+(p.consume?"（成功时消耗）":"");
    }
    private static String number(double n){return n==Math.rint(n)?Long.toString((long)n):String.format(Locale.ROOT,"%.1f",n);}
    public List<String> validate(String prefix) {
        List<String> errors=new ArrayList<>();
        if(groups==null || groups.size()>8){errors.add(prefix+"最多八组条件");return errors;}
        int count=0;
        for(var g:groups){
            if(g==null||g.match==null||g.predicates==null||g.predicates.isEmpty()){errors.add(prefix+"条件组不能为空");continue;}
            count+=g.predicates.size();
            for(var p:g.predicates){
                if(p==null||p.kind==null||p.key==null||p.key.length()>96){errors.add(prefix+"条件类型或关联标识无效");continue;}
                if(!Double.isFinite(p.minimum)||!Double.isFinite(p.maximum)||p.minimum<0||p.maximum<p.minimum||p.maximum>1000000)errors.add(prefix+"条件范围应在 0–1000000 且下限不高于上限");
                if(Set.of(Kind.BUFF,Kind.RESOURCE,Kind.SKILL_RANK,Kind.TAG,Kind.HELD_ITEM).contains(p.kind)&&p.key.isBlank())errors.add(prefix+"条件需要关联标识");
                if(p.consume&&(p.kind!=Kind.BUFF||p.negate||p.minimum<1||p.minimum>32))errors.add(prefix+"仅允许消耗 1–32 层正向状态条件");
                if(p.consume&&SkillDefinition.RIDING_BUFF.equals(p.key))errors.add(prefix+"骑乘状态不能消耗，请使用下坐骑效果");
            }
        }
        if(count>32)errors.add(prefix+"最多三十二项条件");return errors;
    }
}
