package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.google.gson.*;
import com.ultimate_kevin.mirror_moon_engine.mod.Mod;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.entity.LivingEntity;
import java.util.*;
import static com.ultimate_kevin.mirror_moon_engine.rpg.model.HudLayout.Part.*;

/** Original unit/cast artwork and action-bar widgets, backed by the existing server skill runtime. */
public final class Jx3Hud {
    private Jx3Hud() {}
    private static int px(int value) { return (int)Math.round(value*.5); }
    private static double elapsed() { return Math.max(0,Math.min(20,(System.nanoTime()-RpgClient.stateReceived)/1e9*20)); }

    public static boolean replaces(net.minecraft.resources.ResourceLocation overlay) {
        if(Jx3ChatPane.ready()&&net.minecraftforge.client.gui.overlay.VanillaGuiOverlay.CHAT_PANEL.id().equals(overlay))return true;
        for(var item:List.of(net.minecraftforge.client.gui.overlay.VanillaGuiOverlay.HOTBAR,
                net.minecraftforge.client.gui.overlay.VanillaGuiOverlay.PLAYER_HEALTH,
                net.minecraftforge.client.gui.overlay.VanillaGuiOverlay.ARMOR_LEVEL,
                net.minecraftforge.client.gui.overlay.VanillaGuiOverlay.FOOD_LEVEL,
                net.minecraftforge.client.gui.overlay.VanillaGuiOverlay.AIR_LEVEL,
                net.minecraftforge.client.gui.overlay.VanillaGuiOverlay.EXPERIENCE_BAR,
                net.minecraftforge.client.gui.overlay.VanillaGuiOverlay.MOUNT_HEALTH,
                net.minecraftforge.client.gui.overlay.VanillaGuiOverlay.JUMP_BAR,
                net.minecraftforge.client.gui.overlay.VanillaGuiOverlay.CROSSHAIR,
                net.minecraftforge.client.gui.overlay.VanillaGuiOverlay.ITEM_NAME))
            if(item.id().equals(overlay))return true;
        return false;
    }

    public static HudLayout.Rect rectangle(HudLayout layout,HudLayout.Part part,int screenWidth,int screenHeight) {
        String name=switch(part){case PLAYER->"player";case TARGET,FOCUS->"target";case CAST->"cast";case PARTY->"raid";case CHAT->"chat";default->"";};
        var original=Jx3UiSkin.layout(name);
        int w,h;
        if(part==CHAT&&Jx3ChatPane.ready()){w=Jx3ChatPane.designWidth();h=Jx3ChatPane.designHeight();}
        else if(original!=null){w=px(original.width());h=px(original.height());}
        else if(part==PRIMARY||part==SECONDARY){w=192;h=25;}
        else return layout.rect(part,screenWidth,screenHeight);
        if(part==PARTY&&Jx3PartyFrames.ready())h=Math.max(h,Jx3PartyFrames.designHeight());
        var p=layout.parts.get(part);
        int reserved=part==CHAT&&Jx3ChatPane.ready()?Jx3ChatPane.reserveDesignHeight():0;
        float scale=(float)Math.min(p.scale,Math.min(screenWidth/(double)Math.max(1,w),screenHeight/(double)Math.max(1,h+reserved)));
        int rw=(int)Math.ceil(w*scale),rh=(int)Math.ceil(h*scale);
        Jx3Anchor anchor=null;
        if(p.originalAnchor) {
            var defaults=Jx3UiSkin.runtimeDefault(name);
            anchor=defaults==null?(original==null?null:original.anchor()):defaults.anchor();
        }
        if(anchor!=null) {
            var at=anchor.position(screenWidth,screenHeight,rw,rh,(int)Math.ceil(reserved*scale),scale*.5);
            return new HudLayout.Rect(at.x(),at.y(),rw,rh,scale);
        }
        return new HudLayout.Rect((int)Math.round(Math.max(0,screenWidth-rw)*p.x),
                (int)Math.round(Math.max(0,screenHeight-rh-(int)Math.ceil(reserved*scale))*p.y),rw,rh,scale);
    }

    private static void originalDefaults(HudLayout layout,int width,int height) {
        if(layout.jx3LayoutVersion>=4)return;
        int previousVersion=layout.jx3LayoutVersion;
        // Player.lua DefaultAnchor TOPLEFT (5,13); Target12.ini TOPLEFT (480,13).
        if(layout.jx3LayoutVersion<1){
            position(layout,PLAYER,px(5),px(13),width,height);
            position(layout,TARGET,px(480),px(13),width,height);
            layout.parts.get(PLAYER).originalAnchor=Jx3UiSkin.layout("player").anchor()!=null;
            layout.parts.get(TARGET).originalAnchor=Jx3UiSkin.layout("target").anchor()!=null;
            layout.parts.get(PRIMARY).x=.5;layout.parts.get(PRIMARY).y=.98;
            layout.parts.get(SECONDARY).x=.5;layout.parts.get(SECONDARY).y=.85;
            layout.parts.get(CAST).x=.5;layout.parts.get(CAST).y=.72;
            layout.jx3LayoutVersion=1;
        }
        // RaidPanel.lua defaults: TOPLEFT (20,240); its handles determine the dynamic height.
        if(layout.jx3LayoutVersion<2&&Jx3PartyFrames.ready()){position(layout,PARTY,px(20),px(240),width,height);layout.jx3LayoutVersion=2;}
        if(layout.jx3LayoutVersion<3&&Jx3ChatPane.ready()) {
            position(layout,CHAT,px(20),px(520),width,height);
            layout.parts.get(CHAT).originalAnchor=Jx3UiSkin.runtimeDefault("chat")!=null;
            layout.jx3LayoutVersion=3;
        }
        // Existing saved user positions remain authoritative during this schema upgrade.
        if(layout.jx3LayoutVersion>=3)layout.jx3LayoutVersion=4;
        if(previousVersion!=layout.jx3LayoutVersion)HudSettings.save();
    }

    private static void position(HudLayout layout,HudLayout.Part part,int x,int y,int width,int height) {
        var rect=rectangle(layout,part,width,height);var p=layout.parts.get(part);
        p.x=Math.max(0,Math.min(1,x/(double)Math.max(1,width-rect.width())));
        int reserved=part==CHAT&&Jx3ChatPane.ready()?(int)Math.ceil(Jx3ChatPane.reserveDesignHeight()*rect.scale()):0;
        p.y=Math.max(0,Math.min(1,y/(double)Math.max(1,height-rect.height()-reserved)));
    }

    public static void render(GuiGraphics g,float partial,HudLayout layout,boolean edit) {
        var mc=Minecraft.getInstance();if(mc.player==null||mc.level==null)return;
        originalDefaults(layout,g.guiWidth(),g.guiHeight());
        // ChatPanel_Normal is parented to Lowest2; RaidPanel belongs to Normal.
        for(var part:List.of(CHAT,PLAYER,TARGET,FOCUS,PRIMARY,SECONDARY,CAST,BUFFS,PARTY)) {
            if(!layout.parts.get(part).visible&&!edit||part==SECONDARY&&!layout.showSecondBar&&!edit)continue;
            if(part==CHAT&&(!Jx3ChatPane.ready()||mc.screen instanceof Jx3ChatScreen))continue;
            var rect=rectangle(layout,part,g.guiWidth(),g.guiHeight());
            g.pose().pushPose();g.pose().translate(rect.x(),rect.y(),0);g.pose().scale(rect.scale(),rect.scale(),1);
            switch(part) {
                case PLAYER->unit(g,mc.player,RpgClient.state,"player",false);
                case TARGET->{if(Mod.lockOnTarget instanceof LivingEntity e&&e.isAlive())unit(g,e,RpgClient.WATCHED.get(e.getId()),"target",true);}
                case FOCUS->{if(mc.level.getEntity(RpgClient.focusId) instanceof LivingEntity e&&e.isAlive())unit(g,e,RpgClient.WATCHED.get(e.getId()),"target",true);}
                case PRIMARY->actionBar(g,0,layout);
                case SECONDARY->actionBar(g,8,layout);
                case CAST->cast(g,RpgClient.state.getAsJsonObject("cast"));
                case BUFFS->statuses(g,RpgClient.state.getAsJsonArray("buffs"),0,0,8);
                case PARTY->Jx3PartyFrames.render(g,edit);
                case CHAT->Jx3ChatPane.render(g,edit);
                default->{}
            }
            g.pose().popPose();
        }
        if(mc.screen==null&&Mod.isCameraActive(mc)) {
            double x=mc.mouseHandler.xpos()*g.guiWidth()/mc.getWindow().getScreenWidth();
            double y=mc.mouseHandler.ypos()*g.guiHeight()/mc.getWindow().getScreenHeight();
            int slot=slotAt(layout,x,y,g.guiWidth(),g.guiHeight());
            if(slot>=0&&RpgClient.slot(slot)!=null)tooltip(g,RpgClient.slot(slot),(int)x,(int)y);
            else Jx3PartyFrames.tooltip(g,layout,x,y);
        }
    }

    private static Jx3Layout.Rect box(String layout,String section) {
        var source=Jx3UiSkin.layout(layout);var sprite=Jx3UiSkin.sprite(layout+"/"+section.toLowerCase(Locale.ROOT));
        var r=source.rectangle(section,sprite==null?0:sprite.width,sprite==null?0:sprite.height);
        return new Jx3Layout.Rect(px(r.x()),px(r.y()),px(r.width()),px(r.height()));
    }

    private static void image(GuiGraphics g,String layout,String section) {
        var r=box(layout,section);Jx3UiSkin.draw(g,layout+"/"+section.toLowerCase(Locale.ROOT),r.x(),r.y(),r.width(),r.height());
    }

    private static void progress(GuiGraphics g,String layout,String section,double fraction) {
        var r=box(layout,section);int filled=(int)Math.round(r.width()*Math.max(0,Math.min(1,fraction)));
        if(filled<=0)return;
        // Clip the full-width original strip; never compress its pixels to change the value.
        g.pose().pushPose();g.flush();
        var transform=g.pose().last().pose();
        var first=transform.transformPosition(new org.joml.Vector3f(r.x(),r.y(),0));
        var last=transform.transformPosition(new org.joml.Vector3f(r.x()+filled,r.y()+r.height(),0));
        g.enableScissor((int)Math.floor(first.x),(int)Math.floor(first.y),(int)Math.ceil(last.x),(int)Math.ceil(last.y));
        image(g,layout,section);g.disableScissor();g.pose().popPose();
    }

    private static void text(GuiGraphics g,String text,int x,int y,int color) {
        g.drawString(Jx3UiSkin.backpackFont(Minecraft.getInstance().font),text,x,y,color,false);
    }

    private static void unit(GuiGraphics g,LivingEntity entity,JsonObject state,String layout,boolean target) {
        String[] frames=target?new String[]{"Image_TarRedManaBg1","Image_TarRedManaBg2","Image_TarRedManaBg3"}
                :new String[]{"Image_Back1","Image_Back2","Image_Back3"};
        for(String frame:frames)image(g,layout,frame);
        var hp=box(layout,"Image_Health");
        progress(g,layout,"Image_Health",entity.getHealth()/Math.max(1,entity.getMaxHealth()));
        var mana=RpgClient.rules.resources.get("mana");var resources=state==null?null:state.getAsJsonObject("resources");
        if(mana!=null)progress(g,layout,"Image_Mana",resources!=null&&resources.has("mana")?resources.get("mana").getAsDouble()/mana.maximum():0);
        var name=box(layout,"Handle_Name");var font=Jx3UiSkin.backpackFont(Minecraft.getInstance().font);
        text(g,font.plainSubstrByWidth(entity.getDisplayName().getString(),Math.max(20,name.width())),name.x(),name.y(),0xFFF2E7CE);
        g.drawCenteredString(font,(int)Math.ceil(entity.getHealth())+" / "+(int)Math.ceil(entity.getMaxHealth()),hp.x()+hp.width()/2,hp.y()-1,0xFFFFFFFF);
        // The model is the actual entity inside the original portrait frame.
        g.flush();InventoryScreen.renderEntityInInventoryFollowsAngle(g,target?23:30,41,18,.15f,.03f,entity);
        if(target)text(g,String.format(Locale.ROOT,"%.1f尺",Minecraft.getInstance().player.distanceTo(entity)),149,35,0xFFE5E1D2);
        else {
            int level=state!=null&&state.has("stats")?state.getAsJsonObject("stats").get("level").getAsInt():1;
            text(g,Integer.toString(level),52,35,0xFFEEE1B0);
        }
        if(target&&state!=null)statuses(g,state.getAsJsonArray("buffs"),0,48,10);
    }

    private static void actionBar(GuiGraphics g,int offset,HudLayout layout) {
        var slots=RpgClient.state.getAsJsonArray("slots");
        for(int i=0;i<8;i++) {
            int index=offset+i,x=i*24;var skill=RpgClient.slot(index);
            Jx3UiSkin.draw(g,"actionbar/slot_background",x,0,24,24);
            if(skill!=null)SkillIcons.draw(g,skill,x+1,1,22);
            Jx3UiSkin.draw(g,"actionbar/slot_border",x,0,24,24);
            if(skill!=null&&slots!=null&&index<slots.size()) {
                var status=slots.get(index).getAsJsonObject();double cooldown=Math.max(0,status.get("cooldown").getAsDouble()-elapsed());
                double gcd=Math.max(0,status.get("gcd").getAsDouble()-elapsed());int charges=status.get("charges").getAsInt();
                if(charges==0&&cooldown>0){RpgHud.radial(g,x+1,1,22,cooldown/Math.max(1,skill.cooldownTicks),0xBB000000);text(g,String.format(Locale.ROOT,cooldown>40?"%.0f":"%.1f",cooldown/20),x+5,8,0xFFFFFFFF);}
                else if(gcd>0)RpgHud.radial(g,x+1,1,22,gcd/Math.max(1,status.has("gcdTotal")?status.get("gcdTotal").getAsDouble():30),0x80000000);
                if(skill.charges>1)text(g,Integer.toString(charges),x+16,13,0xFFF7E6A5);
                if(!RpgHud.hasCastResources(skill)||!RpgHud.castReady(skill))g.fill(x+1,1,x+23,23,0x88000000);
            }
            String key=layout.numberKeys&&offset==0?Integer.toString(i+1):RpgHud.binding(index);
            text(g,Jx3UiSkin.backpackFont(Minecraft.getInstance().font).plainSubstrByWidth(key,22),x+1,17,0xFFFFFFFF);
        }
    }

    private static void cast(GuiGraphics g,JsonObject cast) {
        if(cast==null||!cast.has("total")||Jx3UiSkin.layout("cast")==null)return;
        image(g,"cast","Image_ProgressBarBg");
        double total=cast.get("total").getAsDouble(),remaining=Math.max(0,total-cast.get("elapsed").getAsDouble()-elapsed());
        progress(g,"cast","Image_ProgressBar",cast.get("channel").getAsBoolean()?remaining/Math.max(1,total):1-remaining/Math.max(1,total));
        text(g,ServerDisplayNames.cast(cast),43,1,0xFFEEDDA7);text(g,String.format(Locale.ROOT,"%.1f",remaining/20),166,1,0xFFFFFFFF);
    }

    private static void statuses(GuiGraphics g,JsonArray buffs,int x,int y,int columns) {
        if(buffs==null)return;int index=0;
        for(var element:buffs) {
            if(index==columns*2)break;var buff=element.getAsJsonObject();int bx=x+index%columns*20,by=y+index/columns*25;index++;
            SkillIcons.statusIcon(g,buff,bx,by,18);
            if(buff.get("stacks").getAsInt()>1)text(g,buff.get("stacks").getAsString(),bx+11,by+10,0xFFF6EAA9);
            boolean persistent=buff.has("persistent")&&buff.get("persistent").getAsBoolean();
            text(g,persistent?"常驻":Integer.toString((int)Math.ceil(Math.max(0,buff.get("remaining").getAsDouble()-elapsed())/20)),bx,by+18,0xFFFFFFFF);
        }
    }

    public static int slotAt(HudLayout layout,double mouseX,double mouseY,int width,int height) {
        for(var part:List.of(PRIMARY,SECONDARY)) {
            if(!layout.parts.get(part).visible||part==SECONDARY&&!layout.showSecondBar)continue;
            var r=rectangle(layout,part,width,height);double x=(mouseX-r.x())/r.scale(),y=(mouseY-r.y())/r.scale();
            if(x>=0&&x<192&&y>=0&&y<24)return (int)(x/24)+(part==SECONDARY?8:0);
        }
        return -1;
    }

    public static boolean clickUnits(Minecraft mc,double mouseX,double mouseY) {
        var layout=HudSettings.get();
        var rect=rectangle(layout,FOCUS,mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight());
        if(layout.parts.get(FOCUS).visible&&rect.contains(mouseX,mouseY)&&mc.level.getEntity(RpgClient.focusId) instanceof LivingEntity entity&&entity.isAlive()) {
            Mod.lockOnTarget=entity;return true;
        }
        return false;
    }

    public static void tooltip(GuiGraphics g,SkillDefinition skill,int mouseX,int mouseY) {
        var font=Jx3UiSkin.backpackFont(Minecraft.getInstance().font);int width=Math.min(220,g.guiWidth()-12);
        var lines=font.split(net.minecraft.network.chat.Component.literal(skill.description),width-14);int count=Math.min(lines.size(),Math.max(1,(g.guiHeight()-70)/10));
        int height=44+count*10,x=Math.max(4,Math.min(g.guiWidth()-width-4,mouseX-width/2)),y=Math.max(4,mouseY-height-8);
        g.pose().pushPose();g.pose().translate(0,0,500);Jx3UiSkin.draw(g,"tooltip/image_bg",x,y,width,height);
        text(g,skill.name,x+7,y+6,0xFFE9D289);text(g,"距离 "+skill.range+"尺  调息 "+skill.cooldownTicks/20.0+"秒",x+7,y+21,0xFFDDE1DC);
        for(int i=0;i<count;i++)g.drawString(font,lines.get(i),x+7,y+35+i*10,0xFFDDE1DC,false);
        g.pose().popPose();
    }
}
