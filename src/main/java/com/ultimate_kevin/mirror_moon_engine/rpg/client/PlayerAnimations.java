package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.google.gson.JsonObject;
import com.ultimate_kevin.mirror_moon_engine.rpg.asset.BedrockModel;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillCodec;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillDefinition;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.LivingEntity;
import java.util.*;

/** Server acknowledged actions drive the real player skeleton, including outer skin layers. */
public final class PlayerAnimations {
    public record Playback(SkillDefinition.Motion motion,long started,int duration){}
    private static final Map<Integer,Playback> ACTIVE=new HashMap<>();
    private static final Set<HumanoidModel<?>> MODIFIED=Collections.newSetFromMap(new IdentityHashMap<>());
    private static SkillDefinition.Motion preview;private static float previewTime;private static int previewEntity=-1;
    private PlayerAnimations(){}
    public static void receive(JsonObject json){var mc=Minecraft.getInstance();if(mc.level==null)return;ACTIVE.put(json.get("caster").getAsInt(),new Playback(SkillCodec.GSON.fromJson(json.get("motion"),SkillDefinition.Motion.class),mc.level.getGameTime(),json.get("duration").getAsInt()));}
    public static void tick(){var mc=Minecraft.getInstance();if(mc.level==null){ACTIVE.clear();return;}ACTIVE.entrySet().removeIf(e->mc.level.getGameTime()-e.getValue().started>e.getValue().duration+60);}
    public static void preview(SkillDefinition.Motion motion,int entity,float seconds){preview=motion;previewEntity=entity;previewTime=seconds;}
    public static void endPreview(){preview=null;previewEntity=-1;}
    public static void stop(int entity){ACTIVE.remove(entity);}
    public static Optional<Playback> playback(int entity){return Optional.ofNullable(ACTIVE.get(entity));}
    public static float clipTime(SkillDefinition.Motion motion,BedrockModel.Animation clip,float seconds){float end=(float)(motion.trimEnd>0?Math.min(clip.length(),motion.trimEnd):clip.length());float length=Math.max(.001f,end-(float)motion.trimStart),time=Math.max(0,seconds)*(float)motion.speed;return (float)motion.trimStart+(clip.loop()?time%length:Math.min(time,length));}
    public static void reset(HumanoidModel<?> model){if(MODIFIED.remove(model)){for(var part:parts(model).values())part.resetPose();model.hat.resetPose();if(model instanceof PlayerModel<?> p)for(var part:List.of(p.jacket,p.leftSleeve,p.rightSleeve,p.leftPants,p.rightPants))part.resetPose();}}
    private static Map<String,ModelPart> parts(HumanoidModel<?> m){var map=new LinkedHashMap<String,ModelPart>();map.put("head",m.head);map.put("body",m.body);map.put("right_arm",m.rightArm);map.put("left_arm",m.leftArm);map.put("right_leg",m.rightLeg);map.put("left_leg",m.leftLeg);return map;}
    public static void apply(HumanoidModel<?> model,LivingEntity entity,float ageInTicks){
        var mc=Minecraft.getInstance();if(mc.level==null)return;var playback=ACTIVE.get(entity.getId());boolean inspecting=preview!=null&&entity.getId()==previewEntity;
        if(!inspecting&&playback==null)return;var motion=inspecting?preview:playback.motion;var asset=ClientAssets.get(motion.asset);if(asset==null)return;
        var clip=asset.bundle().model().animations.get(motion.animation);if(clip==null)return;
        float elapsed=inspecting?previewTime:(mc.level.getGameTime()-playback.started+(ageInTicks-entity.tickCount))/20f;
        double end=(motion.trimEnd>0?motion.trimEnd:clip.length())-motion.trimStart;
        double duration=clip.loop()?(inspecting?60:playback.duration/20.0):Math.min(inspecting?60:playback.duration/20.0,end/motion.speed);
        if(elapsed>duration+motion.blendOut)return;
        float weight=inspecting?1:(float)Math.min(1,Math.min(motion.blendIn<=0?1:elapsed/motion.blendIn,motion.blendOut<=0?1:(duration+motion.blendOut-elapsed)/motion.blendOut));weight=Math.max(0,weight);
        float time=clipTime(motion,clip,elapsed);
        for(var entry:parts(model).entrySet()){
            if(motion.upperBodyOnly&&entry.getKey().endsWith("leg"))continue;
            var track=clip.bones().get(motion.bones.getOrDefault(entry.getKey(),""));if(track==null)continue;var p=entry.getValue();var r=track.rotation().sample(time);var t=track.position().sample(time);var s=track.scale().sample(time);
            float rx=-(float)Math.toRadians(r.x()),ry=-(float)Math.toRadians(r.y()),rz=(float)Math.toRadians(r.z());
            if(motion.additive){p.xRot+=rx*weight;p.yRot+=ry*weight;p.zRot+=rz*weight;}else{p.xRot=blendAngle(p.xRot,rx,weight);p.yRot=blendAngle(p.yRot,ry,weight);p.zRot=blendAngle(p.zRot,rz,weight);}
            p.x+=t.x()*weight;p.y-=t.y()*weight;p.z-=t.z()*weight;
            p.xScale=1+(s.x()-1)*weight;p.yScale=1+(s.y()-1)*weight;p.zScale=1+(s.z()-1)*weight;
        }
        model.hat.copyFrom(model.head);if(model instanceof PlayerModel<?> p){p.jacket.copyFrom(p.body);p.leftSleeve.copyFrom(p.leftArm);p.rightSleeve.copyFrom(p.rightArm);p.leftPants.copyFrom(p.leftLeg);p.rightPants.copyFrom(p.rightLeg);}MODIFIED.add(model);
    }
    public static float blendAngle(float current,float target,float weight){return current+(float)Math.toRadians(net.minecraft.util.Mth.wrapDegrees((float)Math.toDegrees(target-current)))*weight;}
    public static void clear(){ACTIVE.clear();preview=null;previewEntity=-1;for(var m:new ArrayList<>(MODIFIED))reset(m);}
}
