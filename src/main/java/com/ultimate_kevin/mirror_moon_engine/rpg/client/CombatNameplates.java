package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.mojang.blaze3d.vertex.*;
import com.ultimate_kevin.mirror_moon_engine.mod.Mod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraft.util.Mth;
import org.joml.Vector4f;
import java.util.*;

/** Head-space target frames share the HUD's faction colours, focus mark and cast state. */
public final class CombatNameplates {
    private CombatNameplates(){}
    public static boolean eligible(LivingEntity e){return RpgClient.ready&&HudSettings.get().nameplates&&CombatViewCache.visible(e);}
    public static void render(RenderLevelStageEvent event){var mc=Minecraft.getInstance();if(mc.level==null||mc.player==null||mc.options.hideGui||!RpgClient.ready||!HudSettings.get().nameplates)return;var buffers=mc.renderBuffers().bufferSource();var camera=event.getCamera();var pose=event.getPoseStack();
        var entities=CombatViewCache.nameplates();
        for(var e:entities){boolean selected=Mod.lockOnTarget==e,focus=RpgClient.focusId==e.getId(),mount=RpgClient.protectedMount(e);float partial=event.getPartialTick();double x=Mth.lerp(partial,e.xOld,e.getX())-camera.getPosition().x,y=Mth.lerp(partial,e.yOld,e.getY())+e.getBbHeight()+.6-camera.getPosition().y,z=Mth.lerp(partial,e.zOld,e.getZ())-camera.getPosition().z;
            var clip=new Vector4f((float)x,(float)y,(float)z,1).mul(pose.last().pose()).mul(event.getProjectionMatrix());if(clip.w<=0)continue;
            double pixelsPerBlock=Math.abs(event.getProjectionMatrix().m11())*mc.getWindow().getHeight()*.5/clip.w;
            double density=Math.max(1,Math.min(2,mc.getWindow().getWidth()/(double)Math.max(1,mc.getWindow().getScreenWidth())));
            float size=(float)Math.max(.012,Math.min(.5,(selected||focus?16:14)*density/(9*Math.max(.001,pixelsPerBlock))));
            pose.pushPose();pose.translate(x,y,z);pose.mulPose(mc.getEntityRenderDispatcher().cameraOrientation());pose.scale(-size,-size,size);
            var v=buffers.getBuffer(RenderType.debugQuads());int color=selected?0xDBC07D:mc.player.isAlliedTo(e)?0x7DCFAB:e instanceof net.minecraft.world.entity.monster.Monster?0xDB7465:0xA8D6BE;
            String name=UiFonts.world().plainSubstrByWidth((focus?"◆ ":"")+e.getDisplayName().getString()+(selected?String.format(Locale.ROOT," · %.1f格",mc.player.distanceTo(e)):""),126);
            String health=selected&&!mount?(int)Math.ceil(e.getHealth())+" / "+(int)e.getMaxHealth()+"  "+Math.round(e.getHealth()/e.getMaxHealth()*100)+"%":"";
            int plateWidth=Math.max(78,Math.max(UiFonts.world().width(name),UiFonts.world().width(health))+12);double halfBar=plateWidth/2.0-6;
            rect(pose,v,-plateWidth/2.0,-12,plateWidth/2.0,mount?3:selected?24:14,.015,0x08131A,.92f);
            if(!mount){rect(pose,v,-halfBar,4,halfBar,11,.010,0x101C25,.88f);rect(pose,v,-halfBar+1,5,-halfBar+1+(2*halfBar-2)*Math.max(0,Math.min(1,e.getHealth()/e.getMaxHealth())),10,.005,color,.95f);rect(pose,v,-halfBar,3,halfBar,4,.005,selected?0xDBC07D:0x5A725F,.9f);}
            String castName="";var state=RpgClient.WATCHED.get(e.getId());if(state!=null&&state.has("cast")&&state.getAsJsonObject("cast").has("total")){var cast=state.getAsJsonObject("cast");double ratio=Math.min(1,(cast.get("elapsed").getAsDouble()+Math.min(20,(System.nanoTime()-RpgClient.watchedReceived)/1e9*20))/cast.get("total").getAsDouble());if(cast.get("channel").getAsBoolean())ratio=1-ratio;rect(pose,v,-35,25,35,29,.010,0x1A2C33,.95f);rect(pose,v,-35,25,-35+70*ratio,29,.005,0x8DE2C6,1);castName=cast.get("name").getAsString();}
            pose.pushPose();pose.translate(0,0,-.025);
            UiFonts.world().drawInBatch(name,-UiFonts.world().width(name)/2f,-9,selected?0xFFE6A8:0xFFFFFF,false,pose.last().pose(),buffers,Font.DisplayMode.NORMAL,0,15728880);
            if(!health.isEmpty())UiFonts.world().drawInBatch(health,-UiFonts.world().width(health)/2f,13,0xE2D9C4,false,pose.last().pose(),buffers,Font.DisplayMode.NORMAL,0,15728880);
            if(!castName.isEmpty())UiFonts.world().drawInBatch(castName,-UiFonts.world().width(castName)/2f,31,0x90DFC4,false,pose.last().pose(),buffers,Font.DisplayMode.NORMAL,0,15728880);
            pose.popPose();pose.popPose();
        }buffers.endBatch(RenderType.debugQuads());
    }
    private static void rect(PoseStack pose,VertexConsumer v,double x,double y,double right,double bottom,double depth,int color,float alpha){float[][] p={{(float)x,(float)y},{(float)x,(float)bottom},{(float)right,(float)bottom},{(float)right,(float)y}};for(var point:p)v.vertex(pose.last().pose(),point[0],point[1],(float)depth).color(color>>16&255,color>>8&255,color&255,(int)(alpha*255)).endVertex();}
}
