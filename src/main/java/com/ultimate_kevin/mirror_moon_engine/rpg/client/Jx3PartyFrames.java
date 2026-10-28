package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.google.gson.JsonObject;
import com.ultimate_kevin.mirror_moon_engine.mod.Mod;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.HudLayout;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import java.util.*;

/** RaidPanel/RaidPanelItem originals; each populated cell is a server team member, with managed raid slots preserved. */
public final class Jx3PartyFrames {
    private static final Set<String> NEGATIVE=Set.of("DOT","STUN","KNOCKDOWN","SLOW","SILENCE","DISARM","VULNERABILITY","HEALING_REDUCTION");
    private static int page;
    private Jx3PartyFrames() {}
    private static int px(int value){return (int)Math.round(value*.5);}
    public static boolean ready(){return Jx3UiSkin.layout("raid")!=null&&Jx3UiSkin.layout("raid_member")!=null&&Jx3UiSkin.has("raid_member/image_health");}
    private static int pages(){return Math.max(1,(RpgClient.PARTY.stream().mapToInt(m->m.has("slot")?m.get("slot").getAsInt():RpgClient.PARTY.indexOf(m)).max().orElse(-1)+25)/25);}
    private static int indexAtSlot(int slot){for(int i=0;i<RpgClient.PARTY.size();i++){var m=RpgClient.PARTY.get(i);if((m.has("slot")?m.get("slot").getAsInt():i)==slot)return i;}return -1;}
    private static Jx3Layout.Rect option(){var r=Jx3UiSkin.layout("raid").rectangle("Btn_Option",26,26);return new Jx3Layout.Rect(px(r.x()),px(r.y()),px(r.width()),px(r.height()));}
    static Jx3Layout.Rect worldMark(){return Jx3UiSkin.layout("raid").rectangle("Btn_WorldMark",24,24).scaled(.5);}
    private static Jx3Layout source(){return Jx3UiSkin.layout("raid_member");}
    private static Jx3Layout.Rect local(String section,String ancestor){
        var sprite=Jx3UiSkin.sprite("raid_member/"+section.toLowerCase(Locale.ROOT));
        var r=source().within(section,ancestor,sprite==null?0:sprite.width,sprite==null?0:sprite.height);
        return new Jx3Layout.Rect(px(r.x()),px(r.y()),px(r.width()),px(r.height()));
    }
    private static void image(GuiGraphics g,String section,String ancestor){
        var r=local(section,ancestor);g.setColor(1,1,1,source().number(section,"Alpha",255)/255f);
        Jx3UiSkin.draw(g,"raid_member/"+section.toLowerCase(Locale.ROOT),r.x(),r.y(),r.width(),r.height());g.setColor(1,1,1,1);
    }
    private static void text(GuiGraphics g,String section,String ancestor,String value,int color){
        var r=local(section,ancestor);
        Jx3OriginalText.drawBox(g,source(),section,value,r.x(),r.y(),r.width(),r.height(),color);
    }
    private static void progress(GuiGraphics g,String section,double fraction){
        var r=local(section,"Handle_Player");int width=(int)Math.round(r.width()*Math.max(0,Math.min(1,fraction)));
        if(width==0)return;g.flush();var transform=g.pose().last().pose();
        var a=transform.transformPosition(new org.joml.Vector3f(r.x(),r.y(),0));
        var b=transform.transformPosition(new org.joml.Vector3f(r.x()+width,r.y()+r.height(),0));
        g.enableScissor((int)Math.floor(a.x),(int)Math.floor(a.y),(int)Math.ceil(b.x),(int)Math.ceil(b.y));
        image(g,section,"Handle_Player");g.disableScissor();
    }
    private static int cellWidth(){return px(source().number("Handle_Player","Width",110));}
    private static int cellHeight(){return px(source().number("Handle_Player","Height",46));}
    private static int groupTop(){return px(source().number("Handle_Item","Top",20));}
    private static int gridTop(){return px(Jx3UiSkin.layout("raid").rectangle("Wnd_Team",0,0).y());}
    public static int designHeight(){return gridTop()+groupTop()+5*cellHeight();}
    public static Jx3Layout.Rect cell(int index){return new Jx3Layout.Rect(index/5*cellWidth(),gridTop()+groupTop()+index%5*cellHeight(),cellWidth(),cellHeight());}

    public static void render(GuiGraphics g,boolean edit){
        if(!ready()||RpgClient.PARTY.size()<2&&!edit)return;page=Math.max(0,Math.min(page,pages()-1));
        var raid=Jx3UiSkin.layout("raid");var header=raid.rectangle("Image_TabsBg",350,26);
        Jx3UiSkin.draw(g,"raid/image_tabsbg",px(header.x()),px(header.y()),px(header.width()),px(header.height()));
        var option=option();Jx3UiSkin.drawState(g,"raid/btn_option","normal",option.x(),option.y(),option.width(),option.height());
        var mark=worldMark();Jx3UiSkin.drawState(g,"raid/btn_worldmark",Jx3WorldMarkUi.allowed()?"normal":"disabled",mark.x(),mark.y(),mark.width(),mark.height());
        var font=Jx3UiSkin.backpackFont(Minecraft.getInstance().font);
        String heading=Jx3UiSkin.originalText(RpgClient.partyState.has("raid")&&RpgClient.partyState.get("raid").getAsBoolean()?"STR_RAID":"STR_TEAM","团队");
        g.drawString(font,heading+" "+RpgClient.PARTY.size()+(pages()>1?" · "+(page+1)+"/"+pages():""),mark.x()+mark.width()+px(4),px(5),0xFFE6DFBE,false);
        for(int group=0;group<5;group++){
            g.pose().pushPose();g.pose().translate(group*cellWidth(),gridTop(),0);
            image(g,"Image_TMTitleBg","Handle_Items");text(g,"Text_TMTitle","Handle_Items",Integer.toString(page*5+group+1),0xFFE6DFBE);g.pose().popPose();
        }
        for(int i=0;i<25;i++){
            int index=indexAtSlot(page*25+i);if(index<0&&!edit)continue;
            var box=cell(i);g.pose().pushPose();g.pose().translate(box.x(),box.y(),0);
            image(g,"Image_MemberBg","Handle_Player");image(g,"Image_PlayerBg","Handle_Player");
            if(index>=0)member(g,RpgClient.PARTY.get(index));
            g.pose().popPose();
        }
    }
    private static void member(GuiGraphics g,JsonObject member){
        boolean online=member.get("online").getAsBoolean();boolean alive=online&&member.get("alive").getAsBoolean();
        if(online){
            double health=member.get("health").getAsDouble(),maximum=member.get("maxHealth").getAsDouble();
            if(alive)progress(g,"Image_Health",health/Math.max(1,maximum));
            var mana=RpgClient.rules.resources.get("mana");var resources=member.getAsJsonObject("resources");
            if(mana!=null&&resources.has("mana"))progress(g,"Image_Mana",resources.get("mana").getAsDouble()/mana.maximum());
            text(g,alive?"Text_Health":"Text_Death","Handle_Player",alive?Integer.toString((int)Math.ceil(health)):"重伤",0xFFFFFFFF);
            var school=local("Image_School","Handle_Player");String icon=Jx3UiSkin.roleSprite(member.get("role").getAsString(),member.get("roleIcon").getAsString());
            // A configured original role icon is used directly. Unmapped custom professions show their real name.
            if(icon==null||!Jx3UiSkin.draw(g,icon,school.x(),school.y(),school.width(),school.height())){
                var font=Jx3UiSkin.backpackFont(Minecraft.getInstance().font);String role=member.get("role").getAsString();
                if(!role.isEmpty())g.drawString(font,font.plainSubstrByWidth(role,school.width()),school.x(),school.y()+1,0xFFE6DFBE,false);
            }
            var buffs=member.getAsJsonArray("buffs");int n=0;
            if(buffs!=null)for(var value:buffs){var buff=value.getAsJsonObject();String type=buff.get("type").getAsString();
                if(!(buff.has("negative")?buff.get("negative").getAsBoolean():NEGATIVE.contains(type)))continue;
                var r=local("Handle_Debuff","Handle_Player");int size=px(source().number("Box_DeBuff_0","Width",15));
                SkillIcons.statusIcon(g,buff,r.x()+n*size,r.y(),size);if(++n==4)break;
            }
            if(Mod.lockOnTarget!=null&&Mod.lockOnTarget.getUUID().toString().equals(member.get("uuid").getAsString()))image(g,"Image_TargetS","Handle_Player");
            if(!member.get("sameDimension").getAsBoolean())image(g,"Image_BlackCover","Handle_Player");
        }else text(g,"Text_OffLine","Handle_Player","离线",0xFFB4B4B4);
        text(g,"Text_Name","Handle_Player",member.get("name").getAsString(),0xFFFFFFFF);
        if(member.has("leader")&&member.get("leader").getAsBoolean())image(g,"Image_Flag","Handle_Player");
        if(member.has("distributor")&&member.get("distributor").getAsBoolean())image(g,"Image_Boss","Handle_Player");
        if(member.has("marker")&&member.get("marker").getAsBoolean())image(g,"Image_Mark","Handle_Player");
        Jx3TeamMarks.draw(g,member.get("uuid").getAsString(),"raid_member","Handle_Player");
        int confirmation=member.has("readyState")?member.get("readyState").getAsInt():1;
        if(confirmation==0||confirmation==2)image(g,"Image_Cover","Handle_Player");
        if(confirmation==2)image(g,"Image_Ready","Handle_Player");
    }
    private static int at(double x,double y){
        if(HudSettings.get().partyCompact)return Jx3CompactParty.at(x,y);
        for(int i=0;i<25;i++){var r=cell(i);if(x>=r.x()&&x<r.x()+r.width()&&y>=r.y()&&y<r.y()+r.height())return indexAtSlot(page*25+i);}
        return -1;
    }
    public static boolean click(Minecraft mc,double mx,double my){return click(mc,mx,my,0);}
    public static boolean click(Minecraft mc,double mx,double my,int button){
        var layout=HudSettings.get();if(!ready()||!layout.parts.get(HudLayout.Part.PARTY).visible||RpgClient.PARTY.size()<2)return false;
        var r=Jx3Hud.rectangle(layout,HudLayout.Part.PARTY,mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight());
        double x=(mx-r.x())/r.scale(),y=(my-r.y())/r.scale();
        if(!layout.partyCompact&&worldMark().contains(x,y)){if(button==0)Jx3WorldMarkUi.toggle(r.x()+(worldMark().x()+worldMark().width())*r.scale(),r.y()+worldMark().y()*r.scale());return true;}
        if(!layout.partyCompact&&(option().contains(x,y)||worldMark().contains(x,y))){if(button==0||button==1)Jx3PartyUi.options(mx,my);return true;}
        if(!layout.partyCompact&&x>=0&&x<px(350)&&y>=0&&y<gridTop()&&pages()>1){page=(page+1)%pages();return true;}
        int index=at(x,y);if(index<0||index>=RpgClient.PARTY.size())return false;
        var member=RpgClient.PARTY.get(index);
        if(layout.partyCompact&&button==0&&Jx3CompactParty.arrowAt(x,y)){Jx3PartyUi.member(member,mx,my);return true;}
        if(button==1){Jx3PartyUi.member(member,mx,my);return true;}
        if(button!=0)return false;
        if(!member.get("online").getAsBoolean()){RpgClient.notify("该队友已离线",false);return true;}
        if(!member.get("sameDimension").getAsBoolean()){RpgClient.notify("该队友位于其他世界",false);return true;}
        var entity=mc.level.getEntity(member.get("entity").getAsInt());
        if(entity instanceof LivingEntity target&&target.isAlive()&&target.getUUID().toString().equals(member.get("uuid").getAsString()))Mod.lockOnTarget=target;
        else RpgClient.notify("队友尚未进入当前加载范围",false);
        return true;
    }
    public static boolean covers(Minecraft mc,double mx,double my){
        var layout=HudSettings.get();if(!ready()||!layout.parts.get(HudLayout.Part.PARTY).visible||RpgClient.PARTY.size()<2)return false;
        var r=Jx3Hud.rectangle(layout,HudLayout.Part.PARTY,mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight());
        double x=(mx-r.x())/r.scale(),y=(my-r.y())/r.scale();int index=at(x,y);return (!layout.partyCompact&&option().contains(x,y))||index>=0&&index<RpgClient.PARTY.size();
    }
    public static void tooltip(GuiGraphics g,HudLayout layout,double mx,double my){
        if(!ready()||!layout.parts.get(HudLayout.Part.PARTY).visible||RpgClient.PARTY.size()<2)return;
        var rect=g instanceof Jx3GuiGraphics?Jx3Hud.rectangleDesign(layout,HudLayout.Part.PARTY,g.guiWidth(),g.guiHeight()):Jx3Hud.rectangle(layout,HudLayout.Part.PARTY,g.guiWidth(),g.guiHeight());
        int index=at((mx-rect.x())/rect.scale(),(my-rect.y())/rect.scale());if(index<0||index>=RpgClient.PARTY.size())return;
        var member=RpgClient.PARTY.get(index);var lines=new ArrayList<Component>();
        lines.add(Component.literal(member.get("name").getAsString()));lines.add(Component.literal("玩家 ID："+member.get("account").getAsString()));
        if(RpgClient.partyState.has("readyCheck")&&!RpgClient.partyState.getAsJsonObject("readyCheck").entrySet().isEmpty()){
            int confirmation=member.has("readyState")?member.get("readyState").getAsInt():0;
            lines.add(Component.literal(confirmation==1?Jx3UiSkin.originalText("STR_HOTKEY_READY_OK","准备好了"):
                    confirmation==2?Jx3UiSkin.originalText("STR_HOTKEY_READY_NOT_YET","还没有"):"等待就位确认"));
        }
        if(member.get("online").getAsBoolean()){
            lines.add(Component.literal("UUID："+member.get("uuid").getAsString()));lines.add(Component.literal("职业："+member.get("role").getAsString()));
            if(member.has("kungfu"))lines.add(Component.literal("心法："+member.getAsJsonObject("kungfu").get("name").getAsString()));
            lines.add(Component.literal(member.has("distance")?String.format(Locale.ROOT,"距离：%.1f尺",member.get("distance").getAsDouble()):"其他世界"));
            for(var b:member.getAsJsonArray("buffs")){var buff=b.getAsJsonObject();if(buff.has("negative")?buff.get("negative").getAsBoolean():NEGATIVE.contains(buff.get("type").getAsString())){
                double elapsed=Math.max(0,Math.min(20,(System.nanoTime()-RpgClient.partyReceived)/1e9*20));
                lines.add(Component.literal(ServerDisplayNames.effect(buff)+(buff.has("nativeEffect")?" 等级":" ×")+buff.get("stacks").getAsInt()+"  "+String.format(Locale.ROOT,"%.1f秒",Math.max(0,buff.get("remaining").getAsDouble()-elapsed)/20)));
            }}
        }else lines.add(Component.literal("离线"));
        g.renderComponentTooltip(Jx3UiSkin.backpackFont(Minecraft.getInstance().font),lines,(int)mx,(int)my);
    }
}
