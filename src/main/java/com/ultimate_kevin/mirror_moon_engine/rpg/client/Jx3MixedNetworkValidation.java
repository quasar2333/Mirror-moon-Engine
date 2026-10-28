package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.MirrorMoonEngine;
import com.ultimate_kevin.mirror_moon_engine.mixin.MouseInputAccessor;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.lwjgl.glfw.GLFW;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.nio.file.*;
import java.util.*;

/** Opt-in installed-Forge TCP proof, confined to the disposable world and loopback. Excluded from releases. */
@net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid=MirrorMoonEngine.MOD_ID,value=Dist.CLIENT)
public final class Jx3MixedNetworkValidation {
    private static final String PREFIX="mirror_moon_engine:jx3_mixed_network/",POOL="qx_tcp_mixed",PEER="Jx3MixedPeer";
    private static int stage,wait,total;
    private static boolean done,connecting;
    private static net.minecraft.client.multiplayer.ServerStatusPinger pinger;
    private static int statusAttempts,statusStarted;
    private static ServerData destination;
    private static UUID ownerId;
    private static Map<String,String> ownerTalents;
    private static Map<String,Integer> ownerRanks;
    private static Map<Integer,Map<String,String>> ownerPlans;
    private static void check(boolean value,String message){if(!value)throw new IllegalStateException(message);}
    private static Path root(){return Path.of(System.getProperty("mirrorMoon.jx3MixedNetworkRoot")).toAbsolutePath().normalize();}
    private static String read(String name)throws Exception{var path=root().resolve(name);return Files.exists(path)?Files.readString(path).strip():"";}
    private static void write(String name,String value)throws Exception{Files.createDirectories(root());Files.writeString(root().resolve(name),value);}
    private static void next(int value){stage=value;wait=0;}
    private static Jx3SkillScreen screen(){return (Jx3SkillScreen)Minecraft.getInstance().screen;}
    private static void click(Jx3Layout.Rect rect){
        var mc=Minecraft.getInstance();var mouse=(MouseInputAccessor)mc.mouseHandler;
        mouse.mirrorMoon$onMove(mc.getWindow().getWindow(),(rect.x()+rect.width()/2d)*mc.getWindow().getScreenWidth()/mc.getWindow().getGuiScaledWidth(),(rect.y()+rect.height()/2d)*mc.getWindow().getScreenHeight()/mc.getWindow().getGuiScaledHeight());
        mouse.mirrorMoon$onPress(mc.getWindow().getWindow(),0,GLFW.GLFW_PRESS,0);
        mouse.mirrorMoon$onPress(mc.getWindow().getWindow(),0,GLFW.GLFW_RELEASE,0);
    }
    private static void button(String label){
        var s=screen();var b=s.children().stream().filter(w->w instanceof net.minecraft.client.gui.components.AbstractWidget a&&a.getMessage().getString().equals(label)).map(w->(net.minecraft.client.gui.components.AbstractWidget)w).findFirst().orElseThrow();
        click(new Jx3Layout.Rect((int)s.screenCoordinate(b.getX()),(int)s.screenCoordinate(b.getY()),(int)s.screenCoordinate(b.getWidth()),(int)s.screenCoordinate(b.getHeight())));
    }
    private static List<String> ids(int...values){var ids=new ArrayList<String>();for(int i:values)ids.add(PREFIX+i);return ids;}
    private static boolean selected(long cultivation,int...values){
        if(!RpgClient.state.has("talentSelections")||!RpgClient.state.has("cultivation"))return false;
        var actual=new ArrayList<String>();var map=RpgClient.state.getAsJsonObject("talentSelections");
        for(int i=0;i<3;i++)if(map.has(POOL+"#"+i))actual.add(map.get(POOL+"#"+i).getAsString());
        return actual.equals(ids(values))&&RpgClient.state.get("cultivation").getAsLong()==cultivation;
    }
    private static List<SkillDefinition> fixtures(){
        var list=new ArrayList<SkillDefinition>();
        for(int i=0;i<4;i++){
            var s=new SkillDefinition();s.id=PREFIX+i;s.name="联机混选"+(i+1);s.ui.talentKind=SkillUi.TalentKind.MIXED;s.ui.talentColor=i+1;s.ui.iconId=648;
            s.growth.talentGroup=POOL;s.growth.talentChoices=3;s.growth.initiallyLearned=false;s.growth.learnCost=3;
            s.targetMode=SkillDefinition.TargetMode.SELF;s.castMode=SkillDefinition.CastMode.CAST;s.castTicks=20;s.cooldownTicks=100;s.costs.clear();
            var fx=s.effects.get(0);fx.type=SkillDefinition.EffectType.HEAL;fx.amount=2;fx.coefficient=0;fx.canCrit=false;list.add(s);
        }
        return list;
    }
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event){
        String mode=System.getProperty("mirrorMoon.jx3MixedNetwork","");
        if(mode.isEmpty()||done||!Boolean.getBoolean("mirrorMoon.productionValidation")||event.phase!=TickEvent.Phase.END)return;
        var mc=Minecraft.getInstance();mc.setWindowActive(true);mc.options.pauseOnLostFocus=false;
        try{
            check(++total<4800,"Mixed TCP validation exceeded four minutes at stage "+stage);
            if(mode.equals("host"))host();else if(mode.equals("peer"))peer();else throw new IllegalStateException("Unknown network role");
        }catch(Throwable failure){done=true;com.mojang.logging.LogUtils.getLogger().error("Mixed TCP validation failed stage="+stage,failure);try{write(mode+"-result.txt","FAIL stage="+stage+": "+failure);}catch(Exception ignored){}mc.stop();}
    }
    private static void host()throws Exception{
        var mc=Minecraft.getInstance();var server=mc.getSingleplayerServer();
        if(mc.player==null||server==null||!RpgClient.connected())return;
        if(stage==0&&++wait>=100){
            check(server.getWorldData().getLevelName().equals("MirrorMoon-JX3-Backpack-Validation"),"Not the owned disposable world");
            check(RpgNetwork.protocolVersion().equals("32"),"Wrong protocol");
            check(mc.getResourcePackRepository().getSelectedIds().stream().noneMatch(id->id.startsWith("file/")),"Host uses an external pack");
            ownerId=mc.player.getUUID();
            server.submit(()->{var r=RpgServer.get(server);try{for(var s:fixtures())r.library.publish(s,r.library.revision(s.id));}catch(java.io.IOException ex){throw new java.io.UncheckedIOException(ex);}check(r.reload(),"TCP fixture publication failed");var owner=server.getPlayerList().getPlayer(ownerId);var c=r.character(owner);
                c.talents.keySet().removeIf(key->key.startsWith(POOL));c.skillRanks.keySet().removeIf(id->id.startsWith(PREFIX));c.cultivation=2000;
                for(var id:ids(1,2,3))c.skillRanks.put(id,1);TalentSelections.replace(c.talents,POOL,ids(1,2,3));
                ownerTalents=Map.copyOf(c.talents);ownerRanks=Map.copyOf(c.skillRanks);ownerPlans=new LinkedHashMap<>();c.talentPlans.forEach((key,value)->ownerPlans.put(key,Map.copyOf(value)));r.grantProgress(owner,0,0);return null;
            }).get();
            int port;try(var socket=new ServerSocket(0,1,InetAddress.getByName("127.0.0.1"))){port=socket.getLocalPort();}
            server.submit(()->{server.setUsesAuthentication(false);try{server.getConnection().startTcpServerListener(InetAddress.getByName("127.0.0.1"),port);}catch(java.io.IOException ex){throw new java.io.UncheckedIOException(ex);}return null;}).get();
            write("port.txt",Integer.toString(port));write("host-stage.txt","listening");next(1);
        }
        if(stage==1&&server.getPlayerList().getPlayerByName(PEER)!=null){
            server.submit(()->{var p=server.getPlayerList().getPlayerByName(PEER);check(!p.connection.connection.isMemoryConnection(),"Peer is not a TCP connection");var r=RpgServer.get(server);var c=r.character(p);
                var owner=server.getPlayerList().getPlayer(ownerId);p.teleportTo(owner.serverLevel(),owner.getX()+2,owner.getY(),owner.getZ(),0,0);
                server.getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_NATURAL_REGENERATION).set(false,server);
                c.talents.clear();c.talentPlans.clear();c.skillRanks.keySet().removeIf(id->id.startsWith(PREFIX));c.stats=new CombatStats();c.cultivation=100;r.setStats(p,c.stats);r.trainingReset(p);p.setHealth(10);r.grantProgress(p,0,0);return null;
            }).get();write("host-stage.txt","ready");next(2);
        }
        if(stage==2&&read("peer-stage.txt").equals("check_authority")){
            server.submit(()->{var r=RpgServer.get(server);var p=server.getPlayerList().getPlayerByName(PEER);var c=r.character(p);var owner=r.character(server.getPlayerList().getPlayer(ownerId));
                check(c.cultivation==88&&TalentSelections.selected(c.talents,POOL).equals(ids(0,1,2)),"Server mixed selections/cost differ from peer");
                check(c.talentPlans.get(5).get(POOL+"#0").equals(PREFIX+"0")&&c.talentPlans.get(4).get(POOL+"#0").equals(PREFIX+"1"),"TCP plans were not saved/restored");
                check(Math.abs(p.getHealth()-12)<.05,"Actual learned TCP custom skill did not heal exactly two points");
                check(owner.cultivation==2000&&owner.talents.equals(ownerTalents)&&owner.skillRanks.equals(ownerRanks)&&owner.talentPlans.equals(ownerPlans),"Peer mutated host progression");
                var data=server.overworld().getDataStorage().computeIfAbsent(PlayerProgress::load,PlayerProgress::new,PlayerProgress.KEY);var restored=PlayerProgress.load(data.save(new net.minecraft.nbt.CompoundTag()));
                check(restored.character(p.getUUID(),r.rules).talents.equals(c.talents)&&restored.character(p.getUUID(),r.rules).talentPlans.equals(c.talentPlans)&&restored.character(ownerId,r.rules).talents.equals(ownerTalents),"TCP changes did not survive SavedData NBT roundtrip");return null;
            }).get();
            check(selected(2000,1,2,3),"Host client received another player's progression state");
            write("host-stage.txt","verified");next(3);
        }
        if(stage==3&&read("peer-result.txt").startsWith("PASS")&&server.getPlayerList().getPlayerByName(PEER)==null){
            write("host-result.txt","PASS\nProtocol "+RpgNetwork.protocolVersion()+" in two installed Forge1.20.1/47.4.10 processes; loopback TCP peer confirmed non-memory. Message22 normal original mixed UI/cost confirmation: learning100->91, replacement91->88, plans5/4 save and restore, duplicate/stale/foreign-pool rejection, actual learned CAST skill healed10->12, exact owner progression and client snapshot isolation, SavedData NBT roundtrip, peer disconnect. All art/fonts loaded from embedded mod_resources. Controlled mouse callbacks; physical input, remote internet and real-account authentication are not claimed.\n");done=true;mc.stop();
        }
    }
    private static void peer()throws Exception{
        var mc=Minecraft.getInstance();
        if(!connecting){
            if(mc.getOverlay()!=null||!(mc.screen instanceof TitleScreen||mc.screen!=null&&mc.screen.getClass().getSimpleName().equals("AccessibilityOnboardingScreen"))||++wait<40||read("port.txt").isEmpty())return;
            if(destination==null){check(++statusAttempts<=3,"Actual Forge status query did not finish after3 attempts");statusStarted=wait;int port=Integer.parseInt(read("port.txt"));check(port>0&&port<65536,"Invalid loopback port");destination=new ServerData("奇穴本机验证","127.0.0.1:"+port,false);pinger=new net.minecraft.client.multiplayer.ServerStatusPinger();pinger.pingServer(destination,()->{});return;}
            pinger.tick();if(destination.ping<0){if(wait-statusStarted>=100){pinger.removeAll();destination=null;}return;}check(destination.forgeData!=null,"Status query did not identify Forge");write("status.txt","PASS actual loopback Forge status, ping="+destination.ping+", attempts="+statusAttempts);pinger.removeAll();connecting=true;
            ConnectScreen.startConnecting(mc.screen,mc,ServerAddress.parseString(destination.ip),destination,false);wait=0;return;
        }
        check(!(mc.screen instanceof net.minecraft.client.gui.screens.DisconnectedScreen),"Login disconnected; see failure screenshot");
        if(mc.player==null||!RpgClient.connected())return;
        check(mc.getSingleplayerServer()==null&&!mc.getConnection().getConnection().isMemoryConnection(),"Peer used an integrated connection");
        check(mc.getConnection().getConnection().getRemoteAddress() instanceof InetSocketAddress a&&a.getAddress().isLoopbackAddress(),"Peer is not on loopback TCP");
        wait++;
        if(stage==0&&read("host-stage.txt").equals("ready")&&selected(100)&&RpgClient.LIBRARY.containsKey(PREFIX+"3")){
            check(mc.getResourcePackRepository().getSelectedIds().stream().noneMatch(id->id.startsWith("file/")),"Peer uses an external pack");mc.setScreen(SkillBookScreen.create(PREFIX+"0"));next(1);
        }
        if(stage==1&&wait==10)click(screen().talentHit(POOL));
        if(stage==1&&wait==20){for(int i=0;i<3;i++)click(screen().choiceHit(PREFIX+i));}
        if(stage==1&&wait==25){check(selected(100),"TCP draft mutated server");click(screen().mixedSubmitHit());}
        if(stage==1&&wait==30)click(screen().mixedConfirmationHit(true));
        if(stage==1&&wait>35&&selected(91,0,1,2)){click(screen().presetHit(5));next(2);}
        if(stage==2&&wait==10)button("保存");
        if(stage==2&&wait>20&&RpgClient.state.get("talentPlan").getAsInt()==5){click(screen().talentHit(POOL));next(3);}
        if(stage==3&&wait==10){click(screen().choiceHit(PREFIX+"0"));click(screen().choiceHit(PREFIX+"3"));}
        if(stage==3&&wait==15)click(screen().mixedSubmitHit());
        if(stage==3&&wait==20)click(screen().mixedConfirmationHit(true));
        if(stage==3&&wait>25&&selected(88,1,2,3)){check(!SkillBookScreen.active(RpgClient.LIBRARY.get(PREFIX+"0")),"Replaced TCP talent remained active");click(screen().presetHit(4));next(4);}
        if(stage==4&&wait==10)button("保存");
        if(stage==4&&wait>20&&RpgClient.state.get("talentPlan").getAsInt()==4){click(screen().presetHit(5));next(5);}
        if(stage==5&&wait>15&&selected(88,0,1,2)){RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.MixedTalents(POOL,ids(0,1,2),ids(0,0,3)));next(6);}
        if(stage==6&&wait==15){check(selected(88,0,1,2)&&RpgClient.message.contains("三个不同"),"Duplicate TCP request was not rejected");RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.MixedTalents(POOL,List.of(),ids(1,2,3)));}
        if(stage==6&&wait==30){check(selected(88,0,1,2)&&RpgClient.message.contains("已改变"),"Stale TCP request was not rejected");var foreign=RpgClient.LIBRARY.values().stream().filter(s->!s.id.startsWith(PREFIX)).findFirst().orElseThrow();RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.MixedTalents(POOL,ids(0,1,2),List.of(PREFIX+"0",PREFIX+"1",foreign.id)));}
        if(stage==6&&wait==45){check(selected(88,0,1,2)&&RpgClient.message.contains("其他奇穴池"),"Foreign-pool TCP request was not rejected");RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.Equip(110,PREFIX+"0"));next(7);}
        if(stage==7&&wait==10){check(RpgClient.slot(110)!=null&&RpgClient.slot(110).id.equals(PREFIX+"0"),"TCP loadout did not acknowledge learned skill");RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.Cast(110,mc.player.getId(),mc.player.getX(),mc.player.getY(),mc.player.getZ()));}
        if(stage==7&&wait==20)check(RpgClient.state.has("cast")&&!RpgClient.state.getAsJsonObject("cast").entrySet().isEmpty(),"TCP cast progress not received");
        if(stage==7&&wait==45){check(Math.abs(mc.player.getHealth()-12)<.05,"TCP custom skill heal did not synchronize");check(RpgClient.state.getAsJsonArray("slots").get(110).getAsJsonObject().get("cooldown").getAsDouble()>0,"TCP custom cooldown not received");Screenshot.grab(mc.gameDirectory,"jx3-mixed-tcp-applied.png",mc.getMainRenderTarget(),ignored->{});write("peer-stage.txt","check_authority");next(8);}
        if(stage==8&&read("host-stage.txt").equals("verified")){
            write("peer-result.txt","PASS\nProtocol "+RpgNetwork.protocolVersion()+" actual installed TCP peer: normal original mixed UI callbacks and confirmation; draft stayed local; three learned100->91, replacement->88, two plans and restore, duplicate/stale/foreign request errors received, equipped custom CAST skill/read progress/heal2/cooldown synchronized. No external file pack. Physical hardware and online account authentication are not claimed.\n");done=true;mc.getConnection().getConnection().disconnect(net.minecraft.network.chat.Component.literal("本机奇穴联机验证完成"));mc.stop();
        }
    }
}
