package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.google.gson.JsonObject;
import com.mojang.math.Axis;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3NavigatorGeometry;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3GuideTimeline;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3Viewport;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillCodec;
import com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgMapFlags;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import org.joml.Vector4f;
import org.lwjgl.glfw.GLFW;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/** TrackingTip + Navigator: guidance only. Arrival and temporary-flag cleanup belong to the server. */
public final class Jx3MapGuide {
    private static RpgMapFlags.Guide guide;
    private static Vector4f projected;
    private static Jx3GuideTimeline timeline;
    private static int captured;
    private static boolean closePressed,dragged,offsetSet;
    private static double offsetX,offsetY,pressX,pressY,pressLeft,pressTop;
    private static double indicatorX,indicatorY;
    private static boolean indicatorSet;
    private Jx3MapGuide() {}
    public static void clear(){guide=null;timeline=null;projected=null;captured=0;indicatorSet=offsetSet=dragged=false;offsetX=offsetY=0;}
    private static void expire(){
        if(guide!=null&&(!guide.flag().dimension().equals(Jx3MapFlags.dimension())||timeline.finished(System.nanoTime(),Jx3UiSkin.tween("tracking_tip")))){
            guide=null;timeline=null;projected=null;captured=0;indicatorSet=false;
        }
    }
    static RpgMapFlags.Guide current(){expire();return guide;}
    public static void receive(JsonObject data){
        if(data.get("active").getAsBoolean()){
            var next=SkillCodec.GSON.fromJson(data.get("guide"),RpgMapFlags.Guide.class);
            if(guide==null||!guide.token().equals(next.token())){timeline=new Jx3GuideTimeline(System.nanoTime());projected=null;indicatorSet=false;captured=0;}
            guide=next;
        }else if(guide!=null&&guide.token().toString().equals(data.get("token").getAsString())){
            timeline.stop(System.nanoTime(),data.get("complete").getAsBoolean());projected=null;captured=0;
        }
    }
    static void track(UUID flag,boolean gather){
        if(RpgClient.connected())RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.MapGuideAction(gather?RpgMapFlags.GuideAction.TRACK_GATHER:RpgMapFlags.GuideAction.TRACK,
                flag,Jx3MapFlags.dimension(),Jx3MapFlags.revision(),Jx3MapFlags.team(),Jx3MapFlags.teamRevision()));
    }
    private static void cancel(){
        if(guide!=null&&!timeline.closing()&&RpgClient.connected())RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.MapGuideAction(RpgMapFlags.GuideAction.CANCEL,guide.token(),guide.flag().dimension(),0,"",0));
    }
    private static boolean shown(){
        var mc=Minecraft.getInstance();
        expire();
        return guide!=null&&mc.player!=null&&RpgClient.ready&&!mc.options.hideGui&&Jx3ScreenMovement.allows(mc)
                &&Jx3UiSkin.layout("tracking_tip")!=null&&Jx3UiSkin.layout("navigator")!=null;
    }
    private static Jx3Viewport view(){var w=Minecraft.getInstance().getWindow();return Jx3UiMetrics.viewport(w.getGuiScaledWidth(),w.getGuiScaledHeight(),HudSettings.get().uiScale);}
    private static double left(Jx3Viewport v){return Math.max(0,Math.min(v.width()-194,offsetSet?offsetX:(v.width()-193)/2d));}
    private static double top(Jx3Viewport v){return Math.max(0,Math.min(v.height()-23,offsetSet?offsetY:80));}
    private static Jx3Layout.Rect rect(Jx3Layout source,String section){return source.rectangle(section,0,0).scaled(.5);}
    static Jx3Layout.Rect closeHit(){var v=view();var r=rect(Jx3UiSkin.layout("tracking_tip"),"Handle_Close");return new Jx3Layout.Rect(v.pixel(left(v)+r.x()),v.pixel(top(v)+r.y()),v.pixel(r.width()),v.pixel(r.height()));}
    public static void project(RenderLevelStageEvent event){
        projected=null;if(!shown()||timeline.closing())return;
        var target=guide.flag();var p=event.getCamera().getPosition();
        projected=new Vector4f((float)(target.x()-p.x),(float)(guide.y()+.5-p.y),(float)(target.z()-p.z),1)
                .mul(event.getPoseStack().last().pose()).mul(event.getProjectionMatrix());
    }
    private static void image(GuiGraphics g,Jx3Layout source,String prefix,String name){
        image(g,source,prefix,name,1);
    }
    private static void image(GuiGraphics g,Jx3Layout source,String prefix,String name,double opacity){
        var r=rect(source,name);Jx3OriginalImage.draw(g,prefix+"/"+name.toLowerCase(Locale.ROOT),source.number(name,"ImageType",0),(int)Math.round(source.number(name,"Alpha",255)*opacity),r.x(),r.y(),r.width(),r.height(),.5f);
    }
    private static double slideX(long now){return Jx3UiSkin.tween("tracking_tip").sample("Handle_TrackTarget_In",timeline.age(now)).x()*.5;}
    private static double slideY(long now){return Jx3UiSkin.tween("tracking_tip").sample("Handle_TrackTarget_In",timeline.age(now)).y()*.5;}
    private static boolean bodyHit(Jx3Layout source,double x,double y,long now){
        return timeline.opacity(now,Jx3UiSkin.tween("tracking_tip"))>0&&rect(source,"Handle_TrackTarget").contains(x-slideX(now),y-slideY(now));
    }
    private static boolean closeVisible(long now){
        return !timeline.complete()&&Jx3UiSkin.tween("tracking_tip").sample("Btn_Close_In",timeline.age(now)).alpha()>0;
    }
    public static void render(GuiGraphics output){
        if(!shown())return;
        var mc=Minecraft.getInstance();var w=mc.getWindow();var v=view();var g=Jx3GuiGraphics.canvas(output,v);
        double mx=v.local(mc.mouseHandler.xpos()*w.getGuiScaledWidth()/w.getScreenWidth()),my=v.local(mc.mouseHandler.ypos()*w.getGuiScaledHeight()/w.getScreenHeight());
        if(captured!=0&&!closePressed){
            if(Math.hypot(mx-pressX,my-pressY)>3)dragged=true;
            if(dragged){offsetSet=true;offsetX=pressLeft+mx-pressX;offsetY=pressTop+my-pressY;}
        }
        g.pose().pushPose();g.pose().translate(0,0,410);
        try{
            if(projected!=null&&!timeline.closing())navigator(g,v);
            var source=Jx3UiSkin.layout("tracking_tip");double x=left(v),y=top(v);long now=System.nanoTime();
            var tween=Jx3UiSkin.tween("tracking_tip");double opacity=timeline.opacity(now,tween);
            boolean hover=!timeline.closing()&&bodyHit(source,mx-x,my-y,now);
            boolean close=rect(source,"Handle_Close").contains(mx-x,my-y);
            drawStrip(g,guide.flag().name(),x,y,timeline.age(now),opacity,
                    hover?(captured!=0?"Image_Slected":"Image_Hover"):"Image_Normal",
                    close&&!timeline.closing()?(captured!=0?"pressed":"hover"):"normal",!timeline.complete());
            if(close&&!timeline.closing()&&closeVisible(now))Jx3HelpTooltip.render(g,Jx3UiSkin.originalText("STRING_QUXIAOZHUIZONG","取消追踪"),(int)mx,(int)my);
        }finally{g.flush();g.pose().popPose();}
    }
    /** The close button belongs to the root; only Handle_TrackTarget receives the entrance translation. */
    static void drawStrip(GuiGraphics g,String label,double x,double y,double age,double opacity,String background,String closeState,boolean showClose){
        var source=Jx3UiSkin.layout("tracking_tip");var tween=Jx3UiSkin.tween("tracking_tip");
        var entrance=tween.sample("Handle_TrackTarget_In",age);
        g.pose().pushPose();g.pose().translate(x,y,0);
        try{
            g.pose().pushPose();g.pose().translate(entrance.x()*.5,entrance.y()*.5,0);
            try{
                image(g,source,"tracking_tip",background,opacity);
                var name=rect(source,"Text_FollowTarget");
                int color=Jx3UiSkin.textColor(source.number("Text_FollowTarget","FontScheme",227),source.value("Text_FollowTarget","FontColor",""),0xFFFFFFFF);
                int alpha=(int)Math.round((color>>>24)*opacity);
                // Minecraft interprets almost-transparent text colors as opaque; omit these frames.
                if(alpha>=4)Jx3OriginalText.drawColoredLineBox(g,source,"Text_FollowTarget",label,name.x(),name.y(),name.width(),name.height(),color&0xFFFFFF|alpha<<24);
            }finally{g.flush();g.pose().popPose();}
            var button=rect(source,"Btn_Close");
            if(showClose)Jx3OriginalImage.draw(g,"tracking_tip/btn_close_"+closeState,0,
                    (int)Math.round(255*tween.sample("Btn_Close_In",age).alpha()),button.x(),button.y(),button.width(),button.height(),.5f);
        }finally{g.flush();g.pose().popPose();}
    }
    private static void navigator(GuiGraphics g,Jx3Viewport v){
        var point=Jx3NavigatorGeometry.place(v.width(),v.height(),projected.x,projected.y,projected.w);
        double x=point.x()-23.75,y=point.y()-23.75,age=timeline.age(System.nanoTime());
        if(age<1600){indicatorX=(v.width()-47.5)/2;indicatorY=(v.height()-47.5)/3;indicatorSet=true;}
        else if(!indicatorSet){indicatorX=x;indicatorY=y;indicatorSet=true;}
        else if(Math.hypot(x-indicatorX,y-indicatorY)>2.5){indicatorX=(x+9*indicatorX)/10;indicatorY=(y+9*indicatorY)/10;}
        else{indicatorX=x;indicatorY=y;}
        var source=Jx3UiSkin.layout("navigator").withNumbers(Map.of("Handle_Navigator",Map.of("Left",0,"Top",0)));
        g.pose().pushPose();g.pose().translate(indicatorX,indicatorY,0);
        image(g,source,"navigator","Image_Origin_Bg");
        if(point.edge()&&age>=1600){
            g.pose().pushPose();g.pose().translate(23.5,23.5,0);g.pose().mulPose(Axis.ZP.rotation((float)point.angle()));g.pose().translate(-23.5,-23.5,0);
            image(g,source,"navigator","Image_Direction");g.flush();g.pose().popPose();
        }
        var icon=rect(source,"Image_Origin");Jx3UiSkin.draw(g,Jx3MapFlags.sprite(guide.flag().type()),icon.x(),icon.y(),icon.width(),icon.height());
        var player=Minecraft.getInstance().player;
        int distance=(int)Math.sqrt(player.distanceToSqr(guide.flag().x(),guide.y(),guide.flag().z()));
        String text=Jx3UiSkin.originalText("STR_TRACK_FMT","%d尺·<D0>").replace("%d",Integer.toString(distance)).replace("<D0>",guide.flag().name());
        var label=rect(source,"Text_Distance");Jx3OriginalText.drawBox(g,source,"Text_Distance",text,label.x(),label.y(),label.width(),label.height(),0xFFFFFFFF);
        g.flush();g.pose().popPose();
    }
    public static boolean mouse(long window,int button,int action){
        var mc=Minecraft.getInstance();if(window!=mc.getWindow().getWindow()||button!=0)return false;
        if(action==GLFW.GLFW_RELEASE&&captured!=0){
            captured=0;
            if(shown()&&!timeline.closing()&&!dragged){
                var w=mc.getWindow();var v=view();double x=v.local(mc.mouseHandler.xpos()*w.getGuiScaledWidth()/w.getScreenWidth())-left(v),y=v.local(mc.mouseHandler.ypos()*w.getGuiScaledHeight()/w.getScreenHeight())-top(v);
                var source=Jx3UiSkin.layout("tracking_tip");
                if(closePressed){if(rect(source,"Handle_Close").contains(x,y))cancel();}
                else if(bodyHit(source,x,y,System.nanoTime()))Jx3MiddleMapScreen.openAt(guide.flag().x(),guide.flag().z());
            }
            return true;
        }
        if(action!=GLFW.GLFW_PRESS||!shown()||timeline.closing()||!mc.isWindowActive())return false;
        var w=mc.getWindow();var v=view();double x=v.local(mc.mouseHandler.xpos()*w.getGuiScaledWidth()/w.getScreenWidth()),y=v.local(mc.mouseHandler.ypos()*w.getGuiScaledHeight()/w.getScreenHeight());
        long now=System.nanoTime();var source=Jx3UiSkin.layout("tracking_tip");closePressed=closeVisible(now)&&rect(source,"Handle_Close").contains(x-left(v),y-top(v));
        if(closePressed||bodyHit(source,x-left(v),y-top(v),now)){captured=1;dragged=false;pressX=x;pressY=y;pressLeft=left(v);pressTop=top(v);return true;}
        return false;
    }
}
