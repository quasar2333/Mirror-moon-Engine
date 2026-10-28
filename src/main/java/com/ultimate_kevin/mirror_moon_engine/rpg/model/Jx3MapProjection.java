package com.ultimate_kevin.mirror_moon_engine.rpg.model;

/** North stays up; X points east and Z points south in the actual world. */
public record Jx3MapProjection(double centerX, double centerZ, double span, int width, int height) {
    public record Point(double x,double z) {}
    public Jx3MapProjection {
        if(!Double.isFinite(centerX)||!Double.isFinite(centerZ)||!Double.isFinite(span)||span<=0||span>65536||width<1||height<1)throw new IllegalArgumentException("Invalid map projection");
    }
    public Point world(double pixelX,double pixelY){return new Point(centerX+(pixelX/width-.5)*span,centerZ+(pixelY/height-.5)*span);}
    public Point pixel(double worldX,double worldZ){return new Point((worldX-centerX)/span*width+width/2d,(worldZ-centerZ)/span*height+height/2d);}
}
