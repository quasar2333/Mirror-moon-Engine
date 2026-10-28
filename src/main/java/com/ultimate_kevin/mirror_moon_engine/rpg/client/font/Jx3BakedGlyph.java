package com.ultimate_kevin.mirror_moon_engine.rpg.client.font;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.gui.font.glyphs.BakedGlyph;
import org.joml.Matrix4f;

/** Same geometry and light, with local coverage coordinates and an integer atlas origin. */
public final class Jx3BakedGlyph extends BakedGlyph {
    private final int atlasX,atlasY;
    public Jx3BakedGlyph(BakedGlyph original,Jx3FreeTypeGlyphProvider.OriginalSheet sheet){
        super(Jx3GlyphShader.types(original),Jx3GlyphCoordinates.endpoint(sheet.getPixelWidth(),false),Jx3GlyphCoordinates.endpoint(sheet.getPixelWidth(),true),
                Jx3GlyphCoordinates.endpoint(sheet.getPixelHeight(),false),Jx3GlyphCoordinates.endpoint(sheet.getPixelHeight(),true),
                sheet.getLeft(),sheet.getRight(),sheet.getUp(),sheet.getDown());
        atlasX=sheet.atlasX();atlasY=sheet.atlasY();
        if(atlasX+sheet.getPixelWidth()>256||atlasY+sheet.getPixelHeight()>256)throw new IllegalArgumentException("Original glyph rectangle exceeds its atlas");
    }
    public int atlasX(){return atlasX;}
    public int atlasY(){return atlasY;}
    @Override public void render(boolean italic,float x,float y,Matrix4f pose,VertexConsumer vertices,float r,float g,float b,float a,int light){
        super.render(italic,x,y,pose,vertices,r,g,b,a,Jx3GlyphCoordinates.lightAndOrigin(light,atlasX,atlasY));
    }
    @Override public void renderEffect(Effect effect,Matrix4f pose,VertexConsumer vertices,int light){
        super.renderEffect(effect,pose,vertices,Jx3GlyphCoordinates.lightAndOrigin(light,atlasX,atlasY));
    }
}
