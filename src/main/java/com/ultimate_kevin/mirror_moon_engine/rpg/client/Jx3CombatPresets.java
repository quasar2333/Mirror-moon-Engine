package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.google.gson.JsonObject;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.CombatPreset;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillCodec;
import com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork;
import java.util.ArrayList;
import java.util.List;

/** Client intents reference only the current owner's server-confirmed preset metadata. */
public final class Jx3CombatPresets {
    private Jx3CombatPresets() {}
    private static JsonObject data(){return RpgClient.state.getAsJsonObject("combatPresets");}
    private static JsonObject equipment(){return RpgClient.state.getAsJsonObject("equipmentSets");}
    public static long revision(){return data()==null?0:data().get("revision").getAsLong();}
    private static JsonObject quote(int slot){
        var quotes=data()==null?null:data().getAsJsonObject("quotes");
        return quotes==null?null:quotes.getAsJsonObject(Integer.toString(slot));
    }
    public static long talentCost(int slot){var value=quote(slot);return value==null?0:value.get("cost").getAsLong();}
    public static String talentFailure(int slot){var value=quote(slot);return value==null?"":value.get("failure").getAsString();}
    public static CombatPreset preset(int slot){
        var plans=data()==null?null:data().getAsJsonObject("plans");
        return plans==null||!plans.has(Integer.toString(slot))?CombatPreset.EMPTY:
                SkillCodec.GSON.fromJson(plans.get(Integer.toString(slot)),CombatPreset.class);
    }
    public static List<Integer> available(){
        var result=new ArrayList<Integer>();for(int i=1;i<=6;i++)if(!preset(i).heart().isEmpty())result.add(i);return List.copyOf(result);
    }
    public static boolean equipmentAvailable(){return equipment()!=null&&equipment().get("available").getAsBoolean();}
    public static int equipmentActive(){return equipmentAvailable()?equipment().get("active").getAsInt():0;}
    public static long equipmentRevision(){return equipmentAvailable()?equipment().get("revision").getAsLong():0;}
    public static void equipment(int page){if(RpgClient.connected()&&equipmentAvailable())RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.EquipmentSet(page,equipmentActive(),equipmentRevision()));}
    public static String pageName(int page){return Jx3UiSkin.presetLabel("STR_BIND_A",page);}
    public static String name(int id){return Jx3UiSkin.presetLabel("tCombatPresets_Name",id);}
    public static void save(int slot,long expected,CombatPreset preset){
        if(RpgClient.connected())RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.CombatPresetSave(slot,expected,preset,RpgClient.REVISIONS.getOrDefault(preset.heart(),0)));
    }
    public static void apply(int slot){
        var preset=preset(slot);if(!RpgClient.connected()||preset.heart().isEmpty()||!talentFailure(slot).isEmpty())return;
        RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.CombatPresetApply(slot,revision(),Jx3KungfuBars.currentId(),
                RpgClient.REVISIONS.getOrDefault(preset.heart(),0),equipmentRevision()));
    }
}
