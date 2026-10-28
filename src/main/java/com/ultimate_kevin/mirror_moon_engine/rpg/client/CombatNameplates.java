package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.mojang.blaze3d.vertex.*;
import com.ultimate_kevin.mirror_moon_engine.mod.Mod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraft.util.Mth;
import org.joml.Vector4f;
import java.util.*;

/** Head-space target frames share the HUD's faction colours, focus mark and cast state. */
public final class CombatNameplates {
    // Keep caption layers ordered without flushing other world renderers' buffers.
    private static final MultiBufferSource.BufferSource ORIGINAL_TEXT = MultiBufferSource.immediate(new BufferBuilder(256));
    private static Caption selectedCaption;
    private static long captionFrames;
    private static long vanillaNameTagSuppressions;
    record Caption(UUID target, String name, String percent, boolean outlined, boolean percentOutlined, long frame,
                   int fontSize, int borderSize, int barWidth, int barHeight, int barBorder, float nameWidth, int outlineColor,
                   int span, int glyphs) {}
    static Caption selectedCaption(){return selectedCaption;}
    static long vanillaNameTagSuppressions(){return vanillaNameTagSuppressions;}
    static void vanillaNameTagSuppressed(){vanillaNameTagSuppressions++;}
    private CombatNameplates(){}
    public static boolean eligible(LivingEntity e){return RpgClient.ready&&HudSettings.get().nameplates&&CombatViewCache.visible(e);}
    public static void render(RenderLevelStageEvent event){selectedCaption=null;var mc=Minecraft.getInstance();if(mc.level==null||mc.player==null||mc.options.hideGui||!RpgClient.ready||!HudSettings.get().nameplates)return;var buffers=mc.renderBuffers().bufferSource();var camera=event.getCamera();var pose=event.getPoseStack();
        if(Jx3UiSkin.hudReady()){original(event);return;}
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
    private static void original(RenderLevelStageEvent event){
        long frame=++captionFrames;
        var mc=Minecraft.getInstance();var pose=event.getPoseStack();var buffers=mc.renderBuffers().bufferSource();var camera=event.getCamera();
        var settings=HudSettings.get().headTop;
        var font=Jx3HeadTopSupport.font(settings.size,0);
        var nameOutline=settings.border==0?null:Jx3HeadTopSupport.font(settings.size,settings.border);
        var view=Jx3UiMetrics.viewport(mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight(),HudSettings.get().uiScale);
        double density=view.scale()*mc.getWindow().getGuiScale();
        for(var entity:CombatViewCache.nameplates()){
            double x=Mth.lerp(event.getPartialTick(),entity.xOld,entity.getX())-camera.getPosition().x;
            double y=Mth.lerp(event.getPartialTick(),entity.yOld,entity.getY())+entity.getBbHeight()+.35-camera.getPosition().y;
            double z=Mth.lerp(event.getPartialTick(),entity.zOld,entity.getZ())-camera.getPosition().z;
            var clip=new Vector4f((float)x,(float)y,(float)z,1).mul(pose.last().pose()).mul(event.getProjectionMatrix());if(clip.w<=0)continue;
            double pixels=Math.abs(event.getProjectionMatrix().m11())*mc.getWindow().getHeight()*.5/clip.w;
            float size=(float)Math.min(.5,density/Math.max(.001,pixels));
            boolean selected=Mod.lockOnTarget==entity,focus=RpgClient.focusId==entity.getId(),ally=mc.player.isAlliedTo(entity),enemy=entity instanceof net.minecraft.world.entity.monster.Monster;
            // Original Represent/common/caption_color_group.txt, CaptionGroup=0.
            int color=ally?0x3FD25E:enemy?(selected?0xFBBBA8:0xF03D08):(selected?0xF8F8A9:0xEEEE0F);
            pose.pushPose();pose.translate(x,y,z);pose.mulPose(mc.getEntityRenderDispatcher().cameraOrientation());pose.scale(-size,-size,size);
            String suffix=HudSettings.get().targetDistance&&(selected||focus)?String.format(Locale.ROOT," · %.1f尺",mc.player.distanceTo(entity)):"";
            String name=entity.getDisplayName().getString()+suffix;
            var text=Jx3CaptionText.layout(name,settings.span,font.getSplitter()::stringWidth);
            boolean outlined=settings.span==0?originalText(font,name,-text.width()/2,-4-settings.size/2f,0xFF000000|color,
                    nameOutline,0xFF000000|settings.color,pose.last().pose()):originalSpacedText(font,text,-text.width()/2,-4-settings.size/2f,
                    0xFF000000|color,nameOutline,0xFF000000|settings.color,pose.last().pose());
            String percent="";boolean percentOutlined=false;
            if(!RpgClient.protectedMount(entity)){
                // Original caption pixel units share the half-size UI design canvas.
                var vertices=buffers.getBuffer(RenderType.debugQuads());double width=settings.width*.5,half=width/2;
                double border=settings.barBorder*.5,height=settings.height*.5;
                rect(pose,vertices,-half-border,0,half+border,height+2*border,.015,0x3C3C3C,1);
                rect(pose,vertices,-half,border,half,border+height,.010,0x101010,.9f);
                rect(pose,vertices,-half,border,-half+width*Mth.clamp(entity.getHealth()/Math.max(1,entity.getMaxHealth()),0,1),border+height,.005,color,1);
                if(HudSettings.get().nameplatePercent&&(selected||focus)){
                    percent=Math.round(entity.getHealth()/Math.max(1,entity.getMaxHealth())*100)+"%";
                    // The supplied real-game reference has a light percentage with a dark edge,
                    // independent of the target's faction colour. Preserve the original 14px face.
                    percentOutlined=originalText(Jx3UiSkin.font(384),percent,(float)half+2,(float)(border+height/2)-Jx3UiSkin.fontHeight(384)/2,
                            Jx3UiSkin.textColor(384,"",0xFFF0F0F0),pose.last().pose());
                }
            }
            if(selected)selectedCaption=new Caption(entity.getUUID(),name,percent,outlined,percentOutlined,frame,
                    settings.size,settings.border,settings.width,settings.height,settings.barBorder,text.width(),settings.color,settings.span,text.glyphs().size());
            pose.popPose();
        }
        buffers.endBatch(RenderType.debugQuads());
    }

    private static boolean originalText(Font font,String text,float x,float y,int color,org.joml.Matrix4f matrix){
        return originalText(font,text,x,y,color,Jx3UiSkin.borderFont(font),Jx3UiSkin.borderColor(font,color),matrix);
    }
    private static boolean originalSpacedText(Font font,Jx3CaptionText.Layout text,float x,float y,int color,Font outline,int outlineColor,org.joml.Matrix4f matrix){
        var metrics=Jx3UiSkin.fontMetrics(font);
        if(metrics!=null&&metrics.ascent>0&&metrics.baseline>0)y+=metrics.baseline-metrics.ascent;
        if(outline!=null){
            for(var glyph:text.glyphs())outline.drawInBatch(glyph.outlined(outlineColor),x+glyph.x(),y,outlineColor,false,matrix,ORIGINAL_TEXT,Font.DisplayMode.NORMAL,0,15728880);
            ORIGINAL_TEXT.endBatch();
        }
        for(var glyph:text.glyphs())font.drawInBatch(glyph.sequence(),x+glyph.x(),y,color,false,matrix,ORIGINAL_TEXT,Font.DisplayMode.NORMAL,0,15728880);
        ORIGINAL_TEXT.endBatch();return outline!=null;
    }
    private static boolean originalText(Font font,String text,float x,float y,int color,Font outline,int outlineColor,org.joml.Matrix4f matrix){
        var metrics=Jx3UiSkin.fontMetrics(font);
        if(metrics!=null&&metrics.ascent>0&&metrics.baseline>0)y+=metrics.baseline-metrics.ascent;
        if(outline!=null){
            outline.drawInBatch(text,x,y,outlineColor,false,matrix,ORIGINAL_TEXT,Font.DisplayMode.NORMAL,0,15728880);
            ORIGINAL_TEXT.endBatch();
        }
        font.drawInBatch(text,x,y,color,false,matrix,ORIGINAL_TEXT,Font.DisplayMode.NORMAL,0,15728880);
        ORIGINAL_TEXT.endBatch();
        return outline!=null;
    }
}
