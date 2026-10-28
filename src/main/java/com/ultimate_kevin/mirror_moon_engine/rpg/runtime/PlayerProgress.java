package com.ultimate_kevin.mirror_moon_engine.rpg.runtime;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.saveddata.SavedData;
import java.util.*;

/** Server-owned character state; indexed by authenticated UUID and saved with the world. */
public final class PlayerProgress extends SavedData {
    private final Map<UUID,Character> characters=new HashMap<>();
    public static final String KEY="mirror_moon_characters";
    public static final class SoldItem {
        public String shop="",item="";
        public long unitCopper,expires;
        public boolean valid(){return ShopDefinition.identifier(shop)&&item!=null&&item.length()<=4096&&!item.isEmpty()&&ShopMath.price(unitCopper)&&unitCopper>0&&expires>=0;}
    }
    public static final class Character {
        public List<String> loadout=com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3ActionBarSlots.empty();
        public Map<Integer,com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3ItemShortcut> itemShortcuts=new LinkedHashMap<>();
        public Map<Integer,Integer> lifeCraftShortcuts=new LinkedHashMap<>();
        public Map<String,Double> resources=new LinkedHashMap<>();
        public CombatStats stats=new CombatStats();
        public SkillClock.Snapshot clock;
        public boolean initialized=false;
        public boolean enabled=true;
        public Map<String,Integer> skillRanks=new LinkedHashMap<>(),mastery=new LinkedHashMap<>();
        public SkillRecipeState recipes=new SkillRecipeState();
        public Map<String,String> talents=new LinkedHashMap<>();
        public Map<Integer,Map<String,String>> talentPlans=new LinkedHashMap<>();public int talentPlan=1;
        public Map<String,HeartTalentPlans.Book> heartTalentPlans=new LinkedHashMap<>();
        public long cultivation,experience,copper,coin;
        public Jx3RefiningState refining = new Jx3RefiningState();
        public Jx3SocketState sockets = new Jx3SocketState();
        public Jx3ColoredStoneState coloredStones = new Jx3ColoredStoneState();
        public int bankPackages;
        public long combatUntil;
        public String role="江湖",roleIcon="SWORD";
        public String activeKungfu="";
        public Map<String,Integer> kungfuBarPages=new LinkedHashMap<>();
        public Map<Integer,CombatPreset> combatPresets=new LinkedHashMap<>();
        public long combatPresetRevision,presetPageSequence;
        public int presetPage;
        public Set<Integer> lockedInventory=new LinkedHashSet<>();
        public List<SoldItem> shopBuyback=new ArrayList<>();
        public boolean shopAutoRepair,shopAutoSell;
    }
    public Character character(UUID id,RpgRules rules) {
        var value=characters.computeIfAbsent(id,k->new Character());
        if(!value.initialized) {
            rules.resources.forEach((key,r)->value.resources.put(key,r.initial()));
            value.initialized=true;setDirty();
        }
        for(var entry:rules.resources.entrySet())if(!value.resources.containsKey(entry.getKey())){value.resources.put(entry.getKey(),entry.getValue().initial());setDirty();}
        try{if(value.refining.initializeVigor(Jx3RefiningRules.bundled().initialVigor()))setDirty();}
        catch(java.io.IOException unavailable){/* Preserve the character and do not invent a resource amount. */}
        return value;
    }
    public void removeSkillBindings(String id) {
        for(var c:characters.values()) {
            if(id.equals(c.activeKungfu))c.activeKungfu="";
            c.kungfuBarPages.remove(id);
            if(c.combatPresets.values().removeIf(preset->id.equals(preset.heart())))
                c.combatPresetRevision=c.combatPresetRevision==Long.MAX_VALUE?Long.MAX_VALUE:c.combatPresetRevision+1;
            c.loadout.replaceAll(skill->id.equals(skill)?"":skill);
            c.talents.values().removeIf(id::equals);c.talentPlans.values().forEach(plan->plan.values().removeIf(id::equals));
            c.heartTalentPlans.values().forEach(book->book.plans.values().forEach(plan->plan.values().removeIf(id::equals)));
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
                if(c!=null && c.loadout!=null && (c.loadout.size()==8||c.loadout.size()==16||c.loadout.size()==com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3ActionBarSlots.TOTAL) && c.resources!=null && c.stats!=null){
                    if(c.loadout.size()!=com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3ActionBarSlots.TOTAL){
                        c.loadout=com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3ActionBarSlots.upgrade(c.loadout);data.setDirty();
                    }
                    if(c.itemShortcuts==null)c.itemShortcuts=new LinkedHashMap<>();
                    c.itemShortcuts.entrySet().removeIf(e->e.getKey()==null||e.getKey()<0||e.getKey()>=com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3ActionBarSlots.TOTAL||e.getValue()==null||!e.getValue().valid());
                    c.loadout=com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3ActionBarSlots.upgrade(c.loadout);
                    if(c.skillRanks==null)c.skillRanks=new LinkedHashMap<>();if(c.mastery==null)c.mastery=new LinkedHashMap<>();if(c.talents==null)c.talents=new LinkedHashMap<>();if(c.lockedInventory==null)c.lockedInventory=new LinkedHashSet<>();
                    if(c.talentPlans==null)c.talentPlans=new LinkedHashMap<>();c.talentPlans.entrySet().removeIf(e->e.getKey()==null||e.getKey()<1||e.getKey()>5||e.getValue()==null);c.talentPlan=Math.max(1,Math.min(5,c.talentPlan));
                    c.skillRanks.entrySet().removeIf(e->e.getKey()==null||e.getKey().length()>96||e.getValue()==null||e.getValue()<0||e.getValue()>10);
                    c.mastery.entrySet().removeIf(e->e.getKey()==null||e.getKey().length()>96||e.getValue()==null||e.getValue()<0||e.getValue()>1000000);
                    c.lockedInventory.removeIf(i->i==null||i<0||i>=RpgInventoryAccess.HAND+1);c.cultivation=Math.max(0,Math.min(RpgRules.MAX_CULTIVATION,c.cultivation));c.experience=Math.max(0,Math.min(1000000000L,c.experience));c.copper=Math.max(0,Math.min(1000000000000L,c.copper));c.coin=Math.max(0,Math.min(1000000000000L,c.coin));
                    c.bankPackages=Math.max(0,Math.min(5,c.bankPackages));
                    if(c.role==null)c.role="江湖";if(c.roleIcon==null)c.roleIcon="SWORD";data.characters.put(id,c);
                    if(c.activeKungfu==null||!c.activeKungfu.isEmpty()&&!SkillKungfu.identifier(c.activeKungfu))c.activeKungfu="";
                    LifeCraftBindings.sanitize(c);
                    KungfuBarBindings.sanitize(c);
                    HeartTalentPlans.sanitize(c);
                    if(c.recipes==null)c.recipes=new SkillRecipeState();c.recipes.sanitize();
                    CombatPresets.sanitize(c);
                    if(c.refining==null)c.refining=new Jx3RefiningState();
                    c.refining.sanitize();
                    if(c.sockets==null)c.sockets=new Jx3SocketState();
                    c.sockets.sanitize();
                    if(c.coloredStones==null)c.coloredStones=new Jx3ColoredStoneState();
                    c.coloredStones.sanitize();
                    if(c.shopBuyback==null)c.shopBuyback=new ArrayList<>();
                    c.shopBuyback.removeIf(s->s==null||!s.valid());
                    if(c.shopBuyback.size()>128)c.shopBuyback=new ArrayList<>(c.shopBuyback.subList(c.shopBuyback.size()-128,c.shopBuyback.size()));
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
