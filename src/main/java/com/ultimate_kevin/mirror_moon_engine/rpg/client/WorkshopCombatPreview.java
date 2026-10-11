package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.mojang.math.Axis;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.*;
import java.util.*;
import static com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillDefinition.*;
import static com.ultimate_kevin.mirror_moon_engine.rpg.client.WorkshopTheme.*;

/** Both viewports share one scene, animation clock and deterministic rehearsal. */
public final class WorkshopCombatPreview {
    private static LivingEntity dummy;private static net.minecraft.client.multiplayer.ClientLevel dummyLevel;
    private static String key="";private static SkillRehearsal.Trace cached;
    private WorkshopCombatPreview(){}
    public static SkillRehearsal.Scenario defaults(SkillDefinition s,boolean critical){var result=new SkillRehearsal.Scenario();result.critical=critical;result.distance=s.targetMode==TargetMode.SELF?3:6;return result;}
    public static SkillRehearsal.Trace trace(SkillDefinition s,SkillRehearsal.Scenario scenario){String json=SkillCodec.encode(s)+SkillCodec.GSON.toJson(scenario);if(!json.equals(key)||cached==null){cached=SkillRehearsal.evaluate(s,scenario);key=json;}return cached;}
    public static int length(SkillDefinition s){return length(s,false);}public static int length(SkillDefinition s,boolean critical){return trace(s,defaults(s,critical)).length();}
    public static void render(GuiGraphics g,SkillDefinition s,float frame,float yaw,float zoom,boolean critical){var camera=new PreviewStage.Camera();camera.yaw=55+yaw-25;camera.zoom=zoom/60;render(g,s,frame,defaults(s,critical),camera,214,99,422,210,-1,false);text(g,"三维预演",225,110,JADE);text(g,"拖动旋转 · 滚轮缩放",472,110,MUTED);}
    public static void render(GuiGraphics g,SkillDefinition s,float frame,SkillRehearsal.Scenario scenario,PreviewStage.Camera camera,int x,int y,int w,int h,int isolated,boolean isolate){
        var mc=Minecraft.getInstance();var forecast=trace(s,scenario);double distance=scenario.distance;
        Vec3 caster=SkillRehearsal.casterAt(s,forecast.starts(),frame,distance);
        double extent=Math.max(5,Math.max(distance+2,Math.min(32,s.visual.width*Math.max(s.visual.scale,s.visual.endScale)+2)));
        for(var fx:s.effects)if(fx.style!=null)extent=Math.max(extent,Math.min(32,fx.style.width*Math.max(fx.style.scale,fx.style.endScale)+2));
        extent=Math.max(extent,s.effects.stream().filter(fx->fx.type==EffectType.DASH).mapToDouble(fx->Math.max(fx.amount+2,fx.movement.arcHeight*2+2)).max().orElse(0));
        for(int i=0;i<s.effects.size();i++){var fx=s.effects.get(i);if(fx.type!=EffectType.DASH||!Double.isFinite(forecast.starts()[i]))continue;
            var origin=SkillRehearsal.casterAt(s,forecast.starts(),forecast.starts()[i]-.001,distance);var end=SkillRehearsal.endpoint(s,fx,origin,distance);
            for(var point:MovementTrajectory.nodes(fx.movement,origin,end)){double height=Math.abs(point.y)+fx.movement.arcHeight+2.5;extent=Math.max(extent,Math.max(height*2.5,Math.abs(point.x)*2+4));}
        }
        PreviewStage.begin(g,x,y,w,h,extent,camera);
        try{
            if(mc.level!=dummyLevel){dummyLevel=mc.level;dummy=mc.level==null?null:EntityType.HUSK.create(mc.level);}
            Motion pose=s.motion;double poseStart=0;
            for(int i=0;i<s.effects.size();i++){var fx=s.effects.get(i);double start=forecast.starts()[i];Motion source=fx.type==EffectType.DASH?MovementMotion.source(s,fx):fx.motion;
                if(source!=null&&(fx.type==EffectType.DASH||!fx.animateRecipient||fx.recipient==Recipient.CASTER)&&Double.isFinite(start)&&start<=frame&&start>=poseStart){pose=source;poseStart=start;
                    if(fx.type==EffectType.DASH){var actor=ClientAssets.get(source.asset);var clip=actor==null?null:actor.bundle().model().animations.get(source.animation);if(clip!=null)pose=MovementMotion.fit(source,SkillRehearsal.resolvedMovement(s,forecast.starts(),i,distance),clip.length());}
                }}
            if(mc.player!=null){ItemStack previous=mc.player.getMainHandItem();try{if(scenario.heldItem.equals("minecraft:iron_sword"))mc.player.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(Items.IRON_SWORD));PlayerAnimations.preview(pose,mc.player.getId(),Math.max(0,frame-(float)poseStart)/20);PreviewStage.entity(g,mc.player,caster);}finally{PlayerAnimations.endPreview();mc.player.setItemSlot(EquipmentSlot.MAINHAND,previous);}}
            else{var actor=ClientAssets.get(pose.asset.isEmpty()?HumanoidRig.ID:pose.asset);if(actor!=null){var clip=actor.bundle().model().animations.get(pose.animation);float time=clip==null?0:PlayerAnimations.clipTime(pose,clip,Math.max(0,frame-(float)poseStart)/20);g.pose().pushPose();g.pose().translate(caster.x,caster.y,caster.z);AssetRenderer.render(actor,pose.animation,time,g.pose(),mc.renderBuffers().bufferSource(),15728880);g.pose().popPose();}}
            if(dummy!=null){Motion recipientPose=null;double recipientAt=0;for(int i=0;i<s.effects.size();i++){var fx=s.effects.get(i);double start=forecast.starts()[i];if(fx.motion!=null&&fx.animateRecipient&&fx.recipient!=Recipient.CASTER&&Double.isFinite(start)&&start<=frame&&start>=recipientAt){recipientPose=fx.motion;recipientAt=start;}}
                try{if(recipientPose!=null)PlayerAnimations.preview(recipientPose,dummy.getId(),(frame-(float)recipientAt)/20);PreviewStage.entity(g,dummy,new Vec3(0,0,distance));}finally{PlayerAnimations.endPreview();}}

            if(camera.colliders){PreviewStage.box(g,new AABB(-.3,0,distance-.3,.3,1.95,distance+.3),0xFFE8B076);PreviewStage.box(g,new AABB(caster.x-.3,caster.y,caster.z-.3,caster.x+.3,caster.y+1.8,caster.z+.3),JADE);var rig=ClientAssets.get(pose.asset.isEmpty()?HumanoidRig.ID:pose.asset);if(rig!=null&&s.shape==Shape.BONE){var clip=rig.bundle().model().animations.get(pose.animation);float time=clip==null?0:PlayerAnimations.clipTime(pose,clip,Math.max(0,frame-(float)poseStart)/20);g.pose().pushPose();g.pose().translate(caster.x,caster.y,caster.z);RigPreview.render(g,rig.bundle().model(),pose.animation,time,s.hitbox.bone,s.hitbox);g.pose().popPose();}}
            if(camera.colliders&&s.shape==Shape.CONE){var center=(s.targetMode==TargetMode.SELF||s.targetMode==TargetMode.DIRECTION?caster:new Vec3(0,0,distance)).add(0,.06,0);Vec3 previous=null;for(int n=0;n<=48;n++){float angle=(float)(s.angleOffset-s.angle/2+s.angle*n/48);var edge=center.add(Vec3.directionFromRotation(0,angle).scale(s.radius));if(previous!=null)PreviewStage.line(g,previous,edge,JADE);if(n==0||n==48)PreviewStage.line(g,center,edge,JADE);previous=edge;}}
            if(camera.paths)for(int i=0;i<s.effects.size();i++){
                var fx=s.effects.get(i);double at=forecast.starts()[i];if(fx.type!=EffectType.DASH||!Double.isFinite(at))continue;
                Vec3 previous=SkillRehearsal.casterAt(s,forecast.starts(),at,distance);
                int duration=SkillRehearsal.resolvedMovement(s,forecast.starts(),i,distance).ticks;
                int samples=Math.min(128,duration);for(int t=1;t<=samples;t++){Vec3 next=SkillRehearsal.casterAt(s,forecast.starts(),at+duration*t/(double)samples,distance);PreviewStage.line(g,previous.add(0,.05,0),next.add(0,.05,0),JADE);previous=next;}
            }
            int cast=s.castMode==CastMode.CAST?s.castTicks:0;
            if(!isolate&&forecast.gate().isEmpty()&&forecast.flights().isEmpty()&&frame>=cast&&frame<cast+s.durationTicks&&!(s.visual.shape==VisualShape.TRAIL&&s.effects.stream().anyMatch(fx->fx.type==EffectType.DASH)))mesh(g,s.visual,s.visual.shape,s.targetMode==TargetMode.SELF?caster:new Vec3(0,0,distance),frame-cast,s.durationTicks,0);
            for(var flight:forecast.flights()){
                if(isolate&&flight.event()!=isolated)continue;
                if(camera.paths){Vec3 previous=flight.origin();for(int t=2;t<=flight.style().lifeTicks;t+=2){Vec3 p=EffectTrajectory.position(flight.style(),flight.origin(),flight.aim(),flight.yaw(),t);PreviewStage.line(g,previous,p,0xFF578DAD);previous=p;}}
                double age=frame-flight.at();if(age<0||age>flight.style().lifeTicks)continue;
                if(Double.isFinite(flight.hit())&&frame>flight.hit()&&!flight.style().piercing){if(frame<flight.hit()+12)mesh(g,flight.style(),VisualShape.BURST,new Vec3(0,1,distance),frame-flight.hit(),12,0);continue;}
                mesh(g,flight.style(),s.effects.get(flight.event()).visual,EffectTrajectory.position(flight.style(),flight.origin(),flight.aim(),flight.yaw(),age),age,flight.style().lifeTicks,flight.yaw());
            }
            for(int i=0;i<s.effects.size();i++){
                if(isolate&&i!=isolated)continue;var fx=s.effects.get(i);var style=fx.style==null?s.visual:fx.style;double at=forecast.starts()[i];
                if(!Double.isFinite(at)||frame<at||Set.of(EffectType.PROJECTILE,EffectType.COMMAND,EffectType.SOUND,EffectType.ANIMATION).contains(fx.type))continue;
                double age=frame-at;if(fx.repeatFor>0&&age<fx.repeatFor)age%=Math.max(1,fx.interval);else if(fx.repeatFor>0)age-=Math.max(0,Math.floor((fx.repeatFor-1)/(double)Math.max(1,fx.interval))*fx.interval);
                if(fx.type==EffectType.DASH){
                    double end=at+(fx.movement.mode==TravelMode.TELEPORT?1:SkillRehearsal.resolvedMovement(s,forecast.starts(),i,distance).ticks);if(frame>end+8)continue;
                    var samples=new ArrayList<TravelRibbon.Sample>();for(int n=0;n<=48;n++){double t=at+(end-at)*n/48; samples.add(new TravelRibbon.Sample(SkillRehearsal.casterAt(s,forecast.starts(),t,distance),t));}
                    TravelRibbon.render(g.pose(),mc.renderBuffers().bufferSource(),style,samples,frame);continue;
                }
                int life=fx.type==EffectType.PARTICLE?Math.max(6,fx.duration):Math.max(12,style.lifeTicks);if(age>life)continue;
                Vec3 point=fx.recipient==Recipient.CASTER||s.targetMode==TargetMode.SELF&&fx.trigger==Trigger.TIMELINE?caster:new Vec3(0,0,distance);
                point=point.add(style.offsetX,style.offsetY,style.offsetZ);if(style.anchor==Anchor.CASTER)point=caster.add(style.offsetX,style.offsetY,style.offsetZ);
                VisualShape shape=fx.type==EffectType.HEAL||fx.type==EffectType.HOT?VisualShape.HEAL_WISP:fx.type==EffectType.SHIELD?VisualShape.DOME:fx.visual;if(shape==VisualShape.BURST&&fx.type!=EffectType.DAMAGE)shape=style.shape;
                mesh(g,style,shape,point,age,life,0);
            }
        }finally{PreviewStage.end(g);}
        if(!forecast.gate().isEmpty()){g.fill(x+10,y+h-35,x+w-10,y+h-10,0xD51F1316);text(g,"无法释放 · "+forecast.gate(),x+20,y+h-26,RED);}frame(g,x,y,w,h,0xFF384351);
    }
    private static void mesh(GuiGraphics g,Visual style,VisualShape shape,Vec3 point,double age,int life,float yaw){
        if(!Double.isFinite(point.x)||!Double.isFinite(point.y)||!Double.isFinite(point.z))return;
        var mc=Minecraft.getInstance();var buffers=mc.renderBuffers().bufferSource();g.pose().pushPose();g.pose().translate(point.x,point.y,point.z);g.pose().mulPose(Axis.YP.rotationDegrees(-yaw));
        float alpha=(float)Math.max(0,Math.min(1,Math.min((age+1)/3,(life-age)/6)));EffectMeshes.lit(g.pose(),buffers,shape,style,age,age/Math.max(1,life),alpha);
        if(!style.asset.isEmpty()){var asset=ClientAssets.get(style.asset);if(asset!=null){g.pose().mulPose(Axis.YP.rotationDegrees((float)(180+style.rotation+style.spin*age/20)));float scale=(float)EffectTrajectory.scale(style,age,life);g.pose().scale(scale,scale,scale);AssetRenderer.render(asset,style.animation,(float)age/20,g.pose(),buffers,15728880);}}buffers.endBatch();g.pose().popPose();
    }
}
