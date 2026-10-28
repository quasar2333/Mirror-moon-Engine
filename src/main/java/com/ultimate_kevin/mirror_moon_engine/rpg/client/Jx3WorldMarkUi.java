package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.client.CursorTargeting;
import com.ultimate_kevin.mirror_moon_engine.mod.Mod;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.WorldMarkSkills;
import com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;
import java.util.Locale;

/** Original nonmodal WorldMark frame, independent of inventory and entity-mark menus. */
public final class Jx3WorldMarkUi {
    private static boolean opened,gather,dragging;
    private static int left,top,aim=-1,captured;
    private static double dragX,dragY;
    private static String team="";
    private static long revision;
    private Jx3WorldMarkUi() {}
    private static Jx3Layout source(){return Jx3UiSkin.layout("world_mark");}
    private static String text(String key){return Jx3UiSkin.originalText(key,"");}
    private static String state(String key){return RpgClient.partyState.has(key)?RpgClient.partyState.get(key).getAsString():"";}
    private static long version(){return RpgClient.partyState.has("revision")?RpgClient.partyState.get("revision").getAsLong():0;}
    private static com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3Viewport view(){var w=Minecraft.getInstance().getWindow();return Jx3UiMetrics.viewport(w.getGuiScaledWidth(),w.getGuiScaledHeight(),HudSettings.get().uiScale);}
    public static boolean ready(){return source()!=null&&Jx3UiSkin.has("world_mark/btn_1_normal");}
    public static boolean allowed(){var mc=Minecraft.getInstance();return ready()&&RpgClient.ready&&RpgClient.connected()&&mc.player!=null&&mc.player.isAlive()&&!mc.player.isSpectator()&&mc.player.getUUID().toString().equals(state("leader"));}
    public static boolean open(){return opened;}
    static int aiming(){return aim;}
    public static void cancelAim(){aim=-1;}
    public static void clear(){opened=dragging=false;aim=-1;captured=0;team="";revision=0;}
    private static void close(){opened=dragging=false;aim=-1;}
    public static void toggle(double guiX,double guiY){
        if(opened){close();return;}if(!allowed())return;
        var v=view();left=(int)v.local(guiX);top=(int)v.local(guiY);team=state("team");revision=version();
        opened=true;gather=false;aim=-1;clamp();Jx3Tooltip.dismiss();
    }
    public static void checkContext(){
        var mc=Minecraft.getInstance();
        if(opened&&(!allowed()||!team.equals(state("team"))||revision!=version()||!Mod.isCameraActive(mc)
                ||!Jx3ScreenMovement.allows(mc)||!mc.isWindowActive()||mc.isPaused()))close();
    }
    private static int width(){return (int)Math.ceil(source().width()*.5);}
    private static int height(){return (int)Math.ceil(source().number("Image_Bg","Height",115)*.5);}
    private static void clamp(){var v=view();left=Math.max(0,Math.min(left,v.width()-width()));top=Math.max(0,Math.min(top,v.height()-height()));}
    private static Jx3Layout.Rect local(String section){return source().rectangle(section,0,0).scaled(.5);}
    static Jx3Layout.Rect hit(String section){var r=local(section);return new Jx3Layout.Rect(left+r.x(),top+r.y(),r.width(),r.height());}
    private static boolean inside(double x,double y){return x>=left&&x<left+width()&&y>=top&&y<top+height();}
    private static String button(double x,double y){
        for(String name:new String[]{"Btn_Close","CheckBox_WorldMark","CheckBox_GatherMark"})if(hit(name).contains(x,y))return name;
        if(gather){for(String name:new String[]{"Btn_GatherMark","Btn_Clear_Gather"})if(hit(name).contains(x,y))return name;}
        else {for(int i=1;i<=10;i++)if(hit("Btn_"+i).contains(x,y))return "Btn_"+i;if(hit("Btn_Clear").contains(x,y))return "Btn_Clear";}
        return "";
    }
    private static void activate(String name){
        switch(name){
            case "Btn_Close"->close();
            case "CheckBox_WorldMark"->{gather=false;aim=-1;}
            case "CheckBox_GatherMark"->{gather=true;aim=-1;}
            case "Btn_Clear"->send(0,Vec3.ZERO);
            case "Btn_Clear_Gather"->send(WorldMarkSkills.CLEAR_GATHER,Vec3.ZERO);
            case "Btn_GatherMark"->select(WorldMarkSkills.GATHER);
            default->{if(name.startsWith("Btn_"))select(Integer.parseInt(name.substring(4)));}
        }
    }
    private static void select(int index){aim=index;RpgClient.aimingSlot=-1;Jx3SkillAssistant.stop();}
    private static void send(int index,Vec3 point){
        if(!allowed())return;
        RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.WorldMarkCast(index,team,revision,point.x,point.y,point.z));aim=-1;
    }
    public static boolean key(int key,int action){
        if(!opened||action!=GLFW.GLFW_PRESS||key!=GLFW.GLFW_KEY_ESCAPE)return false;
        if(aim>=0)aim=-1;else close();return true;
    }
    /** Called after normal HUD dispatch, preserving HUD hit targets and camera drag gestures. */
    public static boolean worldClick(int button){
        checkContext();if(!opened||aim<0||button!=0&&button!=1)return false;
        if(button==1){aim=-1;return true;}
        var point=CursorTargeting.groundAtCursor(Minecraft.getInstance(),1);
        if(point!=null&&point.getType()==HitResult.Type.BLOCK)send(aim,point.getLocation());
        else RpgClient.notify("请选择可见的地面",false);
        return true;
    }
    public static boolean mouse(long window,int button,int action){
        var mc=Minecraft.getInstance();if(window!=mc.getWindow().getWindow()||button<0||button>=31)return false;
        int bit=1<<button;
        if(action==GLFW.GLFW_RELEASE&&(captured&bit)!=0){captured&=~bit;if(button==0)dragging=false;return true;}
        checkContext();if(!opened||action!=GLFW.GLFW_PRESS)return false;
        var w=mc.getWindow();var v=view();double gx=mc.mouseHandler.xpos()*w.getGuiScaledWidth()/w.getScreenWidth(),gy=mc.mouseHandler.ypos()*w.getGuiScaledHeight()/w.getScreenHeight();
        double x=v.local(gx),y=v.local(gy);clamp();
        if(inside(x,y)){
            captured|=bit;
            if(button==0){String name=button(x,y);if(!name.isEmpty())activate(name);
                else if(y-top<source().number(source().root(),"DragAreaHeight",30)*.5){dragging=true;dragX=x-left;dragY=y-top;}}
            return true;
        }
        // Only known world background accepts a cast with a nonmodal window open.
        // Holding an inventory stack is never a world-pointing action.
        if(aim>=0&&mc.screen!=null){
            boolean background=mc.screen instanceof Jx3DesktopScreen<?> desktop?desktop.cameraBackground(gx,gy):
                    mc.screen instanceof Jx3ScaledContainerScreen<?> container&&container.cameraBackground(gx,gy,0);
            if(background&&worldClick(button)){captured|=bit;return true;}
        }
        return false;
    }
    private static void image(GuiGraphics g,String name){
        var r=local(name);String sprite="world_mark/"+name.toLowerCase(Locale.ROOT);
        Jx3OriginalImage.draw(g,sprite,source().number(name,"ImageType",0),source().number(name,"Alpha",255),r.x(),r.y(),r.width(),r.height(),.5f);
    }
    private static void control(GuiGraphics g,String name,double x,double y,boolean selected){
        var r=local(name);boolean hover=r.contains(x,y);
        Jx3UiSkin.drawState(g,"world_mark/"+name.toLowerCase(Locale.ROOT),selected?"checked":hover?((captured&1)!=0?"pressed":"hover"):"normal",r.x(),r.y(),r.width(),r.height());
    }
    public static void render(GuiGraphics output){
        checkContext();var mc=Minecraft.getInstance();if(!opened||mc.options.hideGui)return;
        var w=mc.getWindow();var v=view();double x=v.local(mc.mouseHandler.xpos()*w.getGuiScaledWidth()/w.getScreenWidth()),y=v.local(mc.mouseHandler.ypos()*w.getGuiScaledHeight()/w.getScreenHeight());
        if(dragging){left=(int)Math.round(x-dragX);top=(int)Math.round(y-dragY);}clamp();
        var g=Jx3GuiGraphics.canvas(output,v);g.pose().pushPose();g.pose().translate(left,top,400);
        try{
            for(String name:new String[]{"Image_Glassmorphism","Image_TMTitleBg","Image_Bg","Image_Bg_Ornament"})image(g,name);
            control(g,"CheckBox_WorldMark",x-left,y-top,!gather);control(g,"CheckBox_GatherMark",x-left,y-top,gather);
            for(String name:new String[]{"WorldMark","GatherMark"}){String section="Text_"+name;var r=local(section);Jx3OriginalText.drawBox(g,source(),section,text(name.equals("WorldMark")?"STR_WORLDMARK":"STR_GATHERMARK"),r.x(),r.y(),r.width(),r.height(),0xFFFFFFFF);}
            if(gather){control(g,"Btn_GatherMark",x-left,y-top,false);control(g,"Btn_Clear_Gather",x-left,y-top,false);}
            else {for(int i=1;i<=10;i++)control(g,"Btn_"+i,x-left,y-top,false);control(g,"Btn_Clear",x-left,y-top,false);}
            control(g,"Btn_Close",x-left,y-top,false);
        }finally{g.flush();g.pose().popPose();}
        String name=button(x,y),tip=switch(name){case "Btn_Clear"->text("STR_CLEAR_WORLD_MARK");case "Btn_Clear_Gather"->text("STR_GATHERMARKMOVE");case "Btn_GatherMark"->text("STR_GATHERMARK");default->"";};
        if(aim>=0&&!inside(x,y)){Jx3UiSkin.draw(g,Jx3WorldMarks.sprite(aim),(int)x+7,(int)y+7,16,16);tip="选择地面放置 · 右键取消";}
        if(!tip.isEmpty())g.renderTooltip(Jx3UiSkin.font(18),Component.literal(tip),(int)x,(int)y);
        g.flush();
    }
}
