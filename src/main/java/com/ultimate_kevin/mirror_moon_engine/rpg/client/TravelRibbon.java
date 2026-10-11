package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.mojang.blaze3d.vertex.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillDefinition.Visual;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.phys.Vec3;
import java.util.*;

/** Continuous swept surfaces with longitudinal UVs; GLSL supplies silk edges, flowing filaments and glow. */
public final class TravelRibbon {
    public record Sample(Vec3 point,double tick) {}
    private TravelRibbon(){}

    public static void render(PoseStack pose,MultiBufferSource buffers,Visual style,List<Sample> history,double now) {
        if(history.size()<2)return;
        double from=Math.max(history.get(0).tick,now-9),to=Math.min(now,history.get(history.size()-1).tick);
        if(to-from<.001)return;
        var samples=new ArrayList<Sample>(49);
        for(int i=0;i<=48;i++){double time=from+(to-from)*i/48;samples.add(new Sample(interpolate(history,time),time));}
        double width=Math.max(.22,Math.min(.85,style.width*.26))*Math.max(.05,Math.min(4,style.scale));
        float opacity=(float)Math.max(0,Math.min(1,style.opacity));
        var core=buffers.getBuffer(EffectShaders.trailType(false));
        surface(pose,core,style,samples,now,width,opacity,false);
        if(style.glow>0)surface(pose,buffers.getBuffer(EffectShaders.trailType(true)),style,samples,now,width*1.7,opacity*(float)Math.min(2,style.glow)*.19f,true);
    }
    public static void straight(PoseStack pose,MultiBufferSource buffers,Visual style,double age,float alpha) {
        var copy=com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillCodec.GSON.fromJson(com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillCodec.GSON.toJson(style),Visual.class);copy.opacity*=alpha;
        render(pose,buffers,copy,List.of(new Sample(new Vec3(0,0,-Math.min(5,age*.7)),age-6),new Sample(Vec3.ZERO,age)),age);
    }
    private static Vec3 interpolate(List<Sample> samples,double time) {
        int index=0;while(index+1<samples.size()-1&&samples.get(index+1).tick<time)index++;
        var a=samples.get(index);var b=samples.get(index+1);double t=Math.max(0,Math.min(1,(time-a.tick)/Math.max(.001,b.tick-a.tick)));
        var previous=samples.get(Math.max(0,index-1)).point;var next=samples.get(Math.min(samples.size()-1,index+2)).point;
        // Cubic interpolation keeps a short, fast arc smooth between tick samples.
        var m0=b.point.subtract(previous).scale(.5);var m1=next.subtract(a.point).scale(.5);
        double t2=t*t,t3=t2*t;
        return a.point.scale(2*t3-3*t2+1).add(m0.scale(t3-2*t2+t)).add(b.point.scale(-2*t3+3*t2)).add(m1.scale(t3-t2));
    }
    private static void surface(PoseStack pose,VertexConsumer vertices,Visual style,List<Sample> samples,double now,double width,float opacity,boolean halo) {
        int primary=EffectMeshes.color(style.color,0x69EAD0),accent=EffectMeshes.color(style.accent,0xF2FFF9);
        for(int layer=0;layer<(halo?1:3);layer++)for(int i=0;i<samples.size()-1;i++){
            var a=samples.get(i);var b=samples.get(i+1);var direction=b.point.subtract(a.point);if(direction.lengthSqr()<1e-10)continue;
            var side=new Vec3(direction.z,0,-direction.x).normalize();if(side.lengthSqr()<.1)side=new Vec3(1,0,0);
            var up=side.cross(direction.normalize()).normalize();if(up.y<0)up=up.scale(-1);
            double roll=layer==0?0:layer==1?.82:-.82;var spread=side.scale(Math.cos(roll)).add(up.scale(Math.sin(roll)));
            double offset=layer==0?0:layer==1?.22:-.22,height=layer==0?.8:layer==1?1.15:.4;
            var shift=side.scale(offset+style.offsetX).add(0,height+style.offsetY,style.offsetZ);
            double u=i/(double)(samples.size()-1),uu=(i+1)/(double)(samples.size()-1);
            double taper=.25+.75*Math.sqrt(u),taperNext=.25+.75*Math.sqrt(uu),layerWidth=width*(layer==0?1:.43);
            var pa=a.point.add(shift);var pb=b.point.add(shift);
            float fade=(float)Math.pow(Math.max(0,1-(now-a.tick)/10),1.2)*opacity*(layer==0?1:.7f);
            float fadeNext=(float)Math.pow(Math.max(0,1-(now-b.tick)/10),1.2)*opacity*(layer==0?1:.7f);
            vertex(pose,vertices,pa.subtract(spread.scale(layerWidth*taper)),primary,fade,u,0);
            vertex(pose,vertices,pa.add(spread.scale(layerWidth*taper)),accent,fade,u,1);
            vertex(pose,vertices,pb.add(spread.scale(layerWidth*taperNext)),accent,fadeNext,uu,1);
            vertex(pose,vertices,pb.subtract(spread.scale(layerWidth*taperNext)),primary,fadeNext,uu,0);
        }
    }
    private static void vertex(PoseStack pose,VertexConsumer vertices,Vec3 point,int color,float alpha,double u,double v) {
        vertices.vertex(pose.last().pose(),(float)point.x,(float)point.y,(float)point.z)
                .color(color>>16&255,color>>8&255,color&255,(int)(Math.max(0,Math.min(1,alpha))*255)).uv((float)u,(float)v).endVertex();
    }
}
