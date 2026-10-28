package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.mod.Mod;
import com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;

/** ActionBar.lua's lock/Shift rule; a drag moves bindings, never inventory stacks. */
public final class Jx3ActionBarDragging {
    private static int source=-1;
    private static double startX,startY;
    private static boolean moved,allowed;
    private static double iconPixels,offsetX,offsetY;
    private Jx3ActionBarDragging() {}
    static int pressedSlot(){return source;}
    static boolean carrying(){return source>=0&&moved&&allowed;}

    private static int at(Minecraft mc,double rawX,double rawY) {
        return Jx3Hud.slotAt(HudSettings.get(),rawX*mc.getWindow().getGuiScaledWidth()/mc.getWindow().getScreenWidth(),
                rawY*mc.getWindow().getGuiScaledHeight()/mc.getWindow().getScreenHeight(),
                mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight());
    }
    public static boolean press(Minecraft mc,int button) {
        if(button==1&&Screen.hasShiftDown()&&RpgHud.shown()&&Jx3UiSkin.hudReady()&&Mod.isCameraActive(mc)&&!Mod.isCameraControlHeld()){
            int slot=at(mc,mc.mouseHandler.xpos(),mc.mouseHandler.ypos());
            var skill=slot<0?null:RpgClient.slot(slot);
            if(skill!=null&&!skill.recipes.isEmpty()){cancel();mc.setScreen(Jx3SkillScreen.forRecipes(skill.id));return true;}
        }
        if(button!=0||!RpgHud.shown()||!Jx3UiSkin.hudReady()||!Mod.isCameraActive(mc)||Mod.isCameraControlHeld()||com.ultimate_kevin.mirror_moon_engine.client.TargetContextOverlay.open())return false;
        int slot=at(mc,mc.mouseHandler.xpos(),mc.mouseHandler.ypos());
        if(slot<0)return false;
        source=slot;startX=mc.mouseHandler.xpos();startY=mc.mouseHandler.ypos();moved=false;
        for (var part:Jx3ActionBars.parts()) {
            int offset=Jx3ActionBars.offset(HudSettings.get(),part);
            if(slot<offset||slot>=offset+Jx3ActionBars.grid(HudSettings.get(),part).count())continue;
            var r=Jx3Hud.slotRectangle(HudSettings.get(),part,slot-offset,mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight());
            double size=22*r.scale();iconPixels=size*mc.getWindow().getGuiScale();
            double x=startX*mc.getWindow().getGuiScaledWidth()/mc.getWindow().getScreenWidth();
            double y=startY*mc.getWindow().getGuiScaledHeight()/mc.getWindow().getScreenHeight();
            offsetX=Math.max(0,Math.min(1,(x-r.x()-.5*r.scale())/size));
            offsetY=Math.max(0,Math.min(1,(y-r.y()-r.scale())/size));break;
        }
        allowed=!HudSettings.get().actionBarLocked||Screen.hasShiftDown();
        return true;
    }
    public static boolean move(double rawX,double rawY) {
        if(source<0)return false;
        if(Math.hypot(rawX-startX,rawY-startY)>=5)moved=true;
        return true;
    }
    public static boolean release(Minecraft mc,int button) {
        if(source<0||button!=0)return false;
        int from=source,to=at(mc,mc.mouseHandler.xpos(),mc.mouseHandler.ypos());
        boolean wasMoved=moved,canMove=allowed;cancel();
        if(!wasMoved){if(to==from)RpgClient.castSlot(from);return true;}
        if(!canMove)return true;
        if(to>=0&&to!=from)RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.Swap(from,to));
        else if(to<0)RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.Equip(from,""));
        return true;
    }
    public static void render(GuiGraphics graphics) {
        if(source<0||!moved||!allowed)return;
        var mc=Minecraft.getInstance();
        var r=previewBounds(mc);
        graphics.pose().pushPose();graphics.pose().translate(0,0,600);
        var skill=RpgClient.slot(source);
        if(skill!=null){
            // Keep the same22px source canvas, including fallback text clipping and font size.
            graphics.pose().pushPose();graphics.pose().translate(r.x(),r.y(),0);
            graphics.pose().scale(r.width()/22f,r.height()/22f,1);
            SkillIcons.draw(graphics,skill,0,0,22);
            graphics.flush();graphics.pose().popPose();
        }
        else if(Jx3ActionBars.lifeCraft(source)!=null)Jx3UiSkin.draw(graphics,Jx3ActionBars.lifeCraft(source).shortcutSprite(),r.x(),r.y(),r.width(),r.height());
        else {var item=Jx3ActionBars.item(source);if(!item.isEmpty()&&!Jx3UiSkin.drawItemIcon(graphics,item,r.x(),r.y(),r.width())){graphics.pose().pushPose();graphics.pose().translate(r.x(),r.y(),0);graphics.pose().scale(r.width()/16f,r.height()/16f,1);graphics.renderItem(item,0,0);graphics.pose().popPose();}}
        graphics.pose().popPose();
    }
    static com.ultimate_kevin.mirror_moon_engine.rpg.model.HudLayout.Rect previewBounds(Minecraft mc) {
        int size=Math.max(1,(int)Math.round(iconPixels/mc.getWindow().getGuiScale()));
        double x=mc.mouseHandler.xpos()*mc.getWindow().getGuiScaledWidth()/mc.getWindow().getScreenWidth();
        double y=mc.mouseHandler.ypos()*mc.getWindow().getGuiScaledHeight()/mc.getWindow().getScreenHeight();
        return new com.ultimate_kevin.mirror_moon_engine.rpg.model.HudLayout.Rect((int)Math.round(x-size*offsetX),(int)Math.round(y-size*offsetY),size,size,1);
    }
    public static void checkContext() {
        var mc=Minecraft.getInstance();
        if(source>=0&&(!RpgHud.shown()||mc.screen!=null||!mc.isWindowActive()||mc.isPaused()))cancel();
    }
    public static void cancel(){source=-1;moved=false;allowed=false;}
}
