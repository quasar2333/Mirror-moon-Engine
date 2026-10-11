package com.ultimate_kevin.mirror_moon_engine.rpg.runtime;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.saveddata.SavedData;
import java.util.*;

/** Server-owned character state; indexed by authenticated UUID and saved with the world. */
public final class PlayerProgress extends SavedData {
    private final Map<UUID,Character> characters=new HashMap<>();
    public static final String KEY="mirror_moon_characters";
    public static final class Character {
        public List<String> loadout=new ArrayList<>(Collections.nCopies(16,""));
        public Map<String,Double> resources=new LinkedHashMap<>();
        public CombatStats stats=new CombatStats();
        public SkillClock.Snapshot clock;
        public boolean initialized=false;
        public boolean enabled=true;
        public Map<String,Integer> skillRanks=new LinkedHashMap<>(),mastery=new LinkedHashMap<>();
        public Map<String,String> talents=new LinkedHashMap<>();
        public Map<Integer,Map<String,String>> talentPlans=new LinkedHashMap<>();public int talentPlan=1;
        public long cultivation,experience,copper;
        public long combatUntil;
        public String role="江湖",roleIcon="SWORD";
        public Set<Integer> lockedInventory=new LinkedHashSet<>();
    }
    public Character character(UUID id,RpgRules rules) {
        var value=characters.computeIfAbsent(id,k->new Character());
        if(!value.initialized) {
            rules.resources.forEach((key,r)->value.resources.put(key,r.initial()));
            value.initialized=true;setDirty();
        }
        for(var entry:rules.resources.entrySet())if(!value.resources.containsKey(entry.getKey())){value.resources.put(entry.getKey(),entry.getValue().initial());setDirty();}
        return value;
    }
    public void removeSkillBindings(String id) {
        for(var c:characters.values()) {
            c.loadout.replaceAll(skill->id.equals(skill)?"":skill);
            c.talents.values().removeIf(id::equals);c.talentPlans.values().forEach(plan->plan.values().removeIf(id::equals));
            if(c.clock!=null&&c.clock.recovery()!=null) {
                var recovery=new HashMap<>(c.clock.recovery());recovery.remove(id);
                c.clock=new SkillClock.Snapshot(recovery,c.clock.normalReady(),c.clock.movementReady());
            }
        }
        setDirty();
    }
    public static PlayerProgress load(CompoundTag root) {
        var data=new PlayerProgress();
        for(String key:root.getAllKeys()) {
            try {
                UUID id=UUID.fromString(key);
                var c=SkillCodec.GSON.fromJson(root.getString(key),Character.class);
                if(c!=null && c.loadout!=null && (c.loadout.size()==8||c.loadout.size()==16) && c.resources!=null && c.stats!=null){
                    if(c.loadout.size()==8){for(String skill:List.of("healing_dance","flowing_lotus","bleeding_spear","sword_finish","interrupt","last_stand"))c.loadout.add("mirror_moon_engine:"+skill);while(c.loadout.size()<16)c.loadout.add("");data.setDirty();}
                    if(c.skillRanks==null)c.skillRanks=new LinkedHashMap<>();if(c.mastery==null)c.mastery=new LinkedHashMap<>();if(c.talents==null)c.talents=new LinkedHashMap<>();if(c.lockedInventory==null)c.lockedInventory=new LinkedHashSet<>();
                    if(c.talentPlans==null)c.talentPlans=new LinkedHashMap<>();c.talentPlans.entrySet().removeIf(e->e.getKey()==null||e.getKey()<1||e.getKey()>5||e.getValue()==null);c.talentPlan=Math.max(1,Math.min(5,c.talentPlan));
                    c.skillRanks.entrySet().removeIf(e->e.getKey()==null||e.getKey().length()>96||e.getValue()==null||e.getValue()<0||e.getValue()>10);
                    c.mastery.entrySet().removeIf(e->e.getKey()==null||e.getKey().length()>96||e.getValue()==null||e.getValue()<0||e.getValue()>1000000);
                    c.lockedInventory.removeIf(i->i==null||i<0||i>35);c.cultivation=Math.max(0,Math.min(1000000000L,c.cultivation));c.experience=Math.max(0,Math.min(1000000000L,c.experience));c.copper=Math.max(0,Math.min(1000000000000L,c.copper));
                    if(c.role==null)c.role="江湖";if(c.roleIcon==null)c.roleIcon="SWORD";data.characters.put(id,c);
                }
            } catch(RuntimeException ex) { com.mojang.logging.LogUtils.getLogger().warn("Cannot read RPG character {}",key); }
        }
        return data;
    }
    @Override public CompoundTag save(CompoundTag root) {
        characters.forEach((id,c)->root.putString(id.toString(),SkillCodec.GSON.toJson(c)));
        return root;
    }
}
