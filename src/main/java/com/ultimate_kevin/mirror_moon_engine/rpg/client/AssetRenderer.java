package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import com.ultimate_kevin.mirror_moon_engine.rpg.asset.BedrockModel;
import com.ultimate_kevin.mirror_moon_engine.rpg.asset.BoneTransforms;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import java.util.*;

public final class AssetRenderer {
    private AssetRenderer() {}
    public static void render(ClientAssets.Loaded asset,String animation,float seconds,PoseStack pose,MultiBufferSource buffer,int light) {
        var model=asset.bundle().model();var clip=model.animations.get(animation);
        float time=clip==null?0:clip.time(seconds);
        var vertices=buffer.getBuffer(RenderType.entityTranslucent(asset.texture()));
        for(var bone:model.bones.values())if(bone.parent().isEmpty())bone(model,bone,clip,time,pose,vertices,light);
    }
    private static void bone(BedrockModel m,BedrockModel.Bone b,BedrockModel.Animation clip,float time,PoseStack pose,VertexConsumer out,int light) {
        pose.pushPose();var anim=clip==null?null:clip.bones().get(b.name());
        var move=BoneTransforms.animationPosition(m,anim==null?BedrockModel.Vec.ZERO:anim.position().sample(time));
        pose.translate(move.x()/16,move.y()/16,move.z()/16);
        var pivot=b.pivot();pose.translate(pivot.x()/16,pivot.y()/16,pivot.z()/16);
        rotation(pose,BoneTransforms.rotation(m,b.rotation()).add(BoneTransforms.animationRotation(m,anim==null?BedrockModel.Vec.ZERO:anim.rotation().sample(time))));
        if(anim!=null){var s=anim.scale().sample(time);pose.scale(s.x(),s.y(),s.z());}
        pose.translate(-pivot.x()/16,-pivot.y()/16,-pivot.z()/16);
        for(var c:b.cubes())cube(m,c,pose,out,light);
        for(var child:m.bones.values())if(child.parent().equals(b.name()))bone(m,child,clip,time,pose,out,light);
        pose.popPose();
    }
    private static void rotation(PoseStack p,BedrockModel.Vec r) {
        p.mulPose(Axis.ZP.rotationDegrees(r.z()));p.mulPose(Axis.YP.rotationDegrees(r.y()));p.mulPose(Axis.XP.rotationDegrees(r.x()));
    }
    static void cube(BedrockModel m,BedrockModel.Cube c,PoseStack p,VertexConsumer v,int light) {
        p.pushPose();var pivot=c.pivot();p.translate(pivot.x()/16,pivot.y()/16,pivot.z()/16);rotation(p,BoneTransforms.rotation(m,c.rotation()));p.translate(-pivot.x()/16,-pivot.y()/16,-pivot.z()/16);
        float x=(c.origin().x()-c.inflate())/16,y=(c.origin().y()-c.inflate())/16,z=(c.origin().z()-c.inflate())/16;
        float xx=(c.origin().x()+c.size().x()+c.inflate())/16,yy=(c.origin().y()+c.size().y()+c.inflate())/16,zz=(c.origin().z()+c.size().z()+c.inflate())/16;
        for(var entry:c.faces().entrySet()) {
            float[][] points;float nx=0,ny=0,nz=0;
            switch(entry.getKey()) {
                case "north" -> {points=new float[][]{{xx,yy,z},{x,yy,z},{x,y,z},{xx,y,z}};nz=-1;}
                case "south" -> {points=new float[][]{{x,yy,zz},{xx,yy,zz},{xx,y,zz},{x,y,zz}};nz=1;}
                case "west" -> {points=new float[][]{{x,yy,z},{x,yy,zz},{x,y,zz},{x,y,z}};nx=-1;}
                case "east" -> {points=new float[][]{{xx,yy,zz},{xx,yy,z},{xx,y,z},{xx,y,zz}};nx=1;}
                case "up" -> {points=new float[][]{{x,yy,z},{xx,yy,z},{xx,yy,zz},{x,yy,zz}};ny=1;}
                default -> {points=new float[][]{{x,y,zz},{xx,y,zz},{xx,y,z},{x,y,z}};ny=-1;}
            }
            var uv=entry.getValue();float u0=uv.u()/m.textureWidth,u1=(uv.u()+uv.width())/m.textureWidth,v0=uv.v()/m.textureHeight,v1=(uv.v()+uv.height())/m.textureHeight;
            if(c.mirror()){float swap=u0;u0=u1;u1=swap;}
            float[][] tex={{u0,v0},{u1,v0},{u1,v1},{u0,v1}};
            for(int i=0;i<4;i++)v.vertex(p.last().pose(),points[i][0],points[i][1],points[i][2]).color(255,255,255,255).uv(tex[i][0],tex[i][1]).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(p.last().normal(),nx,ny,nz).endVertex();
        }
        p.popPose();
    }
}
