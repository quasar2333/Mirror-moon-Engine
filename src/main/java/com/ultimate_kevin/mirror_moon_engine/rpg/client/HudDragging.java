package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.client.TargetContextOverlay;
import com.ultimate_kevin.mirror_moon_engine.mod.Mod;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.HudLayout;
import net.minecraft.client.Minecraft;

/** A module opts into world dragging. A short click still activates its normal controls. */
public final class HudDragging {
    private static HudLayout.Part part;
    private static double startX,startY,offsetX,offsetY,originalX,originalY;
    private static boolean moved;
    private static boolean originalAnchor;
    private HudDragging(){}
    public static boolean press(Minecraft mc,int button){
        if(button!=0||!RpgHud.shown()||!Mod.isCameraActive(mc)||Mod.isCameraControlHeld()||TargetContextOverlay.open())return false;
        int w=mc.getWindow().getGuiScaledWidth(),h=mc.getWindow().getGuiScaledHeight();
        double x=mc.mouseHandler.xpos()*w/mc.getWindow().getScreenWidth(),y=mc.mouseHandler.ypos()*h/mc.getWindow().getScreenHeight();
        var layout=HudSettings.get();var parts=HudLayout.Part.values();
        for(int i=parts.length-1;i>=0;i--){var candidate=parts[i];var placement=layout.parts.get(candidate);
            if(!placement.visible||!placement.dragOutsideEdit||!RpgHud.partActive(candidate)||candidate==HudLayout.Part.SECONDARY&&!layout.showSecondBar)continue;
            var rect=RpgHud.rectangle(layout,candidate,w,h);if(!rect.contains(x,y))continue;
            part=candidate;startX=mc.mouseHandler.xpos();startY=mc.mouseHandler.ypos();offsetX=x-rect.x();offsetY=y-rect.y();originalX=placement.x;originalY=placement.y;originalAnchor=placement.originalAnchor;moved=false;return true;
        }return false;
    }
    public static boolean move(double rawX,double rawY){
        if(part==null)return false;var mc=Minecraft.getInstance();
        if(!RpgHud.shown()||!mc.isWindowActive()){cancel();return true;}
        if(Math.hypot(rawX-startX,rawY-startY)>=5)moved=true;
        if(moved){int w=mc.getWindow().getGuiScaledWidth(),h=mc.getWindow().getGuiScaledHeight();RpgHud.move(HudSettings.get(),part,rawX*w/mc.getWindow().getScreenWidth()-offsetX,rawY*h/mc.getWindow().getScreenHeight()-offsetY,w,h);}return true;
    }
    public static boolean release(Minecraft mc,int button){
        if(part==null||button!=0)return false;
        if(moved)HudSettings.save();else RpgHud.click(mc,button);
        part=null;moved=false;return true;
    }
    public static boolean active(){return part!=null;}
    public static void checkContext(){var mc=Minecraft.getInstance();if(part!=null&&(!RpgHud.shown()||!mc.isWindowActive()||mc.isPaused()))cancel();}
    public static void cancel(){if(part!=null){var p=HudSettings.get().parts.get(part);p.x=originalX;p.y=originalY;p.originalAnchor=originalAnchor;}part=null;moved=false;}
}
