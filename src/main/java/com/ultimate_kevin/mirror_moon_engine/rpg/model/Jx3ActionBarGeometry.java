package com.ultimate_kevin.mirror_moon_engine.rpg.model;

/** ActionBar.Init: 2px row caps, 44px objects, 46px columns and 48px rows, on a half-size canvas. */
public final class Jx3ActionBarGeometry {
    public static final int STEP=23, HEIGHT=24, CAP=1;
    public static final Jx3Anchor MAIN=new Jx3Anchor(Jx3Anchor.Point.BOTTOMCENTER,Jx3Anchor.Point.BOTTOMCENTER,0,-12);
    private Jx3ActionBarGeometry() {}
    public static int width(int count) {
        if(count<1||count>64)throw new IllegalArgumentException("Invalid action bar count");
        return count*STEP+2*CAP;
    }
    public static double primaryX(int mainWidth,int count){return (mainWidth-width(count))*.5+13;}
    public static double primaryY(int mainHeight){return mainHeight-HEIGHT-5;}
    public static double primaryY(int mainHeight,boolean top){return top?5:primaryY(mainHeight);}
    /** Minecraft adapter for GetFrameAnchorEdge(VERTICAL): choose the closer viewport edge. */
    public static boolean top(HudLayout layout){
        var placement=layout.parts.get(HudLayout.Part.PRIMARY);
        return !placement.originalAnchor&&placement.y<.5;
    }
    public static double objectX(int column){return CAP+column*STEP+.5;}

    /** The second row is anchored to MainBarPanel, never to a one-time viewport percentage. */
    public static HudLayout.Rect secondary(HudLayout.Rect main,int count,double barScale,int viewportWidth,int viewportHeight) {
        return secondary(main,count,barScale,viewportWidth,viewportHeight,false);
    }
    public static HudLayout.Rect secondary(HudLayout.Rect main,int count,double barScale,int viewportWidth,int viewportHeight,boolean top) {
        int width=width(count);
        double edge=top?main.y()+29*main.scale():main.y()+main.height()-29*main.scale();
        float scale=(float)Math.min(barScale,Math.min(viewportWidth/(double)width,Math.max(1,top?viewportHeight-edge:edge)/HEIGHT));
        int w=(int)Math.ceil(width*scale),h=(int)Math.ceil(HEIGHT*scale);
        int x=(int)Math.round(main.x()+main.width()*.5+13*main.scale()-w*.5);
        // Original Anchor/AnchorTop use -58/+58 source pixels for the second row.
        int y=(int)Math.round(top?edge:edge-h);
        return new HudLayout.Rect(Math.max(0,Math.min(viewportWidth-w,x)),Math.max(0,Math.min(viewportHeight-h,y)),w,h,scale);
    }
}
