package com.ultimate_kevin.mirror_moon_engine.rpg.model;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Desktop BuffMgr defaults and time_lib.Time_GetTextData, with Minecraft ticks as the clock input. */
public final class Jx3BuffDisplay {
    private static final Set<String> NEGATIVE=Set.of("DOT","STUN","KNOCKDOWN","SLOW","SILENCE","DISARM","VULNERABILITY","HEALING_REDUCTION");
    public static final int COLUMNS=16;
    private Jx3BuffDisplay() {}
    public record Time(String text,int font) {}
    public static boolean negative(JsonObject buff){return buff.has("negative")?buff.get("negative").getAsBoolean():NEGATIVE.contains(buff.get("type").getAsString());}
    public static boolean persistent(JsonObject buff){return buff.has("persistent")&&buff.get("persistent").getAsBoolean();}
    public static List<JsonObject> select(JsonArray buffs,boolean negative,double elapsedTicks){
        var result=new ArrayList<JsonObject>();if(buffs==null)return result;
        for(var value:buffs){var buff=value.getAsJsonObject();
            if(negative(buff)==negative&&(persistent(buff)||buff.get("remaining").getAsDouble()>elapsedTicks))result.add(buff);
        }
        return result;
    }
    public static Time time(double remainingTicks,boolean persistent){
        if(persistent||!Double.isFinite(remainingTicks)||remainingTicks<=0)return new Time("",162);
        long seconds=(long)Math.floor(remainingTicks/20),hours=seconds/3600,minutes=seconds/60%60,rest=seconds%60;
        if(hours>0)return new Time(Long.toString(hours+(minutes>0||rest>0?1:0)),162);
        if(minutes>0)return new Time((minutes+(rest>0?1:0))+"'",163);
        return new Time(rest+"''",166);
    }
    /** Keep original icon size/gap; reserve the original window's 20px time allowance on every row. */
    public static int columns(double available,boolean target){return Math.max(1,Math.min(COLUMNS,(int)Math.floor((available+1)/((target?35:40)*.5+1))));}
    public static double x(int index,boolean target,int columns){return index%columns*((target?35:40)+2)*.5;}
    public static double y(int index,boolean target,int columns){return index/columns*((target?35:40)+20)*.5;}
    public static double width(boolean target,int columns){return columns*((target?35:40)+2)*.5-1;}
    public static double height(int count,boolean target,int columns,double origin){return origin+Math.max(1,(count+columns-1)/columns)*((target?35:40)+20)*.5;}
    public static int columns(double available,Jx3BuffSettings.ListSettings settings){
        return Math.max(1,Math.min(settings.columns(),(int)Math.floor((available+1)/(settings.size*.5+1))));
    }
    public static double x(int index,Jx3BuffSettings.ListSettings settings,int columns){
        int column=index%columns;
        return (settings.rightToLeft?columns-1-column:column)*(settings.size+2)*.5;
    }
    public static double rowHeight(Jx3BuffSettings.ListSettings settings){return (settings.size+(settings.showTime?20:2))*.5;}
    public static double y(int index,Jx3BuffSettings.ListSettings settings,int columns){return index/columns*rowHeight(settings);}
    public static double width(Jx3BuffSettings.ListSettings settings,int columns){return columns*(settings.size+2)*.5-1;}
    public static double height(int count,Jx3BuffSettings.ListSettings settings,int columns,double origin){
        return origin+Math.max(settings.lines,(count+columns-1)/columns)*rowHeight(settings);
    }
    /** TargetDeBuff's filter suppresses other players' effects on NPCs, not NPC or unknown sources. */
    public static boolean simplifiedAway(JsonObject status,boolean npcTarget,boolean simplify,String self){
        return simplify&&npcTarget&&negative(status)&&status.has("sourcePlayer")&&status.get("sourcePlayer").getAsBoolean()
                &&status.has("source")&&!status.get("source").getAsString().equals(self);
    }
}
