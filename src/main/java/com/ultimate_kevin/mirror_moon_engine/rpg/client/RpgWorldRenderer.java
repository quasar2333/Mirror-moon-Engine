package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.ultimate_kevin.mirror_moon_engine.mod.Mod;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillDefinition;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.*;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import java.util.Locale;

/** Emissive ribbons, ground telegraphs and billboard combat text. No client damage simulation. */
public final class RpgWorldRenderer {
    private static java.util.UUID renderedLineTarget;
    private static long renderedLineFrames;
    private RpgWorldRenderer() {}
    static java.util.UUID renderedLineTarget(){return renderedLineTarget;}
    static long renderedLineFrames(){return renderedLineFrames;}
    public static void render(RenderLevelStageEvent event) {
        renderedLineTarget=null;
        var mc=Minecraft.getInstance();if(mc.level==null||mc.player==null)return;
        var pose=event.getPoseStack();var camera=event.getCamera();var origin=camera.getPosition();
        var buffers=mc.renderBuffers().bufferSource();var mesh=buffers.getBuffer(RenderType.lightning());
        pose.pushPose();pose.translate(-origin.x,-origin.y,-origin.z);
        double tick=mc.level.getGameTime()+event.getPartialTick();
        var target=Jx3TargetMarkers.selectedTarget(mc);
        if(HudSettings.get().targetLine&&target!=null){
            var a=feet(mc.player,event.getPartialTick());var b=feet(target,event.getPartialTick());var delta=b.subtract(a);int color=mc.player.isAlliedTo(target)?0x8DEAC1:0xF1C786;
            for(int i=0;i<20;i++){var start=a.add(delta.scale(i/20d));var end=a.add(delta.scale((i+.7)/20d));bar(pose,mesh,start.x,start.y,start.z,end.x,end.y,end.z,.016,color,.56f);}
            renderedLineTarget=target.getUUID();renderedLineFrames++;
            if(!Jx3TargetMarkers.ready()){pose.pushPose();pose.translate(b.x,b.y,b.z);ring(pose,mesh,Math.max(.45,target.getBbWidth()*.8),0,.025,0,color,.85f);pose.popPose();}
        }
        int budget=24;
        for(var v:SkillEffects.VISUALS) {
            if(budget--<=0)break;mesh=buffers.getBuffer(RenderType.lightning());
            Vec3 center=SkillEffects.center(v);
            if(center.distanceToSqr(origin)>64*64)continue;
            if(v.phase().equals("dash")){TravelRibbon.render(pose,buffers,v.style(),SkillEffects.trail(v),tick-1);continue;}
            double age=tick-v.started(),life=Math.min(1,Math.min(age/4,(v.duration()-age)/5));
            int color=Integer.parseInt(v.style().color,16),accent=Integer.parseInt(v.style().accent,16);
            if(v.phase().equals("telegraph")&&mc.level.getEntity(v.caster())!=mc.player){color=0xF27B54;accent=0xFFC46B;}
            float alpha=(float)Math.max(0,life);
            double radius=Math.max(.5,v.radius())*v.style().scale;
            pose.pushPose();pose.translate(center.x,center.y+.035,center.z);
            if(v.phase().equals("projectile")){center=com.ultimate_kevin.mirror_moon_engine.rpg.model.EffectTrajectory.position(v.style(),v.center(),v.aim(),v.yaw(),age);pose.popPose();pose.pushPose();pose.translate(center.x,center.y,center.z);}
            if(v.phase().equals("telegraph")){
                ring(pose,mesh,radius,0,.045,age*.01,color,alpha);
                ring(pose,mesh,radius*.92,.005,.018,-age*.008,accent,alpha*.7f);
            }else{
                pose.mulPose(Axis.YP.rotationDegrees(-v.yaw()));
                if(!v.phase().equals("projectile")&&(v.shape()==SkillDefinition.VisualShape.CRESCENT||v.shape()==SkillDefinition.VisualShape.CROSS_SLASH||v.shape()==SkillDefinition.VisualShape.THRUST))pose.translate(0,.8,0);
                EffectMeshes.lit(pose,buffers,v.shape(),v.style(),age,age/Math.max(1,v.duration()),alpha);
            }
            pose.popPose();
        }
        mesh=buffers.getBuffer(RenderType.lightning());
        if(RpgClient.aimingSlot>=0) {
            var s=RpgClient.slot(RpgClient.aimingSlot);HitResult hit=RpgClient.groundHit();
            if(s!=null&&hit instanceof BlockHitResult&&hit.getType()==HitResult.Type.BLOCK) {
                var p=hit.getLocation();int c=mc.player.distanceToSqr(p)<=s.range*s.range?0x86D7BE:0xF39B92;
                pose.pushPose();pose.translate(p.x,p.y+.035,p.z);
                ring(pose,mesh,s.radius,0,.06,tick*.015,c,.85f);ring(pose,mesh,.2,.01,.04,0,c,.9f);pose.popPose();
            }
        }
        buffers.endBatch();
        int modelBudget=4096;
        for(var v:SkillEffects.VISUALS) {
            if(v.style().asset.isEmpty()||v.phase().equals("telegraph")||v.phase().equals("sound"))continue;
            var asset=ClientAssets.get(v.style().asset);if(asset==null)continue;
            modelBudget-=asset.bundle().model().bones.values().stream().mapToInt(b->b.cubes().size()).sum();if(modelBudget<0)break;
            double age=tick-v.started();boolean projectile=v.phase().equals("projectile");
            var center=projectile?com.ultimate_kevin.mirror_moon_engine.rpg.model.EffectTrajectory.position(v.style(),v.center(),v.aim(),v.yaw(),age):SkillEffects.center(v);
            if(!projectile){
                var anchor=mc.level.getEntity(v.style().anchor==SkillDefinition.Anchor.CASTER?v.caster():v.style().anchor==SkillDefinition.Anchor.TARGET?v.target():-1);
                if(anchor!=null)center=anchor.position();
                center=center.add(new Vec3(v.style().offsetX,v.style().offsetY,v.style().offsetZ).yRot((float)Math.toRadians(-v.yaw())));
            }
            if(center.distanceToSqr(origin)>64*64)continue;
            pose.pushPose();pose.translate(center.x,center.y,center.z);pose.mulPose(Axis.YP.rotationDegrees((float)(180-v.yaw()+v.style().rotation+v.style().spin*age/20)));
            float scale=(float)com.ultimate_kevin.mirror_moon_engine.rpg.model.EffectTrajectory.scale(v.style(),age,v.duration());pose.scale(scale,scale,scale);
            AssetRenderer.render(asset,v.style().animation,(float)(age/20),pose,buffers,15728880);
            pose.popPose();
        }
        for(var f:SkillEffects.FLOATERS) {
            var entity=mc.level.getEntity(f.entity());if(entity==null)continue;
            double age=tick-f.started();pose.pushPose();
            pose.translate(Mth.lerp(event.getPartialTick(),entity.xo,entity.getX()),entity.getY()+entity.getBbHeight()+.3+age*.025,Mth.lerp(event.getPartialTick(),entity.zo,entity.getZ()));
            pose.mulPose(camera.rotation());float scale=f.critical()?.031f:.023f;pose.scale(-scale,-scale,scale);
            String label=(f.heal()?"+":"")+String.format(Locale.ROOT,"%.0f",f.amount())+(f.critical()?" !":"");
            UiFonts.world().drawInBatch(label,-UiFonts.world().width(label)/2f,0,f.heal()?0x86F4C0:f.critical()?0xFFE5A0:0xFAEDE2,true,pose.last().pose(),buffers,Font.DisplayMode.NORMAL,0,15728880);
            pose.popPose();
        }
        buffers.endBatch();pose.popPose();
    }
    private static Vec3 feet(net.minecraft.world.entity.LivingEntity entity,float partialTick){
        return new Vec3(Mth.lerp(partialTick,entity.xOld,entity.getX()),Mth.lerp(partialTick,entity.yOld,entity.getY())+.08,Mth.lerp(partialTick,entity.zOld,entity.getZ()));
    }
    private static void ring(PoseStack p,VertexConsumer v,double r,double y,double width,double phase,int color,float alpha){arc(p,v,r,y,width,phase,Math.PI*2,color,alpha);}
    private static void arc(PoseStack p,VertexConsumer v,double r,double y,double width,double phase,double length,int color,float alpha) {
        for(int i=0;i<64;i++){double a=phase+i*length/64,b=phase+(i+1)*length/64;
            quad(p,v,Math.cos(a)*(r-width),y,Math.sin(a)*(r-width),Math.cos(a)*(r+width),y,Math.sin(a)*(r+width),
                    Math.cos(b)*(r+width),y,Math.sin(b)*(r+width),Math.cos(b)*(r-width),y,Math.sin(b)*(r-width),color,alpha);}
    }
    private static void bar(PoseStack p,VertexConsumer v,double x,double y,double z,double xx,double yy,double zz,double w,int color,float alpha) {
        double dx=xx-x,dz=zz-z,len=Math.hypot(dx,dz);double ox=len<1e-5?w:-dz/len*w,oz=len<1e-5?0:dx/len*w;
        quad(p,v,x-ox,y,z-oz,x+ox,y,z+oz,xx+ox,yy,zz+oz,xx-ox,yy,zz-oz,color,alpha);
        quad(p,v,x,y-w,z,x,y+w,z,xx,yy+w,zz,xx,yy-w,zz,color,alpha*.7f);
    }
    private static void quad(PoseStack p,VertexConsumer v,double x1,double y1,double z1,double x2,double y2,double z2,double x3,double y3,double z3,double x4,double y4,double z4,int c,float a) {
        vertex(p,v,x1,y1,z1,c,a);vertex(p,v,x2,y2,z2,c,a);vertex(p,v,x3,y3,z3,c,a);vertex(p,v,x4,y4,z4,c,a);
        vertex(p,v,x4,y4,z4,c,a);vertex(p,v,x3,y3,z3,c,a);vertex(p,v,x2,y2,z2,c,a);vertex(p,v,x1,y1,z1,c,a);
    }
    private static void vertex(PoseStack p,VertexConsumer v,double x,double y,double z,int c,float a){v.vertex(p.last().pose(),(float)x,(float)y,(float)z).color((c>>16)&255,(c>>8)&255,c&255,(int)(a*255)).endVertex();}
}
