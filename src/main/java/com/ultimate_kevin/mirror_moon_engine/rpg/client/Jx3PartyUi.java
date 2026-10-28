package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.google.gson.JsonObject;
import com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgParties;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.player.Player;
import org.lwjgl.glfw.GLFW;
import java.util.*;

/** Original member popup and MessageBox overlays; opening them never replaces an inventory screen. */
public final class Jx3PartyUi {
    private static final UUID NONE=new UUID(0,0);
    private static Jx3PopupMenu menu;
    private static Jx3MessageDialog dialog;
    private static String invitation="",team="",readyDialog="";
    private static long revision;
    private static int capturedButtons,readyWidth,readyHeight;
    private static boolean inviteDialog;
    private static net.minecraft.world.entity.Entity worldMenuTarget;
    private Jx3PartyUi(){}
    private static String text(String key){return Jx3UiSkin.originalText(key,"");}
    private static JsonObject state(){return RpgClient.partyState;}
    private static String string(String key){return state().has(key)?state().get(key).getAsString():"";}
    private static boolean flag(String key){return state().has(key)&&state().get(key).getAsBoolean();}
    private static long rev(){return state().has("revision")?state().get("revision").getAsLong():0;}
    private static com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3Viewport view(){var w=Minecraft.getInstance().getWindow();return Jx3UiMetrics.viewport(w.getGuiScaledWidth(),w.getGuiScaledHeight(),HudSettings.get().uiScale);}
    public static boolean ready(){return RpgClient.ready&&RpgClient.connected()&&Jx3UiSkin.layout("message_box")!=null&&Jx3UiSkin.layout("popup")!=null;}
    public static void clear(){menu=null;dialog=null;invitation="";team="";revision=0;capturedButtons=0;inviteDialog=false;readyDialog="";worldMenuTarget=null;}
    public static boolean active(){return menu!=null||dialog!=null;}
    public static void checkContext(){var mc=Minecraft.getInstance();if(mc.player==null){clear();return;}if(!mc.isWindowActive()){capturedButtons=0;menu=null;worldMenuTarget=null;}
        if(worldMenuTarget!=null&&(mc.isPaused()||!Jx3ScreenMovement.allows(mc)
                ||!com.ultimate_kevin.mirror_moon_engine.mod.Mod.isCameraActive(mc)||worldMenuTarget.isRemoved()
                ||worldMenuTarget.level()!=mc.level||mc.player.distanceToSqr(worldMenuTarget)>64*64))closeMenu();}
    public static void sync(){
        if(!ready())return;
        String current=string("team");long currentRevision=rev();
        if(!team.equals(current)||revision!=currentRevision){closeMenu();if(!inviteDialog){dialog=null;readyDialog="";}team=current;revision=currentRevision;}
        var pending=state().has("invitation")?state().getAsJsonObject("invitation"):new JsonObject();
        String token=pending.has("token")?pending.get("token").getAsString():"";
        if(!token.equals(invitation)){
            invitation=token;
            if(inviteDialog){dialog=null;inviteDialog=false;}
            if(!token.isEmpty()){
                menu=null;inviteDialog=true;readyDialog="";Jx3Tooltip.dismiss();var v=view();
                String body=text("STR_PLAYER_INVITE_PARTY").replace("<link 0>","").replace("<link 1>",pending.get("name").getAsString()).strip();
                dialog=new Jx3MessageDialog(body,text("STR_ACCEPT"),text("STR_REFUSE"),v.width(),v.height(),
                        ()->reply(RpgParties.Action.ACCEPT,token),()->reply(RpgParties.Action.DECLINE,token));
            }
        }
        syncReady();
    }
    private static void syncReady(){
        var check=state().has("readyCheck")?state().getAsJsonObject("readyCheck"):new JsonObject();
        String token=check.has("token")?check.get("token").getAsString():"";
        boolean pending=!token.isEmpty()&&check.get("selfState").getAsInt()==0;
        var v=view();
        if(!readyDialog.isEmpty()&&(readyWidth!=v.width()||readyHeight!=v.height())){dialog=null;readyDialog="";}
        if(!readyDialog.isEmpty()&&(!pending||!token.equals(readyDialog))){dialog=null;readyDialog="";}
        if(!pending||inviteDialog||dialog!=null)return;
        readyDialog=token;readyWidth=v.width();readyHeight=v.height();menu=null;Jx3Tooltip.dismiss();String expected=string("team");long version=rev();
        dialog=new Jx3MessageDialog(Jx3ReadyText.format(text("STR_RAID_MSG_READY_CONFIRM"),check.get("name").getAsString()),
                text("STR_HOTKEY_READY_OK"),text("STR_HOTKEY_READY_NOT_YET"),v.width(),v.height(),
                ()->answerReady(true,token,expected,version),()->answerReady(false,token,expected,version));
    }
    private static void answerReady(boolean ready,String token,String expected,long version){
        if(!token.equals(readyDialog))return;
        RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.PartyAction(ready?RpgParties.Action.READY_YES:RpgParties.Action.READY_NO,
                NONE,expected,version,UUID.fromString(token),0));
        // Retain the prompt until the authoritative response arrives, including throttled requests.
    }
    private static void reply(RpgParties.Action action,String token){
        if(!token.equals(invitation))return;
        RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.PartyAction(action,NONE,"",0,UUID.fromString(token),0));
        // The server clears the invitation. Keep it visible if a throttled request was ignored.
    }
    private static void send(RpgParties.Action action,UUID target,int group,String expectedTeam,long expectedRevision){
        closeMenu();dialog=null;inviteDialog=false;
        RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.PartyAction(action,target,expectedTeam,expectedRevision,NONE,group));
    }
    private static void confirm(String body,Runnable action){
        menu=null;Jx3Tooltip.dismiss();var v=view();inviteDialog=false;
        dialog=new Jx3MessageDialog(body,"确定","取消",v.width(),v.height(),action,()->dialog=null);
    }
    public static boolean canInvite(){return ready()&&flag("canInvite");}
    public static boolean canInvite(Player player){return canInvite()&&player!=Minecraft.getInstance().player&&player.getTeam()==null;}
    public static void invite(Player player){if(canInvite(player))send(RpgParties.Action.INVITE,player.getUUID(),0,flag("managed")?string("team"):"",rev());}
    private static boolean leader(){var p=Minecraft.getInstance().player;return p!=null&&flag("managed")&&p.getUUID().toString().equals(string("leader"));}
    public static void member(JsonObject member,double guiX,double guiY){
        if(!ready()||dialog!=null)return;
        var rows=new ArrayList<Jx3PopupMenu.Entry>();String name=member.get("name").getAsString();
        String role=member.has("role")?member.get("role").getAsString():"";
        String roleIcon=member.has("roleIcon")?member.get("roleIcon").getAsString():"";
        rows.add(Jx3PopupMenu.Entry.header(name,Jx3UiSkin.roleSprite(role,roleIcon)));rows.add(Jx3PopupMenu.Entry.separator());
        if(flag("managed")&&!member.get("uuid").getAsString().isEmpty()){
            UUID target=UUID.fromString(member.get("uuid").getAsString());String expected=string("team");long version=rev();
            boolean self=target.equals(Minecraft.getInstance().player.getUUID());
            addMarks(rows,target,member.get("online").getAsBoolean()&&member.get("sameDimension").getAsBoolean());
            if(leader()){
                var groups=new ArrayList<Jx3PopupMenu.Entry>();
                int slot=member.get("slot").getAsInt();
                for(int group=0;group<5;group++){
                    int selected=group;long count=RpgClient.PARTY.stream().filter(m->m.get("slot").getAsInt()/5==selected).count();
                    groups.add(Jx3PopupMenu.Entry.check(text("tRaidMenuCheck."+(group+1)),slot/5==group,(flag("raid")||group==0)&&(count<5||slot/5==group),()->send(RpgParties.Action.MOVE,target,selected,expected,version)));
                }
                rows.add(Jx3PopupMenu.Entry.child(text("STR_RAID_MENU_CHANG_GROUP"),groups));
                if(!self){
                    rows.add(Jx3PopupMenu.Entry.item(text("STR_TEAMMATE_CHANGE_PARTY_LEADER"),member.get("online").getAsBoolean(),()->confirm(text("STR_TEAMMATE_CHANGE_PARTY_LEADER")+"："+name+"？",()->send(RpgParties.Action.PROMOTE,target,0,expected,version))));
                }
            }
            addAuthority(rows,member,target,expected,version,"distributor",RpgParties.Action.DISTRIBUTE_RIGHT,"DISTRIBUTE");
            addAuthority(rows,member,target,expected,version,"marker",RpgParties.Action.MARK_RIGHT,"MARK");
            if(leader()&&!self)rows.add(Jx3PopupMenu.Entry.item(text("STR_TEAMMATE_KICKOUT_MENBER"),true,()->confirm(text("STR_TEAMMATE_KICKOUT_MENBER")+"："+name+"？",()->send(RpgParties.Action.KICK,target,0,expected,version))));
            if(self)addOwn(rows,expected,version);
        }
        open(rows,guiX,guiY);
    }
    public static boolean canMark(){var p=Minecraft.getInstance().player;return ready()&&Jx3TeamMarks.ready()&&flag("managed")&&p!=null&&p.getUUID().toString().equals(string("marker"));}
    private static void addMarks(List<Jx3PopupMenu.Entry> rows,UUID target,boolean enabled){
        if(!canMark())return;String expected=string("team");long version=rev();var marks=new ArrayList<Jx3PopupMenu.Entry>();
        for(int i=1;i<=10;i++){int index=i;marks.add(new Jx3PopupMenu.Entry("",true,false,Jx3TeamMarks.sprite(i),false,List.of(),()->send(RpgParties.Action.MARK_TARGET,target,index,expected,version)));}
        marks.add(Jx3PopupMenu.Entry.item(text("STR_MARK_TARGET_NONE"),true,()->send(RpgParties.Action.MARK_TARGET,target,0,expected,version)));
        rows.add(new Jx3PopupMenu.Entry(text("STR_MARK_TARGET"),enabled,false,null,false,marks,null));
    }
    public static void worldTarget(net.minecraft.world.entity.Entity target){
        if(!ready()||dialog!=null)return;var mc=Minecraft.getInstance();var rows=new ArrayList<Jx3PopupMenu.Entry>();
        rows.add(Jx3PopupMenu.Entry.header(target.getDisplayName().getString(),null));rows.add(Jx3PopupMenu.Entry.separator());
        if(target instanceof net.minecraft.world.entity.LivingEntity)addMarks(rows,target.getUUID(),true);
        rows.add(Jx3PopupMenu.Entry.item("选中目标",true,()->{com.ultimate_kevin.mirror_moon_engine.mod.Mod.lockOnTarget=target;closeMenu();}));
        rows.add(Jx3PopupMenu.Entry.item("设为焦点",true,()->{RpgClient.focusId=target.getId();closeMenu();}));
        if(!(target instanceof Player)){
            boolean reachable=com.ultimate_kevin.mirror_moon_engine.client.CursorTargeting.interactionHit(mc,new net.minecraft.world.phys.EntityHitResult(target,target.getBoundingBox().getCenter())) instanceof net.minecraft.world.phys.EntityHitResult;
            rows.add(Jx3PopupMenu.Entry.item("交互",reachable,()->{com.ultimate_kevin.mirror_moon_engine.client.WorldMouseInput.requestInteraction(target);closeMenu();}));
        }
        rows.add(Jx3PopupMenu.Entry.item("清除目标",true,()->{com.ultimate_kevin.mirror_moon_engine.mod.Mod.lockOnTarget=null;closeMenu();}));
        if(target instanceof Player player)rows.add(Jx3PopupMenu.Entry.item(text("STR_MAKE_PARTY"),canInvite(player),()->invite(player)));
        var w=mc.getWindow();open(rows,mc.mouseHandler.xpos()*w.getGuiScaledWidth()/w.getScreenWidth(),mc.mouseHandler.ypos()*w.getGuiScaledHeight()/w.getScreenHeight());worldMenuTarget=target;
    }
    public static boolean worldTargetOpen(){return menu!=null&&worldMenuTarget!=null;}
    public static void closeWorldTarget(){if(worldMenuTarget!=null)closeMenu();}
    static Jx3Layout.Rect worldActionHit(int index){
        if(!worldTargetOpen()||index<0||index>3)return null;
        String label=index==0?"选中目标":index==1?"设为焦点":index==2?(worldMenuTarget instanceof Player?"清除目标":"交互"):(worldMenuTarget instanceof Player?text("STR_MAKE_PARTY"):"清除目标");
        return menu.rowHit(label);
    }
    static boolean clickWorldMenu(int button){
        if(!worldTargetOpen())return false;var mc=Minecraft.getInstance();var w=mc.getWindow();var v=view();
        boolean handled=menu.click(v.local(mc.mouseHandler.xpos()*w.getGuiScaledWidth()/w.getScreenWidth()),v.local(mc.mouseHandler.ypos()*w.getGuiScaledHeight()/w.getScreenHeight()),button);
        if(!handled)closeMenu();return handled;
    }
    private static void addAuthority(List<Jx3PopupMenu.Entry> rows,JsonObject member,UUID target,String expected,long version,
                                     String key,RpgParties.Action action,String label){
        UUID self=Minecraft.getInstance().player.getUUID();String holder=string(key);
        if(target.equals(self)||!leader()&&!self.toString().equals(holder))return;
        boolean takeBack=leader()&&target.toString().equals(holder);
        rows.add(Jx3PopupMenu.Entry.item(text("STR_LEADER_OPTION_"+(takeBack?"TAKEBACK":"CHANGE")+"_"+label+"_RIGHT"),
                member.get("online").getAsBoolean(),()->send(action,takeBack?self:target,0,expected,version)));
    }
    private static void addOwn(List<Jx3PopupMenu.Entry> rows,String expected,long version){
        if(leader())rows.add(Jx3PopupMenu.Entry.child(text("STR_RAID_MENU_READY_CONFIRM"),List.of(
                Jx3PopupMenu.Entry.item(text("STR_RAID_READY_CONFIRM_START"),true,()->confirm(text("STR_RAID_MSG_START_READY_CONFIRM"),
                        ()->send(RpgParties.Action.READY_START,NONE,0,expected,version))),
                Jx3PopupMenu.Entry.item(text("STR_RAID_READY_CONFIRM_RESET"),true,()->send(RpgParties.Action.READY_RESET,NONE,0,expected,version)))));

        if(leader()&&!flag("raid"))rows.add(Jx3PopupMenu.Entry.item(text("STR_TEAMMATE_LEVELUP_RAID"),true,()->confirm(text("STR_TEAMMATE_LEVELUP_RAID")+"？",()->send(RpgParties.Action.RAID,NONE,0,expected,version))));
        rows.add(Jx3PopupMenu.Entry.item(text("STR_LEAVE_PARTY"),true,()->confirm(text("STR_LEAVE_TEAM_SURE").replace("<D0>",RpgClient.PARTY.stream().filter(m->m.has("leader")&&m.get("leader").getAsBoolean()).map(m->m.get("name").getAsString()).findFirst().orElse("")),()->send(RpgParties.Action.LEAVE,NONE,0,expected,version))));
    }
    public static void playerOptions(double x,double y){
        if(!ready()||dialog!=null)return;
        var rows=new ArrayList<Jx3PopupMenu.Entry>();
        rows.add(Jx3PopupMenu.Entry.header(Minecraft.getInstance().player.getName().getString(),null));
        rows.add(Jx3PopupMenu.Entry.separator());
        if(flag("managed")){addMarks(rows,Minecraft.getInstance().player.getUUID(),true);addOwn(rows,string("team"),rev());}
        var settings=HudSettings.get();
        var members=settings.parts.get(com.ultimate_kevin.mirror_moon_engine.rpg.model.HudLayout.Part.PARTY);
        var small=new ArrayList<Jx3PopupMenu.Entry>();
        small.add(Jx3PopupMenu.Entry.multiCheck(Jx3UiSkin.originalText("STR_TEAMMATE_SHOW_SCHOOL","显示门派图标"),!settings.partyKungfuIcon,true,()->{settings.partyKungfuIcon=false;HudSettings.save();menu=null;}));
        small.add(Jx3PopupMenu.Entry.multiCheck(Jx3UiSkin.originalText("STR_TEAMMATE_SHOW_KUNGFU","显示心法图标"),settings.partyKungfuIcon,true,()->{settings.partyKungfuIcon=true;HudSettings.save();menu=null;}));
        var display=new ArrayList<Jx3PopupMenu.Entry>();
        display.add(new Jx3PopupMenu.Entry(Jx3UiSkin.originalText("STR_TEAMMATE_WAY2","显示小队面板"),true,members.visible&&settings.partyCompact,null,false,small,()->display(true),Jx3PopupMenu.CheckStyle.MULTI));
        display.add(Jx3PopupMenu.Entry.multiCheck(Jx3UiSkin.originalText("STR_TEAMMATE_WAY1","显示团队面板"),members.visible&&!settings.partyCompact,true,()->display(false)));
        rows.add(Jx3PopupMenu.Entry.child(Jx3UiSkin.originalText("STR_TEAMMATE_SHOW_WAY","队伍显示方式"),display));
        var invites=new ArrayList<Jx3PopupMenu.Entry>();
        for(var player:Minecraft.getInstance().level.players())if(canInvite(player))
            invites.add(Jx3PopupMenu.Entry.item(player.getName().getString(),true,()->invite(player)));
        if(!invites.isEmpty())rows.add(Jx3PopupMenu.Entry.child(Jx3UiSkin.originalText("STR_MAKE_PARTY","邀请组队"),invites));
        else rows.add(Jx3PopupMenu.Entry.item("附近没有可邀请的玩家",false,null));
        open(rows,x,y);
    }

    private static void display(boolean compact){
        var settings=HudSettings.get();var members=settings.parts.get(com.ultimate_kevin.mirror_moon_engine.rpg.model.HudLayout.Part.PARTY);
        members.visible=!(members.visible&&settings.partyCompact==compact);settings.partyCompact=compact;HudSettings.save();menu=null;
    }

    public static void options(double x,double y){
        if(!ready()||dialog!=null||!flag("managed"))return;
        var rows=new ArrayList<Jx3PopupMenu.Entry>();addOwn(rows,string("team"),rev());open(rows,x,y);
    }
    private static void open(List<Jx3PopupMenu.Entry> rows,double guiX,double guiY){
        worldMenuTarget=null;var v=view();Jx3Tooltip.dismiss();menu=Jx3PopupMenu.rich(rows,(int)v.local(guiX),(int)v.local(guiY),v.width(),v.height());
        com.ultimate_kevin.mirror_moon_engine.client.TargetContextOverlay.close();
    }
    public static boolean mouse(long window,int button,int action){
        var mc=Minecraft.getInstance();if(window!=mc.getWindow().getWindow()||button<0||button>=31)return false;
        int bit=1<<button;
        if(action==GLFW.GLFW_RELEASE&&(capturedButtons&bit)!=0){capturedButtons&=~bit;if(menu!=null)menu.release(button);if(dialog!=null){var v=view();var w=mc.getWindow();dialog.release(v.local(mc.mouseHandler.xpos()*w.getGuiScaledWidth()/w.getScreenWidth()),v.local(mc.mouseHandler.ypos()*w.getGuiScaledHeight()/w.getScreenHeight()),button);}return true;}
        if(action!=GLFW.GLFW_PRESS||!ready()||!active()||!mc.isWindowActive()||mc.isPaused())return false;
        var w=mc.getWindow();var v=view();double x=v.local(mc.mouseHandler.xpos()*w.getGuiScaledWidth()/w.getScreenWidth()),y=v.local(mc.mouseHandler.ypos()*w.getGuiScaledHeight()/w.getScreenHeight());
        if(dialog!=null){if(button!=0)return false;capturedButtons|=bit;dialog.click(x,y,button);return true;}
        capturedButtons|=bit;if(!menu.click(x,y,button))closeMenu();return true;
    }
    public static boolean key(int key,int action){return ready()&&action==GLFW.GLFW_PRESS&&(dialog!=null?dialog.key(key):menu!=null&&key==GLFW.GLFW_KEY_ESCAPE&&closeMenu());}
    public static boolean scroll(long window,double amount){
        var mc=Minecraft.getInstance();if(window!=mc.getWindow().getWindow()||!ready()||!active()||!mc.isWindowActive()||mc.isPaused())return false;
        if(menu!=null){var v=view();var w=mc.getWindow();menu.scroll(v.local(mc.mouseHandler.xpos()*w.getGuiScaledWidth()/w.getScreenWidth()),v.local(mc.mouseHandler.ypos()*w.getGuiScaledHeight()/w.getScreenHeight()),amount);}return true;
    }
    private static boolean closeMenu(){menu=null;worldMenuTarget=null;return true;}
    public static void render(GuiGraphics output,float partial){
        var mc=Minecraft.getInstance();if(!ready()||!active()||mc.player==null||mc.options.hideGui)return;
        if(!readyDialog.isEmpty())syncReady();
        var v=view();var w=mc.getWindow();int x=(int)v.local(mc.mouseHandler.xpos()*w.getGuiScaledWidth()/w.getScreenWidth()),y=(int)v.local(mc.mouseHandler.ypos()*w.getGuiScaledHeight()/w.getScreenHeight());
        var g=Jx3GuiGraphics.canvas(output,v);
        try{if(menu!=null){if((capturedButtons&1)!=0)menu.drag(x,y,0);menu.render(g,x,y);}if(dialog!=null)dialog.render(g,x,y,partial);}finally{g.flush();}
    }
    static Jx3Layout.Rect menuHit(String label){return menu==null?null:menu.rowHit(label);}
    static Jx3Layout.Rect markHit(int index){return menu==null?null:menu.iconHit(Jx3TeamMarks.sprite(index));}
    static Jx3Layout.Rect dialogButton(boolean positive){return dialog==null?null:dialog.button(positive);}
}
