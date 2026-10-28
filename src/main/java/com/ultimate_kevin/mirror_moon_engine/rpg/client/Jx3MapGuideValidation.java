package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.mixin.MouseInputAccessor;
import com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.*;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.*;
import java.util.*;
import java.util.function.Consumer;
import java.nio.file.Files;
import org.lwjgl.glfw.GLFW;

/** One focused native workflow for guide ownership, arrival cleanup, real clicks and original help. */
public final class Jx3MapGuideValidation {
    private static int phase,entered,captured=-1;
    private static ServerPlayer member,outsider;
    private static UUID normal,temp,oldToken;
    private static List<String> loadout;
    private static long copper;
    private static void check(boolean ok,String why){if(!ok)throw new IllegalStateException(why+" [phase "+phase+"]");}
    private static void server(Consumer<ServerPlayer> action)throws Exception{var mc=Minecraft.getInstance();mc.getSingleplayerServer().submit(()->{action.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID()));return null;}).get();}
    private static void next(int tick){phase++;entered=tick;}
    private static boolean shot(int tick,Consumer<String> screenshot,String name){if(captured==phase)return true;captured=phase;entered=tick;screenshot.accept(name);return false;}
    private static List<RpgMapFlags.Flag> flags(ServerPlayer p){return (List<RpgMapFlags.Flag>)RpgServer.get(p.server).mapFlags.snapshot(p).get("flags");}
    private static long revision(ServerPlayer p){return ((Number)RpgServer.get(p.server).mapFlags.snapshot(p).get("revision")).longValue();}
    private static long partyRevision(ServerPlayer p){var r=RpgServer.get(p.server);return ((Number)r.parties.metadata(r,p).get("revision")).longValue();}
    private static void save(ServerPlayer p,UUID id,int type,String name,double x,double z){var r=RpgServer.get(p.server);r.mapFlags.request(r,p,new RpgNetwork.MapFlagAction(RpgMapFlags.Action.SAVE,id,type,name,p.level().dimension().location().toString(),x,z,revision(p),"",0));}
    private static RpgNetwork.MapGuideAction guide(ServerPlayer p,RpgMapFlags.GuideAction action,UUID id){return new RpgNetwork.MapGuideAction(action,id,p.level().dimension().location().toString(),revision(p),p.getTeam()==null?"":p.getTeam().getName(),partyRevision(p));}
    private static Jx3MiddleMapScreen map(){var mc=Minecraft.getInstance();check(mc.screen instanceof Jx3DesktopScreen<?>,"Desktop missing");return (Jx3MiddleMapScreen)((Jx3DesktopScreen<?>)mc.screen).window(RpgDesktopMenu.MAP);}
    private static void pointer(double gx,double gy){var mc=Minecraft.getInstance();var w=mc.getWindow();((MouseInputAccessor)mc.mouseHandler).mirrorMoon$onMove(w.getWindow(),gx*w.getScreenWidth()/w.getGuiScaledWidth(),gy*w.getScreenHeight()/w.getGuiScaledHeight());}
    private static void mouse(int button){var mc=Minecraft.getInstance();var a=(MouseInputAccessor)mc.mouseHandler;long w=mc.getWindow().getWindow();a.mirrorMoon$onPress(w,button,GLFW.GLFW_PRESS,0);a.mirrorMoon$onPress(w,button,GLFW.GLFW_RELEASE,0);}
    private static void pointer(com.ultimate_kevin.mirror_moon_engine.rpg.client.Jx3Layout.Rect r){pointer(r.x()+r.width()/2d,r.y()+r.height()/2d);}
    private static void click(String section){var r=map().editor().hit(section);pointer(map().screenCoordinate(r.x()+r.width()/2d),map().screenCoordinate(r.y()+r.height()/2d));mouse(0);}
    private static ServerPlayer fake(ServerPlayer viewer,String name){var p=new net.minecraftforge.common.util.FakePlayer(viewer.serverLevel(),new com.mojang.authlib.GameProfile(UUID.randomUUID(),name));p.moveTo(10,90,10,0,0);p.setNoGravity(true);viewer.serverLevel().addNewPlayer(p);RpgServer.get(p.server).trainingReset(p);return p;}
    public static boolean tick(int tick,Consumer<String> screenshot)throws Exception{
        check(tick<1800,"Guide timeout");if(phase>0&&tick-entered<20)return false;var mc=Minecraft.getInstance();
        switch(phase){
            case 0->{if(tick<15)return false;server(p->{check(p.server.getWorldData().getLevelName().equals("MirrorMoon-JX3-Backpack-Validation"),"Disposable world required");p.closeContainer();if(p.getTeam()!=null)p.server.getScoreboard().removePlayerFromTeam(p.getScoreboardName(),(net.minecraft.world.scores.PlayerTeam)p.getTeam());
                for(int x=-12;x<=50;x++)for(int z=-12;z<=28;z++)p.serverLevel().setBlock(new net.minecraft.core.BlockPos(x,89,z),net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(),3);
                p.teleportTo(p.serverLevel(),8.5,90,8.5,-90,0);var r=RpgServer.get(p.server);r.trainingReset(p);r.character(p).enabled=true;loadout=List.copyOf(r.character(p).loadout);copper=r.character(p).copper;check(flags(p).isEmpty(),"Unexpected annotations");
                r.bags.initialize(p).clearContent();r.bags.get(p).setItem(0,new ItemStack(Items.DIAMOND,17));save(p,RpgMapFlags.NEW,1,"营地",28.5,8.5);
                member=fake(p,"JxGuideMember");outsider=fake(p,"JxGuideOther");r.parties.request(r,p,new RpgNetwork.PartyAction(RpgParties.Action.INVITE,member.getUUID(),"",0,RpgMapFlags.NEW,0));
            });mc.setScreen(null);HudSettings.get().uiScale=1;mc.options.guiScale().set(2);mc.resizeDisplay();next(tick);}
            case 1->{server(p->{var r=RpgServer.get(p.server);normal=flags(p).get(0).id();save(p,RpgMapFlags.NEW,11,"临时点",36.5,8.5);
                var invitation=(Map<?,?>)r.parties.metadata(r,member).get("invitation");r.parties.request(r,member,new RpgNetwork.PartyAction(RpgParties.Action.ACCEPT,RpgMapFlags.NEW,"",0,UUID.fromString((String)invitation.get("token")),0));
                r.mapFlags.guideRequest(r,outsider,guide(outsider,RpgMapFlags.GuideAction.TRACK,normal));check(r.mapFlags.guide(outsider)==null,"Cross-owner flag tracked");
            });next(tick);}
            case 2->{server(p->{var r=RpgServer.get(p.server);temp=flags(p).stream().filter(f->f.type()==11).findFirst().orElseThrow().id();save(p,RpgMapFlags.NEW,2,"同地常驻",36.5,8.5);
                r.openDesktop(p,RpgDesktopMenu.MAP|RpgDesktopMenu.BAG);p.containerMenu.setCarried(new ItemStack(Items.EMERALD,9));p.containerMenu.broadcastChanges();});next(tick);}
            case 3->{if(captured!=phase){pointer(map().markerHit(28.5,8.5));mouse(1);check(map().editor()!=null,"Editor missing");click("CheckBox_3");check(map().editor().preview().type()==3,"Live preview missing");server(p->check(flags(p).stream().filter(f->f.id().equals(normal)).findFirst().orElseThrow().type()==1,"Preview saved without confirmation"));var r=map().editor().hit("Image_Help");pointer(map().screenCoordinate(r.x()+r.width()/2d),map().screenCoordinate(r.y()+r.height()/2d));}
                if(!shot(tick,screenshot,"jx3-map-guide-original-help-preview.png"))return false;click("Btn_Close");pointer(map().markerHit(28.5,8.5));mouse(0);next(tick);}
            case 4->{check(Jx3MapGuide.current()!=null&&Jx3MapGuide.current().flag().id().equals(normal),"Map click did not start guide");oldToken=Jx3MapGuide.current().token();mc.screen.onClose();next(tick);}
            case 5->{if(tick-entered<45)return false;if(!shot(tick,screenshot,"jx3-map-guide-original-navigator.png"))return false;server(p->{check(RpgServer.get(p.server).mapFlags.guide(p)!=null,"Guide missing on server");save(p,normal,1,"新营地",28.5,8.5);});next(tick);}
            case 6->{check(Jx3MapGuide.current().flag().name().equals("新营地"),"Guide rename not synced");pointer(Jx3MapGuide.closeHit());mouse(0);next(tick);}
            case 7->{server(p->check(RpgServer.get(p.server).mapFlags.guide(p)==null&&flags(p).size()==3,"Cancel deleted mark or retained guide"));check(Jx3MapGuide.current()==null,"Client cancel stale");Jx3MiddleMapScreen.openAt(36.5,8.5);next(tick);}
            case 8->{if(captured!=phase){check(Math.abs(map().centerX()-36.5)<.01,"Open guide map failed to focus");pointer(map().markerHit(36.5,8.5));mouse(0);check(map().nearFlags()!=null,"Overlapping flags skipped selector");var hover=map().nearFlags().iconHit(Jx3MapFlags.sprite(11));pointer(map().screenCoordinate(hover.x()+hover.width()/2d),map().screenCoordinate(hover.y()+hover.height()/2d));}if(!shot(tick,screenshot,"jx3-map-guide-overlapping-flags.png"))return false;
                var r=map().nearFlags().iconHit(Jx3MapFlags.sprite(11));check(r!=null,"Temporary flag menu entry missing");pointer(map().screenCoordinate(r.x()+r.width()/2d),map().screenCoordinate(r.y()+r.height()/2d));mouse(0);next(tick);}
            case 9->{check(Jx3MapGuide.current()!=null&&Jx3MapGuide.current().flag().id().equals(temp),"Near-list selection did not track temporary");mc.screen.onClose();mc.options.guiScale().set(4);HudSettings.get().uiScale=1.25;mc.resizeDisplay();server(p->{var r=RpgServer.get(p.server);r.mapFlags.guideRequest(r,p,guide(p,RpgMapFlags.GuideAction.CANCEL,oldToken));check(r.mapFlags.guide(p)!=null,"Old cancel cleared new destination");});next(tick);}
            case 10->{if(tick-entered<45)return false;if(!shot(tick,screenshot,"jx3-map-guide-gui4.png"))return false;server(p->p.teleportTo(36.5,90,8.5));next(tick);}
            case 11->{server(p->{var r=RpgServer.get(p.server);check(r.mapFlags.guide(p)==null,"Arrival retained guide");check(flags(p).size()==2&&flags(p).stream().noneMatch(f->f.id().equals(temp)),"Arrival did not remove only the tracked temporary flag");r.mapFlags.guideRequest(r,p,guide(p,RpgMapFlags.GuideAction.TRACK,normal));});next(tick);}
            case 12->{server(p->p.teleportTo(28.5,90,8.5));next(tick);}
            case 13->{server(p->{var r=RpgServer.get(p.server);check(r.mapFlags.guide(p)==null&&flags(p).size()==2,"Permanent flag removed on arrival");r.mapFlags.request(r,p,new RpgNetwork.MapFlagAction(RpgMapFlags.Action.GATHER_SAVE,RpgMapFlags.NEW,-1,"集结点",p.level().dimension().location().toString(),42.5,8.5,revision(p),p.getTeam().getName(),partyRevision(p)));
                r.mapFlags.guideRequest(r,member,guide(member,RpgMapFlags.GuideAction.TRACK_GATHER,RpgMapFlags.NEW));check(r.mapFlags.guide(member)!=null,"Member cannot follow gather point");r.mapFlags.guideRequest(r,outsider,guide(outsider,RpgMapFlags.GuideAction.TRACK_GATHER,RpgMapFlags.NEW));check(r.mapFlags.guide(outsider)==null,"Outsider can follow gather point");});next(tick);}
            case 14->{Jx3MapGuide.track(RpgMapFlags.NEW,true);next(tick);}
            case 15->{check(Jx3MapGuide.current()!=null&&Jx3MapGuide.current().flag().type()==-1,"Gather guide sync failed");if(!shot(tick,screenshot,"jx3-map-guide-gather.png"))return false;server(p->p.teleportTo(42.5,90,8.5));next(tick);}
            case 16->{server(p->{var r=RpgServer.get(p.server);check(r.mapFlags.guide(p)==null&&r.parties.mapGatherTarget(p)!=null,"Gather arrival deleted shared mark");r.mapFlags.guideRequest(r,p,guide(p,RpgMapFlags.GuideAction.TRACK,normal));});next(tick);}
            case 17->{server(p->{var r=RpgServer.get(p.server);r.mapFlags.request(r,p,new RpgNetwork.MapFlagAction(RpgMapFlags.Action.DELETE,normal,1,"新营地",p.level().dimension().location().toString(),28.5,8.5,revision(p),"",0));});next(tick);}
            case 18->{server(p->{var r=RpgServer.get(p.server);check(r.mapFlags.guide(p)==null&&flags(p).size()==1,"Deleted flag retained guide");check(r.character(p).loadout.equals(loadout)&&r.character(p).copper==copper&&r.bags.get(p).getItem(0).getCount()==17,"Guide changed skills/items/currency");check(RpgBagStorage.itemAddresses().stream().map(r.bags.get(p)::getItem).filter(s->s.is(Items.EMERALD)).mapToInt(ItemStack::getCount).sum()==9,"Cursor items lost");r.logout(member);member.discard();r.logout(outsider);outsider.discard();});
                mc.options.guiScale().set(2);HudSettings.get().uiScale=1;mc.resizeDisplay();mc.setScreen(new MotionBoard());next(tick);}
            case 19->{if(!shot(tick,screenshot,"jx3-map-guide-original-tween-keyframes.png"))return false;
                Files.writeString(mc.gameDirectory.toPath().getParent().resolve("build/jx3-map-guide-client-result.txt"),"PASS\nOriginal editor preview/help, real map left-click guide, original TrackingTip/Navigator frames, rename sync, cancel preserves marks, overlapping picker, stale cancel token rejection, temporary-only arrival cleanup, permanent/gather retention, member/outsider ownership, delete cancellation, GUI2/4, skill/item/currency conservation. Original TrackingTip source tween loaded, slide/alpha/close-button/exit keyframes rendered; overlapping-list normal/hover frames27/28 rendered. Original PSS particles, external TCP, physical hardware input and customer Windows are not covered.\n");return true;}
        }return false;
    }
    private static final class MotionBoard extends Jx3ScaledScreen {
        MotionBoard(){super(net.minecraft.network.chat.Component.literal("原版追踪动画关键帧"));}
        @Override protected void initContents(){}
        @Override protected int minimumCanvasWidth(){return 600;}
        @Override protected int minimumCanvasHeight(){return 350;}
        @Override protected void renderContents(net.minecraft.client.gui.GuiGraphics g,int mx,int my,float partial){
            g.fill(0,0,width,height,0xF0212E34);
            g.drawString(Jx3UiSkin.font(18),"TrackingTip 原配置关键帧（固定时间采样）",18,10,0xFFFFFFFF,false);
            var tween=Jx3UiSkin.tween("tracking_tip");check(tween.duration("Handle_TrackTarget_In")==250,"Original tween unavailable");
            double[] ages={0,50,100,200,400,550};
            for(int i=0;i<ages.length;i++){
                int y=38+i*27;double age=ages[i];
                g.drawString(Jx3UiSkin.font(18),"滑入 "+(int)age+"ms",18,y+5,0xFFE8E8E8,false);
                g.fill(250,y,251,y+23,0x4060D8E8);
                Jx3MapGuide.drawStrip(g,"追踪目标·演示营地",250,y,age,tween.sample("Handle_TrackTarget_In",age).alpha(),"Image_Normal","normal",true);
            }
            for(int i=0;i<4;i++){
                int y=208+i*27;double exit=i*100;
                g.drawString(Jx3UiSkin.font(18),"淡出 "+(int)exit+"ms",18,y+5,0xFFE8E8E8,false);
                Jx3MapGuide.drawStrip(g,"追踪目标·演示营地",250,y,1000,tween.sample("Wnd_Track_Out",exit).alpha(),"Image_Normal","normal",false);
            }
        }
    }

}
