package com.ultimate_kevin.mirror_moon_engine.rpg.model;

/** Tip.lua's normal 24px frame addition and TipPanel's 10/11px content origin, at half scale. */
public final class Jx3TooltipGeometry {
    public static final int BORDER=12, LEFT=5, TOP=6, ROW_SPACING=1;
    public static final int ITEM_CONTENT_WIDTH=200, DEFAULT_CONTENT_WIDTH=115;
    public record Rect(int x,int y,int width,int height) {
        public int contentX(){return x+LEFT;}
        public int contentY(){return y+TOP;}
        public int contentWidth(){return Math.max(1,width-BORDER);}
        public int contentHeight(){return Math.max(1,height-BORDER);}
    }
    private Jx3TooltipGeometry(){}
    public static int wrapWidth(boolean item,int viewportWidth){return Math.max(1,Math.min(item?ITEM_CONTENT_WIDTH:DEFAULT_CONTENT_WIDTH,viewportWidth-BORDER));}
    public static Rect place(int anchorX,int anchorY,int anchorWidth,int contentWidth,int contentHeight,int viewportWidth,int viewportHeight){
        if(viewportWidth<1||viewportHeight<1||contentWidth<0||contentHeight<0)throw new IllegalArgumentException("Invalid tip geometry");
        int w=Math.min(viewportWidth,contentWidth+BORDER),h=Math.min(viewportHeight,contentHeight+BORDER);
        int x=anchorX+Math.max(20,anchorWidth);if(x+w>viewportWidth)x=anchorX-w;
        return requested(x,anchorY,w,h,viewportWidth,viewportHeight);
    }
    public static Rect requested(int x,int y,int width,int height,int viewportWidth,int viewportHeight){
        int w=Math.max(1,Math.min(viewportWidth,width)),h=Math.max(1,Math.min(viewportHeight,height));
        return new Rect(Math.max(0,Math.min(viewportWidth-w,x)),Math.max(0,Math.min(viewportHeight-h,y)),w,h);
    }
}
