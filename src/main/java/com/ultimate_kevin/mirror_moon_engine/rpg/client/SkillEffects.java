package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.google.gson.JsonObject;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillDefinition;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillCodec;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import java.util.*;

/** Bounded client VFX, driven only by accepted server actions. */
public final class SkillEffects {
    public record Visual(int caster,int target,String skill,Vec3 center,float yaw,double radius,int duration,
                         SkillDefinition.VisualShape shape,SkillDefinition.Visual style,SkillDefinition.TargetMode targetMode,String phase,long started,long token,Vec3 aim) {}
    public record Floater(int entity,double amount,boolean heal,boolean critical,long started) {}
    public static final List<Visual> VISUALS=new ArrayList<>();
    public static final List<Floater> FLOATERS=new ArrayList<>();
    private static final Map<Visual,List<TravelRibbon.Sample>> trails=new HashMap<>();
    private SkillEffects() {}
    public static void receive(String kind,JsonObject json) {
        var mc=Minecraft.getInstance();if(mc.level==null)return;long now=mc.level.getGameTime();
        if(kind.equals("visual_stop")){long token=json.get("token").getAsLong();VISUALS.removeIf(v->v.token==token);return;}
        if(kind.equals("combat")) {
            if(FLOATERS.size()>=128)FLOATERS.remove(0);
            FLOATERS.add(new Floater(json.get("target").getAsInt(),json.get("amount").getAsDouble(),json.get("heal").getAsBoolean(),json.get("critical").getAsBoolean(),now));return;
        }
        if(VISUALS.size()>=128)VISUALS.remove(0);
        var style=SkillCodec.GSON.fromJson(json.get("visual"),SkillDefinition.Visual.class);
        var v=new Visual(json.get("caster").getAsInt(),json.get("target").getAsInt(),json.get("skill").getAsString(),
                new Vec3(json.get("x").getAsDouble(),json.get("y").getAsDouble(),json.get("z").getAsDouble()),
                json.get("yaw").getAsFloat(),json.get("radius").getAsDouble(),json.get("duration").getAsInt(),
                SkillDefinition.VisualShape.valueOf(json.get("shape").getAsString()),style,SkillDefinition.TargetMode.valueOf(json.get("targetMode").getAsString()),json.get("phase").getAsString(),now,json.has("token")?json.get("token").getAsLong():0,json.has("aimX")?new Vec3(json.get("aimX").getAsDouble(),json.get("aimY").getAsDouble(),json.get("aimZ").getAsDouble()):Vec3.ZERO);
        if(v.phase.equals("dash")&&v.token>0){
            var prior=VISUALS.stream().filter(old->old.phase.equals("dash")&&old.caster==v.caster&&old.token==v.token).findFirst().orElse(null);
            if(prior!=null){var history=trails.remove(prior);VISUALS.remove(prior);if(history!=null)trails.put(v,history);}
        }
        VISUALS.add(v);
        if((v.phase.equals("start")||v.phase.equals("sound"))&&!style.sound.isEmpty()) {
            var id=ResourceLocation.tryParse(style.sound);
            if(id!=null&&BuiltInRegistries.SOUND_EVENT.containsKey(id))mc.level.playLocalSound(v.center.x,v.center.y,v.center.z,BuiltInRegistries.SOUND_EVENT.get(id),SoundSource.PLAYERS,.6f,1.1f,false);
        }
    }
    public static void tick() {
        var mc=Minecraft.getInstance();if(mc.level==null){clear();return;}long now=mc.level.getGameTime();
        VISUALS.removeIf(v->now-v.started>=v.duration);FLOATERS.removeIf(v->now-v.started>=26);
        trails.keySet().retainAll(VISUALS);
        for(var v:VISUALS)if(v.phase.equals("dash")){
            var history=trails.computeIfAbsent(v,k->new ArrayList<>(List.of(new TravelRibbon.Sample(v.center,v.started))));
            var actor=mc.level.getEntity(v.caster);
            if(actor!=null&&actor.position().distanceToSqr(history.get(history.size()-1).point())>1e-6)history.add(new TravelRibbon.Sample(actor.position(),now));
            while(history.size()>64)history.remove(0);
        }
    }
    public static List<TravelRibbon.Sample> trail(Visual visual){return trails.getOrDefault(visual,List.of());}

    public static void stopTelegraph(int caster){VISUALS.removeIf(v->v.caster==caster&&v.phase.equals("telegraph"));}
    public static void clear() {VISUALS.clear();FLOATERS.clear();trails.clear();}
    public static Vec3 center(Visual visual) {
        if(visual.phase.equals("projectile")){var level=Minecraft.getInstance().level;return com.ultimate_kevin.mirror_moon_engine.rpg.model.EffectTrajectory.position(visual.style,visual.center,visual.aim,visual.yaw,level==null?0:level.getGameTime()-visual.started);}
        var mc=Minecraft.getInstance();
        if(mc.level!=null&&visual.targetMode!=SkillDefinition.TargetMode.GROUND) {
            var entity=mc.level.getEntity(visual.target>=0?visual.target:visual.caster);
            if(entity!=null)return entity.position();
        }
        return visual.center;
    }
}
