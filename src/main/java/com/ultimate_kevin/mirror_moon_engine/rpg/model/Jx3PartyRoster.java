package com.ultimate_kevin.mirror_moon_engine.rpg.model;

import com.google.gson.JsonObject;
import java.util.*;

/** Teammate.lua: own group, excluding self, leader first and offline members last. */
public final class Jx3PartyRoster {
    private Jx3PartyRoster() {}
    public static List<Integer> compactIndices(List<JsonObject> members,String viewer) {
        int group=-1;
        for(int i=0;i<members.size();i++)if(viewer.equals(string(members.get(i),"uuid"))){group=slot(members.get(i),i)/5;break;}
        if(group<0)return List.of();
        var result=new ArrayList<Integer>();
        for(int i=0;i<members.size();i++)if(slot(members.get(i),i)/5==group&&!viewer.equals(string(members.get(i),"uuid")))result.add(i);
        result.sort(Comparator.comparingInt((Integer i)->flag(members.get(i),"leader")?0:flag(members.get(i),"online")?1:2)
                .thenComparingInt(i->slot(members.get(i),i)));
        return List.copyOf(result);
    }
    private static int slot(JsonObject m,int fallback){return m.has("slot")?m.get("slot").getAsInt():fallback;}
    public static String string(JsonObject m,String key){return m.has(key)?m.get(key).getAsString():"";}
    public static boolean flag(JsonObject m,String key){return m.has(key)&&m.get(key).getAsBoolean();}
}
