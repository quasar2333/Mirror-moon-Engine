package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.client.CursorTargeting;
import com.ultimate_kevin.mirror_moon_engine.mixin.MouseInputAccessor;
import com.ultimate_kevin.mirror_moon_engine.mod.Mod;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.HudLayout;
import com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.*;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.*;
import java.util.*;
import java.util.function.Consumer;
import java.nio.file.Files;
import org.lwjgl.glfw.GLFW;
import static com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgParties.Action.*;

/** Focused original panel + authoritative utility casting workflow in a disposable world. */
public final class Jx3WorldMarkValidation {
    private static final UUID NONE=new UUID(0,0);
    private static int phase,entered,captured=-1;
    private static ServerPlayer member,outsider;
    private static List<String> loadout;
    private static long copper,stale;
    private static Vec3 placed;
    private static void check(boolean ok,String why){if(!ok)throw new IllegalStateException(why+" [phase "+phase+"]");}
    private static void server(Consumer<ServerPlayer> action)throws Exception{var mc=Minecraft.getInstance();mc.getSingleplayerServer().submit(()->{action.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID()));return null;}).get();}
    private static void next(int tick){phase++;entered=tick;}
    private static boolean shot(int tick,Consumer<String> screenshot,String name){if(captured==phase)return true;captured=phase;entered=tick;screenshot.accept(name);return false;}
    private static Map<String,Object> state(ServerPlayer p){var r=RpgServer.get(p.server);return r.parties.metadata(r,p);}
    private static List<?> marks(ServerPlayer p){return (List<?>)state(p).get("worldMarks");}
    private static void party(ServerPlayer p,RpgParties.Action action,UUID who){var r=RpgServer.get(p.server);r.parties.request(r,p,new RpgNetwork.PartyAction(action,who,p.getTeam()==null?"":p.getTeam().getName(),((Number)state(p).get("revision")).longValue(),NONE,0));}
    // Separate same-tick negative cases without changing the production rate limiter.
    private static void unthrottle(ServerPlayer p){try{var r=RpgServer.get(p.server);var method=RpgServer.class.getDeclaredMethod("fighter",net.minecraft.world.entity.LivingEntity.class);method.setAccessible(true);var fighter=method.invoke(r,p);var field=fighter.getClass().getDeclaredField("lastRequest");field.setAccessible(true);field.setLong(fighter,-100);}catch(ReflectiveOperationException e){throw new IllegalStateException(e);}}
    private static void cast(ServerPlayer p,int index,Vec3 point){var r=RpgServer.get(p.server);unthrottle(p);r.worldMark(p,new RpgNetwork.WorldMarkCast(index,p.getTeam()==null?"":p.getTeam().getName(),((Number)state(p).get("revision")).longValue(),point.x,point.y,point.z));unthrottle(p);}
    private static ServerPlayer fake(ServerPlayer viewer,String name,int offset){var p=new net.minecraftforge.common.util.FakePlayer(viewer.serverLevel(),new com.mojang.authlib.GameProfile(UUID.randomUUID(),name));p.moveTo(viewer.getX()+offset,viewer.getY(),viewer.getZ(),0,0);p.setNoGravity(true);viewer.connection.send(new net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket(net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket.Action.ADD_PLAYER,p));viewer.serverLevel().addNewPlayer(p);RpgServer.get(p.server).trainingReset(p);return p;}
    private static void mouse(int button,boolean press){var mc=Minecraft.getInstance();((MouseInputAccessor)mc.mouseHandler).mirrorMoon$onPress(mc.getWindow().getWindow(),button,press?GLFW.GLFW_PRESS:GLFW.GLFW_RELEASE,0);}
    private static void pointer(double gx,double gy){var mc=Minecraft.getInstance();var w=mc.getWindow();((MouseInputAccessor)mc.mouseHandler).mirrorMoon$onMove(w.getWindow(),gx*w.getScreenWidth()/w.getGuiScaledWidth(),gy*w.getScreenHeight()/w.getGuiScaledHeight());}
    private static void click(String section){var r=Jx3WorldMarkUi.hit(section);var mc=Minecraft.getInstance();var v=Jx3UiMetrics.viewport(mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight(),HudSettings.get().uiScale);pointer(v.screen(r.x()+r.width()/2d),v.screen(r.y()+r.height()/2d));mouse(0,true);mouse(0,false);}
    private static void ground(){var mc=Minecraft.getInstance();var w=mc.getWindow();for(double y=.35;y<.7;y+=.05)for(double x=.4;x<.75;x+=.05){pointer(w.getGuiScaledWidth()*x,w.getGuiScaledHeight()*y);var hit=CursorTargeting.groundAtCursor(mc,1);if(hit!=null&&hit.getType()==HitResult.Type.BLOCK&&mc.player.distanceToSqr(hit.getLocation())>4&&mc.player.distanceToSqr(hit.getLocation())<64){placed=hit.getLocation();mouse(0,true);mouse(0,false);return;}}throw new IllegalStateException("No visible ground");}
    private static void prepare(ServerPlayer p){
        check(p.server.getWorldData().getLevelName().equals("MirrorMoon-JX3-Backpack-Validation"),"Disposable world required");p.closeContainer();if(p.getTeam()!=null)p.server.getScoreboard().removePlayerFromTeam(p.getScoreboardName(),(net.minecraft.world.scores.PlayerTeam)p.getTeam());
        p.teleportTo(8.5,90,8.5);for(int x=-12;x<=28;x++)for(int z=-12;z<=28;z++)p.serverLevel().setBlock(new net.minecraft.core.BlockPos(x,89,z),net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(),3);
        var r=RpgServer.get(p.server);r.trainingReset(p);r.character(p).enabled=true;loadout=List.copyOf(r.character(p).loadout);copper=r.character(p).copper;
        member=fake(p,"JxGroundMember",2);outsider=fake(p,"JxGroundOutside",4);r.bags.initialize(p).clearContent();r.bags.get(p).setItem(0,new ItemStack(Items.DIAMOND,17));party(p,INVITE,member.getUUID());
    }
    public static boolean tick(int tick,Consumer<String> screenshot)throws Exception{
        check(tick<1600,"World mark timeout");if(phase>0&&tick-entered<16)return false;var mc=Minecraft.getInstance();
        switch(phase){
            case 0->{if(tick<15)return false;server(Jx3WorldMarkValidation::prepare);mc.setScreen(null);HudSettings.get().partyCompact=false;HudSettings.get().uiScale=1;HudSettings.get().parts.get(HudLayout.Part.PARTY).visible=true;mc.options.guiScale().set(2);mc.resizeDisplay();Mod.pitch=50;Mod.yaw=0;next(tick);}
            case 1->{server(p->{var r=RpgServer.get(p.server);var pending=(Map<?,?>)state(member).get("invitation");r.parties.request(r,member,new RpgNetwork.PartyAction(ACCEPT,NONE,"",0,UUID.fromString((String)pending.get("token")),0));});next(tick);}
            case 2->{check(Jx3WorldMarkUi.allowed(),"Leader panel unavailable");var w=mc.getWindow();var frame=Jx3Hud.rectangle(HudSettings.get(),HudLayout.Part.PARTY,w.getGuiScaledWidth(),w.getGuiScaledHeight());var r=Jx3PartyFrames.worldMark();pointer(frame.x()+(r.x()+r.width()/2d)*frame.scale(),frame.y()+(r.y()+r.height()/2d)*frame.scale());mouse(0,true);mouse(0,false);next(tick);}
            case 3->{check(Jx3WorldMarkUi.open(),"Original raid button failed");if(!shot(tick,screenshot,"jx3-world-mark-original-world.png"))return false;click("Btn_1");check(Jx3WorldMarkUi.aiming()==1,"Original skill button failed");ground();next(tick);}
            case 4->{server(p->{check(marks(p).size()==1&&marks(member).size()==1,"Ground mark not synchronized");check(marks(outsider).isEmpty(),"Private mark leaked");});check(Jx3WorldMarks.current().size()==1&&Jx3WorldMarks.rendered().contains(1),"Ground marker missing");if(!shot(tick,screenshot,"jx3-world-mark-world.png"))return false;click("CheckBox_GatherMark");click("Btn_GatherMark");ground();next(tick);}
            case 5->{if(captured!=phase)server(p->{check(marks(p).size()==2,"Gather replaced world mark");for(int i=2;i<=10;i++)cast(p,i,placed);check(marks(p).size()==11,"Ten world marks unavailable");});if(!shot(tick,screenshot,"jx3-world-mark-original-gather.png"))return false;click("Btn_Clear_Gather");next(tick);}
            case 6->{server(p->{check(marks(p).size()==10,"Clear gather removed world marks");cast(member,0,Vec3.ZERO);check(marks(p).size()==10,"Member cleared world marks");var before=List.copyOf(marks(p));cast(p,20,placed);cast(p,1,new Vec3(Double.NaN,90,8));cast(p,1,new Vec3(10000,90,8));check(marks(p).equals(before),"Invalid request mutated marks");var saved=RpgParties.load(RpgServer.get(p.server).parties.save(new net.minecraft.nbt.CompoundTag()));check(((List<?>)saved.metadata(RpgServer.get(p.server),p).get("worldMarks")).isEmpty(),"Ground marks persisted");cast(p,11,placed);});click("CheckBox_WorldMark");click("Btn_Clear");next(tick);}
            case 7->{server(p->check(marks(p).size()==1&&((Number)((Map<?,?>)marks(p).get(0)).get("index")).intValue()==11,"Clear world removed gather"));server(p->RpgServer.get(p.server).openDesktop(p,RpgDesktopMenu.BAG|RpgDesktopMenu.MAP));mc.options.guiScale().set(4);HudSettings.get().uiScale=1.25;mc.resizeDisplay();next(tick);}
            case 8->{check(mc.screen instanceof Jx3DesktopScreen<?>,"Desktop missing");check(Jx3WorldMarkUi.open(),"Desktop closed nonmodal panel");server(p->{p.containerMenu.setCarried(new ItemStack(Items.EMERALD,9));p.containerMenu.broadcastChanges();});click("CheckBox_GatherMark");next(tick);}
            case 9->{check(mc.player.containerMenu.getCarried().getCount()==9,"Panel consumed cursor item");if(!shot(tick,screenshot,"jx3-world-mark-desktop-map-gui4.png"))return false;click("Btn_GatherMark");check(Jx3WorldMarkUi.aiming()==11,"Gather aim missing behind desktop");check(Jx3WorldMarkUi.key(GLFW.GLFW_KEY_ESCAPE,GLFW.GLFW_PRESS)&&Jx3WorldMarkUi.aiming()<0&&mc.screen!=null,"Escape closed desktop");server(p->{stale=((Number)state(p).get("revision")).longValue();party(p,PROMOTE,member.getUUID());});next(tick);}
            case 10->{check(!Jx3WorldMarkUi.open()&&!Jx3WorldMarkUi.allowed(),"Old leader panel retained");server(p->{var r=RpgServer.get(p.server);unthrottle(p);r.worldMark(p,new RpgNetwork.WorldMarkCast(0,p.getTeam().getName(),stale,0,0,0));check(marks(p).size()==1,"Stale leader cleared marks");cast(member,12,Vec3.ZERO);check(marks(p).isEmpty(),"New leader cannot clear gather");check(r.character(p).loadout.equals(loadout)&&r.character(p).copper==copper&&r.bags.get(p).getItem(0).getCount()==17,"Mark changed gameplay storage");});mc.screen.onClose();next(tick);}
            case 11->{server(p->{party(member,LEAVE,NONE);check(p.getTeam()==null&&marks(p).isEmpty(),"Disband retained marks");var r=RpgServer.get(p.server);check(RpgBagStorage.itemAddresses().stream().map(r.bags.get(p)::getItem).filter(s->s.is(Items.EMERALD)).mapToInt(ItemStack::getCount).sum()==9,"Cursor item lost");r.logout(member);member.discard();r.logout(outsider);outsider.discard();});Files.writeString(mc.gameDirectory.toPath().getParent().resolve("build/jx3-world-mark-client-result.txt"),"PASS\nOriginal WorldMark world/gather pages and RaidPanel button; native mouse buttons and ground ray; server skill preflight, ten positions and independent clears; party-only sync, leader rejection/transfer/stale request, invalid index/NaN/range, transient persistence, GUI2/4, desktop/map coexistence and carried items/loadout/currency conserved. Original world particle effects, instance restrictions, physical hardware and external TCP not covered.\n");return true;}
        }
        return false;
    }
}
