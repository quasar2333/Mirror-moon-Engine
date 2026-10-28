package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.MirrorMoonEngine;
import com.ultimate_kevin.mirror_moon_engine.mod.Mod;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.HudLayout;
import com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgServer;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgBagStorage;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgBagMenu;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgBagRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.loading.FMLEnvironment;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.nio.file.Files;
import java.nio.file.Path;

/** Opt-in two-process fixture, excluded from releases. TCP listens exclusively on loopback. */
@net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid=MirrorMoonEngine.MOD_ID,value=Dist.CLIENT)
public final class Jx3NetworkValidation {
    private static int ticks,stage,wait,total;
    private static ServerData destination;
    private static net.minecraft.client.multiplayer.ServerStatusPinger pinger;
    private static int statusAttempts,statusStarted;
    private static boolean done,connected;
    private static volatile boolean verified;
    private static net.minecraft.nbt.CompoundTag ownerBankBefore;
    static Path root(){String configured=System.getProperty("mirrorMoon.jx3NetworkRoot","");return configured.isEmpty()?Minecraft.getInstance().gameDirectory.toPath().toAbsolutePath().normalize().getParent().resolve("build/ui-port/network-validation"):Path.of(configured).toAbsolutePath().normalize();}
    private static Path file(String name){return root().resolve(name);}
    private static String read(String name)throws Exception{return Files.isRegularFile(file(name))?Files.readString(file(name)).strip():"";}
    private static void write(String name,String value)throws Exception{Files.createDirectories(root());Files.writeString(file(name),value);}
    private static void check(boolean condition,String message){if(!condition)throw new IllegalStateException(message);}
    private static void shot(String name){var mc=Minecraft.getInstance();Screenshot.grab(mc.gameDirectory,name,mc.getMainRenderTarget(),ignored->{});}

    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event){
        String mode=System.getProperty("mirrorMoon.jx3Network","");
        if(mode.isEmpty()||FMLEnvironment.production&&!Boolean.getBoolean("mirrorMoon.productionValidation")||done||event.phase!=TickEvent.Phase.END)return;
        var mc=Minecraft.getInstance();mc.setWindowActive(true);mc.options.pauseOnLostFocus=false;
        try{check(++total<4800,"Bank/chat/party TCP timeout at stage "+stage);if(mode.equals("host"))host();else if(mode.equals("peer"))peer();else throw new IllegalStateException(mode);}
        catch(Throwable failure){done=true;com.mojang.logging.LogUtils.getLogger().error("JX3 network validation failed stage="+stage,failure);try{write(mode+"-result.txt","FAIL stage="+stage+": "+failure);shot("jx3-bank-chat-tcp-"+mode+"-failure.png");}catch(Exception ignored){}}
        if(done&&Boolean.getBoolean("mirrorMoon.productionValidation"))mc.stop();
    }

    private static void host()throws Exception{
        var mc=Minecraft.getInstance();if(mc.player==null||mc.getSingleplayerServer()==null||!RpgClient.connected())return;
        if(stage==0){
            if(++ticks<(Boolean.getBoolean("mirrorMoon.jx3NetworkOnly")?80:2400))return;
            boolean networkOnly=Boolean.getBoolean("mirrorMoon.jx3NetworkOnly");
            if(!networkOnly){String result=Files.readString(mc.gameDirectory.toPath().toAbsolutePath().normalize().getParent().resolve("build/jx3-backpack-client-result.txt"));check(result.startsWith("PASS")&&result.contains("Original bag layout PASS"),"Current native checks did not finish before network check");}
            check(mc.getSingleplayerServer().getWorldData().getLevelName().equals("MirrorMoon-JX3-Backpack-Validation"),"Bank/chat/party TCP requires its owned disposable world");
            check(RpgNetwork.protocolVersion().equals("32")&&Jx3UiSkin.hudReady(),"Wrong protocol or missing original UI");
            check(mc.getResourcePackRepository().getSelectedIds().stream().noneMatch(id->id.startsWith("file/")),"Host selected external resources");
            check(mc.gameDirectory.toPath().resolve("saves/MirrorMoon-JX3-Backpack-Validation/level.dat").toFile().isFile(),"Network fixture is not the disposable validation world");
            int port;try(var socket=new ServerSocket(0,1,InetAddress.getByName("127.0.0.1"))){port=socket.getLocalPort();}
            Files.createDirectories(root());Files.deleteIfExists(file("peer-result.txt"));Files.deleteIfExists(file("peer-stage.txt"));Files.deleteIfExists(file("host-result.txt"));
            var server=mc.getSingleplayerServer();server.submit(()->{
                server.setUsesAuthentication(false);
                try{server.getConnection().startTcpServerListener(InetAddress.getByName("127.0.0.1"),port);}catch(java.io.IOException ex){throw new java.io.UncheckedIOException(ex);}
                return null;
            }).get();
            write("port.txt",Integer.toString(port));write("host-stage.txt","listening");stage=1;
            com.mojang.logging.LogUtils.getLogger().info("JX3 validation loopback TCP ready at 127.0.0.1:{}",port);
        }
        if(stage==1){
            var server=mc.getSingleplayerServer();var remote=server.getPlayerList().getPlayerByName("Jx3Peer");if(remote==null)return;
            check(!remote.connection.connection.isMemoryConnection(),"Peer used an in-memory connection");
            var hostId=mc.player.getUUID();server.submit(()->{
                var owner=server.getPlayerList().getPlayer(hostId);var peer=server.getPlayerList().getPlayerByName("Jx3Peer");
                var scoreboard=server.getScoreboard();var team=scoreboard.getPlayerTeam("mme_jx3_tcp");if(team==null)team=scoreboard.addPlayerTeam("mme_jx3_tcp");
                scoreboard.addPlayerToTeam(owner.getScoreboardName(),team);scoreboard.addPlayerToTeam(peer.getScoreboardName(),team);
                peer.teleportTo(owner.serverLevel(),owner.getX()+2,owner.getY(),owner.getZ(),0,0);peer.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
                var runtime=RpgServer.get(server);runtime.character(peer).role="少林";runtime.character(peer).roleIcon="shaolin";
                server.getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_NATURAL_REGENERATION).set(false,server);
                peer.setHealth(12);peer.getInventory().clearContent();var bag=runtime.bags.initialize(peer);bag.clearContent();
                bag.swapBag(1,new ItemStack(RpgBagRegistry.TRAVELLER_BAG.get()));bag.setItem(RpgBagStorage.address(0,59),new ItemStack(Items.STONE,64));
                runtime.character(peer).lockedInventory.clear();peer.inventoryMenu.broadcastChanges();
                return null;
            }).get();write("host-stage.txt","initial");stage=2;
        }
        if(stage==2&&read("peer-stage.txt").equals("seen_initial")){
            mc.getSingleplayerServer().submit(()->{
                var peer=mc.getSingleplayerServer().getPlayerList().getPlayerByName("Jx3Peer");var runtime=RpgServer.get(peer.server);
                peer.setHealth(5);peer.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,6000,1));
                runtime.character(peer).role="纯阳";runtime.character(peer).roleIcon="chunyang";return null;
            }).get();write("host-stage.txt","changed");stage=3;
        }
        if(stage==3&&read("peer-stage.txt").equals("inventory_done")){
            verified=mc.getSingleplayerServer().submit(()->{
                var peer=mc.getSingleplayerServer().getPlayerList().getPlayerByName("Jx3Peer");
                if(peer==null)return false;var runtime=RpgServer.get(peer.server);var bag=runtime.bags.get(peer);
                return RpgBagStorage.itemAddresses().stream().map(bag::getItem).filter(item->item.is(Items.STONE)).mapToInt(ItemStack::getCount).sum()==64
                        &&bag.getItem(RpgBagStorage.address(0,59)).getCount()==57&&bag.getItem(RpgBagStorage.address(0,58)).getCount()==7
                        &&peer.getInventory().items.stream().allMatch(ItemStack::isEmpty)&&peer.containerMenu.getCarried().isEmpty()
                        &&runtime.character(peer).lockedInventory.equals(java.util.Set.of(RpgBagStorage.address(0,59)));
            }).get();check(verified,"TCP peer inventory did not conserve actual server items");
            mc.getSingleplayerServer().submit(()->{
                var server=mc.getSingleplayerServer();var peer=server.getPlayerList().getPlayerByName("Jx3Peer");var owner=server.getPlayerList().getPlayer(mc.player.getUUID());var r=RpgServer.get(server);
                ownerBankBefore=r.banks.get(owner).save();r.banks.forget(peer);
                peer.getPersistentData().getCompound(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG).remove(com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgBanks.KEY);
                peer.getEnderChestInventory().clearContent();var item=new ItemStack(Items.DIAMOND,19);item.getOrCreateTag().putString("bankOwner",peer.getUUID().toString());peer.getEnderChestInventory().setItem(26,item);
                r.character(peer).bankPackages=0;r.grantCurrency(peer,5000-r.character(peer).copper);
                var pos=peer.blockPosition().offset(2,0,1);var state=net.minecraft.world.level.block.Blocks.ENDER_CHEST.defaultBlockState();peer.serverLevel().setBlock(pos,state,3);peer.serverLevel().setBlock(pos.above(),net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(),3);
                state.use(peer.serverLevel(),peer,net.minecraft.world.InteractionHand.MAIN_HAND,new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(pos),net.minecraft.core.Direction.UP,pos,false));
                check(peer.containerMenu instanceof com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgBankMenu,"TCP real ender block did not create bank menu");return null;
            }).get();write("host-stage.txt","bank_open");stage=5;
        }
        if(stage==5&&read("peer-stage.txt").equals("bank_done")){
            mc.getSingleplayerServer().submit(()->{
                var server=mc.getSingleplayerServer();var peer=server.getPlayerList().getPlayerByName("Jx3Peer");var owner=server.getPlayerList().getPlayer(mc.player.getUUID());var r=RpgServer.get(server);var bag=r.bags.get(peer);
                check(r.banks.get(peer).isEmpty()&&r.character(peer).bankPackages==1&&r.character(peer).copper==3000,"TCP bank purchase/withdrawal mutated wrong counts");
                check(bag.getItem(0).getCount()==19&&bag.getItem(0).getTag().getString("bankOwner").equals(peer.getUUID().toString()),"TCP bank item ownership/count changed");
                check(ownerBankBefore.equals(r.banks.get(owner).save()),"TCP peer changed the host's private bank");
                check(bag.getItem(RpgBagStorage.address(0,58)).getCount()==7&&bag.getItem(RpgBagStorage.address(0,59)).getCount()==57,"TCP bank operation changed existing skill inventory");return null;
            }).get();
            var entry=RpgClient.PARTY.stream().filter(member->member.get("account").getAsString().equals("Jx3Peer")).findFirst();
            if(entry.isEmpty()||entry.get().get("health").getAsDouble()!=5)return;
            check(entry.get().get("role").getAsString().equals("纯阳"),"Host did not receive the changed peer profession");
            var peer=mc.getSingleplayerServer().getPlayerList().getPlayerByName("Jx3Peer");if(!Jx3Minimap.receivedPing(peer.getX()+7,peer.getZ()))return;
            shot("jx3-network-host-roster.png");if(Boolean.getBoolean("mirrorMoon.jx3ChatNetwork")){write("host-stage.txt","chat");stage=6;}else{write("host-stage.txt","finish");stage=4;}
        }
        if(stage==6&&Jx3ChatNetworkValidation.host()){write("host-stage.txt","finish");stage=4;}
        if(stage==4&&read("peer-result.txt").startsWith("PASS")){
            if(mc.getSingleplayerServer().getPlayerList().getPlayerByName("Jx3Peer")!=null)return;
            var entry=RpgClient.PARTY.stream().filter(member->member.get("account").getAsString().equals("Jx3Peer")).findFirst();
            if(entry.isEmpty()||entry.get().get("online").getAsBoolean())return;
            shot("jx3-network-peer-offline.png");write("host-result.txt","PASS\nProtocol "+RpgNetwork.protocolVersion()+" two actual Minecraft processes: integrated host and loopback TCP peer. Forge handshake, profession/health/native debuff, raid click selection; actual 60-cell bag menu/data, atomic lock packet20, protected sort, source-checked split packet21 and placement conserved 64 stones at expanded cells58/59; actual ender block opened new personal-bank menu/data with19 UUID-tagged diamonds; original purchase confirmation charged2000 copper; bank split7, deposit and withdrawal preserved19 diamonds and left host private-bank NBT unchanged; shared map ping reached both clients; disconnect became an offline roster row. Physical input and full UI fidelity are not claimed.\n");
            done=true;
        }
    }

    private static com.google.gson.JsonObject member(String account){return RpgClient.PARTY.stream().filter(m->m.get("account").getAsString().equals(account)).findFirst().orElseThrow();}
    private static void bagButton(String name){var screen=(Jx3BackpackScreen)Minecraft.getInstance().screen;var button=screen.children().stream().filter(w->w instanceof Button b&&b.getMessage().getString().equals(name)).map(w->(Button)w).findFirst().orElseThrow();double x=screen.screenCoordinate(button.getX()+button.getWidth()/2d),y=screen.screenCoordinate(button.getY()+button.getHeight()/2d);screen.mouseClicked(x,y,0);screen.mouseReleased(x,y,0);}
    private static void bagSlot(int index){var mc=Minecraft.getInstance();var screen=(Jx3BackpackScreen)mc.screen;var slot=screen.getMenu().slots.get(index);
        double sx=screen.screenCoordinate(screen.getGuiLeft()+screen.getXSize()-25),sy=screen.screenCoordinate(screen.getGuiTop()+screen.getYSize()-47);
        screen.mouseScrolled(sx,sy,1000);for(int attempt=0;attempt<100&&(slot.x<-9000||slot.y<-9000);attempt++)screen.mouseScrolled(sx,sy,-1);
        check(slot.x>-9000&&slot.y>-9000,"TCP original slot is outside viewport: "+index);
        double x=screen.screenCoordinate(screen.getGuiLeft()+slot.x+8),y=screen.screenCoordinate(screen.getGuiTop()+slot.y+8);screen.mouseClicked(x,y,0);screen.mouseReleased(x,y,0);}
    private static boolean locked(int index){return RpgClient.state.getAsJsonArray("lockedInventory").asList().stream().anyMatch(value->value.getAsInt()==index);}
    private static void bankSlot(int index,int button){var s=(Jx3PersonalBankScreen)Minecraft.getInstance().screen;var slot=s.getMenu().slots.get(index);var r=s.bankBounds();double x=s.screenCoordinate(r.x()+r.width()-25),y=s.screenCoordinate(r.y()+r.height()-47);
        s.mouseScrolled(x,y,1000);for(int attempt=0;attempt<100&&(slot.x<-9000||slot.y<-9000);attempt++)s.mouseScrolled(x,y,-1);check(slot.x>-9000&&slot.y>-9000,"TCP bank slot hidden");
        x=s.screenCoordinate(s.getGuiLeft()+slot.x+8);y=s.screenCoordinate(s.getGuiTop()+slot.y+8);s.mouseClicked(x,y,button);s.mouseReleased(x,y,button);}
    private static void bankPurchase(){var s=(Jx3PersonalBankScreen)Minecraft.getInstance().screen;var b=s.children().stream().filter(w->w instanceof net.minecraft.client.gui.components.AbstractWidget a&&a.getMessage().getString().equals("购")).map(w->(net.minecraft.client.gui.components.AbstractWidget)w).findFirst().orElseThrow();double x=s.screenCoordinate(b.getX()+b.getWidth()/2d),y=s.screenCoordinate(b.getY()+b.getHeight()/2d);s.mouseClicked(x,y,0);s.mouseReleased(x,y,0);}
    private static void peer()throws Exception{
        var mc=Minecraft.getInstance();
        if(!connected){
            if(mc.getOverlay()!=null||!(mc.screen instanceof TitleScreen||mc.screen!=null&&mc.screen.getClass().getSimpleName().equals("AccessibilityOnboardingScreen"))||++ticks<40)return;
            if(read("port.txt").isEmpty())return;
            if(destination==null){check(++statusAttempts<=3,"Actual Forge status query did not finish after3 attempts");statusStarted=ticks;int port=Integer.parseInt(read("port.txt"));check(port>0&&port<65536,"Invalid loopback port");destination=new ServerData("JX3 本机验证","127.0.0.1:"+port,false);pinger=new net.minecraft.client.multiplayer.ServerStatusPinger();pinger.pingServer(destination,()->{});return;}
            pinger.tick();if(destination.ping<0){if(ticks-statusStarted>=100){pinger.removeAll();destination=null;}return;}check(destination.forgeData!=null,"Status query did not identify Forge");write("status.txt","PASS actual loopback Forge status, ping="+destination.ping+", attempts="+statusAttempts);pinger.removeAll();
            connected=true;mc.getWindow().setTitle("镜月 · 剑网三 UI 联机验证客户端");
            ConnectScreen.startConnecting(mc.screen,mc,ServerAddress.parseString(destination.ip),destination,false);return;
        }
        if(++ticks%60==0)write("peer-diagnostics.json",com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillCodec.GSON.toJson(java.util.Map.of("stage",stage,"phase",read("host-stage.txt"),"connected",RpgClient.connected(),"party",RpgClient.PARTY,"player",mc.player!=null)));
        check(!(mc.screen instanceof net.minecraft.client.gui.screens.DisconnectedScreen),"TCP login disconnected");
        if(mc.player!=null&&Boolean.getBoolean("mirrorMoon.jx3ChatNetwork")&&(stage==6||stage==3&&read("host-stage.txt").equals("chat"))){stage=6;if(Jx3ChatNetworkValidation.peer())stage=3;else return;}
        if(mc.player==null||!RpgClient.connected()||RpgClient.PARTY.size()!=2)return;
        check(mc.getSingleplayerServer()==null&&!mc.getConnection().getConnection().isMemoryConnection(),"Peer did not use the remote TCP server");
        if(stage==0&&read("host-stage.txt").equals("initial")){
            var self=member("Jx3Peer");if(self.get("health").getAsDouble()!=12||!self.get("role").getAsString().equals("少林"))return;
            check(Jx3PartyFrames.ready()&&Jx3UiSkin.roleSprite("少林","shaolin")!=null,"Peer original raid artwork/profession icon did not load");
            var other=RpgClient.PARTY.stream().filter(m->!m.get("account").getAsString().equals("Jx3Peer")).findFirst().orElseThrow();int index=RpgClient.PARTY.indexOf(other);
            var local=Jx3PartyFrames.cell(index);var window=mc.getWindow();var rect=Jx3Hud.rectangle(HudSettings.get(),HudLayout.Part.PARTY,window.getGuiScaledWidth(),window.getGuiScaledHeight());
            double x=rect.x()+(local.x()+local.width()/2d)*rect.scale(),y=rect.y()+(local.y()+local.height()/2d)*rect.scale();
            check(Jx3PartyFrames.click(mc,x,y)&&Mod.lockOnTarget!=null&&Mod.lockOnTarget.getId()==other.get("entity").getAsInt(),"TCP peer raid click did not select the actual host entity");
            RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.Watch(Mod.lockOnTarget.getId(),-1));shot("jx3-network-peer-initial.png");write("peer-stage.txt","seen_initial");stage=1;
        }
        if(stage==1&&read("host-stage.txt").equals("changed")){
            var self=member("Jx3Peer");if(self.get("health").getAsDouble()!=5||!self.get("role").getAsString().equals("纯阳"))return;
            if(self.getAsJsonArray("buffs").asList().stream().noneMatch(value->value.getAsJsonObject().has("nativeEffect")&&value.getAsJsonObject().get("nativeEffect").getAsString().equals("minecraft:slowness")&&value.getAsJsonObject().get("negative").getAsBoolean()))return;
            shot("jx3-network-peer-changed.png");mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player));stage=2;wait=0;
        }
        if(stage==2&&++wait==20){check(mc.player.containerMenu instanceof RpgBagMenu&&((RpgBagMenu)mc.player.containerMenu).capacities().equals(java.util.List.of(60,32,0,0,0,0)),"TCP original menu capacities did not synchronize");bagButton("锁定");bagSlot(RpgBagStorage.address(0,59));bagButton("确定");}
        if(stage==2&&wait==40){check(locked(RpgBagStorage.address(0,59)),"TCP lock draft did not acknowledge expanded cell");bagButton("整理");}
        if(stage==2&&wait==60){check(mc.player.containerMenu.slots.get(RpgBagStorage.address(0,59)).getItem().getCount()==64,"TCP sort moved locked expanded source");bagButton("拆分");bagSlot(RpgBagStorage.address(0,59));}
        if(stage==2&&wait==63)shot("jx3-network-original-quantity.png");
        if(stage==2&&wait==65){var screen=(Jx3BackpackScreen)mc.screen;check(screen.quantityInput()!=null,"TCP split did not open the original quantity dialog");screen.charTyped('7',0);screen.keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_ENTER,0,0);}
        if(stage==2&&wait==85){var screen=(Jx3BackpackScreen)mc.screen;check(screen.getMenu().getCarried().getCount()==7&&screen.getMenu().slots.get(RpgBagStorage.address(0,59)).getItem().getCount()==57,"TCP split did not acknowledge seven actual expanded items");bagButton("拆分");bagSlot(RpgBagStorage.address(0,58));}
        if(stage==2&&wait==105){check(mc.player.containerMenu.getCarried().isEmpty()&&mc.player.containerMenu.slots.get(RpgBagStorage.address(0,58)).getItem().getCount()==7&&mc.player.containerMenu.slots.get(RpgBagStorage.address(0,59)).getItem().getCount()==57,"TCP placement lost items");shot("jx3-network-peer-backpack.png");mc.player.closeContainer();Jx3Minimap.ping(mc.player.getX()+7,mc.player.getZ());write("peer-stage.txt","inventory_done");stage=3;}
        if(stage==3&&read("host-stage.txt").equals("bank_open")&&mc.screen instanceof Jx3PersonalBankScreen){stage=5;wait=0;}
        int bankSource=com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgBankMenu.BANK+RpgBagStorage.address(0,26);
        if(stage==5)wait++;
        if(stage==5&&wait==20)bankPurchase();
        if(stage==5&&wait==25){var s=(Jx3PersonalBankScreen)mc.screen;var r=s.purchaseButton(true);double x=s.screenCoordinate(r.x()+r.width()/2d),y=s.screenCoordinate(r.y()+r.height()/2d);s.mouseClicked(x,y,0);s.mouseReleased(x,y,0);}
        if(stage==5&&wait==40){check(((com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgBankMenu)mc.player.containerMenu).purchased()==1&&RpgClient.state.get("copper").getAsLong()==3000,"TCP bank original purchase did not synchronize: count="+((com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgBankMenu)mc.player.containerMenu).purchased()+", copper="+RpgClient.state.get("copper"));bagButton("拆分");}
        if(stage==5&&wait==50)bankSlot(bankSource,0);
        if(stage==5&&wait==65){var s=(Jx3PersonalBankScreen)mc.screen;check(s.bankQuantityInput()!=null,"TCP bank split dialog absent");s.charTyped('7',0);s.keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_ENTER,0,0);}
        if(stage==5&&wait==80){check(mc.player.containerMenu.getCarried().getCount()==7&&mc.player.containerMenu.slots.get(bankSource).getItem().getCount()==12,"TCP bank split amount not acknowledged");bagSlot(0);}
        if(stage==5&&wait==95){var s=(Jx3PersonalBankScreen)mc.screen;s.keyPressed(org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE,0,0);bagSlot(0);}
        if(stage==5&&wait==100){var s=(Jx3PersonalBankScreen)mc.screen;var r=s.bankBounds();double x=s.screenCoordinate(r.x()+15),y=s.screenCoordinate(r.y()+51);s.mouseClicked(x,y,0);s.mouseReleased(x,y,0);}
        if(stage==5&&wait==110){check(mc.player.containerMenu.slots.get(bankSource).getItem().getCount()==19&&mc.player.containerMenu.slots.get(0).getItem().isEmpty(),"TCP bank deposit lost item");bankSlot(bankSource,1);}
        if(stage==5&&wait==125)bagSlot(0);
        if(stage==5&&wait==130){var s=(Jx3PersonalBankScreen)mc.screen;double x=s.screenCoordinate(s.getGuiLeft()+15),y=s.screenCoordinate(s.getGuiTop()+51);s.mouseClicked(x,y,0);s.mouseReleased(x,y,0);}
        if(stage==5&&wait==140){check(mc.player.containerMenu.slots.get(0).getItem().getCount()==19&&mc.player.containerMenu.getCarried().isEmpty(),"TCP bank withdrawal lost item");shot("jx3-network-personal-bank.png");mc.player.closeContainer();write("peer-stage.txt","bank_done");stage=3;}
        if(stage==3&&read("host-stage.txt").equals("finish")){
            check(Jx3Minimap.receivedPing(mc.player.getX()+7,mc.player.getZ()),"TCP shared-map ping did not return to the sender");
            check(mc.getConnection().getConnection().getRemoteAddress() instanceof java.net.InetSocketAddress,"Peer remote address was not TCP");
            write("peer-result.txt","PASS\nProtocol "+RpgNetwork.protocolVersion()+" actual TCP client: original pack/fonts/raid icons; shared ping received by sender and host; raid callback selected host; health12->5, Shaolin->Chunyang and native negative Slowness; actual60-cell bag split/locks preserved64 stones; actual personal-bank menu, original expansion confirmation, bank number-dialog split7, deposit and withdrawal preserved19 UUID-tagged diamonds.\n");
            mc.getConnection().getConnection().disconnect(net.minecraft.network.chat.Component.literal("本机联机验证完成"));done=true;
        }
    }
}
