package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.mixin.MouseInputAccessor;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.HudLayout;
import com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.*;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.nbt.*;
import net.minecraft.world.item.*;
import java.util.*;
import java.util.function.Consumer;
import java.nio.file.Files;
import org.lwjgl.glfw.GLFW;
import static com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgParties.Action.*;

/** Native authority menus and actual managed party lifecycle in the guarded disposable world. */
public final class Jx3PartyAuthorityValidation {
    private static final UUID NONE=new UUID(0,0);
    private static int phase,entered,captured=-1;
    private static ServerPlayer a,b,outsider;
    private static UUID readyToken;
    private static long staleRevision,copper;
    private static List<String> loadout;
    private static void check(boolean value,String message){if(!value)throw new IllegalStateException(message);}
    private static void server(Consumer<ServerPlayer> work)throws Exception{
        var mc=Minecraft.getInstance();mc.getSingleplayerServer().submit(()->{work.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID()));return null;}).get();
    }
    private static void next(int tick){phase++;entered=tick;}
    private static boolean shot(int tick,Consumer<String> shot,String name){if(captured==phase)return true;captured=phase;entered=tick;shot.accept(name);return false;}
    private static Map<String,Object> state(ServerPlayer p){var r=RpgServer.get(p.server);return r.parties.metadata(r,p);}
    private static long revision(ServerPlayer p){return ((Number)state(p).get("revision")).longValue();}
    private static void owns(ServerPlayer viewer,String role,ServerPlayer expected){check(expected.getUUID().toString().equals(state(viewer).get(role)),"Wrong "+role+" owner");}
    private static void action(ServerPlayer p,RpgParties.Action action,UUID target){
        var r=RpgServer.get(p.server);r.parties.request(r,p,new RpgNetwork.PartyAction(action,target,p.getTeam()==null?"":p.getTeam().getName(),revision(p),NONE,0));
    }
    private static void accept(ServerPlayer p){var r=RpgServer.get(p.server);var invite=(Map<?,?>)state(p).get("invitation");r.parties.request(r,p,new RpgNetwork.PartyAction(ACCEPT,NONE,"",0,UUID.fromString((String)invite.get("token")),0));}
    private static ServerPlayer fake(ServerPlayer viewer,String name,int offset){
        var p=new net.minecraftforge.common.util.FakePlayer(viewer.serverLevel(),new com.mojang.authlib.GameProfile(UUID.randomUUID(),name));p.moveTo(viewer.getX()+offset,viewer.getY(),viewer.getZ(),0,0);p.setNoGravity(true);
        viewer.connection.send(new net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket(net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket.Action.ADD_PLAYER,p));viewer.serverLevel().addNewPlayer(p);RpgServer.get(p.server).trainingReset(p);return p;
    }
    private static void pointer(Jx3Layout.Rect box){
        check(box!=null,"Original authority menu row missing");var mc=Minecraft.getInstance();var w=mc.getWindow();var v=Jx3UiMetrics.viewport(w.getGuiScaledWidth(),w.getGuiScaledHeight(),HudSettings.get().uiScale);
        double x=v.screen(box.x()+box.width()/2d),y=v.screen(box.y()+box.height()/2d);var mouse=(MouseInputAccessor)mc.mouseHandler;
        mouse.mirrorMoon$onMove(w.getWindow(),x*w.getScreenWidth()/w.getGuiScaledWidth(),y*w.getScreenHeight()/w.getGuiScaledHeight());
        mouse.mirrorMoon$onPress(w.getWindow(),0,GLFW.GLFW_PRESS,0);mouse.mirrorMoon$onPress(w.getWindow(),0,GLFW.GLFW_RELEASE,0);
    }
    private static void menu(ServerPlayer target){var member=RpgClient.PARTY.stream().filter(m->m.get("uuid").getAsString().equals(target.getUUID().toString())).findFirst().orElseThrow();Jx3PartyUi.member(member,100,80);}
    private static void click(String label){pointer(Jx3PartyUi.menuHit(label));}
    private static void clientOwns(String role,ServerPlayer expected){
        check(expected.getUUID().toString().equals(RpgClient.partyState.get(role).getAsString()),"Client authority stale");
        check(RpgClient.PARTY.stream().filter(m->m.get(role).getAsBoolean()).count()==1,"Authority not unique in member flags");
        check(RpgClient.PARTY.stream().anyMatch(m->m.get(role).getAsBoolean()&&m.get("uuid").getAsString().equals(expected.getUUID().toString())),"Wrong member flag");
    }
    private static void persistence(ServerPlayer p){
        var r=RpgServer.get(p.server);var saved=r.parties.save(new CompoundTag());var loaded=RpgParties.load(saved);
        for(String key:List.of("leader","distributor","marker"))check(state(p).get(key).equals(loaded.metadata(r,p).get(key)),"Save lost "+key);
        var legacy=saved.copy();var entry=legacy.getList("Parties",Tag.TAG_COMPOUND).getCompound(0);entry.remove("Distributor");entry.remove("Marker");
        var legacyState=RpgParties.load(legacy).metadata(r,p);check(legacyState.get("leader").equals(legacyState.get("distributor"))&&legacyState.get("leader").equals(legacyState.get("marker")),"Version 1 legacy default failed");
        check(RpgParties.load(legacy).save(new CompoundTag()).equals(legacy),"Legacy Version 1 changed on roundtrip");
        entry.putUUID("Distributor",outsider.getUUID());entry.putString("Marker","invalid");var sanitized=RpgParties.load(legacy).metadata(r,p);
        check(sanitized.get("leader").equals(sanitized.get("distributor"))&&sanitized.get("leader").equals(sanitized.get("marker")),"Corrupt grant authorized outsider");
    }
    private static void prepare(ServerPlayer p){
        check(p.server.getWorldData().getLevelName().equals("MirrorMoon-JX3-Backpack-Validation"),"Disposable world required");p.closeContainer();p.removeAllEffects();
        if(p.getTeam()!=null)p.server.getScoreboard().removePlayerFromTeam(p.getScoreboardName(),(net.minecraft.world.scores.PlayerTeam)p.getTeam());
        var r=RpgServer.get(p.server);r.trainingReset(p);r.character(p).enabled=true;copper=r.character(p).copper;loadout=List.copyOf(r.character(p).loadout);
        a=fake(p,"JxAuthorityA",2);b=fake(p,"JxAuthorityB",4);outsider=fake(p,"JxRoleOutside",6);r.bags.initialize(p).clearContent();r.bags.get(p).setItem(0,new ItemStack(Items.DIAMOND,17));action(p,INVITE,a.getUUID());
    }
    public static boolean tick(int tick,Consumer<String> screenshot)throws Exception{
        check(tick<1800,"Authority workflow timed out at phase "+phase);if(phase>0&&tick-entered<14)return false;var mc=Minecraft.getInstance();
        switch(phase){
            case 0->{if(tick<15)return false;server(Jx3PartyAuthorityValidation::prepare);mc.setScreen(null);var h=HudSettings.get();h.uiScale=1;h.partyCompact=false;h.parts.get(HudLayout.Part.PARTY).visible=true;h.parts.get(HudLayout.Part.PARTY).x=.15;h.parts.get(HudLayout.Part.PARTY).y=.12;mc.options.guiScale().set(2);mc.resizeDisplay();next(tick);}
            case 1->{server(p->accept(a));next(tick);}
            case 2->{server(p->action(p,INVITE,b.getUUID()));next(tick);}
            case 3->{server(p->accept(b));next(tick);}
            case 4->{check(RpgClient.PARTY.size()==3,"Managed party not synchronized");server(p->{owns(p,"leader",p);owns(p,"distributor",p);owns(p,"marker",p);});menu(a);next(tick);}
            case 5->{if(!shot(tick,screenshot,"jx3-authority-grant-menu-gui2.png"))return false;click("移交分配权限");next(tick);}
            case 6->{server(p->owns(p,"distributor",a));clientOwns("distributor",a);menu(b);click("移交标记权限");next(tick);}
            case 7->{server(p->{owns(p,"marker",b);persistence(p);staleRevision=revision(p);});clientOwns("marker",b);if(!shot(tick,screenshot,"jx3-authority-raid-flags-gui2.png"))return false;server(p->action(a,DISTRIBUTE_RIGHT,b.getUUID()));next(tick);}
            case 8->{server(p->{owns(p,"distributor",b);action(a,DISTRIBUTE_RIGHT,a.getUUID());owns(p,"distributor",b);action(b,MARK_RIGHT,a.getUUID());owns(p,"marker",a);var r=RpgServer.get(p.server);r.parties.request(r,outsider,new RpgNetwork.PartyAction(MARK_RIGHT,outsider.getUUID(),p.getTeam().getName(),revision(p),NONE,0));owns(p,"marker",a);});next(tick);}
            case 9->{server(p->{var r=RpgServer.get(p.server);r.parties.request(r,p,new RpgNetwork.PartyAction(DISTRIBUTE_RIGHT,p.getUUID(),p.getTeam().getName(),staleRevision,NONE,0));owns(p,"distributor",b);action(a,KICK,b.getUUID());check(b.getTeam()==p.getTeam(),"Marker acquired leader kick permission");action(b,READY_START,NONE);check(((Map<?,?>)state(p).get("readyCheck")).isEmpty(),"Distributor acquired ready-check leader permission");});menu(b);next(tick);}
            case 10->{if(!shot(tick,screenshot,"jx3-authority-takeback-menu.png"))return false;click("收回分配权限");next(tick);}
            case 11->{server(p->{owns(p,"distributor",p);owns(p,"marker",a);RpgServer.get(p.server).openDesktop(p,RpgDesktopMenu.BAG);});next(tick);}
            case 12->{check(mc.screen instanceof Jx3DesktopScreen<?>,"Backpack missing");server(p->{p.containerMenu.setCarried(new ItemStack(Items.EMERALD,9));p.containerMenu.broadcastChanges();action(p,PROMOTE,a.getUUID());owns(p,"leader",a);owns(p,"distributor",p);owns(p,"marker",a);});HudSettings.get().partyCompact=true;mc.options.guiScale().set(4);HudSettings.get().uiScale=1.25;mc.resizeDisplay();next(tick);}
            case 13->{menu(b);check(Jx3PartyUi.menuHit("移交分配权限")!=null&&Jx3PartyUi.menuHit("移交标记权限")==null,"Non-leader menu exposes wrong authority");if(!shot(tick,screenshot,"jx3-authority-holder-menu-gui4.png"))return false;click("移交分配权限");next(tick);}
            case 14->{server(p->{owns(p,"distributor",b);persistence(p);action(a,READY_START,NONE);readyToken=UUID.fromString((String)((Map<?,?>)state(p).get("readyCheck")).get("token"));});next(tick);}
            case 15->{check(Jx3PartyUi.dialogButton(true)!=null,"Pending ready prompt missing");pointer(Jx3PartyUi.dialogButton(true));next(tick);}
            case 16->{server(p->{check(RpgServer.get(p.server).parties.readyState(p,p.getUUID())==1,"Ready answer failed");action(a,MARK_RIGHT,b.getUUID());check(((Map<?,?>)state(p).get("readyCheck")).get("token").equals(readyToken.toString()),"Role change restarted roll call");check(RpgServer.get(p.server).parties.readyState(p,p.getUUID())==1,"Role change lost ready answer");});next(tick);}
            case 17->{clientOwns("marker",b);clientOwns("distributor",b);check(mc.screen instanceof Jx3DesktopScreen<?> &&mc.player.containerMenu.getCarried().getCount()==9,"Role action replaced desktop/cursor");if(!shot(tick,screenshot,"jx3-authority-compact-flags-gui4.png"))return false;server(p->{action(a,READY_RESET,NONE);RpgServer.get(p.server).logout(b);b.discard();});next(tick);}
            case 18->{server(p->{owns(p,"distributor",b);owns(p,"marker",b);action(a,DISTRIBUTE_RIGHT,b.getUUID());owns(p,"distributor",b);persistence(p);});HudSettings.get().partyCompact=false;mc.options.guiScale().set(2);HudSettings.get().uiScale=1;mc.resizeDisplay();next(tick);}
            case 19->{clientOwns("marker",b);if(!shot(tick,screenshot,"jx3-authority-offline-flags.png"))return false;server(p->{action(a,KICK,b.getUUID());owns(p,"distributor",a);owns(p,"marker",a);owns(p,"leader",a);});next(tick);}
            case 20->{server(p->{owns(p,"distributor",a);action(a,DISTRIBUTE_RIGHT,outsider.getUUID());owns(p,"distributor",a);check(RpgServer.get(p.server).bags.get(p).getItem(0).getCount()==17&&p.containerMenu.getCarried().getCount()==9,"Roles mutated items");});((Jx3DesktopScreen<?>)mc.screen).onClose();next(tick);}
            case 21->{server(p->{var r=RpgServer.get(p.server);check(r.character(p).copper==copper&&r.character(p).loadout.equals(loadout),"Roles mutated skills/currency");check(RpgBagStorage.itemAddresses().stream().map(r.bags.get(p)::getItem).filter(s->s.is(Items.EMERALD)).mapToInt(ItemStack::getCount).sum()==9,"Cursor item lost on close");action(a,LEAVE,NONE);check(p.getTeam()==null,"Party not dissolved");check(state(p).get("marker").equals("")&&state(p).get("distributor").equals(""),"Disband retained authorities");r.logout(a);a.discard();r.logout(outsider);outsider.discard();});next(tick);}
            case 22->{check(RpgClient.PARTY.isEmpty()&&!Jx3PartyUi.active(),"Disband left client role state");Files.writeString(mc.gameDirectory.toPath().getParent().resolve("build/jx3-party-authority-client-result.txt"),"PASS\nOriginal grant/takeback menus; leader and holder transfer via actual UI; independent leader/distributor/marker flags in raid and compact frames at GUI2/4; stale revision, outsider and former-holder grants rejected; roles cannot kick/start leader ready check; independent grants retained across leadership transfer; role changes preserve active roll call; save/load and legacy Version1 compatibility; invalid saved grants sanitized; offline grants retained; departed holder fallback; shared backpack/cursor/skills/currency conserved; disband cleanup. Integrated server with local FakePlayers and controlled native callbacks, not external TCP or physical mouse acceptance. Loot distribution and target marking gameplay are outside this authority management batch.\n");return true;}
        }
        return false;
    }
}
