package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.ServerStatusPinger;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import java.net.*;
import java.nio.file.*;
import static com.ultimate_kevin.mirror_moon_engine.rpg.client.Jx3KungfuValidation.*;

/** Opt-in installed-process heart checks on loopback only; excluded from release. */
@net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid="mirror_moon_engine",value=Dist.CLIENT)
public final class Jx3KungfuNetworkValidation {
    private static final String PEER="Jx3HeartPeer";
    private static int stage,wait,total,oldScale,statusAttempts,statusStarted;
    private static boolean done,connecting;
    private static boolean oldCamera,oldNumberKeys;
    private static com.ultimate_kevin.mirror_moon_engine.client.ControlMode oldMode;
    private static java.util.Set<String> oldAttributes;
    private static ServerData destination;
    private static ServerStatusPinger pinger;
    private static Path root(){return Path.of(System.getProperty("mirrorMoon.jx3KungfuNetworkRoot")).toAbsolutePath().normalize();}
    private static String read(String name)throws Exception{var p=root().resolve(name);return Files.isRegularFile(p)?Files.readString(p).strip():"";}
    private static void write(String name,String value)throws Exception{Files.createDirectories(root());Files.writeString(root().resolve(name),value);}
    private static void check(boolean value,String text){if(!value)throw new IllegalStateException(text);}
    private static void next(int value){stage=value;wait=0;}
    private static Jx3SkillScreen screen(){return (Jx3SkillScreen)Minecraft.getInstance().screen;}
    private static void shot(String name){var mc=Minecraft.getInstance();Screenshot.grab(mc.gameDirectory,name,mc.getMainRenderTarget(),ignored->{});}
    private static void request(String id,String expected,int revision){RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.ActivateKungfu(id,expected,revision));}
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event){
        String mode=System.getProperty("mirrorMoon.jx3KungfuNetwork","");if(mode.isEmpty()||done||!Boolean.getBoolean("mirrorMoon.productionValidation")||event.phase!=TickEvent.Phase.END)return;
        var mc=Minecraft.getInstance();mc.setWindowActive(true);mc.options.pauseOnLostFocus=false;
        try{check(++total<4800,"Heart TCP timeout at stage "+stage);if(mode.equals("host"))host();else if(mode.equals("peer"))peer();else throw new IllegalStateException(mode);}
        catch(Throwable failure){done=true;com.mojang.logging.LogUtils.getLogger().error("Heart TCP failed stage="+stage,failure);try{write(mode+"-result.txt","FAIL stage="+stage+": "+failure);shot("jx3-heart-tcp-"+mode+"-failure.png");}catch(Exception ignored){}mc.stop();}
    }
    private static void host()throws Exception{
        var mc=Minecraft.getInstance();var server=mc.getSingleplayerServer();if(mc.player==null||server==null||!RpgClient.connected())return;wait++;
        if(stage==0&&wait>=100){
            check(server.getWorldData().getLevelName().equals("MirrorMoon-JX3-Backpack-Validation")&&RpgNetwork.protocolVersion().equals("32"),"Heart TCP is not the owned protocol32 fixture");
            server.submit(()->{var p=server.getPlayerList().getPlayer(mc.player.getUUID());prepare(p);var r=RpgServer.get(server);check(r.activateKungfu(p,new RpgNetwork.ActivateKungfu(A,"",r.library.revision(A))),"Owner fixture activation failed");return null;}).get();
            int port;try(var socket=new ServerSocket(0,1,InetAddress.getByName("127.0.0.1"))){port=socket.getLocalPort();}
            server.submit(()->{server.setUsesAuthentication(false);try{server.getConnection().startTcpServerListener(InetAddress.getByName("127.0.0.1"),port);}catch(java.io.IOException ex){throw new java.io.UncheckedIOException(ex);}return null;}).get();write("port.txt",Integer.toString(port));write("host-stage.txt","listening");next(1);
        }
        if(stage==1&&server.getPlayerList().getPlayerByName(PEER)!=null){server.submit(()->{var p=server.getPlayerList().getPlayerByName(PEER);check(!p.connection.connection.isMemoryConnection(),"Peer connection is memory");var owner=server.getPlayerList().getPlayer(mc.player.getUUID());p.teleportTo(owner.serverLevel(),owner.getX()+2,owner.getY(),owner.getZ(),0,0);prepare(p);return null;}).get();write("host-stage.txt","ready");next(2);}
        if(stage==2&&read("peer-stage.txt").equals("mounted_b")){server.submit(()->{var r=RpgServer.get(server);check(r.character(server.getPlayerList().getPlayerByName(PEER)).activeKungfu.equals(B)&&r.character(server.getPlayerList().getPlayer(mc.player.getUUID())).activeKungfu.equals(A),"Peer heart changed owner state");return null;}).get();write("host-stage.txt","owner_isolated");next(3);}
        if(stage==3&&read("peer-stage.txt").equals("presets_prepare")&&!read("host-stage.txt").equals("presets_ready")){
            server.submit(()->{var p=server.getPlayerList().getPlayerByName(PEER);Jx3PresetValidation.seedEquipmentAndTalent(p);var r=RpgServer.get(server);r.character(p).loadout.set(32,MEMBER);check(r.reload(),"TCP preset fixture library reload failed");r.syncProgress(p);return null;}).get();write("host-stage.txt","presets_ready");
        }
        if(stage==3&&read("peer-stage.txt").equals("authority")){
            server.submit(()->{var r=RpgServer.get(server);var p=server.getPlayerList().getPlayerByName(PEER);var owner=server.getPlayerList().getPlayer(mc.player.getUUID());var c=r.character(p);var own=r.character(owner);check(c.activeKungfu.equals(A)&&c.cultivation==760&&own.activeKungfu.equals(A)&&own.cultivation==777,"TCP heart/progression owner isolation failed");check(p.getHealth()==18&&c.loadout.get(0).equals(MEMBER)&&c.loadout.get(32).equals(MEMBER),"TCP custom cast/slot result differs on server");check(c.combatPresets.equals(java.util.Map.of(6,new CombatPreset(A,2,5,3,4)))&&own.combatPresets.isEmpty()&&c.talentPlan==5&&c.talents.equals(c.talentPlans.get(5))&&c.presetPage==3,"TCP combined preset/ownership state incorrect");check(RpgEquipmentSets.active(p)==2&&RpgEquipmentSets.occupied(p).equals(java.util.List.of(2,2,0,0))&&RpgEquipmentSets.active(owner)==1&&RpgEquipmentSets.occupied(owner).equals(java.util.List.of(0,0,0,0)),"TCP equipment pages changed owner or lost/duplicated items");check(p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD).is(net.minecraft.world.item.Items.IRON_HELMET)&&p.getMainHandItem().is(net.minecraft.world.item.Items.GOLDEN_SWORD)&&p.getMainHandItem().getDamageValue()==9&&p.getMainHandItem().getTag().getString("preset_owner").equals(p.getUUID()+":two-hand"),"TCP combined equipment NBT/owner changed");check(c.kungfuBarPages.equals(java.util.Map.of(A,5,B,2))&&own.kungfuBarPages.isEmpty(),"TCP page preferences changed owner or lost peer bindings");check(c.copper==987&&c.coin==42&&r.bags.get(p).getItem(0).getCount()==7&&r.bags.get(p).getItem(0).getTag().getString("heart_owner").equals(p.getUUID().toString()),"TCP heart operation changed unrelated wallet or bag NBT");var data=server.overworld().getDataStorage().computeIfAbsent(PlayerProgress::load,PlayerProgress::new,PlayerProgress.KEY);var restored=PlayerProgress.load(data.save(new net.minecraft.nbt.CompoundTag()));check(restored.character(p.getUUID(),r.rules).kungfuBarPages.equals(java.util.Map.of(A,5,B,2))&&restored.character(owner.getUUID(),r.rules).kungfuBarPages.isEmpty(),"TCP perUUID page preferences did not persist");check(restored.character(p.getUUID(),r.rules).combatPresets.equals(java.util.Map.of(6,new CombatPreset(A,2,5,3,4)))&&restored.character(owner.getUUID(),r.rules).combatPresets.isEmpty(),"TCP perUUID combined preset persistence failed");check(restored.character(p.getUUID(),r.rules).activeKungfu.equals(A)&&restored.character(p.getUUID(),r.rules).skillRanks.get(B)==1&&restored.character(owner.getUUID(),r.rules).cultivation==777,"TCP heart SavedData roundtrip failed");return null;}).get();write("host-stage.txt","verified");next(4);
        }
        if(stage==4&&read("peer-stage.txt").equals("native_prepare")){
            server.submit(()->{Jx3NativeEquipmentValidation.prepare(server.getPlayerList().getPlayer(mc.player.getUUID()));Jx3NativeEquipmentValidation.prepare(server.getPlayerList().getPlayerByName(PEER));return null;}).get();write("host-stage.txt","native_ready");next(5);
        }
        if(stage==5&&read("peer-stage.txt").equals("native_second")&&!read("host-stage.txt").equals("native_second_verified")){
            server.submit(()->{var owner=server.getPlayerList().getPlayer(mc.player.getUUID());var peer=server.getPlayerList().getPlayerByName(PEER);Jx3NativeEquipmentValidation.verify(owner,"one",14);Jx3NativeEquipmentValidation.verify(peer,"two",14);check(RpgEquipmentSets.active(owner)==1&&RpgEquipmentSets.active(peer)==2,"TCP native set swap crossed player UUIDs");return null;}).get();write("host-stage.txt","native_second_verified");
        }
        if(stage==5&&read("peer-stage.txt").equals("native_verified")){
            server.submit(()->{var owner=server.getPlayerList().getPlayer(mc.player.getUUID());var peer=server.getPlayerList().getPlayerByName(PEER);Jx3NativeEquipmentValidation.verify(owner,"one",14);Jx3NativeEquipmentValidation.verify(peer,"one",14);check(owner.getHealth()==10&&peer.getHealth()==222,"TCP native custom/derived heal crossed UUIDs");check(RpgEquipmentSets.occupied(peer).equals(java.util.List.of(14,14,0,0))&&RpgEquipmentSets.occupied(owner).equals(java.util.List.of(14,14,0,0)),"TCP native fourteen-slot pages lost/copied equipment");for(var player:java.util.List.of(owner,peer)){var saved=player.saveWithoutId(new net.minecraft.nbt.CompoundTag());check(saved.getCompound("ForgeData").getCompound(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG).getCompound(RpgEquipmentSets.KEY).getInt("Version")==2,"TCP native extras did not save as format2");}return null;}).get();check(HudSettings.get().characterAttributes.contains("VITALITY"),"Peer attribute preference changed host local UI");write("host-stage.txt","native_verified");next(6);
        }
        if(stage==6&&read("peer-stage.txt").equals("item_menu_prepare")){
            server.submit(()->{Jx3ItemMenuValidation.seed(server.getPlayerList().getPlayerByName(PEER));return null;}).get();write("host-stage.txt","item_menu_ready");next(7);
        }
        if(stage==7&&read("peer-stage.txt").equals("item_menu_mutate")&&!read("host-stage.txt").equals("item_menu_mutated")){
            server.submit(()->{Jx3ItemMenuValidation.mutate(server.getPlayerList().getPlayerByName(PEER));return null;}).get();write("host-stage.txt","item_menu_mutated");
        }
        if(stage==7&&read("peer-stage.txt").equals("item_menu_verify")){
            server.submit(()->{Jx3ItemMenuValidation.verify(server.getPlayerList().getPlayerByName(PEER));var owner=server.getPlayerList().getPlayer(mc.player.getUUID());Jx3NativeEquipmentValidation.verify(owner,"one",14);check(owner.getHealth()==10,"Peer item popup changed host health");return null;}).get();write("host-stage.txt","item_menu_verified");next(8);
        }
        if(stage==8&&read("peer-result.txt").startsWith("PASS")&&server.getPlayerList().getPlayerByName(PEER)==null){write("host-result.txt","PASS\nProtocol32 actual installed Forge host/loopback TCP peer with real status query/handshake. Original heart controls and message24, actual learning777->760 without auto-equip, private owner A retained while peer B, active/inactive member CAST and legacy custom healing10->12->15; cast-time/stale-current/stale-revision/non-heart requests rejected; native mainbar sphere/state-binding/page5+page2/message25 and rejected stale/invalid/foreign intents; authoritative slots/heart/learning and UUID SavedData, wallets and bag NBT verified; disconnect confirmed. Authored custom skill heart configuration, plus actual six-tuple combat preset/edit/equipment pages/apply messages26-28 and key1 page3 CAST/heal15->18; rejected stale save/apply/equipment intents preserve NBT and owner isolation. Native14position original gear, actual menu29/right-click ring unequip/bag equip, two full sets with exact NBT/UUID isolation and format2 player save, original stitched item models, and key1 custom cast/heal10to13 while C window is open also verified. Derived constitution1616/health1636, ring removal1618/restoration, original defense131/therapy25 and old coefficient skill13to222 synchronize across actual TCP; saved base stats remain0 and host health10 remains isolated. Original detail checkbox/main-list/save verified on actual TCP peer; owner UI/health and all gear/skill attributes isolated. Original source level/rating arrays and physical11/magic24overcome/strain29, ring removal12/19 synchronize on peer. Actual packet31 original item popup helmet use, rejected stale fingerprint, original preview/turn/reset/source-change dismissal atGUI2/4, local worn armor equals server while bag stays open; movement/background camera, modal split cancellation, exact NBT/wallet and existing custom heal10to13 with owner isolation verified. Remaining native formulas/score/economy/passives/secret books remain incomplete.\n");done=true;mc.stop();}
    }
    private static Jx3CharacterScreen<?> nativeScreen(){
        var mc=Minecraft.getInstance();check(mc.screen instanceof Jx3CharacterScreen<?> && mc.player.containerMenu instanceof RpgCharacterMenu,"TCP native character menu29 missing");return (Jx3CharacterScreen<?>)mc.screen;
    }
    private static void nativeItems(String set,int count){
        var mc=Minecraft.getInstance();nativeScreen();int actual=0;
        for(var position:com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3EquipmentSlot.values()){
            var item=mc.player.containerMenu.slots.get(RpgCharacterMenu.EQUIPMENT+position.ordinal()).getItem();if(item.isEmpty())continue;actual++;
            check(item.hasTag()&&item.getTag().getString("native_owner").equals(mc.player.getUUID()+":"+set+":"+position.name()),"TCP native slot belongs to another UUID/set: "+position);
            check(!mc.getItemRenderer().getModel(item,mc.level,mc.player,0).getParticleIcon().contents().name().equals(net.minecraft.client.renderer.texture.MissingTextureAtlasSprite.getLocation()),"TCP native original item model missing: "+position);
            check(item.getBarWidth()>=0&&item.getBarWidth()<=13,"TCP native durability overflow");
        }
        check(actual==count,"TCP native slot count differs: "+actual+" expected "+count);
        Jx3NativeEquipmentValidation.derivedClient(count);
    }
    private static void nativePeer()throws Exception{
        var mc=Minecraft.getInstance();
        if(stage==30&&read("host-stage.txt").equals("native_ready")&&RpgClient.LIBRARY.containsKey(Jx3NativeEquipmentValidation.SKILL)){
            oldAttributes=new java.util.LinkedHashSet<>(HudSettings.get().characterAttributes);
            HudSettings.get().actionBarPage=1;Jx3PresetValidation.key(org.lwjgl.glfw.GLFW.GLFW_KEY_C,true);Jx3PresetValidation.key(org.lwjgl.glfw.GLFW.GLFW_KEY_C,false);next(31);
        }
        if(stage==31&&wait==20){nativeItems("one",14);shot("jx3-native-character-tcp-fourteen-gui4.png");Jx3MainbarValidation.click(nativeScreen().equipmentSlotHit(com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3EquipmentSlot.LEFT_RING),1);next(32);}
        if(stage==32&&wait==20){nativeItems("one",13);click(nativeScreen().equipmentHit(2));next(33);}
        if(stage==33&&wait==20){nativeItems("two",14);check(Jx3CombatPresets.equipmentActive()==2,"TCP native set2 not active");write("peer-stage.txt","native_second");}
        if(stage==33&&wait>20&&read("host-stage.txt").equals("native_second_verified")){click(nativeScreen().equipmentHit(1));next(34);}
        if(stage==34&&wait==20){nativeItems("one",13);nativeScreen().onClose();Jx3PresetValidation.key(org.lwjgl.glfw.GLFW.GLFW_KEY_E,true);Jx3PresetValidation.key(org.lwjgl.glfw.GLFW.GLFW_KEY_E,false);next(35);}
        if(stage==35&&wait==20){
            check(mc.screen instanceof Jx3BackpackScreen<?>,"TCP native bag did not open");var bag=(Jx3BackpackScreen<?>)mc.screen;
            var ring=mc.player.containerMenu.slots.stream().filter(slot->slot.getItem().hasTag()&&slot.getItem().getTag().getString("native_owner").equals(mc.player.getUUID()+":one:LEFT_RING")).findFirst().orElseThrow();
            Jx3MainbarValidation.click(new Jx3Layout.Rect((int)bag.screenCoordinate(bag.getGuiLeft()+ring.x),(int)bag.screenCoordinate(bag.getGuiTop()+ring.y),(int)bag.screenCoordinate(16),(int)bag.screenCoordinate(16)),1);next(36);
        }
        if(stage==36&&wait==20){mc.screen.onClose();Jx3PresetValidation.key(org.lwjgl.glfw.GLFW.GLFW_KEY_C,true);Jx3PresetValidation.key(org.lwjgl.glfw.GLFW.GLFW_KEY_C,false);next(37);}
        if(stage==37&&wait==20){nativeItems("one",14);Jx3PresetValidation.key(org.lwjgl.glfw.GLFW.GLFW_KEY_1,true);Jx3PresetValidation.key(org.lwjgl.glfw.GLFW.GLFW_KEY_1,false);next(38);}
        if(stage==38&&wait==8){var cast=RpgClient.state.getAsJsonObject("cast");check(cast.has("id")&&cast.get("id").getAsString().equals(Jx3NativeEquipmentValidation.SKILL),"TCP key1 in actual native character menu did not cast old custom skill");shot("jx3-native-character-tcp-custom-readbar.png");}
        if(stage==38&&wait==40){nativeItems("one",14);check(mc.player.getHealth()==13,"TCP native character custom cast did not heal10to13");Jx3PresetValidation.key(org.lwjgl.glfw.GLFW.GLFW_KEY_2,true);Jx3PresetValidation.key(org.lwjgl.glfw.GLFW.GLFW_KEY_2,false);next(39);}
        if(stage==39&&wait==8){var cast=RpgClient.state.getAsJsonObject("cast");check(cast.has("id")&&cast.get("id").getAsString().equals(Jx3NativeEquipmentValidation.THERAPY),"TCP original therapy did not start through old coefficient skill");}
        if(stage==39&&wait==40){nativeItems("one",14);check(mc.player.getHealth()==222,"TCP original therapy25 plus derived spell184 did not heal13to222");shot("jx3-native-character-tcp-derived-therapy.png");click(nativeScreen().moreHit());}
        if(stage==39&&wait==50)click(nativeScreen().attributeHit(Jx3CharacterAttributes.Row.VITALITY));
        if(stage==39&&wait==60){
            check(!nativeScreen().selectedAttributeKeys().contains("VITALITY"),"Actual TCP detail checkbox did not update main attribute list");
            var saved=HudLayoutMigration.read(Files.readString(WorkshopFiles.ROOT.resolve("hud-layout.json")));check(!saved.characterAttributes.contains("VITALITY"),"TCP client did not save local attribute preference");
            nativeItems("one",14);check(mc.player.getHealth()==222,"Attribute preference changed actual TCP health");shot("jx3-native-character-tcp-attribute-selection.png");write("peer-stage.txt","native_verified");
        }
        if(stage==39&&read("host-stage.txt").equals("native_verified")){nativeScreen().onClose();next(40);}
    }
    private static void peer()throws Exception{
        var mc=Minecraft.getInstance();
        if(!connecting){
            if(mc.getOverlay()!=null||!(mc.screen instanceof TitleScreen||mc.screen!=null&&mc.screen.getClass().getSimpleName().equals("AccessibilityOnboardingScreen"))||++wait<40||read("port.txt").isEmpty())return;
            if(destination==null){check(++statusAttempts<=3,"Actual Forge status query did not finish after3 attempts");int port=Integer.parseInt(read("port.txt"));check(port>0&&port<65536,"Invalid loopback port");destination=new ServerData("心法联机验证","127.0.0.1:"+port,false);pinger=new ServerStatusPinger();statusStarted=wait;pinger.pingServer(destination,()->{});return;}
            pinger.tick();if(destination.ping<0){if(wait-statusStarted>=100){pinger.removeAll();destination=null;}return;}check(destination.forgeData!=null,"Actual server status did not identify Forge");write("status.txt","PASS actual loopback Forge status, ping="+destination.ping+", attempts="+statusAttempts);pinger.removeAll();connecting=true;ConnectScreen.startConnecting(mc.screen,mc,ServerAddress.parseString(destination.ip),destination,false);wait=0;return;
        }
        check(!(mc.screen instanceof net.minecraft.client.gui.screens.DisconnectedScreen),"TCP login disconnected");if(mc.player==null||!RpgClient.connected())return;
        check(mc.getSingleplayerServer()==null&&!mc.getConnection().getConnection().isMemoryConnection()&&mc.getConnection().getConnection().getRemoteAddress() instanceof InetSocketAddress a&&a.getAddress().isLoopbackAddress(),"Peer is not actual loopback TCP");wait++;
        if(stage==0&&read("host-stage.txt").equals("ready")&&RpgClient.LIBRARY.containsKey(A)&&RpgClient.state.has("kungfu")&&RpgClient.state.get("cultivation").getAsLong()==777){oldScale=mc.options.guiScale().get();mc.options.guiScale().set(2);mc.resizeDisplay();mc.setScreen(new Jx3SkillScreen(A));next(1);}
        if(stage==1&&wait==20){check(screen().heartActivationEnabled(),"TCP activation unavailable");click(screen().heartActivationHit());}
        if(stage==1&&wait>30&&active().equals(A)){RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.Learn(B,false));next(2);}
        if(stage==2&&wait>20&&RpgClient.state.get("cultivation").getAsLong()==760){check(active().equals(A),"Learning equipped heart without activation");click(screen().heartHit());next(3);}
        if(stage==3&&wait==10){shot("jx3-heart-tcp-original-list.png");click(screen().heartChoiceActivationHit(1));}
        if(stage==3&&wait>20&&active().equals(B)){check(!SkillBookScreen.active(RpgClient.LIBRARY.get(MEMBER)),"Inactive member stayed enabled on TCP peer");write("peer-stage.txt","mounted_b");next(4);}
        if(stage==4&&read("host-stage.txt").equals("owner_isolated")){RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.Cast(0,-1,0,0,0));next(5);}
        if(stage==5&&wait==20){check(mc.player.getHealth()==10,"Inactive member cast crossed server gate");RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.Equip(0,LEGACY));}
        if(stage==5&&wait==35)RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.Cast(0,-1,0,0,0));
        if(stage==5&&wait>45&&mc.player.getHealth()==12){mc.options.guiScale().set(4);mc.resizeDisplay();mc.setScreen(new Jx3SkillScreen(""));next(6);}
        if(stage==6&&wait==15){check(screen().selectedHeart().equals("铁牢律"),"TCP reopen lost actual heart");click(screen().heartHit());}
        if(stage==6&&wait==25)click(screen().heartChoiceHit(0));
        if(stage==6&&wait>35&&screen().heartActivationEnabled()){check(active().equals(B),"Browsing changed server heart");click(screen().heartActivationHit());next(7);}
        if(stage==7&&wait>20&&active().equals(A)){RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.Equip(0,MEMBER));next(8);}
        if(stage==8&&wait==15)RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.Cast(0,-1,0,0,0));
        if(stage==8&&wait==22){check(RpgClient.state.getAsJsonObject("cast").has("id"),"TCP member read bar missing");request(B,A,RpgClient.REVISIONS.get(B));shot("jx3-heart-tcp-custom-readbar.png");}
        if(stage==8&&wait==28)check(active().equals(A)&&RpgClient.state.getAsJsonObject("cast").has("id"),"TCP activation interrupted cast");
        if(stage==8&&wait>45&&mc.player.getHealth()==15){request(B,"",RpgClient.REVISIONS.get(B));next(9);}
        if(stage==9&&wait==15){check(active().equals(A),"Stale-current request accepted");request(B,A,RpgClient.REVISIONS.get(B)-1);}
        if(stage==9&&wait==30){check(active().equals(A),"Stale revision accepted");request(LEGACY,A,RpgClient.REVISIONS.get(LEGACY));}
        if(stage==9&&wait==45){check(active().equals(A)&&mc.player.getHealth()==15,"Invalid intent changed active heart");shot("jx3-heart-tcp-current-gui4.png");mc.screen.onClose();oldCamera=com.ultimate_kevin.mirror_moon_engine.mod.Mod.enabled;oldMode=com.ultimate_kevin.mirror_moon_engine.config.Config.GSON.instance().controlMode;com.ultimate_kevin.mirror_moon_engine.mod.Mod.enabled=true;com.ultimate_kevin.mirror_moon_engine.config.Config.GSON.instance().controlMode=com.ultimate_kevin.mirror_moon_engine.client.ControlMode.TRADITIONAL;next(11);}
        if(stage==11&&wait==15){Jx3MainbarValidation.click(Jx3MainbarValidation.control("Btn_setting"),0);next(12);}
        if(stage==12&&wait==10){check(mc.screen instanceof Jx3KungfuBindingScreen,"TCP gear did not open native state binding");click(((Jx3KungfuBindingScreen)mc.screen).pageControlHit());}
        if(stage==12&&wait==20){click(((Jx3KungfuBindingScreen)mc.screen).pageChoiceHit(4));next(13);}
        if(stage==13&&wait>=20&&Jx3KungfuBars.page(RpgClient.LIBRARY.get(A))==5){check(HudSettings.get().actionBarPage==5&&Jx3ActionBars.boundSlot(0)==64,"TCP default page did not update actual key mapping");shot("jx3-mainbar-tcp-binding-gui4.png");click(((Jx3KungfuBindingScreen)mc.screen).closeHit());next(14);}
        if(stage==14&&wait==10)Jx3MainbarValidation.click(Jx3MainbarValidation.control("Box_Kungfu"),1);
        if(stage==14&&wait==20){check(mc.screen instanceof Jx3KungfuPopupScreen,"TCP right sphere did not open native list");shot("jx3-mainbar-tcp-original-popup.png");}
        if(stage==14&&wait==25)click(((Jx3KungfuPopupScreen)mc.screen).heartHit(B));
        if(stage==14&&wait>40&&active().equals(B)){check(HudSettings.get().actionBarPage==5,"TCP unbound heart changed manual page");Jx3MainbarValidation.click(Jx3MainbarValidation.control("Btn_setting"),0);next(15);}
        if(stage==15&&wait==10)click(((Jx3KungfuBindingScreen)mc.screen).pageControlHit());
        if(stage==15&&wait==20){click(((Jx3KungfuBindingScreen)mc.screen).pageChoiceHit(1));next(16);}
        if(stage==16&&wait>=20&&Jx3KungfuBars.page(RpgClient.LIBRARY.get(B))==2){check(HudSettings.get().actionBarPage==2,"TCP second-heart page not independent");click(((Jx3KungfuBindingScreen)mc.screen).closeHit());next(17);}
        if(stage==17&&wait==10)Jx3MainbarValidation.click(Jx3MainbarValidation.control("Box_Kungfu"),0);
        if(stage==17&&wait==20){click(((Jx3KungfuPopupScreen)mc.screen).heartHit(A));next(18);}
        if(stage==18&&wait>=20&&active().equals(A)){check(HudSettings.get().actionBarPage==5,"TCP return to heart did not restore page");RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.BindKungfuPage(A,0,1,RpgClient.REVISIONS.get(A)));next(19);}
        if(stage==19&&wait==20){check(Jx3KungfuBars.page(RpgClient.LIBRARY.get(A))==5,"TCP stale expected page accepted");RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.BindKungfuPage(A,5,6,RpgClient.REVISIONS.get(A)));}
        if(stage==19&&wait==35){check(Jx3KungfuBars.page(RpgClient.LIBRARY.get(A))==5,"TCP invalid page accepted");RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.BindKungfuPage(A,5,2,RpgClient.REVISIONS.get(A)-1));}
        if(stage==19&&wait==50){check(Jx3KungfuBars.page(RpgClient.LIBRARY.get(A))==5,"TCP stale heart definition changed page");RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.BindKungfuPage(LEGACY,0,1,RpgClient.REVISIONS.get(LEGACY)));}
        if(stage==19&&wait==65){check(Jx3KungfuBars.page(RpgClient.LIBRARY.get(A))==5&&Jx3KungfuBars.page(RpgClient.LIBRARY.get(B))==2&&mc.player.getHealth()==15,"TCP page rejection changed heart data");oldNumberKeys=HudSettings.get().numberKeys;HudSettings.get().numberKeys=true;write("peer-stage.txt","presets_prepare");next(20);}
        if(stage==20&&read("host-stage.txt").equals("presets_ready")&&RpgClient.LIBRARY.containsKey(Jx3PresetValidation.TALENT)&&Jx3CombatPresets.equipmentActive()==1){mc.setScreen(new Jx3CharacterScreen(mc.player));next(21);}
        if(stage==21&&wait==10)click(((Jx3CharacterScreen)mc.screen).equipmentHit(2));
        if(stage==21&&wait==30){check(Jx3CombatPresets.equipmentActive()==2,"TCP character equipment page2 failed");click(((Jx3CharacterScreen)mc.screen).equipmentHit(1));}
        if(stage==21&&wait==50){check(Jx3CombatPresets.equipmentActive()==1,"TCP character page1 roundtrip failed");mc.screen.onClose();Jx3MainbarValidation.click(Jx3MainbarValidation.control("Btn_setting"),0);next(22);}
        if(stage==22&&wait==10)click(((Jx3KungfuBindingScreen)mc.screen).planHit(6));
        if(stage==22&&wait==15)click(((Jx3KungfuBindingScreen)mc.screen).planHeartHit(A));
        if(stage==22&&wait==20)click(((Jx3KungfuBindingScreen)mc.screen).talentHit(5));
        if(stage==22&&wait==25)click(((Jx3KungfuBindingScreen)mc.screen).equipmentHit(2));
        if(stage==22&&wait==30)click(((Jx3KungfuBindingScreen)mc.screen).nameHit());
        if(stage==22&&wait==35)click(((Jx3KungfuBindingScreen)mc.screen).pageChoiceHit(4));
        if(stage==22&&wait==40)click(((Jx3KungfuBindingScreen)mc.screen).presetPageHit());
        if(stage==22&&wait==45)click(((Jx3KungfuBindingScreen)mc.screen).pageChoiceHit(2));
        if(stage==22&&wait==50){click(((Jx3KungfuBindingScreen)mc.screen).saveHit());next(23);}
        if(stage==23&&wait>=20&&Jx3CombatPresets.preset(6).equals(new CombatPreset(A,2,5,3,4))){check(Jx3CombatPresets.equipmentActive()==1&&mc.player.getHealth()==15,"TCP preset edit changed live equipment/health");shot("jx3-presets-tcp-full-saved-gui4.png");click(((Jx3KungfuBindingScreen)mc.screen).closeHit());Jx3MainbarValidation.click(Jx3MainbarValidation.control("Box_Kungfu"),1);next(24);}
        if(stage==24&&wait==10)shot("jx3-presets-tcp-original-mainbar-six.png");
        if(stage==24&&wait==15){click(((Jx3KungfuPopupScreen)mc.screen).presetHit(6));next(25);}
        if(stage==25&&wait>=20&&Jx3CombatPresets.equipmentActive()==2){check(active().equals(A)&&HudSettings.get().actionBarPage==3&&Jx3ActionBars.boundSlot(0)==32,"TCP combined preset did not override heart default5 with explicit page3");Jx3PresetValidation.key(org.lwjgl.glfw.GLFW.GLFW_KEY_1,true);Jx3PresetValidation.key(org.lwjgl.glfw.GLFW.GLFW_KEY_1,false);next(26);}
        if(stage==26&&wait==8){check(RpgClient.state.getAsJsonObject("cast").has("id"),"TCP combined page3 key did not cast existing member");shot("jx3-presets-tcp-page-three-custom-readbar.png");}
        if(stage==26&&wait==45){check(mc.player.getHealth()==18,"TCP combined preset did not finish real healing15->18");RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.CombatPresetSave(6,0,CombatPreset.EMPTY,0));}
        if(stage==26&&wait==60){check(Jx3CombatPresets.preset(6).equals(new CombatPreset(A,2,5,3,4)),"TCP stale save deleted newer preset");RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.CombatPresetApply(6,0,A,RpgClient.REVISIONS.get(A),Jx3CombatPresets.equipmentRevision()));}
        if(stage==26&&wait==75){check(Jx3CombatPresets.equipmentActive()==2&&HudSettings.get().actionBarPage==3,"TCP stale apply changed live selection");RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.EquipmentSet(1,1,Jx3CombatPresets.equipmentRevision()));}
        if(stage==26&&wait==90){check(Jx3CombatPresets.equipmentActive()==2&&Jx3CombatPresets.preset(6).equals(new CombatPreset(A,2,5,3,4))&&mc.player.getHealth()==18,"TCP rejected equipment intent changed state");write("peer-stage.txt","authority");next(10);}
        if(stage==10&&read("host-stage.txt").equals("verified")){if(mc.screen!=null)mc.screen.onClose();write("peer-stage.txt","native_prepare");next(30);}
        if(stage>=30&&stage<=39)nativePeer();
        if(stage==40&&read("host-stage.txt").equals("native_verified")){write("peer-stage.txt","item_menu_prepare");next(41);}
        if(stage==41&&wait>=20&&read("host-stage.txt").equals("item_menu_ready")){
            Jx3ItemMenuValidation.startNetwork(value->{try{write("peer-stage.txt",value);}catch(Exception e){throw new IllegalStateException(e);}});next(42);
        }
        if(stage==42&&Jx3ItemMenuValidation.tick(wait,Jx3KungfuNetworkValidation::shot))next(43);
        if(stage==43&&read("host-stage.txt").equals("item_menu_verified")){HudSettings.get().characterAttributes=new java.util.LinkedHashSet<>(oldAttributes);HudSettings.save();com.ultimate_kevin.mirror_moon_engine.mod.Mod.enabled=oldCamera;com.ultimate_kevin.mirror_moon_engine.config.Config.GSON.instance().controlMode=oldMode;HudSettings.get().numberKeys=oldNumberKeys;mc.options.guiScale().set(oldScale);mc.resizeDisplay();write("peer-result.txt","PASS\nProtocol32 actual TCP client: original source card/header activation and GUI2/4, learning and actual current state, private ownership, inactive member rejection, legacy and active member custom healing/readbar, casting and stale/non-heart intent rejection, native sphere+gear page binding and default-page key mapping, stale/invalid intent rejection and perUUID persistence verified. Full original preset6 editor/name/page/save, four-set character tab2->1, combined apply with explicit page3 overriding heart default5, actual key1 custom readbar/heal15->18 and stale save/apply/equipment rejection passed across TCP. Actual native character message29/menu14slots/right-click ring/bag equip/set2->1 with UUID-tagged source items and existing custom key1 readbar/heal10to13 passed. Derived original constitution1616/health1636, ring1618/restoration, therapy25 plus spell184 heal13to222, source join and above1024 client attributes verified. Original detail checkbox hides VITALITY from actual main list, persists local preference, retains derived health/gear/skills and does not change host UI. Actual packet31 popup-use/stale-source rejection and original isolated preview/turn/reset/Escape/source-change dismissal atGUI2/4, modal split cancellation, native worn armor synchronization, movement/background camera/custom heal10to13 verified on TCP. Preview remains MC actor adapter, not original JX3 meshes/native eligibility. Controlled native callbacks, not physical hardware or real-account signature authentication.\n");mc.getConnection().getConnection().disconnect(net.minecraft.network.chat.Component.literal("心法联机验证完成"));done=true;mc.stop();}
    }
}
