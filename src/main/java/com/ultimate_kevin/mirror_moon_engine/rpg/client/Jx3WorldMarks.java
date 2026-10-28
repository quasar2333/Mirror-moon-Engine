package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import java.util.*;

/** Party-only ground positions. Original panel icons are used pending native effect migration. */
public final class Jx3WorldMarks {
    public record Mark(int index,Vec3 point) {}
    private static Set<Integer> rendered=Set.of();
    private Jx3WorldMarks() {}
    public static String sprite(int index){return "world_mark/"+(index==11?"btn_gathermark":"btn_"+index)+"_normal";}
    public static List<Mark> current(){
        var mc=Minecraft.getInstance();var values=RpgClient.partyState.getAsJsonArray("worldMarks");
        if(mc.level==null||values==null)return List.of();
        var result=new ArrayList<Mark>();String dimension=mc.level.dimension().location().toString();
        for(var value:values){var mark=value.getAsJsonObject();int index=mark.get("index").getAsInt();
            if(index>=1&&index<=11&&dimension.equals(mark.get("dimension").getAsString()))
                result.add(new Mark(index,new Vec3(mark.get("x").getAsDouble(),mark.get("y").getAsDouble(),mark.get("z").getAsDouble())));
        }
        return result;
    }
    static Set<Integer> rendered(){return rendered;}
    public static void renderWorld(RenderLevelStageEvent event){
        rendered=Set.of();var mc=Minecraft.getInstance();if(mc.player==null||mc.level==null||!RpgClient.ready||mc.options.hideGui)return;
        var visible=new HashSet<Integer>();var pose=event.getPoseStack();var camera=event.getCamera();var buffers=mc.renderBuffers().bufferSource();
        for(var mark:current()){
            if(mc.player.distanceToSqr(mark.point)>128*128)continue;var sprite=Jx3UiSkin.sprite(sprite(mark.index));if(sprite==null)continue;
            var point=mark.point.add(0,.55,0).subtract(camera.getPosition());pose.pushPose();pose.translate(point.x,point.y,point.z);pose.mulPose(camera.rotation());
            var type=RenderType.text(new ResourceLocation(sprite.texture));var vertices=buffers.getBuffer(type);
            float u0=sprite.u/(float)sprite.textureWidth,v0=sprite.v/(float)sprite.textureHeight;
            float u1=(sprite.u+sprite.width)/(float)sprite.textureWidth,v1=(sprite.v+sprite.height)/(float)sprite.textureHeight;
            float half=.45f;
            vertices.vertex(pose.last().pose(),-half,-half,0).color(255,255,255,255).uv(u1,v1).uv2(15728880).endVertex();
            vertices.vertex(pose.last().pose(),-half,half,0).color(255,255,255,255).uv(u1,v0).uv2(15728880).endVertex();
            vertices.vertex(pose.last().pose(),half,half,0).color(255,255,255,255).uv(u0,v0).uv2(15728880).endVertex();
            vertices.vertex(pose.last().pose(),half,-half,0).color(255,255,255,255).uv(u0,v1).uv2(15728880).endVertex();
            buffers.endBatch(type);pose.popPose();visible.add(mark.index);
        }
        rendered=Set.copyOf(visible);
    }
}
