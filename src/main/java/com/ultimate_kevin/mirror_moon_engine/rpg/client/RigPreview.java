package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.mojang.blaze3d.vertex.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.asset.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillDefinition;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import org.joml.*;
import java.util.*;

public final class RigPreview {
    private RigPreview(){}
    public static void render(GuiGraphics g,BedrockModel model,String animation,float seconds,String selected,SkillDefinition.Hitbox hitbox){
        var buffer=Minecraft.getInstance().renderBuffers().bufferSource();var out=buffer.getBuffer(RenderType.lines());var pose=g.pose().last();
        if(!selected.isEmpty())for(var bone:model.bones.values()){
            var a=BoneTransforms.pivot(model,bone.name(),animation,seconds);int c=bone.name().equals(selected)?0xFFE2C47A:0xFF74BCA8;
            if(!bone.parent().isEmpty())line(pose,out,a,BoneTransforms.pivot(model,bone.parent(),animation,seconds),c);
            for(var d:List.of(new Vector3f(.05f,0,0),new Vector3f(0,.05f,0),new Vector3f(0,0,.05f)))line(pose,out,new Vector3f(a).sub(d),new Vector3f(a).add(d),c);
        }
        if(hitbox!=null&&model.bones.containsKey(hitbox.bone)){
            var p=model.bones.get(hitbox.bone).pivot();var box=BoneTransforms.box(BoneTransforms.matrix(model,hitbox.bone,animation,seconds),p.x()/16+(float)hitbox.x,p.y()/16+(float)hitbox.y,p.z()/16+(float)hitbox.z,(float)hitbox.width,(float)hitbox.height,(float)hitbox.depth);var corners=box.corners();
            for(int i=0;i<8;i++)for(int a=0;a<3;a++){int other=i^(1<<a);if(i<other)line(pose,out,corners.get(i),corners.get(other),0xFFEC9476);}
        }
        buffer.endBatch(RenderType.lines());
    }
    private static void line(PoseStack.Pose p,VertexConsumer v,Vector3f a,Vector3f b,int color){var d=new Vector3f(b).sub(a);if(d.lengthSquared()<1e-8)return;d.normalize();for(var point:List.of(a,b))v.vertex(p.pose(),point.x,point.y,point.z).color(color>>16&255,color>>8&255,color&255,255).normal(p.normal(),d.x,d.y,d.z).endVertex();}
}
