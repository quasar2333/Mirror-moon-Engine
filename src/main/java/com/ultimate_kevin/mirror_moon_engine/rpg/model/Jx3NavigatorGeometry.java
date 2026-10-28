package com.ultimate_kevin.mirror_moon_engine.rpg.model;

/** Native Navigator's safe screen border, adapted from homogeneous world projection. */
public final class Jx3NavigatorGeometry {
    public record Point(double x,double y,boolean edge,double angle) {}
    private Jx3NavigatorGeometry() {}
    public static Point place(int width,int height,double clipX,double clipY,double clipW){
        if(width<1||height<1||!Double.isFinite(clipX)||!Double.isFinite(clipY)||!Double.isFinite(clipW))throw new IllegalArgumentException("Invalid guide projection");
        // Navigator.lua: top=30, left/right=100, bottom=200; handle=95, all at half design size.
        double half=23.75,left=Math.min(50+half,width*.4),right=width-left;
        double top=Math.min(15+half,height*.3),bottom=Math.max(top+1,height-Math.min(100+half,height*.4));
        double cx=(left+right)/2,cy=(top+bottom)/2;
        double divisor=Math.max(1e-6,Math.abs(clipW));
        double x=(clipX/divisor+1)*width*.5,y=(1-clipY/divisor)*height*.5;
        if(clipW>0&&x>=left&&x<=right&&y>=top&&y<=bottom)return new Point(x,y,false,0);
        double dx=x-cx,dy=y-cy;
        if(clipW<=0&&Math.abs(clipX)<1e-6){dx=0;dy=bottom-cy;}
        if(Math.abs(dx)+Math.abs(dy)<1e-6)dy=1;
        double scale=Math.min(dx==0?Double.POSITIVE_INFINITY:(dx>0?right-cx:cx-left)/Math.abs(dx),
                dy==0?Double.POSITIVE_INFINITY:(dy>0?bottom-cy:cy-top)/Math.abs(dy));
        return new Point(cx+dx*scale,cy+dy*scale,true,Math.atan2(dy,dx)+Math.PI/2);
    }
}
