package com.ultimate_kevin.mirror_moon_engine.rpg.model;

import java.util.*;

/** RefinePanel's owned-first, bind/identity-sorted custom SmallBag list and disabled level examples. */
public final class Jx3StonePicker {
    public static final List<Integer> EXAMPLES=List.of(24423,24424,24425,24426,24427,24428,24429,24430);
    public record Source(int address,int id,boolean bound,int count,int reserved) {
        public Source {if(address<0||id<=0||count<1||reserved<0)throw new IllegalArgumentException("Invalid native stone source");}
    }
    public record Entry(int address,int id,boolean enabled) {}
    private Jx3StonePicker() {}

    public static List<Entry> entries(Collection<Source> sources) {
        var rows=new ArrayList<>(sources);var addresses=new HashSet<Integer>();var held=new HashSet<Integer>();
        for(var source:rows)if(!addresses.add(source.address()))throw new IllegalArgumentException("Duplicate native bag source");
        rows.sort(Comparator.comparing(Source::bound).reversed().thenComparingInt(Source::id).thenComparingInt(Source::address));
        var result=new ArrayList<Entry>();
        for(var source:rows){held.add(source.id());result.add(new Entry(source.address(),source.id(),source.reserved()<source.count()));}
        for(int id:EXAMPLES)if(!held.contains(id))result.add(new Entry(-1,id,false));
        return List.copyOf(result);
    }
}
