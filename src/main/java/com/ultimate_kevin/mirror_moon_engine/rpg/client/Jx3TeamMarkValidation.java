package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.client.TargetContextOverlay;
import com.ultimate_kevin.mirror_moon_engine.mixin.MouseInputAccessor;
import com.ultimate_kevin.mirror_moon_engine.mod.Mod;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.HudLayout;
import com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.*;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.item.*;
import java.util.*;
import java.util.function.Consumer;
import java.nio.file.Files;
import org.lwjgl.glfw.GLFW;
import static com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgParties.Action.*;

/** A single native party marking workflow; no external player is contacted. */
public final class Jx3TeamMarkValidation {
    private static final UUID NONE=new UUID(0,0);
    private static int phase,entered,captured=-1;
    private static ServerPlayer a,b,outsider;
    private static Pig target,far;
    private static long stale,copper;
    private static List<String> loadout;
    private static void check(boolean ok,String why){if(!ok)throw new IllegalStateException(why);}
    private static void server(Consumer<ServerPlayer> action)throws Exception{var mc=Minecraft.getInstance();mc.getSingleplayerServer().submit(()->{action.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID()));return null;}).get();}
    private static void next(int tick){phase++;entered=tick;}
    private static boolean shot(int tick,Consumer<String> screenshot,String name){if(captured==phase)return true;captured=phase;entered=tick;screenshot.accept(name);return false;}
    private static Map<String,Object> state(ServerPlayer p){var r=RpgServer.get(p.server);return r.parties.metadata(r,p);}
    private static void request(ServerPlayer p,RpgParties.Action action,UUID who,int index){var r=RpgServer.get(p.server);r.parties.request(r,p,new RpgNetwork.PartyAction(action,who,p.getTeam()==null?"":p.getTeam().getName(),((Number)state(p).get("revision")).longValue(),NONE,index));}
    private static int mark(ServerPlayer viewer,UUID who){for(var raw:(List<?>)state(viewer).get("teamMarks")){var m=(Map<?,?>)raw;if(m.get("target").equals(who.toString()))return ((Number)m.get("index")).intValue();}return 0;}
    private static void accept(ServerPlayer p){var r=RpgServer.get(p.server);var pending=(Map<?,?>)state(p).get("invitation");r.parties.request(r,p,new RpgNetwork.PartyAction(ACCEPT,NONE,"",0,UUID.fromString((String)pending.get("token")),0));}
    private static ServerPlayer fake(ServerPlayer viewer,String name,int offset){var p=new net.minecraftforge.common.util.FakePlayer(viewer.serverLevel(),new com.mojang.authlib.GameProfile(UUID.randomUUID(),name));p.moveTo(viewer.getX()+offset,viewer.getY(),viewer.getZ(),0,0);p.setNoGravity(true);viewer.connection.send(new net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket(net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket.Action.ADD_PLAYER,p));viewer.serverLevel().addNewPlayer(p);RpgServer.get(p.server).trainingReset(p);return p;}
    private static Pig pig(ServerPlayer p,double offset){var entity=EntityType.PIG.create(p.serverLevel());check(entity!=null,"Pig creation failed");entity.moveTo(p.getX()+offset,p.getY(),p.getZ()+3,0,0);entity.setNoAi(true);entity.setNoGravity(true);entity.setInvulnerable(true);entity.setCustomName(net.minecraft.network.chat.Component.literal("团队标记目标"));p.serverLevel().addFreshEntity(entity);return entity;}
    private static net.minecraft.world.entity.Entity local(net.minecraft.world.entity.Entity entity){var result=Minecraft.getInstance().level.getEntity(entity.getId());check(result!=null&&result.getUUID().equals(entity.getUUID()),"Target not synchronized");return result;}
    private static void pointer(Jx3Layout.Rect hit,boolean click){check(hit!=null,"Original mark control missing at phase "+phase);var mc=Minecraft.getInstance();var w=mc.getWindow();var v=Jx3UiMetrics.viewport(w.getGuiScaledWidth(),w.getGuiScaledHeight(),HudSettings.get().uiScale);var mouse=(MouseInputAccessor)mc.mouseHandler;double x=v.screen(hit.x()+hit.width()/2d),y=v.screen(hit.y()+hit.height()/2d);mouse.mirrorMoon$onMove(w.getWindow(),x*w.getScreenWidth()/w.getGuiScaledWidth(),y*w.getScreenHeight()/w.getGuiScaledHeight());if(click){mouse.mirrorMoon$onPress(w.getWindow(),0,GLFW.GLFW_PRESS,0);mouse.mirrorMoon$onPress(w.getWindow(),0,GLFW.GLFW_RELEASE,0);}}
    private static void targetMenu(){TargetContextOverlay.show(local(target));check(TargetContextOverlay.open(),"World popup missing");check(Jx3PartyUi.menuHit("标记目标")!=null,"World mark parent missing at phase "+phase);pointer(Jx3PartyUi.menuHit("标记目标"),true);check(Jx3PartyUi.worldTargetOpen(),"Pointer motion closed world menu at phase "+phase);}
    private static void memberMenu(ServerPlayer member){var data=RpgClient.PARTY.stream().filter(m->m.get("uuid").getAsString().equals(member.getUUID().toString())).findFirst().orElseThrow();Jx3PartyUi.member(data,100,100);pointer(Jx3PartyUi.menuHit("标记目标"),true);}
    private static void selected(){check(Mod.lockOnTarget!=null&&Mod.lockOnTarget.getUUID().equals(target.getUUID()),"Mark changed selected target");check(target.getUUID().equals(Jx3TargetMarkers.renderedTarget()),"Gold selection effect disappeared");}
    private static void prepare(ServerPlayer p){check(p.server.getWorldData().getLevelName().equals("MirrorMoon-JX3-Backpack-Validation"),"Disposable world required");p.closeContainer();if(p.getTeam()!=null)p.server.getScoreboard().removePlayerFromTeam(p.getScoreboardName(),(net.minecraft.world.scores.PlayerTeam)p.getTeam());var r=RpgServer.get(p.server);r.trainingReset(p);r.character(p).enabled=true;copper=r.character(p).copper;loadout=List.copyOf(r.character(p).loadout);a=fake(p,"JxMarkA",2);b=fake(p,"JxMarkB",4);outsider=fake(p,"JxMarkOutside",6);target=pig(p,5);far=pig(p,120);r.bags.initialize(p).clearContent();r.bags.get(p).setItem(0,new ItemStack(Items.DIAMOND,17));request(p,INVITE,a.getUUID(),0);}
    public static boolean tick(int tick,Consumer<String> screenshot)throws Exception{
        check(tick<2000,"Mark workflow timed out at phase "+phase);if(phase>0&&tick-entered<16)return false;var mc=Minecraft.getInstance();
        switch(phase){
            case 0->{if(tick<15)return false;server(Jx3TeamMarkValidation::prepare);mc.setScreen(null);var h=HudSettings.get();h.uiScale=1;h.partyCompact=false;h.targetLine=true;h.targetMarkerNpc=true;h.parts.get(HudLayout.Part.PARTY).visible=true;h.parts.get(HudLayout.Part.PARTY).x=.05;h.parts.get(HudLayout.Part.PARTY).y=.3;mc.options.guiScale().set(2);mc.resizeDisplay();next(tick);}
            case 1->{server(p->accept(a));next(tick);}
            case 2->{server(p->request(p,INVITE,b.getUUID(),0));next(tick);}
            case 3->{server(p->accept(b));next(tick);}
            case 4->{check(RpgClient.PARTY.size()==3&&Jx3PartyUi.canMark(),"Managed marking authority missing");Mod.lockOnTarget=local(target);targetMenu();next(tick);}
            case 5->{for(int i=1;i<=10;i++)check(Jx3PartyUi.markHit(i)!=null,"Original mark row "+i+" missing");if(!shot(tick,screenshot,"jx3-team-mark-original-menu.png"))return false;pointer(Jx3PartyUi.markHit(1),true);next(tick);}
            case 6->{server(p->{check(mark(p,target.getUUID())==1&&mark(a,target.getUUID())==1&&mark(b,target.getUUID())==1,"Mark not shared with party");check(mark(outsider,target.getUUID())==0,"Private party mark leaked");stale=((Number)state(p).get("revision")).longValue();});check(Jx3TeamMarks.index(target.getUUID())==1&&Jx3TeamMarks.rendered().contains(target.getUUID()),"World mark not rendered");selected();check(target.getUUID().equals(RpgWorldRenderer.renderedLineTarget()),"Existing target line lost");if(!shot(tick,screenshot,"jx3-team-mark-target-world-gui2.png"))return false;HudSettings.get().targetLine=false;next(tick);}
            case 7->{selected();check(RpgWorldRenderer.renderedLineTarget()==null&&Jx3TeamMarks.rendered().contains(target.getUUID()),"Line toggle affected mark");if(!shot(tick,screenshot,"jx3-team-mark-line-off.png"))return false;HudSettings.get().targetLine=true;memberMenu(a);pointer(Jx3PartyUi.markHit(2),true);next(tick);}
            case 8->{server(p->check(mark(p,a.getUUID())==2&&mark(p,target.getUUID())==1,"Teammate mark replaced unrelated target"));if(!shot(tick,screenshot,"jx3-team-mark-raid.png"))return false;server(p->RpgServer.get(p.server).openDesktop(p,RpgDesktopMenu.BAG));next(tick);}
            case 9->{check(mc.screen instanceof Jx3DesktopScreen<?>,"Backpack absent");server(p->{p.containerMenu.setCarried(new ItemStack(Items.EMERALD,9));p.containerMenu.broadcastChanges();});HudSettings.get().partyCompact=true;HudSettings.get().uiScale=1.25;mc.options.guiScale().set(4);mc.resizeDisplay();Jx3PartyUi.playerOptions(90,100);pointer(Jx3PartyUi.menuHit("标记目标"),true);pointer(Jx3PartyUi.markHit(3),true);next(tick);}
            case 10->{check(Jx3TeamMarks.index(mc.player.getUUID())==3,"Self mark failed");selected();check(mc.player.containerMenu.getCarried().getCount()==9,"Marking consumed cursor item");if(!shot(tick,screenshot,"jx3-team-mark-self-compact-gui4.png"))return false;server(p->request(p,MARK_RIGHT,a.getUUID(),0));next(tick);}
            case 11->{check(!Jx3PartyUi.canMark(),"Former marker kept authority");TargetContextOverlay.show(local(target));check(Jx3PartyUi.menuHit("标记目标")==null,"Unauthorized mark menu remains");TargetContextOverlay.close();server(p->{request(p,MARK_TARGET,target.getUUID(),4);check(mark(p,target.getUUID())==1,"Leader bypassed granted mark authority");request(b,MARK_TARGET,target.getUUID(),4);check(mark(p,target.getUUID())==1,"Ordinary member marked");request(outsider,MARK_TARGET,target.getUUID(),4);check(mark(p,target.getUUID())==1,"Outsider changed mark");request(a,MARK_TARGET,target.getUUID(),10);});next(tick);}
            case 12->{check(Jx3TeamMarks.index(target.getUUID())==10,"Assigned marker update not synchronized");if(!shot(tick,screenshot,"jx3-team-mark-delegated.png"))return false;server(p->{request(a,MARK_TARGET,target.getUUID(),11);check(mark(p,target.getUUID())==10,"Invalid mark accepted");var r=RpgServer.get(p.server);r.parties.request(r,p,new RpgNetwork.PartyAction(MARK_TARGET,target.getUUID(),p.getTeam().getName(),stale,NONE,1));check(mark(p,target.getUUID())==10,"Old menu applied");});next(tick);}
            case 13->{server(p->{request(a,MARK_TARGET,far.getUUID(),4);check(mark(p,far.getUUID())==0,"Distant target marked");var saved=RpgParties.load(RpgServer.get(p.server).parties.save(new net.minecraft.nbt.CompoundTag()));check(((List<?>)saved.metadata(RpgServer.get(p.server),p).get("teamMarks")).isEmpty(),"Transient target IDs persisted");});next(tick);}
            case 14->{server(p->request(a,MARK_TARGET,target.getUUID(),0));next(tick);}
            case 15->{check(Jx3TeamMarks.index(target.getUUID())==0&&!Jx3TeamMarks.rendered().contains(target.getUUID()),"Cleared world mark remains");selected();server(p->request(a,MARK_RIGHT,p.getUUID(),0));next(tick);}
            case 16->{check(Jx3PartyUi.canMark(),"Returned authority missing");targetMenu();next(tick);}
            case 17->{check(Jx3PartyUi.worldTargetOpen(),"Backpack frame reset closed world menu");if(!shot(tick,screenshot,"jx3-team-mark-backpack-menu.png"))return false;pointer(Jx3PartyUi.markHit(2),true);next(tick);}
            case 18->{server(p->check(mark(p,target.getUUID())==2&&mark(p,a.getUUID())==0,"Reassigned icon did not release prior entity"));targetMenu();next(tick);}
            case 19->{check(Jx3PartyUi.worldTargetOpen(),"Backpack closed none menu before click");pointer(Jx3PartyUi.menuHit(Jx3UiSkin.originalText("STR_MARK_TARGET_NONE","")),true);next(tick);}
            case 20->{check(Jx3TeamMarks.index(target.getUUID())==0,"Original none menu failed");server(p->request(p,MARK_TARGET,b.getUUID(),5));next(tick);}
            case 21->{check(Jx3TeamMarks.index(b.getUUID())==5,"Member mark not present");server(p->{RpgServer.get(p.server).logout(b);b.discard();});next(tick);}
            case 22->{check(Jx3TeamMarks.index(b.getUUID())==0,"Logged-out target kept mark");server(p->request(p,MARK_TARGET,target.getUUID(),6));next(tick);}
            case 23->{check(Jx3TeamMarks.index(target.getUUID())==6,"Cleanup target mark absent");server(p->target.discard());next(tick);}
            case 24->{if(tick-entered<30)return false;check(Jx3TeamMarks.index(target.getUUID())==0,"Removed entity retained stale mark");server(p->{var r=RpgServer.get(p.server);check(r.bags.get(p).getItem(0).getCount()==17&&p.containerMenu.getCarried().getCount()==9,"Marking mutated inventory");check(r.character(p).copper==copper&&r.character(p).loadout.equals(loadout),"Marking mutated skill backend or currency");request(p,KICK,b.getUUID(),0);});((Jx3DesktopScreen<?>)mc.screen).onClose();next(tick);}
            case 25->{server(p->{request(a,LEAVE,NONE,0);check(p.getTeam()==null&&((List<?>)state(p).get("teamMarks")).isEmpty(),"Disband retained marks");var r=RpgServer.get(p.server);check(RpgBagStorage.itemAddresses().stream().map(r.bags.get(p)::getItem).filter(s->s.is(Items.EMERALD)).mapToInt(ItemStack::getCount).sum()==9,"Close lost cursor item");r.logout(a);a.discard();r.logout(outsider);outsider.discard();far.discard();});next(tick);}
            case 26->{check(RpgClient.PARTY.isEmpty(),"Disband not synchronized");Files.writeString(mc.gameDirectory.toPath().getParent().resolve("build/jx3-team-mark-client-result.txt"),"PASS\nTen original centered icon menu; actual target/member/self mark packets; party-only snapshots; original HUD/compact/raid slots; overhead originals; selection gold brackets and target line preserved and independently toggled; GUI2/4 over backpack with held items; authority transfer and old/non-holder/outsider/invalid/range rejection; original none menu; index reassignment; transient persistence; logout/removal/disband cleanup; inventory/skills/currency conserved. Integrated server/FakePlayers and controlled native callbacks, not external TCP or physical mouse acceptance. World attachment uses original 2D icons; original title-effect particles not yet ported.\n");return true;}
        }
        return false;
    }
}
