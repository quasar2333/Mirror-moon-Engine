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
import static com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgMapFlags.Action.*;

/** Narrow disposable-world regression: original editor, saves, sharing, permissions and UI input. */
public final class Jx3MapFlagValidation {
    private static int phase,entered,captured=-1;
    private static ServerPlayer member,outsider;
    private static List<String> loadout;
    private static long copper;
    private static double clickX,clickY;
    private static UUID first;
    private static void check(boolean ok,String why){if(!ok)throw new IllegalStateException(why+" [phase "+phase+"]");}
    private static void server(Consumer<ServerPlayer> action)throws Exception{var mc=Minecraft.getInstance();mc.getSingleplayerServer().submit(()->{action.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID()));return null;}).get();}
    private static void next(int tick){phase++;entered=tick;}
    private static boolean shot(int tick,Consumer<String> screenshot,String name){if(captured==phase)return true;captured=phase;entered=tick;screenshot.accept(name);return false;}
    private static List<RpgMapFlags.Flag> flags(ServerPlayer p){return (List<RpgMapFlags.Flag>)RpgServer.get(p.server).mapFlags.snapshot(p).get("flags");}
    private static long revision(ServerPlayer p){return ((Number)RpgServer.get(p.server).mapFlags.snapshot(p).get("revision")).longValue();}
    private static long partyRevision(ServerPlayer p){var r=RpgServer.get(p.server);return ((Number)r.parties.metadata(r,p).get("revision")).longValue();}
    private static List<?> ground(ServerPlayer p){var r=RpgServer.get(p.server);return (List<?>)r.parties.metadata(r,p).get("worldMarks");}
    private static RpgNetwork.MapFlagAction request(ServerPlayer p,RpgMapFlags.Action action,UUID id,int type,double x,double z){return new RpgNetwork.MapFlagAction(action,id,type,"营地",p.level().dimension().location().toString(),x,z,revision(p),p.getTeam()==null?"":p.getTeam().getName(),partyRevision(p));}
    private static void action(ServerPlayer p,RpgMapFlags.Action action,UUID id,int type,double x,double z){var r=RpgServer.get(p.server);r.mapFlags.request(r,p,request(p,action,id,type,x,z));}
    private static Jx3MiddleMapScreen map(){var mc=Minecraft.getInstance();check(mc.screen instanceof Jx3DesktopScreen<?>,"Desktop missing");return (Jx3MiddleMapScreen)((Jx3DesktopScreen<?>)mc.screen).window(RpgDesktopMenu.MAP);}
    private static void pointer(double gx,double gy){var mc=Minecraft.getInstance();var w=mc.getWindow();((MouseInputAccessor)mc.mouseHandler).mirrorMoon$onMove(w.getWindow(),gx*w.getScreenWidth()/w.getGuiScaledWidth(),gy*w.getScreenHeight()/w.getGuiScaledHeight());}
    private static void mouse(int button){var mc=Minecraft.getInstance();var a=(MouseInputAccessor)mc.mouseHandler;long window=mc.getWindow().getWindow();a.mirrorMoon$onPress(window,button,GLFW.GLFW_PRESS,0);a.mirrorMoon$onPress(window,button,GLFW.GLFW_RELEASE,0);}
    private static void click(String section){check(map().editor()!=null,"Editor missing");var r=map().editor().hit(section);pointer(map().screenCoordinate(r.x()+r.width()/2d),map().screenCoordinate(r.y()+r.height()/2d));mouse(0);}
    private static void open(double fx,double fy){var r=map().mapBounds();clickX=r.x()+r.width()*fx;clickY=r.y()+r.height()*fy;pointer(clickX,clickY);mouse(1);check(map().editor()!=null,"Map right click failed");}
    private static void reopen(){pointer(clickX,clickY);mouse(1);check(map().editor()!=null,"Saved flag edit failed");}
    private static ServerPlayer fake(ServerPlayer viewer,String name){var p=new net.minecraftforge.common.util.FakePlayer(viewer.serverLevel(),new com.mojang.authlib.GameProfile(UUID.randomUUID(),name));p.moveTo(viewer.getX()+2,viewer.getY(),viewer.getZ(),0,0);p.setNoGravity(true);viewer.serverLevel().addNewPlayer(p);RpgServer.get(p.server).trainingReset(p);return p;}
    public static boolean tick(int tick,Consumer<String> screenshot)throws Exception{
        check(tick<1800,"Map flag timeout");if(phase>0&&tick-entered<16)return false;var mc=Minecraft.getInstance();
        switch(phase){
            case 0->{if(tick<15)return false;server(p->{check(p.server.getWorldData().getLevelName().equals("MirrorMoon-JX3-Backpack-Validation"),"Disposable world required");p.closeContainer();if(p.getTeam()!=null)p.server.getScoreboard().removePlayerFromTeam(p.getScoreboardName(),(net.minecraft.world.scores.PlayerTeam)p.getTeam());
                p.teleportTo(8.5,90,8.5);for(int x=-12;x<=28;x++)for(int z=-12;z<=28;z++)p.serverLevel().setBlock(new net.minecraft.core.BlockPos(x,89,z),net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(),3);
                var r=RpgServer.get(p.server);r.trainingReset(p);r.character(p).enabled=true;loadout=List.copyOf(r.character(p).loadout);copper=r.character(p).copper;check(flags(p).isEmpty(),"Unexpected existing annotation data");
                r.bags.initialize(p).clearContent();r.bags.get(p).setItem(0,new ItemStack(Items.DIAMOND,17));member=fake(p,"JxMapFlagMember");outsider=fake(p,"JxMapFlagOther");
                r.parties.request(r,p,new RpgNetwork.PartyAction(RpgParties.Action.INVITE,member.getUUID(),"",0,RpgMapFlags.NEW,0));
            });mc.setScreen(null);HudSettings.get().uiScale=1;mc.options.guiScale().set(2);mc.resizeDisplay();next(tick);}
            case 1->{server(p->{var r=RpgServer.get(p.server);var invite=(Map<?,?>)r.parties.metadata(r,member).get("invitation");r.parties.request(r,member,new RpgNetwork.PartyAction(RpgParties.Action.ACCEPT,RpgMapFlags.NEW,"",0,UUID.fromString((String)invite.get("token")),0));r.openDesktop(p,RpgDesktopMenu.MAP|RpgDesktopMenu.BAG);});next(tick);}
            case 2->{if(captured!=phase){open(.56,.54);check(Jx3ScreenMovement.typing(mc.screen),"Map name focus missing");click("CheckBox_1");mc.screen.charTyped('营',0);mc.screen.charTyped('地',0);}if(!shot(tick,screenshot,"jx3-map-flag-original-normal.png"))return false;click("Btn_Send");next(tick);}
            case 3->{server(p->{check(flags(p).size()==1&&flags(member).size()==1&&flags(outsider).isEmpty(),"Share isolation failed");var f=flags(p).get(0);check(f.type()==1&&f.name().equals("营地"),"Name/type mismatch");first=f.id();});check(Jx3MapFlags.current().size()==1,"Personal snapshot missing");open(.62,.45);click("CheckBox_L2");click("Btn_Save");next(tick);}
            case 4->{if(captured!=phase){server(p->{check(flags(p).size()==2,"Temporary save failed");action(p,SAVE,RpgMapFlags.NEW,12,30,20);});reopen();}if(!shot(tick,screenshot,"jx3-map-flag-temp-editor.png"))return false;click("Btn_Close");next(tick);}
            case 5->{if(captured!=phase){server(p->{check(flags(p).size()==2,"Duplicate temporary flag accepted");var r=RpgServer.get(p.server);var loaded=RpgMapFlags.load(r.mapFlags.save(new net.minecraft.nbt.CompoundTag()));check(((List<?>)loaded.snapshot(p).get("flags")).size()==1&&((List<?>)loaded.snapshot(member).get("flags")).size()==1,"Permanent save or temporary exclusion failed");action(p,SAVE,first,1,Double.NaN,0);});open(.5,.5);click("CheckBox_TeamMark");mc.screen.charTyped('集',0);mc.screen.charTyped('结',0);}if(!shot(tick,screenshot,"jx3-map-flag-original-gather.png"))return false;click("Btn_Save_T");next(tick);}
            case 6->{server(p->{check(flags(p).size()==2,"Nonfinite coordinate accepted");check(ground(p).size()==1&&ground(member).size()==1&&ground(outsider).isEmpty(),"Gather party sync failed");action(member,GATHER_DELETE,RpgMapFlags.NEW,-1,0,0);});mc.options.guiScale().set(4);HudSettings.get().uiScale=1.25;mc.resizeDisplay();next(tick);}
            case 7->{if(captured!=phase){server(p->{check(ground(p).size()==1,"Nonleader cleared gather");var r=RpgServer.get(p.server);var stale=request(p,GATHER_DELETE,RpgMapFlags.NEW,-1,0,0);r.mapFlags.request(r,p,new RpgNetwork.MapFlagAction(stale.action(),stale.id(),stale.type(),stale.name(),stale.dimension(),0,0,stale.flagsRevision(),stale.party(),stale.partyRevision()-1));p.containerMenu.setCarried(new ItemStack(Items.EMERALD,9));p.containerMenu.broadcastChanges();});open(.45,.4);click("Btn_Delete_L");check(map().desktopModal(),"Clear confirmation is not modal");}if(!shot(tick,screenshot,"jx3-map-flag-clear-confirm-gui4.png"))return false;mc.screen.keyPressed(GLFW.GLFW_KEY_ESCAPE,0,0);click("Btn_Close");next(tick);}
            case 8->{server(p->{check(ground(p).size()==1&&flags(p).size()==2,"Stale gather/cancel mutated state");action(p,GATHER_SAVE,first,1,8.5,8.5);});check(mc.player.containerMenu.getCarried().getCount()==9,"Editor consumed cursor item");next(tick);}
            case 9->{server(p->{check(flags(p).size()==1&&flags(p).get(0).type()==12&&ground(p).size()==1,"Personal to gather conversion duplicated flag");action(p,CLEAR_TEMP,RpgMapFlags.NEW,0,0,0);});next(tick);}
            case 10->{if(captured!=phase)server(p->{check(flags(p).isEmpty()&&flags(member).size()==1,"Category clear crossed player ownership");action(p,GATHER_SAVE,RpgMapFlags.NEW,-1,10000,10000);});if(!shot(tick,screenshot,"jx3-map-flag-map-gui4.png"))return false;next(tick);}
            case 11->{server(p->{check(ground(p).size()==1,"Out of range gather replaced existing");action(p,GATHER_DELETE,RpgMapFlags.NEW,-1,0,0);});next(tick);}
            case 12->{server(p->{check(ground(p).isEmpty(),"Gather delete failed");action(p,SAVE,RpgMapFlags.NEW,13,12,12);});next(tick);}
            case 13->{server(p->{var r=RpgServer.get(p.server);check(flags(p).size()==1,"Temporary setup failed");r.mapFlags.logout(p);check(flags(p).isEmpty(),"Logout retained temporary flag");check(r.character(p).loadout.equals(loadout)&&r.character(p).copper==copper&&r.bags.get(p).getItem(0).getCount()==17,"Map annotation changed gameplay state");r.logout(member);member.discard();r.logout(outsider);outsider.discard();});mc.screen.onClose();next(tick);}
            case 14->{server(p->{var r=RpgServer.get(p.server);check(RpgBagStorage.itemAddresses().stream().map(r.bags.get(p)::getItem).filter(s->s.is(Items.EMERALD)).mapToInt(ItemStack::getCount).sum()==9,"Cursor item lost on close");});Files.writeString(mc.gameDirectory.toPath().getParent().resolve("build/jx3-map-flags-client-result.txt"),"PASS\nOriginal map editor normal/team pages, right click and naming, party-only share, temporary uniqueness/non-persistence/logout, permanent reload, NaN rejection, gather leader/stale/range checks, personal-to-gather conversion, clear cancel/ownership, GUI2/4, native font/name focus and carried items/loadout/currency conservation. Ground particle effects, navigation, external TCP and physical IME are not covered.\n");return true;}
        }return false;
    }
}
