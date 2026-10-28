package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import org.joml.Vector4f;
import java.util.*;

/** Original ten mark frames; their identities come exclusively from the viewer's server party snapshot. */
public final class Jx3TeamMarks {
    private static Set<UUID> rendered=Set.of();
    private Jx3TeamMarks() {}
    public static String sprite(int index){return "team_mark/"+index;}
    public static boolean ready(){return Jx3UiSkin.has(sprite(1))&&Jx3UiSkin.has(sprite(10));}
    public static int index(UUID target){return index(target.toString());}
    public static int index(String target){
        var values=RpgClient.partyState.getAsJsonArray("teamMarks");if(values==null)return 0;
        for(var value:values){var mark=value.getAsJsonObject();if(mark.get("target").getAsString().equals(target))return mark.get("index").getAsInt();}
        return 0;
    }
    static Set<UUID> rendered(){return rendered;}
    static void draw(GuiGraphics g,String target,String layout,String ancestor){
        int index=index(target);if(index<1||index>10||!ready())return;var source=Jx3UiSkin.layout(layout);if(source==null)return;
        var r=ancestor==null?source.rectangle("Image_NPCMark",36,36):source.within("Image_NPCMark",ancestor,36,36);
        Jx3OriginalImage.draw(g,sprite(index),source.number("Image_NPCMark","ImageType",0),source.number("Image_NPCMark","Alpha",255),
                r.x()*.5f,r.y()*.5f,r.width()*.5f,r.height()*.5f,.5f);
    }
    /** Pixel-preserving original icon over the entity. World attachment is the Minecraft adapter. */
    public static void renderWorld(RenderLevelStageEvent event){
        rendered=Set.of();var mc=Minecraft.getInstance();if(mc.level==null||mc.player==null||mc.options.hideGui||!RpgClient.ready||!ready())return;
        var values=RpgClient.partyState.getAsJsonArray("teamMarks");if(values==null||values.isEmpty())return;
        var marks=new HashMap<String,Integer>();String dimension=mc.level.dimension().location().toString();
        for(var value:values){var mark=value.getAsJsonObject();if(dimension.equals(mark.get("dimension").getAsString()))marks.put(mark.get("target").getAsString(),mark.get("index").getAsInt());}
        var visible=new HashSet<UUID>();var pose=event.getPoseStack();var camera=event.getCamera();var buffers=mc.renderBuffers().bufferSource();
        var viewport=Jx3UiMetrics.viewport(mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight(),HudSettings.get().uiScale);
        for(var raw:mc.level.entitiesForRendering()){
            if(!(raw instanceof LivingEntity entity)||entity.isRemoved()||entity.isInvisibleTo(mc.player)||entity.isSpectator()
                    ||entity==mc.player&&mc.options.getCameraType().isFirstPerson()||mc.player.distanceToSqr(entity)>64*64||!mc.player.hasLineOfSight(entity))continue;
            Integer index=marks.get(entity.getUUID().toString());if(index==null||index<1||index>10)continue;var sprite=Jx3UiSkin.sprite(sprite(index));
            double x=Mth.lerp(event.getPartialTick(),entity.xOld,entity.getX())-camera.getPosition().x;
            double y=Mth.lerp(event.getPartialTick(),entity.yOld,entity.getY())+entity.getBbHeight()+.35-camera.getPosition().y;
            double z=Mth.lerp(event.getPartialTick(),entity.zOld,entity.getZ())-camera.getPosition().z;
            var clip=new Vector4f((float)x,(float)y,(float)z,1).mul(pose.last().pose()).mul(event.getProjectionMatrix());if(clip.w<=0)continue;
            double pixels=Math.abs(event.getProjectionMatrix().m11())*mc.getWindow().getHeight()*.5/clip.w;
            double density=viewport.scale()*mc.getWindow().getGuiScale();
            float half=(float)Math.min(.65,9*density/Math.max(.001,pixels));
            // Share the caption anchor and camera plane. A fixed world-height offset
            // intersects the name when the camera moves away or the font is enlarged.
            float captionScale=(float)Math.min(.5,density/Math.max(.001,pixels));
            var caption=HudSettings.get().headTop;
            float nameTop=CombatNameplates.eligible(entity)?(4+caption.size*.5f+caption.border)*captionScale:0;
            pose.pushPose();pose.translate(x,y,z);pose.mulPose(camera.rotation());
            pose.translate(0,nameTop+half+3*captionScale,0);
            var type=RenderType.text(new ResourceLocation(sprite.texture));var vertices=buffers.getBuffer(type);
            float u0=sprite.u/(float)sprite.textureWidth,v0=sprite.v/(float)sprite.textureHeight;
            float u1=(sprite.u+sprite.width)/(float)sprite.textureWidth,v1=(sprite.v+sprite.height)/(float)sprite.textureHeight;
            vertex(pose,vertices,-half,-half,u1,v1);vertex(pose,vertices,-half,half,u1,v0);
            vertex(pose,vertices,half,half,u0,v0);vertex(pose,vertices,half,-half,u0,v1);
            buffers.endBatch(type);pose.popPose();visible.add(entity.getUUID());
        }
        rendered=Set.copyOf(visible);
    }
    private static void vertex(com.mojang.blaze3d.vertex.PoseStack pose,VertexConsumer vertices,float x,float y,float u,float v){
        vertices.vertex(pose.last().pose(),x,y,0).color(255,255,255,255).uv(u,v).uv2(15728880).endVertex();
    }
}
