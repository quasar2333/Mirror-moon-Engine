package com.ultimate_kevin.mirror_moon_engine.rpg.model;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Original local custom-queue choice, isolated by character, active heart and talent plan. */
public final class Jx3AssistantSettings {
    public static final int SLOTS = 13;
    public boolean customized;
    public Map<String,Boolean> customizedByCharacter = new LinkedHashMap<>();
    public Map<String,List<String>> queues = new LinkedHashMap<>();

    public List<String> queue(String profile) {
        return List.copyOf(queues.getOrDefault(profile,List.of()));
    }
    public boolean customized(String character){return customizedByCharacter.getOrDefault(character,customized);}
    public void setCustomized(String character,boolean enabled){validateProfile(character);customizedByCharacter.put(character,enabled);validate();}

    public void setQueue(String profile,List<String> slots) {
        validateProfile(profile);
        if(slots==null||slots.size()>SLOTS)throw new IllegalArgumentException("武学助手队列无效");
        var compact=new ArrayList<String>();
        for(String id:slots){
            if(id==null)throw new IllegalArgumentException("武学助手招式无效");
            if(id.isEmpty())continue;
            validateSkill(id);compact.add(id);
        }
        if(compact.isEmpty())queues.remove(profile);
        else queues.put(profile,compact);
        validate();
    }

    public void validate() {
        if(customizedByCharacter==null)customizedByCharacter=new LinkedHashMap<>();
        if(customizedByCharacter.size()>64)throw new IllegalArgumentException("武学助手角色配置数量无效");
        customizedByCharacter.forEach((character,value)->{validateProfile(character);if(value==null)throw new IllegalArgumentException("武学助手角色选择无效");});
        if(queues==null||queues.size()>64)throw new IllegalArgumentException("武学助手配置数量无效");
        queues.forEach((profile,queue)->{
            validateProfile(profile);
            if(queue==null||queue.size()>SLOTS)throw new IllegalArgumentException("武学助手队列无效");
            queue.forEach(Jx3AssistantSettings::validateSkill);
        });
    }

    private static void validateProfile(String profile) {
        if(profile==null||profile.isBlank()||profile.length()>200||!profile.matches("[a-z0-9_:/.-]+"))
            throw new IllegalArgumentException("武学助手角色配置无效");
    }

    private static void validateSkill(String id) {
        if(id==null||!id.matches("[a-z0-9_]{1,32}:[a-z0-9_/]{1,64}"))
            throw new IllegalArgumentException("武学助手招式无效");
    }
}
