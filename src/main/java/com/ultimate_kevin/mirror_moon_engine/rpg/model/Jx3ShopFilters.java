package com.ultimate_kevin.mirror_moon_engine.rpg.model;

import java.util.*;

/** Native discrete selector order over server-authored item metadata. No inferred item memberships. */
public final class Jx3ShopFilters {
    public static final List<String> KEYS=List.of("SchoolSelector","KungfuSelector","EquipPosSelector","AttriSelector","QualitySelector","SkillSelector","HaveReadSelector","CollectFurniture");
    public static final List<String> RANGE_KEYS=List.of("RequireLevelSelector","LevelSelector","ScoreSelector");
    public static final List<String> ORDER=List.of("SchoolSelector","KungfuSelector","EquipPosSelector","AttriSelector","RequireLevelSelector","LevelSelector","QualitySelector","ScoreSelector","SkillSelector","HaveReadSelector","CollectFurniture");
    public static final int MAX_VALUE=1_000_000;
    public record Range(int min,int max) {
        public Range {if(min<0||max<min||max>MAX_VALUE)throw new IllegalArgumentException("商店筛选范围无效");}
        public boolean contains(int value){return value>=min&&value<=max;}
        public String caption(){return min==max?Integer.toString(min):min+"~"+max;}
    }
    public record RangeOption(Range range,boolean selected) {}
    private Jx3ShopFilters() {}
    public static void validate(Map<String,List<String>> values){
        if(values==null||values.size()>KEYS.size())throw new IllegalArgumentException("商店筛选资料无效");
        values.forEach((key,list)->{
            if(!KEYS.contains(key)||list==null||list.size()>16)throw new IllegalArgumentException("商店筛选类型无效");
            var unique=new HashSet<String>();
            for(String value:list)if(value==null||value.isBlank()||value.length()>32||value.codePoints().anyMatch(Character::isISOControl)||!unique.add(value))throw new IllegalArgumentException("商店筛选值无效");
        });
    }
    public static boolean matches(Map<String,List<String>> values,Map<String,? extends Set<String>> selected){
        return matches(values,selected,"");
    }
    public static boolean matches(Map<String,List<String>> values,Map<String,? extends Set<String>> selected,String excluding){
        for(String key:KEYS){var wanted=selected.get(key);if(wanted==null||wanted.isEmpty())continue;
            if(key.equals(excluding))continue;
            if(values.getOrDefault(key,List.of()).stream().noneMatch(wanted::contains))return false;
        }
        return true;
    }
    public static List<String> options(Collection<Map<String,List<String>>> goods,String key){
        var result=new LinkedHashSet<String>();for(var item:goods)result.addAll(item.getOrDefault(key,List.of()));return List.copyOf(result);
    }
    public static void validateNumbers(Map<String,Integer> values){
        if(values==null||values.size()>RANGE_KEYS.size())throw new IllegalArgumentException("商店数值筛选资料无效");
        values.forEach((key,value)->{if(!RANGE_KEYS.contains(key)||value==null||value<0||value>MAX_VALUE)throw new IllegalArgumentException("商店数值筛选值无效");});
    }
    public static boolean matchesNumbers(Map<String,Integer> values,Map<String,? extends Set<Range>> selected,String excluding){
        for(String key:RANGE_KEYS){var wanted=selected.get(key);if(key.equals(excluding)||wanted==null||wanted.isEmpty())continue;
            Integer value=values.get(key);if(value==null||wanted.stream().noneMatch(r->r.contains(value)))return false;
        }
        return true;
    }
    /** GenerateSelector groups more than16 distinct values into at most10 contiguous buckets. */
    public static List<RangeOption> ranges(Collection<Integer> values,Collection<Range> selected){
        var sorted=new ArrayList<>(new TreeSet<>(values));int step=sorted.size()>16?Math.max(2,(sorted.size()+9)/10):1;
        var result=new ArrayList<RangeOption>();
        for(int i=0;i<sorted.size();i+=step)result.add(new RangeOption(new Range(sorted.get(i),sorted.get(Math.min(sorted.size(),i+step)-1)),false));
        // Preserve selections as the native GenerateSelector endpoint/point-kind branches do.
        for(var previous:selected){boolean found=false;
            for(int i=0;i<result.size();i++){var option=result.get(i);var range=option.range;
                if((long)(range.min-previous.min)*(range.max-previous.max)<=0){result.set(i,new RangeOption(range,true));found=true;}
                else if((previous.min<range.min||i==result.size()-1)&&(range.min==range.max)==(previous.min==previous.max)&&!found){result.add(i,new RangeOption(previous,true));break;}
            }
        }
        result.sort(Comparator.comparingInt(o->o.range.min));return List.copyOf(result);
    }
    public static int step(int current,int amount,int maximum){
        if(current<1||amount<1||maximum<1||maximum>ShopMath.MAX_QUANTITY)throw new IllegalArgumentException("购买数量无效");
        return (int)Math.min(maximum,current<amount?amount:(long)current+amount);
    }
}
