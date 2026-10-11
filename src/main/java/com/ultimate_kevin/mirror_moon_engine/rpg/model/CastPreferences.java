package com.ultimate_kevin.mirror_moon_engine.rpg.model;

import java.util.LinkedHashMap;
import java.util.Map;

/** Local player choices, independent of authored skills and HUD placement. */
public final class CastPreferences {
    public boolean defaultQuickGroundCast;
    public Map<String,Boolean> quickGroundCastBySkill=new LinkedHashMap<>();

    public boolean quickGroundCast(String skillId){return quickGroundCastBySkill.getOrDefault(skillId,defaultQuickGroundCast);}
    public void validate(){
        if(quickGroundCastBySkill==null||quickGroundCastBySkill.size()>2048)throw new IllegalArgumentException("技能施法设置无效");
        for(var entry:quickGroundCastBySkill.entrySet())if(entry.getKey()==null||!entry.getKey().matches("[a-z0-9_]{1,32}:[a-z0-9_/]{1,64}")||entry.getValue()==null)throw new IllegalArgumentException("技能施法设置无效");
    }
}
