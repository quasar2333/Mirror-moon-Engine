package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.google.gson.JsonObject;
import com.ultimate_kevin.mirror_moon_engine.mod.Mod;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.HudLayout;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3PartyRoster;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import java.util.*;

/** Original Teammate.ini frames and Teammate.lua own-group roster. */
final class Jx3CompactParty {
    private static final Set<String> NEGATIVE=Set.of("DOT","STUN","KNOCKDOWN","SLOW","SILENCE","DISARM","VULNERABILITY","HEALING_REDUCTION");
    private Jx3CompactParty() {}
    static boolean ready(){return Jx3UiSkin.layout("party")!=null&&Jx3UiSkin.has("party/image_back");}
    private static Jx3Layout source(){return Jx3UiSkin.layout("party");}
    static List<Integer> indices(){var p=Minecraft.getInstance().player;return p==null?List.of():Jx3PartyRoster.compactIndices(RpgClient.PARTY,p.getUUID().toString());}
    static int designWidth(){return (int)Math.ceil(Math.max(source().number("Handle_Teammate","Width",498),source().number("Handle_Buff","Left",220)+source().number("Handle_Buff","Width",288))*.5);}
    static int designHeight(){return (int)Math.ceil(Math.max(source().height()*.5,top()+4*step()));}
    private static double top(){return source().number("Handle_Total","Top",30)*.5;}
    private static double step(){return source().number("Handle_Teammate","Height",69)*.5;}
    static Jx3ControlLayout.Box cell(int row){return new Jx3ControlLayout.Box(0,top()+row*step(),designWidth(),step());}
    private static Jx3ControlLayout.Box local(String section,String ancestor){
        var sprite=Jx3UiSkin.sprite("party/"+section.toLowerCase(Locale.ROOT));
        var r=source().within(section,ancestor,sprite==null?0:sprite.width,sprite==null?0:sprite.height);
        boolean auto=source().number(section,"AutoSize",0)!=0&&sprite!=null;
        return new Jx3ControlLayout.Box(r.x(),r.y(),auto?sprite.width:r.width(),auto?sprite.height:r.height()).half();
    }
    private static void image(GuiGraphics g,String section){image(g,section,"Handle_Teammate");}
    private static void image(GuiGraphics g,String section,String ancestor){
        var r=local(section,ancestor);
        Jx3OriginalImage.draw(g,"party/"+section.toLowerCase(Locale.ROOT),source().number(section,"ImageType",0),source().number(section,"Alpha",255),
                (float)r.x(),(float)r.y(),(float)r.width(),(float)r.height(),.5f);
    }
    private static void text(GuiGraphics g,String section,String value,int color){
        var r=local(section,"Handle_Teammate");
        Jx3OriginalText.drawColoredLineBox(g,source(),section,value,(float)r.x(),(float)r.y(),(float)r.width(),(float)r.height(),color);
    }
    private static void progress(GuiGraphics g,String section,double fraction){
        var r=local(section,"Handle_Teammate");double width=r.width()*Math.max(0,Math.min(1,fraction));if(width<=0)return;
        g.flush();var transform=g.pose().last().pose();
        var a=transform.transformPosition(new org.joml.Vector3f((float)r.x(),(float)r.y(),0));
        var b=transform.transformPosition(new org.joml.Vector3f((float)(r.x()+width),(float)(r.y()+r.height()),0));
        g.enableScissor((int)Math.floor(a.x),(int)Math.floor(a.y),(int)Math.ceil(b.x),(int)Math.ceil(b.y));image(g,section);g.disableScissor();
    }
    static int at(double x,double y){var indices=indices();for(int i=0;i<indices.size();i++)if(cell(i).contains(x,y))return indices.get(i);return -1;}
    static boolean arrowAt(double x,double y){var indices=indices();for(int i=0;i<indices.size();i++)if(local("Image_RightButton_N","Handle_Teammate").offset(0,cell(i).y()).contains(x,y))return true;return false;}
    static void render(GuiGraphics g,boolean edit,boolean kungfu){
        if(!ready()||RpgClient.PARTY.size()<2&&!edit)return;
        // UpdateGVoiceState hides this toolbar when GVoice is unavailable. Its "召" button
        // invokes the party-summon service, not the nearby-player invitation menu.
        var pointer=pointer();
        var indices=indices();
        for(int row=0;row<(edit?4:indices.size());row++){
            var r=cell(row);g.pose().pushPose();g.pose().translate(r.x(),r.y(),0);
            if(row<indices.size())member(g,RpgClient.PARTY.get(indices.get(row)),kungfu,pointer[0],pointer[1]-r.y());
            else image(g,"Image_Back");
            g.pose().popPose();
        }
    }
    private static double[] pointer(){var mc=Minecraft.getInstance();var w=mc.getWindow();var r=Jx3Hud.rectangle(HudSettings.get(),HudLayout.Part.PARTY,w.getGuiScaledWidth(),w.getGuiScaledHeight());return new double[]{(mc.mouseHandler.xpos()*w.getGuiScaledWidth()/w.getScreenWidth()-r.x())/r.scale(),(mc.mouseHandler.ypos()*w.getGuiScaledHeight()/w.getScreenHeight()-r.y())/r.scale()};}
    private static void member(GuiGraphics g,JsonObject member,boolean kungfu,double mx,double my){
        boolean online=Jx3PartyRoster.flag(member,"online"),alive=Jx3PartyRoster.flag(member,"alive");
        boolean selected=Mod.lockOnTarget!=null&&Mod.lockOnTarget.getUUID().toString().equals(Jx3PartyRoster.string(member,"uuid"));
        image(g,online?(selected?"Image_FBack":"Image_Back"):(selected?"Image_OffLineF":"Image_OffLine"));
        // Miniature avatars are not available; bind the school-avatar slot to the actual profession.
        // The INI's unbound frame is a specific school, not a generic avatar for every teammate.
        var avatar=local("Image_School_Icon","Handle_Teammate");
        String school=Jx3UiSkin.roleSprite(Jx3PartyRoster.string(member,"role"),Jx3PartyRoster.string(member,"roleIcon"));
        Jx3OriginalImage.draw(g,school==null?"role/force_0":school,0,255,(float)avatar.x(),(float)avatar.y(),(float)avatar.width(),(float)avatar.height(),.5f);
        if(online){
            double health=member.get("health").getAsDouble(),maximum=member.get("maxHealth").getAsDouble();
            if(alive)progress(g,"Image_Health",health/Math.max(1,maximum));
            text(g,"Text_Health",alive?(int)Math.ceil(health)+" / "+(int)Math.ceil(maximum):"重伤",0xFFFFFFFF);
            var mana=RpgClient.rules.resources.get("mana");var resources=member.getAsJsonObject("resources");
            if(mana!=null&&resources!=null&&resources.has("mana")){double value=resources.get("mana").getAsDouble();progress(g,"Image_Mana",value/mana.maximum());text(g,"Text_Mana",(int)Math.ceil(value)+" / "+(int)Math.ceil(mana.maximum()),0xFFFFFFFF);}
            text(g,"Text_Level",Integer.toString(member.get("level").getAsInt()),0xFFEEE1B0);
            var icon=local("Image_School","Handle_Teammate");
            if(kungfu&&member.has("kungfu"))heart(g,member.getAsJsonObject("kungfu"),icon);
            else if(!kungfu){String role=Jx3UiSkin.roleSprite(Jx3PartyRoster.string(member,"role"),Jx3PartyRoster.string(member,"roleIcon"));if(role!=null)Jx3OriginalImage.draw(g,role,0,255,(float)icon.x(),(float)icon.y(),(float)icon.width(),(float)icon.height(),.5f);}
            statuses(g,member,false);statuses(g,member,true);
        }else text(g,"Text_Health","离线",0xFFB4B4B4);
        text(g,"Text_Name",member.get("name").getAsString(),online?0xFFFFFFFF:0xFFB4B4B4);
        if(Jx3PartyRoster.flag(member,"leader"))image(g,"Image_Flag");
        if(Jx3PartyRoster.flag(member,"distributor"))image(g,"Image_Boss");
        if(Jx3PartyRoster.flag(member,"marker"))image(g,"Image_Mark");
        Jx3TeamMarks.draw(g,member.get("uuid").getAsString(),"party","Handle_Teammate");
        var arrow=local("Image_RightButton_N","Handle_Teammate");
        Jx3OriginalImage.draw(g,"party/image_rightbutton_"+(arrow.contains(mx,my)?"o":"n"),0,255,(float)arrow.x(),(float)arrow.y(),(float)arrow.width(),(float)arrow.height(),.5f);
    }
    private static void heart(GuiGraphics g,JsonObject heart,Jx3ControlLayout.Box r){
        String sprite="skill/"+heart.get("id").getAsString();
        if(!Jx3UiSkin.has(sprite)){sprite="icon/"+heart.get("iconId").getAsInt();if(!Jx3UiSkin.has(sprite))sprite="guide_icon/"+heart.get("iconId").getAsInt();}
        if(Jx3UiSkin.has(sprite)){Jx3OriginalImage.draw(g,sprite,0,255,(float)r.x(),(float)r.y(),(float)r.width(),(float)r.height(),.5f);return;}
        var skill=new com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillDefinition();skill.id=heart.get("id").getAsString();skill.name=heart.get("name").getAsString();skill.icon=heart.get("icon").getAsString();
        g.pose().pushPose();g.pose().translate(r.x(),r.y(),0);SkillIcons.draw(g,skill,0,0,(int)r.width());g.pose().popPose();
    }
    private static void statuses(GuiGraphics g,JsonObject member,boolean negative){
        var buffs=member.getAsJsonArray("buffs");if(buffs==null)return;
        var r=local(negative?"Handle_Debuff":"Handle_Buff","Handle_Teammate");int count=0;
        // UpdateBuffParam overrides the INI box's 18px with an original 23px runtime box.
        for(var value:buffs){var buff=value.getAsJsonObject();boolean isNegative=buff.has("negative")?buff.get("negative").getAsBoolean():NEGATIVE.contains(buff.get("type").getAsString());if(isNegative!=negative)continue;
            if((count+1)*11.5>r.width())break;
            g.pose().pushPose();g.pose().translate(r.x()+count*11.5,r.y(),0);g.pose().scale(.5f,.5f,1);SkillIcons.statusIcon(g,buff,0,0,23);g.pose().popPose();count++;
        }
    }
}
