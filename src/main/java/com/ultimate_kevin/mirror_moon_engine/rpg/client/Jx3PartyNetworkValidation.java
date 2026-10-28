package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.client.TargetContextOverlay;
import com.ultimate_kevin.mirror_moon_engine.config.Config;
import com.ultimate_kevin.mirror_moon_engine.mod.Mod;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.*;
import net.minecraft.client.*;
import net.minecraft.client.gui.screens.*;
import net.minecraft.client.multiplayer.*;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import java.net.*;
import java.nio.file.*;
import java.util.*;
import org.lwjgl.glfw.GLFW;

/** Owned installed clients and real Forge loopback only; never included in the release. */
@net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid="mirror_moon_engine",value=Dist.CLIENT)
public final class Jx3PartyNetworkValidation {
    private static final String PEER="Jx3PartyPeer",SKILL="mirror_moon_engine:party50/heal";
    private static int stage,wait,total,statusAttempts,statusStarted;
    private static boolean done,connecting;
    private static ServerData destination;
    private static ServerStatusPinger pinger;
    private static UUID hostId;
    private static Object retainedMenu;
    private static double walkX,walkZ;
    private static float yaw;
    private static Path root(){return Path.of(System.getProperty("mirrorMoon.jx3PartyNetworkRoot")).toAbsolutePath().normalize();}
    private static String read(String name)throws Exception{var p=root().resolve(name);return Files.isRegularFile(p)?Files.readString(p).strip():"";}
    private static void write(String name,String value)throws Exception{Files.createDirectories(root());Files.writeString(root().resolve(name),value);}
    private static void check(boolean value,String text){if(!value)throw new IllegalStateException(text);}
    private static void next(int value){stage=value;wait=0;}
    private static void shot(String name){var mc=Minecraft.getInstance();Screenshot.grab(mc.gameDirectory,name,mc.getMainRenderTarget(),ignored->{});}
    private static boolean flag(String key){return RpgClient.partyState.has(key)&&RpgClient.partyState.get(key).getAsBoolean();}
    private static String leader(){return RpgClient.partyState.has("leader")?RpgClient.partyState.get("leader").getAsString():"";}
    private static com.google.gson.JsonObject member(UUID id){return RpgClient.PARTY.stream().filter(m->m.get("uuid").getAsString().equals(id.toString())).findFirst().orElseThrow();}
    private static void pointer(double x,double y){var mc=Minecraft.getInstance();var w=mc.getWindow();var mouse=(com.ultimate_kevin.mirror_moon_engine.mixin.MouseInputAccessor)mc.mouseHandler;mouse.mirrorMoon$onMove(w.getWindow(),x*w.getScreenWidth()/w.getGuiScaledWidth(),y*w.getScreenHeight()/w.getGuiScaledHeight());mouse.mirrorMoon$onMove(w.getWindow(),x*w.getScreenWidth()/w.getGuiScaledWidth(),y*w.getScreenHeight()/w.getGuiScaledHeight());}
    private static void mouse(int button,boolean down){var mc=Minecraft.getInstance();((com.ultimate_kevin.mirror_moon_engine.mixin.MouseInputAccessor)mc.mouseHandler).mirrorMoon$onPress(mc.getWindow().getWindow(),button,down?GLFW.GLFW_PRESS:GLFW.GLFW_RELEASE,0);}
    private static Jx3Layout.Rect screen(Jx3Layout.Rect r){check(r!=null,"Original party control missing at stage "+stage);var mc=Minecraft.getInstance();var w=mc.getWindow();var v=Jx3UiMetrics.viewport(w.getGuiScaledWidth(),w.getGuiScaledHeight(),HudSettings.get().uiScale);return new Jx3Layout.Rect(v.pixel(r.x()),v.pixel(r.y()),Math.max(1,v.pixel(r.width())),Math.max(1,v.pixel(r.height())));}
    private static void menu(String label){Jx3MainbarValidation.click(screen(Jx3PartyUi.menuHit(label)),0);}
    private static void confirm(boolean positive){Jx3MainbarValidation.click(screen(Jx3PartyUi.dialogButton(positive)),0);}
    private static void memberClick(UUID id,int button){
        var mc=Minecraft.getInstance();var cell=Jx3PartyFrames.cell(member(id).get("slot").getAsInt());var w=mc.getWindow();var rect=Jx3Hud.rectangle(HudSettings.get(),HudLayout.Part.PARTY,w.getGuiScaledWidth(),w.getGuiScaledHeight());
        Jx3Tooltip.dismiss();Jx3MainbarValidation.click(new Jx3Layout.Rect((int)(rect.x()+cell.x()*rect.scale()),(int)(rect.y()+cell.y()*rect.scale()),(int)(cell.width()*rect.scale()),(int)(cell.height()*rect.scale())),button);
    }
    private static void invite(){
        var mc=Minecraft.getInstance();var peer=mc.level.players().stream().filter(p->p.getScoreboardName().equals(PEER)).findFirst().orElseThrow();
        pointer(4,mc.getWindow().getGuiScaledHeight()/2d);TargetContextOverlay.show(peer);var hit=Jx3TargetContextMenu.actionRectangle(3);Jx3MainbarValidation.click(new Jx3Layout.Rect(hit.x(),hit.y(),hit.width(),hit.height()),0);
    }
    private static void controls(){var mc=Minecraft.getInstance();Mod.enabled=true;Config.GSON.instance().controlMode=com.ultimate_kevin.mirror_moon_engine.client.ControlMode.TRADITIONAL;HudSettings.get().parts.get(HudLayout.Part.PARTY).visible=true;HudSettings.get().numberKeys=true;HudSettings.get().actionBarPage=1;}
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event){
        String mode=System.getProperty("mirrorMoon.jx3PartyNetwork","");if(mode.isEmpty()||done||!Boolean.getBoolean("mirrorMoon.productionValidation")||event.phase!=TickEvent.Phase.END)return;
        var mc=Minecraft.getInstance();mc.setWindowActive(true);mc.options.pauseOnLostFocus=false;
        try{check(++total<4800,"Party TCP timeout at stage "+stage);if(mode.equals("host"))host();else if(mode.equals("peer"))peer();else throw new IllegalStateException(mode);}
        catch(Throwable failure){done=true;com.mojang.logging.LogUtils.getLogger().error("Party TCP failed stage="+stage,failure);try{write(mode+"-result.txt","FAIL stage="+stage+": "+failure);shot("jx3-party50-"+mode+"-failure.png");}catch(Exception ignored){}mc.stop();}
    }
    private static void host()throws Exception{
        var mc=Minecraft.getInstance();var server=mc.getSingleplayerServer();if(mc.player==null||server==null||!RpgClient.connected())return;wait++;
        if(stage==0&&wait>=100){
            check(Jx3UiSkin.hudReady()&&Jx3PartyUi.ready(),"Embedded original party UI did not load");
            check(server.getWorldData().getLevelName().equals("MirrorMoon-JX3-Backpack-Validation")&&RpgNetwork.protocolVersion().equals("32"),"Not the owned protocol32 fixture");controls();mc.options.guiScale().set(2);mc.resizeDisplay();hostId=mc.player.getUUID();
            server.submit(()->{var p=server.getPlayerList().getPlayer(hostId);var board=server.getScoreboard();if(p.getTeam()!=null)board.removePlayerFromTeam(p.getScoreboardName(),(net.minecraft.world.scores.PlayerTeam)p.getTeam());var r=RpgServer.get(server);var skill=new SkillDefinition();skill.id=SKILL;skill.name="队伍技能验证";skill.targetMode=SkillDefinition.TargetMode.ALLY;skill.requireFacing=false;skill.range=32;skill.cooldownTicks=0;skill.participatesInGcd=false;skill.costs.clear();skill.effects.get(0).type=SkillDefinition.EffectType.HEAL;skill.effects.get(0).recipient=SkillDefinition.Recipient.TARGETS;skill.effects.get(0).amount=3;skill.effects.get(0).coefficient=0;skill.effects.get(0).canCrit=false;try{r.library.publish(skill,r.library.revision(SKILL));}catch(java.io.IOException ex){throw new java.io.UncheckedIOException(ex);}check(r.reload(),"Party skill reload failed");r.character(p).loadout.set(0,SKILL);r.character(p).copper=777;r.trainingReset(p);r.syncProgress(p);return null;}).get();
            int port;try(var socket=new ServerSocket(0,1,InetAddress.getByName("127.0.0.1"))){port=socket.getLocalPort();}
            server.submit(()->{server.setUsesAuthentication(false);try{server.getConnection().startTcpServerListener(InetAddress.getByName("127.0.0.1"),port);}catch(java.io.IOException ex){throw new java.io.UncheckedIOException(ex);}return null;}).get();write("port.txt",Integer.toString(port));write("host-stage.txt","listening");next(1);
        }
        if(stage==1&&server.getPlayerList().getPlayerByName(PEER)!=null){
            server.submit(()->{var p=server.getPlayerList().getPlayerByName(PEER);var owner=server.getPlayerList().getPlayer(hostId);check(!p.connection.connection.isMemoryConnection(),"Peer used memory connection");if(p.getTeam()!=null)server.getScoreboard().removePlayerFromTeam(p.getScoreboardName(),(net.minecraft.world.scores.PlayerTeam)p.getTeam());p.teleportTo(owner.serverLevel(),owner.getX()+2,owner.getY(),owner.getZ(),0,0);p.setHealth(10);var r=RpgServer.get(server);r.character(p).copper=333;r.syncProgress(p);r.sendParty(owner);r.sendParty(p);return null;}).get();write("host-stage.txt","ready");next(2);
        }
        if(stage==2&&read("peer-stage.txt").equals("bag_ready")&&wait>20){invite();write("host-stage.txt","first_invite");next(3);}
        if(stage==3&&read("peer-stage.txt").equals("declined")){check(RpgClient.PARTY.isEmpty(),"Decline joined the host");invite();write("host-stage.txt","second_invite");next(4);}
        if(stage==4&&RpgClient.PARTY.size()==2&&read("peer-stage.txt").equals("accepted")){check(leader().equals(hostId.toString()),"Inviter is not leader");memberClick(hostId,1);next(5);}
        if(stage==5&&wait==8)menu("转为团队");
        if(stage==5&&wait==16){shot("jx3-party50-host-raid-confirm-gui2.png");confirm(true);next(6);}
        if(stage==6&&flag("raid")&&wait>12){var peer=server.getPlayerList().getPlayerByName(PEER);memberClick(peer.getUUID(),1);next(7);}
        if(stage==7&&wait==8){var r=screen(Jx3PartyUi.menuHit("移动至小队"));pointer(r.x()+r.width()/2d,r.y()+r.height()/2d);}
        if(stage==7&&wait==16){shot("jx3-party50-host-original-group-child-gui2.png");menu("队伍五");next(8);}
        if(stage==8&&wait>12){var peer=server.getPlayerList().getPlayerByName(PEER);if(member(peer.getUUID()).get("slot").getAsInt()!=20)return;memberClick(peer.getUUID(),0);check(Mod.lockOnTarget!=null&&Mod.lockOnTarget.getUUID().equals(peer.getUUID()),"Moved raid cell did not select teammate");Jx3PresetValidation.key(GLFW.GLFW_KEY_1,true);Jx3PresetValidation.key(GLFW.GLFW_KEY_1,false);write("host-stage.txt","moved");next(9);}
        if(stage==9&&wait>25&&read("peer-stage.txt").equals("healed")){var peer=server.getPlayerList().getPlayerByName(PEER);check(peer.getHealth()==13,"Custom ally skill did not heal actual TCP player");mc.options.guiScale().set(4);mc.resizeDisplay();memberClick(peer.getUUID(),1);next(10);}
        if(stage==10&&wait==8){shot("jx3-party50-host-member-menu-gui4.png");menu("移交队长");}
        if(stage==10&&wait==16){confirm(true);next(11);}
        if(stage==11&&!leader().equals(hostId.toString())&&wait>15){
            var peer=server.getPlayerList().getPlayerByName(PEER);check(leader().equals(peer.getUUID().toString()),"Promotion did not synchronize");RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.PartyAction(RpgParties.Action.KICK,peer.getUUID(),RpgClient.partyState.get("team").getAsString(),RpgClient.partyState.get("revision").getAsLong(),new UUID(0,0),0));write("host-stage.txt","promoted");next(12);
        }
        if(stage==12&&read("peer-stage.txt").equals("left")&&RpgClient.PARTY.isEmpty()){
            server.submit(()->{var r=RpgServer.get(server);var owner=server.getPlayerList().getPlayer(hostId);var peer=server.getPlayerList().getPlayerByName(PEER);check(owner.getTeam()==null&&peer.getTeam()==null,"Leave did not remove actual scoreboard alliance");check(r.character(owner).copper==777&&r.character(peer).copper==333&&r.character(owner).loadout.get(0).equals(SKILL),"Party action changed currencies or custom skill slot");check(r.parties.save(new net.minecraft.nbt.CompoundTag()).getList("Parties",10).isEmpty(),"Dissolved party survived SavedData");return null;}).get();write("host-stage.txt","verified");next(13);
        }
        if(stage==13&&read("peer-result.txt").startsWith("PASS")&&server.getPlayerList().getPlayerByName(PEER)==null){write("host-result.txt","PASS\nProtocol32 actual Forge loopback host/peer/status/handshake. Native player invite menu and peer decline/accept; original member popup/group child/five source labels atGUI2/4; actual raid conversion, sparse slot20, teammate click and existing custom ally-key skill heal10to13; leader promotion and rejected former-leader kick; leave cancel/confirmation and scoreboard/SavedData dissolution. Wallets and skill binding preserved. Physical hardware, real-account authentication and complete native party/loot/assistant/social features are not claimed.\n");done=true;mc.stop();}
    }
    private static void peer()throws Exception{
        var mc=Minecraft.getInstance();
        if(!connecting){
            if(mc.getOverlay()!=null||!(mc.screen instanceof TitleScreen||mc.screen!=null&&mc.screen.getClass().getSimpleName().equals("AccessibilityOnboardingScreen"))||++wait<40||read("port.txt").isEmpty())return;
            if(destination==null){check(++statusAttempts<=3,"Forge status query did not complete");statusStarted=wait;int port=Integer.parseInt(read("port.txt"));check(port>0&&port<65536,"Invalid port");destination=new ServerData("队伍联机验证","127.0.0.1:"+port,false);pinger=new ServerStatusPinger();pinger.pingServer(destination,()->{});return;}
            pinger.tick();if(destination.ping<0){if(wait-statusStarted>=100){pinger.removeAll();destination=null;}return;}check(destination.forgeData!=null,"Actual status did not identify Forge");write("status.txt","PASS actual Forge loopback status ping="+destination.ping+", attempts="+statusAttempts);pinger.removeAll();connecting=true;ConnectScreen.startConnecting(mc.screen,mc,ServerAddress.parseString(destination.ip),destination,false);wait=0;return;
        }
        check(!(mc.screen instanceof DisconnectedScreen),"TCP login disconnected");if(mc.player==null||!RpgClient.connected())return;
        check(mc.getSingleplayerServer()==null&&!mc.getConnection().getConnection().isMemoryConnection()&&mc.getConnection().getConnection().getRemoteAddress() instanceof InetSocketAddress a&&a.getAddress().isLoopbackAddress(),"Peer not actual loopback TCP");wait++;
        if(stage==0&&read("host-stage.txt").equals("ready")){check(Jx3UiSkin.hudReady()&&Jx3PartyUi.ready(),"Peer embedded original party UI did not load");controls();mc.options.guiScale().set(2);mc.resizeDisplay();mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player));next(1);}
        if(stage==1&&wait>15&&mc.screen instanceof Jx3BackpackScreen<?>){retainedMenu=mc.player.containerMenu;write("peer-stage.txt","bag_ready");next(2);}
        if(stage==2&&Jx3PartyUi.dialogButton(true)!=null&&wait>15){check(mc.player.containerMenu==retainedMenu,"Invitation replaced native inventory transaction");shot("jx3-party50-peer-invite-original-messagebox-gui2.png");walkX=mc.player.getX();walkZ=mc.player.getZ();Jx3PresetValidation.key(GLFW.GLFW_KEY_W,true);next(3);}
        if(stage==3&&wait==12){Jx3PresetValidation.key(GLFW.GLFW_KEY_W,false);check(Math.hypot(mc.player.getX()-walkX,mc.player.getZ()-walkZ)>.1,"Invitation blocked movement");yaw=Mod.yaw;pointer(4,40);mouse(1,true);pointer(32,28);check(Jx3ScreenCamera.dragging(),"Invitation blocked window-background camera");mouse(1,false);check(Math.abs(net.minecraft.util.Mth.wrapDegrees(Mod.yaw-yaw))>.1&&!Jx3ScreenCamera.dragging(),"Invitation camera did not rotate/release");confirm(false);next(4);}
        if(stage==4&&wait>12&&!Jx3PartyUi.active()){check(RpgClient.PARTY.isEmpty()&&mc.player.containerMenu==retainedMenu,"Decline changed membership/inventory");write("peer-stage.txt","declined");next(5);}
        if(stage==5&&read("host-stage.txt").equals("second_invite")&&Jx3PartyUi.dialogButton(true)!=null&&wait>15){mc.options.guiScale().set(4);mc.resizeDisplay();shot("jx3-party50-peer-invite-messagebox-gui4.png");confirm(true);next(6);}
        if(stage==6&&RpgClient.PARTY.size()==2&&!Jx3PartyUi.active()){check(mc.player.containerMenu==retainedMenu,"Accept closed the existing bag menu");hostId=RpgClient.PARTY.stream().filter(m->!m.get("uuid").getAsString().equals(mc.player.getUUID().toString())).map(m->UUID.fromString(m.get("uuid").getAsString())).findFirst().orElseThrow();mc.screen.onClose();write("peer-stage.txt","accepted");next(7);}
        if(stage==7&&read("host-stage.txt").equals("moved")&&mc.player.getHealth()==13){check(flag("raid")&&member(mc.player.getUUID()).get("slot").getAsInt()==20,"Moved group slot not synchronized");shot("jx3-party50-peer-fifth-group-gui4.png");write("peer-stage.txt","healed");next(8);}
        if(stage==8&&read("host-stage.txt").equals("promoted")&&wait>20){check(leader().equals(mc.player.getUUID().toString())&&RpgClient.PARTY.size()==2,"Former leader removed new leader");memberClick(mc.player.getUUID(),1);next(9);}
        if(stage==9&&wait==8)menu("退出队伍");
        if(stage==9&&wait==16){shot("jx3-party50-peer-leave-confirm-gui4.png");confirm(false);next(10);}
        if(stage==10&&wait==12){check(RpgClient.PARTY.size()==2,"Leave cancellation mutated party");memberClick(mc.player.getUUID(),1);}
        if(stage==10&&wait==20)menu("退出队伍");
        if(stage==10&&wait==28){confirm(true);next(11);}
        if(stage==11&&wait>15&&RpgClient.PARTY.isEmpty()){write("peer-stage.txt","left");next(12);}
        if(stage==12&&read("host-stage.txt").equals("verified")){write("peer-result.txt","PASS\nProtocol32 real TCP peer; native two-option MessageBox accept/refuse atGUI2/4 while actual bag transaction remained open, simultaneous W movement and background camera capture/release; original group placement and teammate health/custom ally healing; promotion, rejected unauthorized kick, leave cancellation and accepted leave. Controlled native callbacks, not physical hardware or complete original team engine.\n");done=true;mc.getConnection().getConnection().disconnect(Component.literal("队伍联机验收完成"));mc.stop();}
    }
}
