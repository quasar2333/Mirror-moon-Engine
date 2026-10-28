package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.GameType;
import java.nio.file.Files;
import java.nio.file.Path;

/** Additional actual TCP routing checks, confined to the owned loopback/disposable fixture. */
public final class Jx3ChatNetworkValidation {
    private static int stage,wait;
    private static Path file(String name){return Jx3NetworkValidation.root().resolve(name);}
    private static String read(String name)throws Exception{return Files.isRegularFile(file(name))?Files.readString(file(name)).strip():"";}
    private static void write(String name,String value)throws Exception{Files.writeString(file(name),value);}
    private static void check(boolean value,String message){if(!value)throw new IllegalStateException(message);}
    private static boolean received(String token,String channel){return RpgChat.nativeMessages().stream().anyMatch(m->m.channel().equals(channel)&&m.message().content().getString().contains(token));}
    private static void command(String value){Minecraft.getInstance().getConnection().sendCommand(value);}
    private static String owner(){return Minecraft.getInstance().getConnection().getOnlinePlayers().stream().map(p->p.getProfile().getName()).filter(n->!n.equals("Jx3Peer")).findFirst().orElseThrow();}

    public static boolean host()throws Exception{
        var mc=Minecraft.getInstance();var server=mc.getSingleplayerServer();
        check(server!=null&&server.getWorldData().getLevelName().equals("MirrorMoon-JX3-Backpack-Validation")&&server.getPlayerList().getPlayers().size()==2,"Chat host is not its owned two-player world");
        if(stage==0){
            mc.getConnection().sendChat("[CHAT28_WORLD] world reaches both clients");
            command("mirror map [CHAT28_MAP] same-map delivery");
            command("msg Jx3Peer [CHAT28_PRIVATE] first private conversation");
            command("teammsg [CHAT28_TEAM] native scoreboard team");
            write("host-chat-stage.txt","initial");stage=1;
        }
        if(stage==1&&read("peer-chat-stage.txt").equals("seen")&&received("[CHAT28_REPLY]","密聊")&&received("[CHAT28_PEER_MAP]","地图")){
            check(RpgChat.contacts().stream().anyMatch(c->c.target().equals("Jx3Peer")),"Outgoing/incoming host private contact not recorded");
            server.submit(()->{var peer=server.getPlayerList().getPlayerByName("Jx3Peer");peer.setGameMode(GameType.SPECTATOR);peer.teleportTo(server.getLevel(Level.NETHER),0,128,0,0,0);return null;}).get();
            write("host-chat-stage.txt","nether");stage=2;wait=0;
        }
        if(stage==2&&read("peer-chat-stage.txt").equals("nether_sent")&&received("[CHAT28_PRIVATE_CROSS]","密聊")&&received("[CHAT28_WORLD_CROSS]","世界")&&++wait>=20){
            check(!received("[CHAT28_NETHER_MAP]","地图"),"A Nether map message reached the Overworld");
            command("mirror map [CHAT28_EXCLUDED_MAP] Overworld only");command("msg Jx3Peer [CHAT28_PRIVATE_TO_NETHER] cross-map private remains available");
            write("host-chat-stage.txt","scoped");stage=3;
        }
        if(stage==3&&read("peer-chat-stage.txt").equals("nether_checked")){
            check(!received("[CHAT28_NETHER_MAP]","地图"),"Delayed map message leaked into another map");
            server.submit(()->{var peer=server.getPlayerList().getPlayerByName("Jx3Peer");var own=server.getPlayerList().getPlayer(mc.player.getUUID());peer.teleportTo(own.serverLevel(),own.getX()+2,own.getY(),own.getZ(),0,0);peer.setGameMode(GameType.SURVIVAL);peer.setHealth(5);return null;}).get();
            write("host-chat-stage.txt","returned");stage=4;
        }
        if(stage==4&&read("peer-chat-result.txt").startsWith("PASS")){
            write("host-chat-result.txt","PASS\nActual TCP world/map/team/private messages classified from native chat types. Same-level map reply reached host; Nether map did not; world/private crossed levels; outgoing/incoming contact identity retained. Native MessageArgument signed/filtering path is used; offline fixture does not prove real-account signature authentication.\n");return true;
        }
        return false;
    }
    public static boolean peer()throws Exception{
        var mc=Minecraft.getInstance();
        check(mc.getSingleplayerServer()==null&&mc.getConnection()!=null&&!mc.getConnection().getConnection().isMemoryConnection(),"Chat peer is not an actual TCP client");
        var remote=(java.net.InetSocketAddress)mc.getConnection().getConnection().getRemoteAddress();check(remote.getAddress().isLoopbackAddress(),"Chat verification must remain on loopback");
        if(stage==0&&read("host-chat-stage.txt").equals("initial")&&received("[CHAT28_WORLD]","世界")&&received("[CHAT28_MAP]","地图")&&received("[CHAT28_TEAM]","队伍")&&received("[CHAT28_PRIVATE]","密聊")){
            check(RpgChat.contacts().stream().anyMatch(c->c.target().equals(owner())),"Real private sender/contact name did not resolve");
            command("msg "+owner()+" [CHAT28_REPLY] private reply");command("mirror map [CHAT28_PEER_MAP] ordinary player can send map chat");
            write("peer-chat-stage.txt","seen");stage=1;
        }
        if(stage==1&&read("host-chat-stage.txt").equals("nether")&&mc.level.dimension().equals(Level.NETHER)){
            command("mirror map [CHAT28_NETHER_MAP] Nether sender only");command("msg "+owner()+" [CHAT28_PRIVATE_CROSS] private across maps");
            mc.getConnection().sendChat("[CHAT28_WORLD_CROSS] world across maps");write("peer-chat-stage.txt","nether_sent");stage=2;wait=0;
        }
        if(stage==2&&read("host-chat-stage.txt").equals("scoped")&&received("[CHAT28_NETHER_MAP]","地图")&&received("[CHAT28_PRIVATE_TO_NETHER]","密聊")&&++wait>=20){
            check(!received("[CHAT28_EXCLUDED_MAP]","地图"),"Overworld map message leaked to the Nether");
            RpgChat.choose("最近");var contact=RpgChat.contacts().stream().filter(c->c.target().equals(owner())).findFirst().orElseThrow();RpgChat.chooseContact(contact.key());
            check(RpgChat.nativeMessages().stream().filter(RpgChat::accepts).anyMatch(m->m.message().content().getString().contains("[CHAT28_PRIVATE]")),"Map travel lost the earlier canonical private conversation");
            check(RpgChat.nativeMessages().stream().filter(RpgChat::accepts).anyMatch(m->m.message().content().getString().contains("[CHAT28_REPLY]")),"Incoming/outgoing conversation directions have different identities");
            write("peer-chat-stage.txt","nether_checked");stage=3;
        }
        if(stage==3&&read("host-chat-stage.txt").equals("returned")&&mc.level.dimension().equals(Level.OVERWORLD)&&RpgClient.connected()){
            mc.setScreen(new Jx3ChatScreen(""));
            check(((Jx3ChatScreen)mc.screen).messageInput().getValue().startsWith("/msg "+owner()+" "),"Recent page did not prefill the real private target");
            Screenshot.grab(mc.gameDirectory,"jx3-chat-tcp-recent-conversation.png",mc.getMainRenderTarget(),ignored->{});stage=4;wait=0;
        }
        if(stage==4&&++wait==10){write("peer-chat-result.txt","PASS\nActual TCP native world/map/team/private reception; ordinary-player map sending, same-level echo and cross-level map isolation; world/private remain global; canonical private conversation and recipient UUID merge survive map travel; actual recent page prefills the real recipient. Offline fixture does not prove real-account signature authentication.\n");}
        return stage==4&&read("host-chat-result.txt").startsWith("PASS");
    }
}
