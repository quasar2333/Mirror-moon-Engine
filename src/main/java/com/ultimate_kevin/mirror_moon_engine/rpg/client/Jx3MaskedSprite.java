package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import com.ultimate_kevin.mirror_moon_engine.MirrorMoonEngine;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.joml.Vector3f;

/** Applies the actual MinimapSharp alpha pixels to every marker, including the heading cone. */
@net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid=MirrorMoonEngine.MOD_ID,bus=net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
public final class Jx3MaskedSprite {
    private static ShaderInstance shader;
    private Jx3MaskedSprite(){}
    @SubscribeEvent public static void register(RegisterShadersEvent event)throws java.io.IOException{
        event.registerShader(new ShaderInstance(event.getResourceProvider(),new ResourceLocation(MirrorMoonEngine.MOD_ID,"jx3_map_mask"),DefaultVertexFormat.POSITION_COLOR_TEX),value->shader=value);
    }
    public static boolean ready(){return shader!=null&&shader.getUniform("MaskBounds")!=null;}
    static float[] bounds(GuiGraphics graphics,float x,float y,float width,float height){
        var m=graphics.pose().last().pose();var a=m.transformPosition(new Vector3f(x,y,0));var b=m.transformPosition(new Vector3f(x+width,y+height,0));
        var w=Minecraft.getInstance().getWindow();float scale=(float)w.getGuiScale();
        return new float[]{a.x*scale,w.getHeight()-a.y*scale,(b.x-a.x)*scale,(b.y-a.y)*scale};
    }
    static void draw(GuiGraphics graphics,String name,int x,int y,int width,int height,float[] bounds){
        draw(graphics,name,"minimap/mask",x,y,width,height,bounds);
    }
    static void draw(GuiGraphics graphics,String name,String maskName,float x,float y,float width,float height,float[] bounds){
        var sprite=Jx3UiSkin.sprite(name);var mask=Jx3UiSkin.sprite(maskName);
        if(sprite==null||mask==null||!ready())return;
        graphics.flush();RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(()->shader);RenderSystem.setShaderTexture(0,new ResourceLocation(sprite.texture));RenderSystem.setShaderTexture(1,new ResourceLocation(mask.texture));
        shader.getUniform("MaskBounds").set(bounds[0],bounds[1],bounds[2],bounds[3]);
        var matrix=graphics.pose().last().pose();var buffer=Tesselator.getInstance().getBuilder();buffer.begin(VertexFormat.Mode.QUADS,DefaultVertexFormat.POSITION_COLOR_TEX);
        float u=sprite.u/(float)sprite.textureWidth,v=sprite.v/(float)sprite.textureHeight;
        float right=(sprite.u+sprite.width)/(float)sprite.textureWidth,bottom=(sprite.v+sprite.height)/(float)sprite.textureHeight;
        buffer.vertex(matrix,x,y+height,0).color(255,255,255,255).uv(u,bottom).endVertex();
        buffer.vertex(matrix,x+width,y+height,0).color(255,255,255,255).uv(right,bottom).endVertex();
        buffer.vertex(matrix,x+width,y,0).color(255,255,255,255).uv(right,v).endVertex();
        buffer.vertex(matrix,x,y,0).color(255,255,255,255).uv(u,v).endVertex();
        BufferUploader.drawWithShader(buffer.end());RenderSystem.setShader(GameRenderer::getPositionTexShader);
    }
}
