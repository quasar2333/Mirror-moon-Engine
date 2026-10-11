package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import net.minecraft.client.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.*;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import static com.ultimate_kevin.mirror_moon_engine.rpg.client.WorkshopTheme.*;

/** One scene transform for models, trajectories, colliders and the metric floor. */
public final class PreviewStage {
    public static final class Camera {
        public float yaw=55,pitch=-22,zoom=1,panX,panY;
        public boolean grid=true,colliders,paths;
        public void reset(){yaw=55;pitch=-22;zoom=1;panX=panY=0;}
        public void orbit(double dx,double dy){yaw+=(float)dx*.6f;pitch=Math.max(-88,Math.min(60,pitch+(float)dy*.45f));}
        public void pan(double dx,double dy){panX+=(float)dx;panY+=(float)dy;}
        public void zoom(double step){zoom=Math.max(.25f,Math.min(4,zoom*(float)Math.pow(1.12,step)));}
    }
    private PreviewStage(){}
    public static void begin(GuiGraphics g,int x,int y,int w,int h,double extent,Camera c){
        g.fillGradient(x,y,x+w,y+h,0xFF161D27,0xFF0A0F16);g.flush();
        var transform=g.pose().last().pose();var a=transform.transformPosition(new Vector3f(x,y,0));var b=transform.transformPosition(new Vector3f(x+w,y+h,0));
        g.enableScissor((int)a.x,(int)a.y,(int)b.x,(int)b.y);
        float unit=(float)(Math.min(w*.76/Math.max(3,extent),h*.78/Math.max(3,extent*.35))*c.zoom);
        g.pose().pushPose();g.pose().translate(x+w*.5+c.panX,y+h*.65+c.panY,250);g.pose().scale(unit,-unit,-unit);
        g.pose().mulPose(Axis.XP.rotationDegrees(c.pitch));g.pose().mulPose(Axis.YP.rotationDegrees(c.yaw));g.pose().translate(0,0,-extent*.30);
        if(c.grid){double half=Math.min(30,Math.ceil(extent*.9));for(int i=-(int)half;i<=half;i++){
            int color=i%5==0?0xFF394452:0xFF252F3B;line(g,new Vec3(i,0,-half),new Vec3(i,0,half),color);line(g,new Vec3(-half,0,i),new Vec3(half,0,i),color);}
            line(g,new Vec3(0,.006,0),new Vec3(1.5,.006,0),0xFFC7756A);line(g,new Vec3(0,.006,0),new Vec3(0,.006,1.5),0xFF74C2A9);
        }
        Minecraft.getInstance().renderBuffers().bufferSource().endBatch(RenderType.lines());
    }
    public static void end(GuiGraphics g){Minecraft.getInstance().renderBuffers().bufferSource().endBatch();g.pose().popPose();g.disableScissor();Lighting.setupFor3DItems();RenderSystem.enableDepthTest();}
    public static void entity(GuiGraphics g,LivingEntity entity,Vec3 point){
        var mc=Minecraft.getInstance();var renderer=mc.getEntityRenderDispatcher();var orientation=new Quaternionf(renderer.cameraOrientation());
        float body=entity.yBodyRot,bodyOld=entity.yBodyRotO,head=entity.yHeadRot,headOld=entity.yHeadRotO,rot=entity.getYRot(),rotOld=entity.yRotO,pitch=entity.getXRot(),pitchOld=entity.xRotO;
        var buffers=mc.renderBuffers().bufferSource();
        try{entity.yBodyRot=entity.yBodyRotO=entity.yHeadRot=entity.yHeadRotO=entity.yRotO=0;entity.setYRot(0);entity.setXRot(0);entity.xRotO=0;
            Lighting.setupForEntityInInventory();renderer.setRenderShadow(false);renderer.overrideCameraOrientation(new Quaternionf());
            renderer.render(entity,point.x,point.y,point.z,0,0,g.pose(),buffers,15728880);buffers.endBatch();
        }finally{entity.yBodyRot=body;entity.yBodyRotO=bodyOld;entity.yHeadRot=head;entity.yHeadRotO=headOld;entity.yRotO=rotOld;entity.setYRot(rot);entity.setXRot(pitch);entity.xRotO=pitchOld;renderer.overrideCameraOrientation(orientation);renderer.setRenderShadow(true);}
    }
    public static Vector3f projected(GuiGraphics g,Vec3 point){return g.pose().last().pose().transformPosition(new Vector3f((float)point.x,(float)point.y,(float)point.z));}
    public static void line(GuiGraphics g,Vec3 a,Vec3 b,int color){
        Vec3 d=b.subtract(a);if(d.lengthSqr()<1e-8)return;d=d.normalize();var buffer=Minecraft.getInstance().renderBuffers().bufferSource();var out=buffer.getBuffer(RenderType.lines());var p=g.pose().last();
        for(var point:new Vec3[]{a,b})out.vertex(p.pose(),(float)point.x,(float)point.y,(float)point.z).color(color).normal(p.normal(),(float)d.x,(float)d.y,(float)d.z).endVertex();
    }
    public static void box(GuiGraphics g,AABB box,int color){for(int i=0;i<8;i++)for(int axis=0;axis<3;axis++){int other=i^(1<<axis);if(i<other)line(g,corner(box,i),corner(box,other),color);}}
    private static Vec3 corner(AABB b,int i){return new Vec3((i&1)==0?b.minX:b.maxX,(i&2)==0?b.minY:b.maxY,(i&4)==0?b.minZ:b.maxZ);}
}
