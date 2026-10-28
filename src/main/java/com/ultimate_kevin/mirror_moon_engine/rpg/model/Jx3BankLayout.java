package com.ultimate_kevin.mirror_moon_engine.rpg.model;

/** BigBankPanel.UpdateSize's native limits, converted to the half-size UI canvas. */
public final class Jx3BankLayout {
    public static final int NORMAL_MIN_WIDTH=594, COMPACT_MIN_WIDTH=575, MAX_WIDTH=1124, MIN_HEIGHT=624;
    public record Rect(int x,int y,int width,int height) {
        public boolean contains(double px,double py){return px>=x&&px<x+width&&py>=y&&py<y+height;}
        public boolean intersects(int left,int top,int w,int h){return left<x+width&&left+w>x&&top<y+height&&top+h>y;}
    }
    private Jx3BankLayout() {}
    public static Rect place(int viewportWidth,int viewportHeight,int preferredWidth,int preferredHeight,
                             boolean compact,int x,int y) {
        if(viewportWidth<1||viewportHeight<1)throw new IllegalArgumentException("Invalid bank viewport");
        int w=Math.min(viewportWidth,Math.round(Math.max(compact?COMPACT_MIN_WIDTH:NORMAL_MIN_WIDTH,Math.min(MAX_WIDTH,preferredWidth))*.5f));
        int h=Math.min(viewportHeight,Math.round(Math.max(MIN_HEIGHT,preferredHeight)*.5f));
        return new Rect(Math.max(0,Math.min(x,viewportWidth-w)),Math.max(0,Math.min(y,viewportHeight-h)),w,h);
    }
}
