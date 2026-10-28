package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3ImageSlices;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3TimerGeometry;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;

/** Draws the original atlas frame with KGUI's fractional source/destination cuts and image alpha. */
final class Jx3OriginalImage {
    private Jx3OriginalImage() {}

    static void draw(GuiGraphics graphics, String spriteName, int imageType, int alpha,
                     float x, float y, float width, float height, float pixelScale) {
        if(imageType==16){Jx3Glass.draw(graphics,spriteName,alpha,x,y,width,height);return;}
        var sprite = Jx3UiSkin.sprite(spriteName);
        if (sprite == null || width <= 0 || height <= 0 || alpha <= 0) return;
        var quads = Jx3ImageSlices.plan(imageType, sprite.width, sprite.height, width, height, pixelScale);
        drawQuads(graphics, sprite, quads, alpha, x, y);
    }

    static void percentage(GuiGraphics graphics, String spriteName, int alpha,
                           float x, float y, float width, float height, double percentage) {
        var sprite = Jx3UiSkin.sprite(spriteName);
        if (sprite == null || width <= 0 || height <= 0 || alpha <= 0) return;
        var quads = Jx3ImageSlices.horizontalPercentage(sprite.width, sprite.height, width, height, percentage);
        if (!quads.isEmpty()) drawQuads(graphics, sprite, quads, alpha, x, y);
    }

    static void flipVertical(GuiGraphics graphics,String spriteName,float x,float y,float width,float height) {
        var sprite=Jx3UiSkin.sprite(spriteName);
        if(sprite==null||width<=0||height<=0)return;
        drawQuads(graphics,sprite,Jx3ImageSlices.flipVertical(sprite.width,sprite.height,width,height),255,x,y);
    }

    static void timer(GuiGraphics graphics,String name,int alpha,float x,float y,float width,float height,double elapsedFraction) {
        sector(graphics,name,alpha,x,y,width,height,Jx3TimerGeometry.remaining(width,height,elapsedFraction));
    }

    static void charge(GuiGraphics graphics,String name,int alpha,float x,float y,float width,float height,double progress) {
        sector(graphics,name,alpha,x,y,width,height,Jx3TimerGeometry.charge(width,height,progress));
    }

    private static void sector(GuiGraphics graphics,String name,int alpha,float x,float y,float width,float height,
                               java.util.List<Jx3TimerGeometry.Triangle> triangles) {
        var sprite=Jx3UiSkin.sprite(name);if(sprite==null||alpha<=0)return;
        if(triangles.isEmpty())return;
        graphics.flush();RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();
        var shader=Jx3ImageShader.shader;
        if(shader==null)RenderSystem.setShader(GameRenderer::getPositionColorTexShader);else RenderSystem.setShader(()->shader);
        RenderSystem.setShaderTexture(0,new ResourceLocation(sprite.texture));
        var matrix=graphics.pose().last().pose();
        if(shader!=null){
            int[] viewport=new int[4];GL11.glGetIntegerv(GL11.GL_VIEWPORT,viewport);
            var clip=new Matrix4f(RenderSystem.getProjectionMatrix()).mul(RenderSystem.getModelViewMatrix()).mul(matrix);
            var screen=Jx3ImageCoordinates.project(clip,x,y,x+width,y+height,viewport,GL11.glGetInteger(GL11.GL_SUBPIXEL_BITS));
            float[] data=new float[Jx3ImageShader.QUADS*Jx3ImageShader.STRIDE];
            if(screen!=null){data[0]=screen.x();data[1]=screen.y();data[2]=screen.width();data[3]=screen.height();
                data[4]=sprite.u;data[5]=sprite.v;data[6]=sprite.width;data[7]=sprite.height;}
            shader.safeGetUniform("QuadData").set(data);
        }
        var buffer=Tesselator.getInstance().getBuilder();buffer.begin(VertexFormat.Mode.TRIANGLES,DefaultVertexFormat.POSITION_COLOR_TEX);
        for(var triangle:triangles)for(var point:java.util.List.of(triangle.a(),triangle.b(),triangle.c())){
            float u=(sprite.u+point.x()/width*sprite.width)/sprite.textureWidth;
            float v=(sprite.v+point.y()/height*sprite.height)/sprite.textureHeight;
            buffer.vertex(matrix,x+point.x(),y+point.y(),0).color(shader==null?255:0,255,255,Math.min(255,alpha)).uv(u,v).endVertex();
        }
        BufferUploader.drawWithShader(buffer.end());RenderSystem.setShader(GameRenderer::getPositionTexShader);
    }

    private static void drawQuads(GuiGraphics graphics,
                                  com.ultimate_kevin.mirror_moon_engine.rpg.model.UiSkinDefinition.Sprite sprite,
                                  java.util.List<Jx3ImageSlices.Quad> quads, int alpha, float x, float y) {
        graphics.flush();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        var shader = Jx3ImageShader.shader;
        if (shader == null) RenderSystem.setShader(GameRenderer::getPositionColorTexShader);
        else RenderSystem.setShader(() -> shader);
        RenderSystem.setShaderTexture(0, new ResourceLocation(sprite.texture));
        var matrix = graphics.pose().last().pose();
        var clip = new Matrix4f(RenderSystem.getProjectionMatrix()).mul(RenderSystem.getModelViewMatrix()).mul(matrix);
        int[] viewport = new int[4];
        GL11.glGetIntegerv(GL11.GL_VIEWPORT, viewport);
        int subpixelBits = GL11.glGetInteger(GL11.GL_SUBPIXEL_BITS);
        var buffer = Tesselator.getInstance().getBuilder();
        int opacity = Math.min(255, alpha);
        for (int start = 0; start < quads.size(); start += Jx3ImageShader.QUADS) {
            float[] data = new float[Jx3ImageShader.QUADS * Jx3ImageShader.STRIDE];
            buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR_TEX);
            int end = Math.min(quads.size(), start + Jx3ImageShader.QUADS);
            for (int i = start; i < end; i++) {
                var q = quads.get(i);
                float left = x + q.x(), top = y + q.y(), right = left + q.width(), bottom = top + q.height();
                float u = (sprite.u + q.sourceX()) / sprite.textureWidth;
                float v = (sprite.v + q.sourceY()) / sprite.textureHeight;
                float u2 = (sprite.u + q.sourceX() + q.sourceWidth()) / sprite.textureWidth;
                float v2 = (sprite.v + q.sourceY() + q.sourceHeight()) / sprite.textureHeight;
                int index = i - start, offset = index * Jx3ImageShader.STRIDE;
                if (shader != null) {
                    var screen = Jx3ImageCoordinates.project(clip, left, top, right, bottom, viewport, subpixelBits);
                    if (screen != null) {
                        data[offset] = screen.x(); data[offset + 1] = screen.y();
                        data[offset + 2] = screen.width(); data[offset + 3] = screen.height();
                        data[offset + 4] = sprite.u + q.sourceX(); data[offset + 5] = sprite.v + q.sourceY();
                        data[offset + 6] = q.sourceWidth(); data[offset + 7] = q.sourceHeight();
                    }
                }
                // Color.r carries a flat quad index; the shader restores the original white RGB.
                int red = shader == null ? 255 : index;
                buffer.vertex(matrix, left, bottom, 0).color(red, 255, 255, opacity).uv(u, v2).endVertex();
                buffer.vertex(matrix, right, bottom, 0).color(red, 255, 255, opacity).uv(u2, v2).endVertex();
                buffer.vertex(matrix, right, top, 0).color(red, 255, 255, opacity).uv(u2, v).endVertex();
                buffer.vertex(matrix, left, top, 0).color(red, 255, 255, opacity).uv(u, v).endVertex();
            }
            if (shader != null) shader.safeGetUniform("QuadData").set(data);
            BufferUploader.drawWithShader(buffer.end());
        }
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
    }
}
