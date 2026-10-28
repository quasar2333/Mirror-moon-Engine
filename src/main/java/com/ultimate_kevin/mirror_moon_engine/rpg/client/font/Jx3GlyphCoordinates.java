package com.ultimate_kevin.mirror_moon_engine.rpg.client.font;

/** Exact integer metadata in the existing float UV0 / short UV2 vertex slots. */
public final class Jx3GlyphCoordinates {
    private Jx3GlyphCoordinates() {}
    public static float endpoint(int pixels,boolean far){
        if(pixels<1||pixels>256)throw new IllegalArgumentException("Original glyph exceeds its atlas");
        return pixels*2+(far?1:0);
    }
    public static int lightAndOrigin(int light,int x,int y){
        if(x<0||x>255||y<0||y>255)throw new IllegalArgumentException("Original glyph origin exceeds its atlas");
        return (light&0x00FF00FF)|(x<<8)|(y<<24);
    }
}
