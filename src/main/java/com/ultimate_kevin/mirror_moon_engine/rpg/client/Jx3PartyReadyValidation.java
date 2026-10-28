package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.mixin.MouseInputAccessor;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.HudLayout;
import com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.*;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.*;
import java.util.*;
import java.util.function.Consumer;
import java.nio.file.Files;
import org.lwjgl.glfw.GLFW;
import static com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgParties.Action.*;

/** One native ready-check flow, actual server members and UI replies; no external players are contacted. */
public final class Jx3PartyReadyValidation {
    private static int phase,entered,captured=-1;
    private static final UUID NONE=new UUID(0,0);
    private static ServerPlayer a,b,outsider;
    private static UUID oldToken,newToken;
    private static long copper;
    private static List<String> loadout;
    private static void check(boolean value,String message){if(!value)throw new IllegalStateException(message);}
    private static void server(Consumer<ServerPlayer> work)throws Exception{
        var mc=Minecraft.getInstance();mc.getSingleplayerServer().submit(()->{work.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID()));return null;}).get();
    }
    private static void next(int tick){phase++;entered=tick;}
    private static boolean shot(int tick,Consumer<String> shot,String name){if(captured==phase)return true;captured=phase;entered=tick;shot.accept(name);return false;}
    private static Map<String,Object> state(ServerPlayer p){return RpgServer.get(p.server).parties.metadata(RpgServer.get(p.server),p);}
    private static UUID token(ServerPlayer p){return UUID.fromString((String)((Map<?,?>)state(p).get("readyCheck")).get("token"));}
    private static void action(ServerPlayer p,RpgParties.Action action,UUID target,UUID token){
        var r=RpgServer.get(p.server);var m=state(p);r.parties.request(r,p,new RpgNetwork.PartyAction(action,target,p.getTeam()==null?"":p.getTeam().getName(),((Number)m.get("revision")).longValue(),token,0));
    }
    private static void accept(ServerPlayer p){var invite=(Map<?,?>)state(p).get("invitation");action(p,ACCEPT,NONE,UUID.fromString((String)invite.get("token")));}
    private static ServerPlayer fake(ServerPlayer viewer,String name,int offset){
        var p=new net.minecraftforge.common.util.FakePlayer(viewer.serverLevel(),new com.mojang.authlib.GameProfile(UUID.randomUUID(),name));p.moveTo(viewer.getX()+offset,viewer.getY(),viewer.getZ(),0,0);p.setNoGravity(true);
        viewer.connection.send(new net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket(net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket.Action.ADD_PLAYER,p));
        viewer.serverLevel().addNewPlayer(p);RpgServer.get(p.server).trainingReset(p);return p;
    }
    private static void pointer(Jx3Layout.Rect r,boolean click){
        check(r!=null,"Original control missing");var mc=Minecraft.getInstance();var w=mc.getWindow();var v=Jx3UiMetrics.viewport(w.getGuiScaledWidth(),w.getGuiScaledHeight(),HudSettings.get().uiScale);
        double x=v.screen(r.x()+r.width()/2d),y=v.screen(r.y()+r.height()/2d);var mouse=(MouseInputAccessor)mc.mouseHandler;
        mouse.mirrorMoon$onMove(w.getWindow(),x*w.getScreenWidth()/w.getGuiScaledWidth(),y*w.getScreenHeight()/w.getGuiScaledHeight());
        if(click){mouse.mirrorMoon$onPress(w.getWindow(),0,GLFW.GLFW_PRESS,0);mouse.mirrorMoon$onPress(w.getWindow(),0,GLFW.GLFW_RELEASE,0);}
    }
    private static void menu(String label,boolean click){pointer(Jx3PartyUi.menuHit(label),click);}
    private static void options(){Jx3PartyUi.options(50,50);menu("团队就位确认",false);}
    private static int ready(ServerPlayer viewer,ServerPlayer member){return RpgServer.get(viewer.server).parties.readyState(viewer,member.getUUID());}
    private static void prepare(ServerPlayer p){
        check(p.server.getWorldData().getLevelName().equals("MirrorMoon-JX3-Backpack-Validation"),"Disposable world required");
        p.closeContainer();p.removeAllEffects();if(p.getTeam()!=null)p.server.getScoreboard().removePlayerFromTeam(p.getScoreboardName(),(net.minecraft.world.scores.PlayerTeam)p.getTeam());
        var r=RpgServer.get(p.server);r.trainingReset(p);r.character(p).enabled=true;copper=r.character(p).copper;loadout=List.copyOf(r.character(p).loadout);
        a=fake(p,"JxReadyA",2);b=fake(p,"JxReadyB",4);outsider=fake(p,"JxReadyOutside",6);r.bags.initialize(p).clearContent();r.bags.get(p).setItem(0,new ItemStack(Items.DIAMOND,17));action(p,INVITE,a.getUUID(),NONE);
    }
    public static boolean tick(int tick,Consumer<String> screenshot)throws Exception{
        check(tick<1500,"Ready-check workflow timed out at phase "+phase);if(phase>0&&tick-entered<14)return false;var mc=Minecraft.getInstance();
        switch(phase){
            case 0->{if(tick<15)return false;server(Jx3PartyReadyValidation::prepare);mc.setScreen(null);var h=HudSettings.get();h.uiScale=1;h.partyCompact=false;h.parts.get(HudLayout.Part.PARTY).visible=true;h.parts.get(HudLayout.Part.PARTY).x=.15;h.parts.get(HudLayout.Part.PARTY).y=.12;mc.options.guiScale().set(2);mc.resizeDisplay();next(tick);}
            case 1->{server(p->accept(a));next(tick);}
            case 2->{server(p->action(p,INVITE,b.getUUID(),NONE));next(tick);}
            case 3->{server(p->accept(b));next(tick);}
            case 4->{check(RpgClient.PARTY.size()==3,"Actual managed party not synchronized");options();next(tick);}
            case 5->{if(!shot(tick,screenshot,"jx3-party-ready-menu.png"))return false;menu("开始就位确认",true);next(tick);}
            case 6->{if(!shot(tick,screenshot,"jx3-party-ready-start-confirm.png"))return false;pointer(Jx3PartyUi.dialogButton(true),true);next(tick);}
            case 7->{server(p->{oldToken=token(p);check(ready(p,p)==1&&ready(p,a)==0&&ready(p,b)==0,"Initiator/awaiting states wrong");action(a,READY_NO,NONE,oldToken);action(b,READY_YES,NONE,oldToken);});next(tick);}
            case 8->{server(p->check(ready(p,a)==2&&ready(p,b)==1,"Member answers not authoritative"));if(!shot(tick,screenshot,"jx3-party-ready-member-states.png"))return false;options();next(tick);}
            case 9->{menu("重置就位确认",true);next(tick);}
            case 10->{server(p->{check(((Map<?,?>)state(p).get("readyCheck")).isEmpty(),"Reset retained ready session");action(a,READY_START,NONE,NONE);check(((Map<?,?>)state(p).get("readyCheck")).isEmpty(),"Non-leader started ready check");action(p,READY_START,NONE,NONE);newToken=token(p);check(!newToken.equals(oldToken),"New round reused identity");});next(tick);}
            case 11->{server(p->{action(a,READY_YES,NONE,oldToken);check(ready(p,a)==0,"Old dialog answered new round");var m=state(p);RpgServer.get(p.server).parties.request(RpgServer.get(p.server),outsider,new RpgNetwork.PartyAction(READY_YES,p.getUUID(),p.getTeam().getName(),((Number)m.get("revision")).longValue(),newToken,0));check(ready(p,p)==1&&ready(p,a)==0,"Outsider changed readiness");action(b,READY_RESET,NONE,NONE);check(token(p).equals(newToken),"Member reset leader check");});next(tick);}
            case 12->{server(p->{action(a,READY_YES,b.getUUID(),newToken);check(ready(p,a)==1&&ready(p,b)==0,"Reply applied to requested target rather than sender");});next(tick);}
            case 13->{server(p->{action(a,READY_NO,NONE,newToken);check(ready(p,a)==1,"Duplicate answer overwrote accepted reply");action(p,PROMOTE,a.getUUID(),NONE);check(((Map<?,?>)state(p).get("readyCheck")).isEmpty(),"Leadership change left stale ready session");RpgServer.get(p.server).openDesktop(p,RpgDesktopMenu.BAG);});next(tick);}
            case 14->{check(mc.screen instanceof Jx3DesktopScreen<?>,"Backpack desktop missing");server(p->{p.containerMenu.setCarried(new ItemStack(Items.EMERALD,9));p.containerMenu.broadcastChanges();action(a,READY_START,NONE,NONE);});next(tick);}
            case 15->{check(Jx3PartyUi.dialogButton(true)!=null&&mc.screen instanceof Jx3DesktopScreen<?> &&mc.player.containerMenu.getCarried().getCount()==9,"Ready prompt replaced desktop/cursor");if(!shot(tick,screenshot,"jx3-party-ready-recipient-gui2.png"))return false;pointer(Jx3PartyUi.dialogButton(false),true);next(tick);}
            case 16->{server(p->check(ready(p,p)==2,"Not-ready UI answer failed"));check(!Jx3PartyUi.active(),"Answered prompt remained");if(!shot(tick,screenshot,"jx3-party-ready-declined.png"))return false;server(p->action(a,READY_START,NONE,NONE));mc.options.guiScale().set(4);HudSettings.get().uiScale=1.25;mc.resizeDisplay();next(tick);}
            case 17->{check(Jx3PartyUi.dialogButton(true)!=null,"New round did not prompt recipient");if(!shot(tick,screenshot,"jx3-party-ready-recipient-gui4.png"))return false;pointer(Jx3PartyUi.dialogButton(true),true);next(tick);}
            case 18->{server(p->{check(ready(p,p)==1,"Ready UI answer failed");var r=RpgServer.get(p.server);var loaded=RpgParties.load(r.parties.save(new net.minecraft.nbt.CompoundTag()));check(((Map<?,?>)loaded.metadata(r,p).get("readyCheck")).isEmpty(),"Transient readiness persisted into saved party");action(b,READY_YES,NONE,token(p));});next(tick);}
            case 19->{server(p->{check(ready(p,b)==1,"Final participant could not answer");var r=RpgServer.get(p.server);r.logout(b);b.discard();check(ready(p,b)==0,"Logout kept stale ready status");});next(tick);}
            case 20->{if(!shot(tick,screenshot,"jx3-party-ready-offline.png"))return false;server(p->{action(a,READY_RESET,NONE,NONE);check(((Map<?,?>)state(p).get("readyCheck")).isEmpty(),"Leader reset failed");check(p.containerMenu.getCarried().getCount()==9&&RpgServer.get(p.server).bags.get(p).getItem(0).getCount()==17,"Ready workflow mutated inventory");});((Jx3DesktopScreen<?>)mc.screen).onClose();next(tick);}
            case 21->{server(p->{var r=RpgServer.get(p.server);check(r.character(p).copper==copper&&r.character(p).loadout.equals(loadout),"Ready workflow changed skills or money");check(RpgBagStorage.itemAddresses().stream().map(r.bags.get(p)::getItem).filter(s->s.is(Items.EMERALD)).mapToInt(ItemStack::getCount).sum()==9,"Final desktop close lost carried item");action(a,KICK,b.getUUID(),NONE);});next(tick);}
            case 22->{server(p->{action(a,LEAVE,NONE,NONE);check(p.getTeam()==null,"Final party did not dissolve");var r=RpgServer.get(p.server);r.logout(a);a.discard();r.logout(outsider);outsider.discard();});next(tick);}
            case 23->{check(RpgClient.PARTY.isEmpty()&&!Jx3PartyUi.active(),"Disband left roster/dialog state");Files.writeString(mc.gameDirectory.toPath().getParent().resolve("build/jx3-party-ready-client-result.txt"),"PASS\nOriginal start/reset submenu and rich confirmation text; managed 3-member server roster; leader initiation; pending/ready/not-ready states; actual client negative/positive replies over shared backpack at GUI2/4; old token, outsider, non-leader and duplicate replies rejected; sender-owned answers; leadership invalidation; offline reset; transient save/load; inventory/cursor/skill-loadout/currency conserved; disband cleanup. Integrated server and controlled native callbacks, not external TCP or physical mouse acceptance.\n");return true;}
        }
        return false;
    }
}
