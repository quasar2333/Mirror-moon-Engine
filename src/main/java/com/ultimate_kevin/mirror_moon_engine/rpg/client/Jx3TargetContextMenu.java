package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.client.CursorTargeting;
import com.ultimate_kevin.mirror_moon_engine.client.TargetContextOverlay;
import com.ultimate_kevin.mirror_moon_engine.client.WorldMouseInput;
import com.ultimate_kevin.mirror_moon_engine.mod.Mod;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3Viewport;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.EntityHitResult;

/** Original SystemMenu_List background/highlight and text metrics for world target actions. */
public final class Jx3TargetContextMenu {
    private static Entity target;
    private static double left,top;
    private Jx3TargetContextMenu() {}
    public static boolean ready(){return Jx3UiSkin.layout("system_list")!=null&&Jx3UiSkin.has("system_list/image_bg");}
    private static Jx3Viewport view(){var window=Minecraft.getInstance().getWindow();return Jx3UiMetrics.viewport(window.getGuiScaledWidth(),window.getGuiScaledHeight(),HudSettings.get().uiScale);}
    private static int row(){return (int)Math.round(Jx3UiSkin.layout("system_list").number("Handle_ListMode","Height",30)*.5);}
    private static int width(){return (int)Math.round(Jx3UiSkin.layout("system_list").width()*.5);}
    private static int rows(){return 4;}
    private static int height(){return (rows()+1)*row();}
    private static void clamp(){var view=view();left=Math.max(2,Math.min(view.width()-width()-2,left));top=Math.max(2,Math.min(view.height()-height()-2,top));}
    public static void show(Entity entity){if(Jx3PartyUi.ready()){Jx3PartyUi.worldTarget(entity);return;}target=entity;var mc=Minecraft.getInstance();var window=mc.getWindow();var view=view();left=view.local(mc.mouseHandler.xpos()*window.getGuiScaledWidth()/window.getScreenWidth());top=view.local(mc.mouseHandler.ypos()*window.getGuiScaledHeight()/window.getScreenHeight());clamp();}
    public static void close(){target=null;}
    public static com.ultimate_kevin.mirror_moon_engine.rpg.model.HudLayout.Rect actionRectangle(int index){var view=view();var hit=Jx3PartyUi.worldActionHit(index);if(hit!=null)return view.screen(new com.ultimate_kevin.mirror_moon_engine.rpg.model.HudLayout.Rect(hit.x(),hit.y(),hit.width(),hit.height(),1));return view.screen(new com.ultimate_kevin.mirror_moon_engine.rpg.model.HudLayout.Rect((int)Math.round(left),(int)Math.round(top)+(index+1)*row(),width(),row(),1));}
    private static boolean reachable(){return CursorTargeting.interactionHit(Minecraft.getInstance(),new EntityHitResult(target,target.getBoundingBox().getCenter())) instanceof EntityHitResult;}
    public static boolean click(int button){
        if(Jx3PartyUi.worldTargetOpen())return Jx3PartyUi.clickWorldMenu(button);
        if(target==null)return false;var mc=Minecraft.getInstance();var window=mc.getWindow();var view=view();clamp();
        double x=view.local(mc.mouseHandler.xpos()*window.getGuiScaledWidth()/window.getScreenWidth())-left;
        double y=view.local(mc.mouseHandler.ypos()*window.getGuiScaledHeight()/window.getScreenHeight())-top;
        if(x<0||x>=width()||y<0||y>=height()){TargetContextOverlay.close();return false;}
        if(button!=0||y<row())return true;
        int index=(int)(y/row())-1;
        if(index==0)Mod.lockOnTarget=target;
        else if(index==1)RpgClient.focusId=target.getId();
        else if(!(target instanceof Player)&&index==2){if(!reachable()){RpgClient.notify("靠近目标后再交互",false);return true;}WorldMouseInput.requestInteraction(target);}
        else if(target instanceof Player player&&index==3){if(Jx3PartyUi.canInvite())Jx3PartyUi.invite(player);}
        else Mod.lockOnTarget=null;
        TargetContextOverlay.close();return true;
    }
    public static void render(GuiGraphics output){
        if(target==null)return;clamp();var mc=Minecraft.getInstance();var view=view();var graphics=Jx3GuiGraphics.canvas(output,view);
        double x=view.local(mc.mouseHandler.xpos()*output.guiWidth()/mc.getWindow().getScreenWidth())-left;
        double y=view.local(mc.mouseHandler.ypos()*output.guiHeight()/mc.getWindow().getScreenHeight())-top;
        try{
            graphics.pose().translate(left,top,550);Jx3UiSkin.draw(graphics,"system_list/image_bg",0,0,width(),height());
            int scheme=Jx3UiSkin.layout("system_list").number("Text_Name","FontScheme",18);var font=Jx3UiSkin.font(scheme);
            graphics.drawString(font,font.plainSubstrByWidth(target.getDisplayName().getString(),width()-8),4,3,0xFFE6D59A,false);
            for(int i=0;i<rows();i++){
                boolean enabled=target instanceof Player player?i!=3||Jx3PartyUi.canInvite(player):i!=2||reachable();int ry=(i+1)*row();
                if(x>=0&&x<width()&&y>=ry&&y<ry+row())Jx3UiSkin.draw(graphics,"system_list/image_highlight",0,ry,width(),row());
                String label=target instanceof Player&&i==3?Jx3UiSkin.originalText("STR_MAKE_PARTY",""):i==0?"选中目标":i==1?"设为焦点":!(target instanceof Player)&&i==2?(enabled?"交互":"交互 · 太远"):"清除目标";
                graphics.drawString(font,label,4,ry+3,enabled?0xFFFFFFFF:0xFF888888,false);
            }
        }finally{graphics.flush();}
    }
}
