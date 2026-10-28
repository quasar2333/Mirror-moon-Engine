package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.HudLayout;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import java.util.*;

/** ChatPanel_Normal original controls and layout; text comes from Minecraft's canonical messages. */
public final class Jx3ChatPane {
    private record Line(FormattedCharSequence text,String channel) {}
    private record Hit(float x,float y,float width,float height,float scale,FormattedCharSequence text) {}
    private static final List<Hit> hits=new ArrayList<>();
    private static int scroll,totalLines,matchedMessages,visibleLines=1;
    private static String query="";
    private static boolean dragging;
    private static double dragOffset;
    private static boolean searching;
    private static Jx3Layout cachedSource,cachedNormal,cachedSearch,cachedInputSource,cachedInput;
    private static com.ultimate_kevin.mirror_moon_engine.rpg.model.UiSkinDefinition.RuntimeDefault cachedDefault;
    private Jx3ChatPane() {}
    public static boolean ready(){return Jx3UiSkin.layout("chat")!=null&&Jx3UiSkin.layout("chat_input")!=null
            &&Jx3UiSkin.has("chat/image_titlebg")&&Jx3UiSkin.has("chat_input/image_bgc");}
    private static int px(int value){return (int)Math.round(value*.5);}
    private static int lineHeight(){return Math.max(1,(int)Math.ceil(Jx3UiSkin.fontHeight(HudSettings.get().chatFontScheme)));}
    public static void setSearchVisible(boolean value){searching=value;}
    private static String sourceKey(String name){return name.equals("chat")&&RpgChat.selected().equals("最近")&&Jx3UiSkin.layout("chat_recent")!=null?"chat_recent":name;}
    private static Jx3Layout source(String name) {
        var original=Jx3UiSkin.layout(sourceKey(name));var defaults=Jx3UiSkin.runtimeDefault("chat");
        if(defaults==null||!name.equals("chat")&&!name.equals("chat_input"))return original;
        var chat=Jx3UiSkin.layout(sourceKey("chat"));
        if(chat!=cachedSource||defaults!=cachedDefault) {
            cachedSource=chat;cachedDefault=defaults;
            cachedNormal=Jx3ChatGeometry.resize(chat,defaults.width,defaults.height,false);
            cachedSearch=Jx3ChatGeometry.resize(chat,defaults.width,defaults.height,true);
            cachedInput=null;
        }
        if(name.equals("chat"))return searching?cachedSearch:cachedNormal;
        if(original!=cachedInputSource||cachedInput==null) {
            cachedInputSource=original;cachedInput=Jx3ChatGeometry.input(original,cachedNormal.width());
        }
        return cachedInput;
    }
    public static int designWidth(){return px(source("chat").width());}
    public static int designHeight(){return px(source("chat").height());}
    public static Jx3Layout.Rect box(String layout,String section){
        var skin=source(layout);var sprite=Jx3UiSkin.sprite(sourceKey(layout)+"/"+section.toLowerCase(Locale.ROOT));
        var r=skin.rectangle(section,sprite==null?0:sprite.width,sprite==null?0:sprite.height);
        return new Jx3Layout.Rect(px(r.x()),px(r.y()),px(r.width()),px(r.height()));
    }
    public static HudLayout.Rect inputRectangle(HudLayout layout,int width,int height){
        return inputRectangle(layout,width,height,false);
    }
    public static HudLayout.Rect inputRectangleDesign(HudLayout layout,int width,int height){
        return inputRectangle(layout,width,height,true);
    }
    private static HudLayout.Rect inputRectangle(HudLayout layout,int width,int height,boolean design){
        var chat=design?Jx3Hud.rectangleDesign(layout,HudLayout.Part.CHAT,width,height):Jx3Hud.rectangle(layout,HudLayout.Part.CHAT,width,height);var source=source("chat_input");
        int baseWidth=px(source.width()),baseHeight=inputDesignHeight();
        float scale=Math.min(chat.scale(),width/(float)Math.max(1,baseWidth));
        int w=(int)Math.ceil(baseWidth*scale),h=(int)Math.ceil(baseHeight*scale);
        int dx=Jx3UiSkin.runtimeDefault("chat")!=null?px(4):px(source.number("EditBox","Left",13)-Jx3UiSkin.layout("chat").number("ChatPanel_Normal","Left",20));
        int gap=inputGap();
        return new HudLayout.Rect(Math.max(0,Math.min(width-w,chat.x()+Math.round(dx*scale))),
                Math.max(0,Math.min(height-h,chat.y()+chat.height()+Math.round(gap*scale))),w,h,scale);
    }
    private static int inputGap(){return Jx3UiSkin.runtimeDefault("chat")!=null?px(1):px(Jx3UiSkin.layout("chat_input").number("EditBox","Top",839)-Jx3UiSkin.layout("chat").number("ChatPanel_Normal","Top",520)-Jx3UiSkin.layout("chat").height());}
    private static int inputDesignHeight(){
        int height=px(Jx3UiSkin.layout("chat_input").height());
        for(String name:List.of("Edit_Input","Btn_Channel","Btn_Enter")){var r=box("chat_input",name);height=Math.max(height,r.y()+r.height());}
        return height;
    }
    public static int reserveDesignHeight(){return inputDesignHeight()+inputGap();}
    public static void image(GuiGraphics g,String layout,String section,String state){
        var r=box(layout,section);g.setColor(1,1,1,source(layout).number(section,"Alpha",255)/255f);
        Jx3UiSkin.drawState(g,sourceKey(layout)+"/"+section.toLowerCase(Locale.ROOT),state,r.x(),r.y(),r.width(),r.height());g.setColor(1,1,1,1);
    }
    public static Jx3Layout.Rect tabBox(int index){
        var title=box("chat","CheckBox_Title");
        // Source-sized tabs shrink together when their total would cover the search control.
        int width=Math.max(1,Math.min(title.width(),(box("chat","CheckBox_Search").x()-title.x()-1)/RpgChat.channels().size()));
        return new Jx3Layout.Rect(title.x()+index*width,title.y(),width,title.height());
    }
    private static boolean inside(Jx3Layout.Rect r,double x,double y){return x>=r.x()&&x<r.x()+r.width()&&y>=r.y()&&y<r.y()+r.height();}
    public static void resetScroll(){scroll=0;hits.clear();dragging=false;}
    public static void clear(){query="";resetScroll();}
    public static void page(boolean older){refreshRows();scroll=Math.max(0,Math.min(Math.max(0,totalLines-visibleLines),scroll+(older?visibleLines:-visibleLines)));}
    public static void setQuery(String value){query=value==null?"":value;resetScroll();}
    public static String query(){return query;}
    public static int scrollPosition(){return scroll;}
    public static int matchedMessageCount(){return matchedMessages;}
    private static double[] local(double mx,double my){var mc=Minecraft.getInstance();var r=Jx3Hud.rectangle(HudSettings.get(),HudLayout.Part.CHAT,mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight());return new double[]{(mx-r.x())/r.scale(),(my-r.y())/r.scale()};}
    private static Jx3Layout.Rect thumb(){var track=box("chat","Image_ScrollBg");var thumb=box("chat","Btn_Scroll");
        int travel=Math.max(0,track.height()-thumb.height()),max=Math.max(0,totalLines-visibleLines);
        return new Jx3Layout.Rect(thumb.x(),track.y()+Math.round(travel*(max==0?1:1-scroll/(float)max)),thumb.width(),thumb.height());}
    private static List<Line> refreshRows(){
        var font=Jx3UiSkin.font(HudSettings.get().chatFontScheme);var area=box("chat","Handle_Message");
        var rows=new ArrayList<Line>();String search=searching?query.toLowerCase(Locale.ROOT):"";matchedMessages=0;
        if(RpgChat.selected().equals("最近")&&RpgChat.selectedContact()==null)RpgChat.contacts().stream().findFirst().ifPresent(contact->RpgChat.chooseContact(contact.key()));
        for(var entry:RpgChat.nativeMessages()){
            if(!RpgChat.accepts(entry))continue;
            if(!search.isEmpty()&&!entry.message().content().getString().toLowerCase(Locale.ROOT).contains(search))continue;
            matchedMessages++;var lines=font.split(entry.message().content(),Math.max(1,area.width()));
            for(int i=lines.size()-1;i>=0;i--)rows.add(new Line(lines.get(i),entry.channel()));
        }
        int spacing=Math.max(1,lineHeight()+px(source("chat").number("Handle_Message","RowSpacing",3)));
        totalLines=rows.size();visibleLines=Math.max(1,area.height()/spacing);scroll=Math.max(0,Math.min(scroll,Math.max(0,totalLines-visibleLines)));return rows;
    }
    public static void render(GuiGraphics g,boolean edit){
        if(!ready())return;var source=source("chat");var font=Jx3UiSkin.font(HudSettings.get().chatFontScheme);
        var background=box("chat","Shadow_Back");int alpha=source.number("Shadow_Back","ShadowAlpha",64)*source.number("Shadow_Back","Alpha",255)/255;
        int color=alpha<<24;var defaults=Jx3UiSkin.runtimeDefault("chat");
        if(defaults!=null&&defaults.background!=null) {
            var rgba=defaults.background;color=rgba[3]<<24|rgba[0]<<16|rgba[1]<<8|rgba[2];
        }
        var settings=HudSettings.get();if(settings.chatSettingsOverride)color=settings.chatBackgroundAlpha<<24;
        if(settings.chatSettingsOverride?settings.chatBackgroundShown:defaults==null||defaults.background==null||defaults.showBackground)
            g.fill(background.x(),background.y(),background.x()+background.width(),background.y()+background.height(),color);
        image(g,"chat","Image_TitleBg","normal");
        var mc=Minecraft.getInstance();var window=mc.getWindow();var pointer=local(mc.mouseHandler.xpos()*window.getGuiScaledWidth()/window.getScreenWidth(),mc.mouseHandler.ypos()*window.getGuiScaledHeight()/window.getScreenHeight());
        image(g,"chat","Btn_ChatSetting",inside(box("chat","Btn_ChatSetting"),pointer[0],pointer[1])?"hover":"normal");
        var channels=RpgChat.channels();
        for(int i=0;i<channels.size();i++){
            var title=tabBox(i);int x=title.x();String label=channels.get(i);boolean hover=inside(title,pointer[0],pointer[1]);
            Jx3UiSkin.drawState(g,sourceKey("chat")+"/checkbox_title",RpgChat.selected().equals(label)?hover?"checked_hover":"checked":hover?"hover":"normal",x,title.y(),title.width(),title.height());
            var titleFont=Jx3UiSkin.font(source.number("Text_TitleName","FontScheme",18));
            String visible=titleFont.plainSubstrByWidth(label,Math.max(1,title.width()-2));
            g.drawString(titleFont,visible,x+(title.width()-titleFont.width(visible))/2,title.y()+(title.height()-(int)Math.ceil(Jx3UiSkin.fontHeight(source.number("Text_TitleName","FontScheme",18))))/2,0xFFFFFFFF,false);
        }
        for(String button:List.of("Btn_Home","Btn_PageUp","Btn_PageDown","Btn_End"))image(g,"chat",button,"normal");
        image(g,"chat","Image_ScrollBg","normal");
        boolean searchHover=inside(box("chat","CheckBox_Search"),pointer[0],pointer[1]);
        image(g,"chat","CheckBox_Search",searching?searchHover?"checked_hover":"checked":searchHover?"hover":"normal");
        var area=box("chat","Handle_Message");var rows=refreshRows();
        int spacing=Math.max(1,lineHeight()+px(source.number("Handle_Message","RowSpacing",3)));
        hits.clear();
        var thumb=thumb();Jx3UiSkin.drawState(g,sourceKey("chat")+"/btn_scroll",dragging?"pressed":"normal",thumb.x(),thumb.y(),thumb.width(),thumb.height());
        var start=g.pose().last().pose().transformPosition(new org.joml.Vector3f(area.x(),area.y(),0));
        var end=g.pose().last().pose().transformPosition(new org.joml.Vector3f(area.x()+area.width(),area.y()+area.height(),0));
        g.enableScissor((int)Math.floor(start.x),(int)Math.floor(start.y),(int)Math.ceil(end.x),(int)Math.ceil(end.y));
        for(int row=0;row<visibleLines&&row+scroll<rows.size();row++){
            var line=rows.get(row+scroll);int y=area.y()+area.height()-lineHeight()-row*spacing;
            g.drawString(font,line.text(),area.x(),y,line.channel().equals("战斗")?0xFFB3E5CF:0xFFFFFFFF,false);
            var matrix=g.pose().last().pose();var at=matrix.transformPosition(new org.joml.Vector3f(area.x(),y,0));float scale=matrix.m00();
            hits.add(new Hit(at.x(),at.y(),font.width(line.text())*scale,lineHeight()*scale,scale,line.text()));
        }
        g.disableScissor();
    }
    public static Style styleAt(double mx,double my){
        var font=Jx3UiSkin.font(HudSettings.get().chatFontScheme);
        for(var hit:hits)if(mx>=hit.x&&mx<hit.x+hit.width&&my>=hit.y&&my<hit.y+hit.height)
            return font.getSplitter().componentStyleAtWidth(hit.text,(int)((mx-hit.x)/hit.scale));
        return null;
    }
    public static boolean click(double mx,double my,int button){
        if(!ready()||button!=0&&button!=1)return false;var mc=Minecraft.getInstance();
        if(mc.screen==null&&!HudSettings.get().parts.get(HudLayout.Part.CHAT).visible)return false;
        var pos=local(mx,my);double x=pos[0],y=pos[1];
        refreshRows();
        for(int index=0;index<RpgChat.channels().size();index++)if(inside(tabBox(index),x,y)){
            String page=RpgChat.channels().get(index);RpgChat.choose(page);
            if(mc.screen instanceof Jx3ChatScreen screen)screen.pageChanged(page);
            if(button==1&&(page.equals("最近")||page.equals("常用"))){
                if(!(mc.screen instanceof Jx3ChatScreen))mc.setScreen(new Jx3ChatScreen(""));
                if(page.equals("最近"))((Jx3ChatScreen)mc.screen).showContacts();else ((Jx3ChatScreen)mc.screen).showCommonFilter();
            }
            return true;
        }
        if(button!=0)return false;
        if(inside(box("chat","Btn_ChatSetting"),x,y)){mc.setScreen(new Jx3ChatSettingsScreen(mc.screen));return true;}
        var thumb=thumb();if(inside(thumb,x,y)){dragging=true;dragOffset=y-thumb.y();return true;}
        for(String name:List.of("Btn_Home","Btn_PageUp","Btn_PageDown","Btn_End"))if(inside(box("chat",name),x,y)){
            scroll=switch(name){case "Btn_Home"->Math.max(0,totalLines-visibleLines);case "Btn_End"->0;case "Btn_PageUp"->Math.min(Math.max(0,totalLines-visibleLines),scroll+visibleLines);default->Math.max(0,scroll-visibleLines);};return true;
        }
        if(inside(box("chat","CheckBox_Search"),x,y)){
            if(!(mc.screen instanceof Jx3ChatScreen))mc.setScreen(new Jx3ChatScreen(""));((Jx3ChatScreen)mc.screen).toggleSearch();return true;
        }
        if(mc.screen==null&&inside(box("chat","Handle_Message"),x,y)){mc.setScreen(new Jx3ChatScreen(""));return true;}
        return false;
    }
    public static boolean scroll(double mx,double my,double amount){
        if(!ready()||amount==0||Minecraft.getInstance().screen==null&&!HudSettings.get().parts.get(HudLayout.Part.CHAT).visible)return false;
        var mc=Minecraft.getInstance();if(mc.screen==null&&(Jx3PartyFrames.covers(mc,mx,my)
                ||RpgHud.slotAt(HudSettings.get(),mx,my,mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight())>=0))return false;
        var pos=local(mx,my);if(!inside(box("chat","Handle_Message"),pos[0],pos[1]))return false;
        refreshRows();
        scroll=Math.max(0,Math.min(Math.max(0,totalLines-visibleLines),scroll+(amount>0?3:-3)));return true;
    }
    public static boolean drag(double mx,double my,int button){
        if(!dragging||button!=0)return false;var track=box("chat","Image_ScrollBg");var thumb=box("chat","Btn_Scroll");
        refreshRows();
        double fraction=(local(mx,my)[1]-dragOffset-track.y())/Math.max(1,track.height()-thumb.height());
        scroll=(int)Math.round(Math.max(0,totalLines-visibleLines)*(1-Math.max(0,Math.min(1,fraction))));return true;
    }
    public static void release(){dragging=false;}
}
