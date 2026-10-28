package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import java.util.List;

/** Original solid Shadow controls; fractional source rectangles share one vertex batch. */
final class Jx3OriginalShadow {
    record Fill(float x,float y,float width,float height,int color){}
    private Jx3OriginalShadow(){}
    static void draw(GuiGraphics graphics,Fill fill){draw(graphics,List.of(fill));}
    static void draw(GuiGraphics graphics,List<Fill> fills){
        if(fills.isEmpty())return;
        graphics.flush();RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        var matrix=graphics.pose().last().pose();var buffer=Tesselator.getInstance().getBuilder();
        buffer.begin(VertexFormat.Mode.QUADS,DefaultVertexFormat.POSITION_COLOR);
        for(var fill:fills){
            float right=fill.x+fill.width,bottom=fill.y+fill.height;
            int r=fill.color>>16&255,g=fill.color>>8&255,b=fill.color&255,a=fill.color>>>24;
            buffer.vertex(matrix,fill.x,bottom,0).color(r,g,b,a).endVertex();
            buffer.vertex(matrix,right,bottom,0).color(r,g,b,a).endVertex();
            buffer.vertex(matrix,right,fill.y,0).color(r,g,b,a).endVertex();
            buffer.vertex(matrix,fill.x,fill.y,0).color(r,g,b,a).endVertex();
        }
        BufferUploader.drawWithShader(buffer.end());RenderSystem.setShader(GameRenderer::getPositionTexShader);
    }
}
