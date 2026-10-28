package com.ultimate_kevin.mirror_moon_engine.client;

import com.ultimate_kevin.mirror_moon_engine.mod.Mod;
import com.ultimate_kevin.mirror_moon_engine.rpg.client.RpgClient;
import com.ultimate_kevin.mirror_moon_engine.rpg.client.UiFonts;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.EntityHitResult;
import java.util.Locale;
import static com.ultimate_kevin.mirror_moon_engine.rpg.client.WorkshopTheme.*;

/** A world HUD menu: no Screen, input grab, pause, background veil or movement restriction. */
public final class TargetContextOverlay {
    private static Entity target;
    private static int x,y;
    private static final int WIDTH=174,ROW=23,HEADER=38;
    private TargetContextOverlay() {}
    public static boolean open(){return target!=null||com.ultimate_kevin.mirror_moon_engine.rpg.client.Jx3PartyUi.worldTargetOpen();}
    public static void close(){target=null;com.ultimate_kevin.mirror_moon_engine.rpg.client.Jx3PartyUi.closeWorldTarget();com.ultimate_kevin.mirror_moon_engine.rpg.client.Jx3TargetContextMenu.close();}
    public static void show(Entity entity){
        var mc=Minecraft.getInstance();target=entity;
        if(com.ultimate_kevin.mirror_moon_engine.rpg.client.Jx3TargetContextMenu.ready())com.ultimate_kevin.mirror_moon_engine.rpg.client.Jx3TargetContextMenu.show(entity);
        x=(int)(mc.mouseHandler.xpos()*mc.getWindow().getGuiScaledWidth()/mc.getWindow().getScreenWidth());
        y=(int)(mc.mouseHandler.ypos()*mc.getWindow().getGuiScaledHeight()/mc.getWindow().getScreenHeight());
        clamp();
    }
    private static int rows(){return target instanceof Player?3:4;}
    private static int height(){return HEADER+rows()*ROW+18;}
    private static void clamp(){var w=Minecraft.getInstance().getWindow();x=Math.max(4,Math.min(w.getGuiScaledWidth()-WIDTH-4,x));y=Math.max(4,Math.min(w.getGuiScaledHeight()-height()-4,y));}
    public static void tick(){var mc=Minecraft.getInstance();if(target!=null&&(mc.screen!=null||!Mod.isCameraActive(mc)||!WorldMouseInput.isSelectable(mc,target)))close();}
    private static boolean reachable(){return CursorTargeting.interactionHit(Minecraft.getInstance(),new EntityHitResult(target,target.getBoundingBox().getCenter())) instanceof EntityHitResult;}
    public static boolean click(Minecraft mc,int button){
        if(com.ultimate_kevin.mirror_moon_engine.rpg.client.Jx3TargetContextMenu.ready())return com.ultimate_kevin.mirror_moon_engine.rpg.client.Jx3TargetContextMenu.click(button);
        if(target==null)return false;clamp();
        double mx=mc.mouseHandler.xpos()*mc.getWindow().getGuiScaledWidth()/mc.getWindow().getScreenWidth(),my=mc.mouseHandler.ypos()*mc.getWindow().getGuiScaledHeight()/mc.getWindow().getScreenHeight();
        if(mx<x||mx>=x+WIDTH||my<y||my>=y+height()){close();return false;}
        if(button!=0)return true;
        int row=(int)((my-y-HEADER)/ROW);if(my<y+HEADER||row>=rows())return true;
        if(row==0)Mod.lockOnTarget=target;
        else if(row==1){RpgClient.focusId=target.getId();RpgClient.notify("已设置焦点",true);}
        else if(!(target instanceof Player)&&row==2){if(!reachable()){RpgClient.notify("靠近目标后再交互",false);return true;}WorldMouseInput.requestInteraction(target);}
        else Mod.lockOnTarget=null;
        close();return true;
    }
    public static void render(GuiGraphics g){
        if(com.ultimate_kevin.mirror_moon_engine.rpg.client.Jx3TargetContextMenu.ready()){com.ultimate_kevin.mirror_moon_engine.rpg.client.Jx3TargetContextMenu.render(g);return;}
        if(target==null)return;clamp();var mc=Minecraft.getInstance();
        double mx=mc.mouseHandler.xpos()*g.guiWidth()/mc.getWindow().getScreenWidth(),my=mc.mouseHandler.ypos()*g.guiHeight()/mc.getWindow().getScreenHeight();
        g.pose().pushPose();g.pose().translate(0,0,550);panel(g,x,y,WIDTH,height());
        text(g,UiFonts.get().plainSubstrByWidth(target.getDisplayName().getString(),WIDTH-20),x+10,y+8,GOLD);
        text(g,String.format(Locale.ROOT,"%.1f 格 · 右键操作",mc.player.distanceTo(target)),x+10,y+23,MUTED);
        for(int i=0;i<rows();i++){
            int ry=y+HEADER+i*ROW;boolean enabled=target instanceof Player||i!=2||reachable();
            if(mx>=x+5&&mx<x+WIDTH-5&&my>=ry&&my<ry+ROW)g.fill(x+5,ry,x+WIDTH-5,ry+ROW-1,enabled?0x90456F58:0x502B3439);
            String label=i==0?"选中目标":i==1?"设为焦点":!(target instanceof Player)&&i==2?(enabled?"交互":"交互 · 距离太远"):"清除目标";
            text(g,label,x+12,ry+7,enabled?TEXT:MUTED);
        }
        text(g,"Esc 关闭 · 可继续移动和施法",x+9,y+height()-12,MUTED);g.pose().popPose();
    }
}
