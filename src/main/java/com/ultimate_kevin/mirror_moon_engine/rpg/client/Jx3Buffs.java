package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.google.gson.JsonObject;
import com.ultimate_kevin.mirror_moon_engine.mod.Mod;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import java.util.ArrayList;
import java.util.List;

/** Original BuffList/TargetBuff handles and BuffMgr desktop object/text geometry. */
final class Jx3Buffs {
    static final List<HudLayout.Part> PARTS=List.of(HudLayout.Part.BUFFS,HudLayout.Part.DEBUFFS,HudLayout.Part.TARGET_BUFFS,HudLayout.Part.TARGET_DEBUFFS);
    record Paint(HudLayout.Part part,boolean negative,String key,int iconId,double x,double y,double size,int stacks,String time,int font,boolean fromMe,JsonObject status) {}
    private static final List<Paint> paints=new ArrayList<>();
    static void beginFrame(){paints.clear();}
    static List<Paint> paints(){return List.copyOf(paints);}
    static boolean target(HudLayout.Part part){return part==HudLayout.Part.TARGET_BUFFS||part==HudLayout.Part.TARGET_DEBUFFS;}
    static boolean negative(HudLayout.Part part){return part==HudLayout.Part.DEBUFFS||part==HudLayout.Part.TARGET_DEBUFFS;}
    static String layout(HudLayout.Part part){return target(part)?negative(part)?"target_debuffs":"target_buffs":negative(part)?"debuffs":"buffs";}
    static int width(HudLayout layout,HudLayout.Part part){var settings=layout.buffs.get(part);return (int)Math.ceil(Jx3BuffDisplay.width(settings,settings.columns()));}
    static int height(HudLayout layout,HudLayout.Part part){var settings=layout.buffs.get(part);return (int)Math.ceil(Jx3BuffDisplay.height(0,settings,settings.columns(),originY(part)));}
    private static double elapsed(boolean target){return Math.max(0,Math.min(20,(System.nanoTime()-(target?RpgClient.watchedReceived:RpgClient.stateReceived))/1e9*20));}
    private static JsonObject state(HudLayout.Part part){
        JsonObject state=RpgClient.state;
        if(target(part)){
            if(!(Mod.lockOnTarget instanceof LivingEntity e)||!e.isAlive())return null;
            state=RpgClient.WATCHED.get(e.getId());
        }
        return state;
    }
    private static List<JsonObject> statuses(HudLayout layout,HudLayout.Part part,JsonObject state,boolean npcTarget){
        if(state==null)return List.of();
        var values=Jx3BuffDisplay.select(state.getAsJsonArray("buffs"),negative(part),elapsed(target(part)));
        if(part==HudLayout.Part.TARGET_DEBUFFS){var player=Minecraft.getInstance().player;
            values.removeIf(status->Jx3BuffDisplay.simplifiedAway(status,npcTarget,layout.buffs.simplifyTargetDebuffs,player==null?"":player.getUUID().toString()));}
        return values;
    }
    private static boolean npc(net.minecraft.world.entity.Entity entity){return entity!=null&&!(entity instanceof net.minecraft.world.entity.player.Player);}
    private static double originY(HudLayout.Part part){
        var source=Jx3UiSkin.layout(layout(part));if(source==null)return negative(part)?0:19;
        return source.rectangle(target(part)?negative(part)?"Handle_DeBuff":"Handle_Buff":"Handle_Box",0,0).y()*.5;
    }
    /** Fit default neighboring lists without shrinking icons or discarding active statuses. */
    static HudLayout.Rect fitFrame(HudLayout layout,HudLayout.Part part,HudLayout.Rect base,int width,int height){
        var placement=layout.parts.get(part);double right=width;
        if(!target(part)&&placement.originalAnchor){
            var other=negative(part)?HudLayout.Part.TARGET_DEBUFFS:HudLayout.Part.TARGET_BUFFS;
            if(layout.parts.get(other).visible&&layout.parts.get(other).originalAnchor){
                var adjacent=Jx3Hud.rectangleDesign(layout,other,width,height);
                if(adjacent.x()>base.x())right=Math.min(right,adjacent.x()-2);
            }
        }
        var settings=layout.buffs.get(part);
        int columns=Jx3BuffDisplay.columns((right-base.x())/base.scale(),settings);
        int w=(int)Math.ceil(Jx3BuffDisplay.width(settings,columns)*base.scale());
        int h=(int)Math.ceil(Jx3BuffDisplay.height(statuses(layout,part,state(part),npc(Mod.lockOnTarget)).size(),settings,columns,originY(part))*base.scale());
        int y=base.y();
        if(negative(part)&&placement.originalAnchor){
            var positive=target(part)?HudLayout.Part.TARGET_BUFFS:HudLayout.Part.BUFFS;
            if(layout.parts.get(positive).visible&&layout.parts.get(positive).originalAnchor){
                var above=Jx3Hud.rectangleDesign(layout,positive,width,height);y=Math.max(y,above.y()+above.height());
            }
        }
        return new HudLayout.Rect(base.x(),y,w,h,base.scale());
    }
    static void render(GuiGraphics g,HudLayout.Part part,HudLayout layout){
        var frame=Jx3Hud.rectangleDesign(layout,part,g.guiWidth(),g.guiHeight());
        int columns=Jx3BuffDisplay.columns(frame.width()/frame.scale(),layout.buffs.get(part));
        render(g,part,part,layout, state(part),npc(Mod.lockOnTarget),0,0,columns);
    }
    static void focus(GuiGraphics g,JsonObject state,HudLayout layout){
        if(state==null)return;
        var target=Jx3UiSkin.layout("target").anchor();
        var frame=Jx3Hud.rectangleDesign(layout,HudLayout.Part.FOCUS,g.guiWidth(),g.guiHeight());double positiveBottom=0;
        for(var part:List.of(HudLayout.Part.TARGET_BUFFS,HudLayout.Part.TARGET_DEBUFFS)){
            var source=Jx3UiSkin.layout(layout(part));if(source==null||source.anchor()==null)continue;
            double x=(source.anchor().x()-target.x())*.5,y=(source.anchor().y()-target.y())*.5;
            var settings=layout.buffs.get(part);
            int columns=Jx3BuffDisplay.columns((g.guiWidth()-frame.x())/frame.scale()-x,settings);
            if(negative(part))y=Math.max(y,positiveBottom);
            else positiveBottom=y+Jx3BuffDisplay.height(Jx3BuffDisplay.select(state.getAsJsonArray("buffs"),false,elapsed(true)).size(),settings,columns,originY(part));
            var mc=Minecraft.getInstance();
            render(g,HudLayout.Part.FOCUS,part,layout,state,mc.level!=null&&npc(mc.level.getEntity(RpgClient.focusId)),x,y,columns);
        }
    }
    private static void render(GuiGraphics g,HudLayout.Part owner,HudLayout.Part part,HudLayout preferences,JsonObject state,boolean npcTarget,double dx,double dy,int columns){
        String layout=layout(part);boolean target=target(part),negative=negative(part);var settings=preferences.buffs.get(part);
        if(state==null||Jx3UiSkin.layout(layout)==null)return;
        var source=Jx3UiSkin.layout(layout);String handle=target?negative?"Handle_DeBuff":"Handle_Buff":"Handle_Box";
        var origin=source.rectangle(handle,0,0);double elapsed=elapsed(target);int size=settings.size,index=0;
        for(var status:statuses(preferences,part,state,npcTarget)){
            double x=dx+origin.x()*.5+Jx3BuffDisplay.x(index,settings,columns),y=dy+origin.y()*.5+Jx3BuffDisplay.y(index,settings,columns);index++;
            g.pose().pushPose();g.pose().translate(x,y,0);g.pose().scale(.5f,.5f,1);SkillIcons.statusIcon(g,status,0,0,size);g.flush();g.pose().popPose();
            int stacks=status.get("stacks").getAsInt();double boxSize=size*.5;
            boolean mine=target&&status.has("source")&&status.get("source").getAsString().equals(Minecraft.getInstance().player.getUUID().toString());
            if(mine)Jx3OriginalImage.draw(g,"box/buff_from_me",0,255,(float)x,(float)y,(float)boxSize,(float)boxSize,.5f);
            if(stacks>1){String text=Integer.toString(stacks);var font=Jx3UiSkin.font(15);
                g.drawString(font,text,(float)(x+boxSize-font.getSplitter().stringWidth(text)),(float)(y+boxSize-Jx3UiSkin.fontHeight(15)),Jx3UiSkin.textColor(15,"",0xFFFFFFFF),false);}
            var time=Jx3BuffDisplay.time(status.get("remaining").getAsDouble()-elapsed,Jx3BuffDisplay.persistent(status));
            if(settings.showTime&&!time.text().isEmpty()){
                var font=Jx3UiSkin.font(time.font());
                // BuffMgr.GetBox: time slot1 BOTTOM_CENTER offset(0,19), at half source scale.
                g.drawString(font,time.text(),(float)(x+(boxSize-font.getSplitter().stringWidth(time.text()))*.5),
                        (float)(y+boxSize+9.5-Jx3UiSkin.fontHeight(time.font())),Jx3UiSkin.textColor(time.font(),"",0xFFFFFFFF),false);
            }
            paints.add(new Paint(owner,negative,status.get("key").getAsString(),status.has("iconId")?status.get("iconId").getAsInt():0,
                    x,y,boxSize,stacks,time.text(),time.font(),mine,status));
        }
    }
    private static boolean own(Paint p){
        var mc=Minecraft.getInstance();return p.part()==HudLayout.Part.BUFFS
                ||p.part()==HudLayout.Part.TARGET_BUFFS&&Mod.lockOnTarget==mc.player
                ||p.part()==HudLayout.Part.FOCUS&&mc.player!=null&&RpgClient.focusId==mc.player.getId()&&!p.negative();
    }
    private static boolean cancelable(Paint p){return own(p)&&p.status().has("cancelable")&&p.status().get("cancelable").getAsBoolean();}
    static boolean click(Minecraft mc,double mx,double my,int button){
        var layout=HudSettings.get();var view=Jx3UiMetrics.viewport(mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight(),layout.uiScale);
        return clickDesign(layout,view.local(mx),view.local(my),view.width(),view.height(),button);
    }
    static boolean clickDesign(HudLayout layout,double mx,double my,int width,int height,int button){
        for(int i=paints.size()-1;i>=0;i--){var p=paints.get(i);if(!layout.parts.get(p.part()).visible)continue;
            var frame=Jx3Hud.rectangleDesign(layout,p.part(),width,height);double x=(mx-frame.x())/frame.scale(),y=(my-frame.y())/frame.scale();
            if(x<p.x()||x>=p.x()+p.size()||y<p.y()||y>=p.y()+p.size())continue;
            if(button==1&&cancelable(p)&&RpgClient.connected())
                com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork.CHANNEL.sendToServer(new com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork.CancelBuff(p.key()));
            return true;
        }
        return false;
    }
    static boolean tooltip(GuiGraphics g,HudLayout layout,double mx,double my){
        for(int i=paints.size()-1;i>=0;i--){var p=paints.get(i);var frame=Jx3Hud.rectangleDesign(layout,p.part(),g.guiWidth(),g.guiHeight());
            double x=(mx-frame.x())/frame.scale(),y=(my-frame.y())/frame.scale();
            if(x<p.x()||x>=p.x()+p.size()||y<p.y()||y>=p.y()+p.size())continue;
            var lines=new ArrayList<Component>();lines.add(Component.literal(ServerDisplayNames.effect(p.status())));
            if(p.stacks()>1)lines.add(Component.literal("层数："+p.stacks()));
            if(!p.time().isEmpty())lines.add(Component.literal("剩余："+p.time()));
            if(cancelable(p))lines.add(Component.literal("右键取消"));
            g.renderComponentTooltip(Jx3UiSkin.font(18),lines,(int)mx,(int)my);return true;
        }
        return false;
    }
}
