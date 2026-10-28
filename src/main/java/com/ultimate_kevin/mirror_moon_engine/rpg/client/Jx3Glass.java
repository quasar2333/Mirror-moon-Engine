package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import com.ultimate_kevin.mirror_moon_engine.MirrorMoonEngine;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3BlurKernel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterShadersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.lwjgl.opengl.*;
import java.io.IOException;

/** Original image-mask composition over a per-frame UI filter surface, adapted to OpenGL. */
@net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid=MirrorMoonEngine.MOD_ID,value=Dist.CLIENT,bus=net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus.MOD)
public final class Jx3Glass {
    private static ShaderInstance filter,mask;
    private static TextureTarget first,second;
    private static long frame,captured=-1,captures,passes,draws,stateFailures;
    private static int allocations;
    private Jx3Glass() {}
    public record Snapshot(long frame,long capturedFrame,long captures,long filterPasses,long maskDraws,int width,int height,int allocations,long stateFailures) {}
    public static Snapshot snapshot(){return new Snapshot(frame,captured,captures,passes,draws,first==null?0:first.width,first==null?0:first.height,allocations,stateFailures);}
    @SubscribeEvent public static void shaders(RegisterShadersEvent event)throws IOException{
        event.registerShader(new ShaderInstance(event.getResourceProvider(),new ResourceLocation(MirrorMoonEngine.MOD_ID,"jx3_ui_filter"),DefaultVertexFormat.POSITION_TEX),value->{filter=value;captured=-1;});
        event.registerShader(new ShaderInstance(event.getResourceProvider(),new ResourceLocation(MirrorMoonEngine.MOD_ID,"jx3_ui_glass"),DefaultVertexFormat.POSITION_COLOR_TEX),value->{mask=value;captured=-1;});
    }
    public static void beginFrame(){frame++;captured=-1;}
    public static void clear(){
        if(!RenderSystem.isOnRenderThread()){RenderSystem.recordRenderCall(Jx3Glass::clear);return;}
        if(first!=null)first.destroyBuffers();if(second!=null)second.destroyBuffers();first=second=null;captured=-1;
    }
    private static void buffers(int width,int height){
        if(first!=null&&first.width==width&&first.height==height)return;
        clear();first=new TextureTarget(width,height,false,Minecraft.ON_OSX);second=new TextureTarget(width,height,false,Minecraft.ON_OSX);
        first.setFilterMode(GL11.GL_LINEAR);second.setFilterMode(GL11.GL_LINEAR);allocations++;
    }
    private static void fullscreen(){
        var b=Tesselator.getInstance().getBuilder();b.begin(VertexFormat.Mode.QUADS,DefaultVertexFormat.POSITION_TEX);
        b.vertex(-1,-1,0).uv(0,0).endVertex();b.vertex(1,-1,0).uv(1,0).endVertex();
        b.vertex(1,1,0).uv(1,1).endVertex();b.vertex(-1,1,0).uv(0,1).endVertex();
        BufferUploader.drawWithShader(b.end());
    }
    private static void pass(TextureTarget source,TextureTarget destination,float[] taps,int count){
        destination.bindWrite(true);RenderSystem.setShader(()->filter);RenderSystem.setShaderTexture(0,source.getColorTextureId());
        filter.safeGetUniform("Taps").set(taps);filter.safeGetUniform("TapCount").set(count);fullscreen();passes++;
    }
    private static void capture(){
        var target=Minecraft.getInstance().getMainRenderTarget();buffers(target.viewWidth,target.viewHeight);
        GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER,target.frameBufferId);GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER,first.frameBufferId);
        GL30.glBlitFramebuffer(0,0,target.viewWidth,target.viewHeight,0,0,first.width,first.height,GL11.GL_COLOR_BUFFER_BIT,GL11.GL_NEAREST);
        pass(first,second,Jx3BlurKernel.diamond(first.width,first.height),13);
        for(int i=0;i<2;i++){
            pass(second,first,Jx3BlurKernel.gaussian(first.width,false),Jx3BlurKernel.TAPS);
            pass(first,second,Jx3BlurKernel.gaussian(first.height,true),Jx3BlurKernel.TAPS);
        }
        captures++;captured=frame;
    }
    static boolean draw(GuiGraphics g,String name,int alpha,float x,float y,float width,float height){
        var sprite=Jx3UiSkin.sprite(name);var main=Minecraft.getInstance().getMainRenderTarget();
        if(sprite==null||filter==null||mask==null||width<=0||height<=0||alpha<=0||main.viewWidth<1||main.viewHeight<1)return false;
        g.flush();
        int read=GL11.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING),write=GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
        int[] viewport=new int[4];GL11.glGetIntegerv(GL11.GL_VIEWPORT,viewport);
        boolean depth=GL11.glIsEnabled(GL11.GL_DEPTH_TEST),blend=GL11.glIsEnabled(GL11.GL_BLEND),cull=GL11.glIsEnabled(GL11.GL_CULL_FACE),scissor=GL11.glIsEnabled(GL11.GL_SCISSOR_TEST);
        boolean depthWrite=GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK);
        var previous=RenderSystem.getShader();int previous0=RenderSystem.getShaderTexture(0),previous1=RenderSystem.getShaderTexture(1);
        int activeTexture=GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE);
        int srcRgb=GL11.glGetInteger(GL14.GL_BLEND_SRC_RGB),dstRgb=GL11.glGetInteger(GL14.GL_BLEND_DST_RGB),srcAlpha=GL11.glGetInteger(GL14.GL_BLEND_SRC_ALPHA),dstAlpha=GL11.glGetInteger(GL14.GL_BLEND_DST_ALPHA);
        try{
            if(captured!=frame){
                RenderSystem.disableDepthTest();RenderSystem.depthMask(false);RenderSystem.disableBlend();RenderSystem.disableCull();
                if(scissor)GL11.glDisable(GL11.GL_SCISSOR_TEST);
                capture();
                GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER,read);GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER,write);
                RenderSystem.viewport(viewport[0],viewport[1],viewport[2],viewport[3]);
                if(scissor)GL11.glEnable(GL11.GL_SCISSOR_TEST);
            }
            RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();RenderSystem.disableCull();RenderSystem.depthMask(false);
            if(depth)RenderSystem.enableDepthTest();else RenderSystem.disableDepthTest();
            RenderSystem.setShader(()->mask);RenderSystem.setShaderTexture(0,new ResourceLocation(sprite.texture));RenderSystem.setShaderTexture(1,second.getColorTextureId());
            mask.safeGetUniform("ScreenSize").set((float)main.viewWidth,(float)main.viewHeight);
            var matrix=g.pose().last().pose();var b=Tesselator.getInstance().getBuilder();
            float u=sprite.u/(float)sprite.textureWidth,v=sprite.v/(float)sprite.textureHeight,u2=(sprite.u+sprite.width)/(float)sprite.textureWidth,v2=(sprite.v+sprite.height)/(float)sprite.textureHeight;
            int opacity=Math.min(255,alpha);b.begin(VertexFormat.Mode.QUADS,DefaultVertexFormat.POSITION_COLOR_TEX);
            b.vertex(matrix,x,y+height,0).color(255,255,255,opacity).uv(u,v2).endVertex();
            b.vertex(matrix,x+width,y+height,0).color(255,255,255,opacity).uv(u2,v2).endVertex();
            b.vertex(matrix,x+width,y,0).color(255,255,255,opacity).uv(u2,v).endVertex();
            b.vertex(matrix,x,y,0).color(255,255,255,opacity).uv(u,v).endVertex();
            BufferUploader.drawWithShader(b.end());draws++;return true;
        }finally{
            GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER,read);GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER,write);RenderSystem.viewport(viewport[0],viewport[1],viewport[2],viewport[3]);
            if(scissor)GL11.glEnable(GL11.GL_SCISSOR_TEST);else GL11.glDisable(GL11.GL_SCISSOR_TEST);
            if(depth)RenderSystem.enableDepthTest();else RenderSystem.disableDepthTest();RenderSystem.depthMask(depthWrite);
            if(blend)RenderSystem.enableBlend();else RenderSystem.disableBlend();if(cull)RenderSystem.enableCull();else RenderSystem.disableCull();
            RenderSystem.blendFuncSeparate(srcRgb,dstRgb,srcAlpha,dstAlpha);RenderSystem.setShaderTexture(0,previous0);RenderSystem.setShaderTexture(1,previous1);
            RenderSystem.activeTexture(activeTexture);
            if(previous!=null)RenderSystem.setShader(()->previous);
            if(Boolean.getBoolean("mirrorMoon.productionValidation")){
                int[] after=new int[4];GL11.glGetIntegerv(GL11.GL_VIEWPORT,after);
                if(read!=GL11.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING)||write!=GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING)
                        ||!java.util.Arrays.equals(viewport,after)||depth!=GL11.glIsEnabled(GL11.GL_DEPTH_TEST)||blend!=GL11.glIsEnabled(GL11.GL_BLEND)
                        ||cull!=GL11.glIsEnabled(GL11.GL_CULL_FACE)||scissor!=GL11.glIsEnabled(GL11.GL_SCISSOR_TEST)||depthWrite!=GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK))stateFailures++;
            }
        }
    }
}
