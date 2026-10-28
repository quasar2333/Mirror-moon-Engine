package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.MirrorMoonEngine;
import com.ultimate_kevin.mirror_moon_engine.mixin.KeyboardInputAccessor;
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
import net.minecraft.nbt.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.*;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.lwjgl.glfw.GLFW;
import java.net.*;
import java.nio.file.*;
import java.util.*;

/** Actual installed TCP transactions against one NPC, confined to the named disposable world. */
@net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid=MirrorMoonEngine.MOD_ID,value=Dist.CLIENT)
public final class Jx3ShopNetworkValidation {
    private static final String SHOP="mirror_moon_engine:jx3_shop_tcp_validation",PEER="Jx3ShopPeer";
    private static int stage,wait,total,npcId,oldMenu,merchantStaleRevision;
    private static UUID npcUuid,ownerId,merchantNpcUuid;
    private static boolean done,connecting;
    private static net.minecraft.client.multiplayer.ServerStatusPinger pinger;
    private static int statusAttempts,statusStarted;
    private static ServerData destination;
    private static void check(boolean value,String message){if(!value)throw new IllegalStateException(message);}
    private static Path root(){return Path.of(System.getProperty("mirrorMoon.jx3ShopNetworkRoot")).toAbsolutePath().normalize();}
    private static String read(String name)throws Exception{var p=root().resolve(name);return Files.exists(p)?Files.readString(p).strip():"";}
    private static void write(String name,String value)throws Exception{Files.createDirectories(root());Files.writeString(root().resolve(name),value);}
    private static void next(int value){stage=value;wait=0;}
    private static Jx3ShopScreen screen(){check(Minecraft.getInstance().screen instanceof Jx3ShopScreen,"Original NPC shop missing");return (Jx3ShopScreen)Minecraft.getInstance().screen;}
    private static RpgShopMenu menu(){return screen().getMenu();}
    private static void click(Jx3Layout.Rect r,int button){var mc=Minecraft.getInstance();var mouse=(MouseInputAccessor)mc.mouseHandler;mouse.mirrorMoon$onMove(mc.getWindow().getWindow(),(r.x()+r.width()/2d)*mc.getWindow().getScreenWidth()/mc.getWindow().getGuiScaledWidth(),(r.y()+r.height()/2d)*mc.getWindow().getScreenHeight()/mc.getWindow().getGuiScaledHeight());mouse.mirrorMoon$onPress(mc.getWindow().getWindow(),button,GLFW.GLFW_PRESS,0);mouse.mirrorMoon$onPress(mc.getWindow().getWindow(),button,GLFW.GLFW_RELEASE,0);}
    private static void key(int value){var mc=Minecraft.getInstance();var keyboard=(KeyboardInputAccessor)mc.keyboardHandler;keyboard.mirrorMoon$keyPress(mc.getWindow().getWindow(),value,0,GLFW.GLFW_PRESS,0);keyboard.mirrorMoon$keyPress(mc.getWindow().getWindow(),value,0,GLFW.GLFW_RELEASE,0);}
    private static void quantity(String value){key(GLFW.GLFW_KEY_BACKSPACE);var mc=Minecraft.getInstance();value.codePoints().forEach(c->((KeyboardInputAccessor)mc.keyboardHandler).mirrorMoon$charTyped(mc.getWindow().getWindow(),c,0));}
    private static void control(String value){click(screen().shopControlHit(value),0);}
    private static void slot(int address,int button){var s=screen();var slot=menu().slots.get(address);check(slot.x>-9000,"Requested item is hidden");click(new Jx3Layout.Rect((int)s.screenCoordinate(s.getGuiLeft()+slot.x),(int)s.screenCoordinate(s.getGuiTop()+slot.y),(int)s.screenCoordinate(16),(int)s.screenCoordinate(16)),button);}
    private static int count(Item item){return RpgBagStorage.itemAddresses().stream().map(i->menu().slots.get(i).getItem()).filter(s->s.is(item)).mapToInt(ItemStack::getCount).sum();}
    private static long copper(){return RpgClient.state.get("copper").getAsLong();}
    private static long coin(){return RpgClient.state.get("coin").getAsLong();}
    private static int remaining(){return menu().snapshot.getAsJsonArray("goods").get(0).getAsJsonObject().get("remaining").getAsInt();}
    private static ItemStack restoredItem(String value){try{return ItemStack.of(TagParser.parseTag(value));}catch(Exception ex){throw new IllegalStateException(ex);}}
    private static boolean open(){var mc=Minecraft.getInstance();var npc=mc.level.getEntity(npcId);if(npc==null)return false;if(mc.screen!=null)mc.screen.onClose();mc.gameMode.interact(mc.player,npc,InteractionHand.MAIN_HAND);return true;}
    private static void intent(int id,int revision,int action,int index,int amount){RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.ShopAction(id,revision,action,index,amount,0));}
    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent event){
        String mode=System.getProperty("mirrorMoon.jx3ShopNetwork","");if(mode.isEmpty()||done||!Boolean.getBoolean("mirrorMoon.productionValidation")||event.phase!=TickEvent.Phase.END)return;
        var mc=Minecraft.getInstance();mc.setWindowActive(true);mc.options.pauseOnLostFocus=false;
        try{check(++total<4800,"Shop TCP timeout at stage "+stage);if(mode.equals("host"))host();else if(mode.equals("peer"))peer();else throw new IllegalStateException(mode);}
        catch(Throwable failure){done=true;com.mojang.logging.LogUtils.getLogger().error("Shop TCP failed stage="+stage,failure);try{Screenshot.grab(mc.gameDirectory,"jx3-shop-tcp-"+mode+"-failure.png",mc.getMainRenderTarget(),ignored->{});write(mode+"-result.txt","FAIL stage="+stage+": "+failure+" screen="+(mc.screen==null?"none":mc.screen.getClass().getName()));}catch(Exception ignored){}mc.stop();}
    }
    private static void host()throws Exception{
        var mc=Minecraft.getInstance();var server=mc.getSingleplayerServer();if(mc.player==null||server==null||!RpgClient.connected())return;wait++;
        if(stage==0&&wait>=100){
            check(server.getWorldData().getLevelName().equals("MirrorMoon-JX3-Backpack-Validation"),"Shop TCP requires owned disposable world");ownerId=mc.player.getUUID();
            check(RpgNetwork.protocolVersion().equals("32"),"Wrong protocol");check(mc.getResourcePackRepository().getSelectedIds().stream().noneMatch(s->s.startsWith("file/")),"Host external pack selected");
            server.submit(()->{try{
                var r=RpgServer.get(server);var d=new ShopDefinition();d.id=SHOP;d.name="联机商店";
                for(String name:List.of("apple","bag")){var g=new ShopDefinition.Goods();g.key=name;g.item=name.equals("apple")?"minecraft:apple":"mirror_moon_engine:small_bag";g.count=name.equals("apple")?2:1;g.copper=name.equals("apple")?4:3;g.coin=name.equals("apple")?1:0;g.stock=5;g.buyStep=3;g.buyLimit=3;g.selectors.put("SchoolSelector",List.of(name.equals("apple")?"天策":"纯阳"));g.numericSelectors.put("LevelSelector",name.equals("apple")?100:200);d.goods.add(g);}
                var v=new ShopDefinition.Value();v.item="minecraft:diamond";v.sellCopper=2;d.values.add(v);Files.createDirectories(r.shops.directory);Files.writeString(r.shops.directory.resolve("jx3_shop_tcp_validation.json"),SkillCodec.GSON.toJson(d));r.shops.reload();
                var p=server.getPlayerList().getPlayer(ownerId);p.closeContainer();p.getInventory().clearContent();r.bags.initialize(p).clearContent();var c=r.character(p);c.copper=1000;c.coin=100;c.shopBuyback.clear();c.shopAutoRepair=false;c.shopAutoSell=false;r.syncProgress(p);
                var npc=EntityType.VILLAGER.create(p.serverLevel());npc.setPos(p.getX()+2,p.getY(),p.getZ());npc.setNoAi(true);npc.setNoGravity(true);npc.setPersistenceRequired();npc.addTag(RpgShops.TAG_PREFIX+SHOP);p.serverLevel().addFreshEntity(npc);npcId=npc.getId();npcUuid=npc.getUUID();return null;
            }catch(Exception ex){throw new IllegalStateException(ex);}}).get();
            int port;try(var listener=new ServerSocket(0,1,InetAddress.getByName("127.0.0.1"))){port=listener.getLocalPort();}
            server.submit(()->{server.setUsesAuthentication(false);try{server.getConnection().startTcpServerListener(InetAddress.getByName("127.0.0.1"),port);}catch(java.io.IOException ex){throw new java.io.UncheckedIOException(ex);}return null;}).get();write("port.txt",Integer.toString(port));write("npc.txt",Integer.toString(npcId));write("host-stage.txt","listening");next(1);
        }
        if(stage==1&&server.getPlayerList().getPlayerByName(PEER)!=null){
            server.submit(()->{var p=server.getPlayerList().getPlayerByName(PEER);check(!p.connection.connection.isMemoryConnection(),"Peer did not connect via TCP");var r=RpgServer.get(server);var owner=server.getPlayerList().getPlayer(ownerId);p.closeContainer();p.teleportTo(owner.serverLevel(),owner.getX()-1,owner.getY(),owner.getZ(),0,0);p.getInventory().clearContent();var bag=r.bags.initialize(p);bag.clearContent();var item=new ItemStack(Items.DIAMOND,5);item.getOrCreateTag().putString("owner",p.getUUID().toString());bag.setItem(RpgBagStorage.address(0,23),item);var c=r.character(p);c.copper=100;c.coin=10;c.shopBuyback.clear();c.shopAutoRepair=false;c.shopAutoSell=false;c.lockedInventory.clear();r.syncProgress(p);return null;}).get();write("host-stage.txt","ready");next(2);
        }
        if(stage==2&&read("peer-stage.txt").equals("shared_stock")&&open())next(3);
        if(stage==3&&wait==20){check(copper()==1000&&coin()==100&&remaining()==2&&menu().snapshot.getAsJsonArray("buyback").isEmpty(),"Host received stale shared stock or another player's ledger");screen().batchPurchase(0);}
        if(stage==3&&wait==25){quantity("2");key(GLFW.GLFW_KEY_ENTER);}
        if(stage==3&&wait>35&&copper()==992&&coin()==98&&count(Items.APPLE)==4){check(remaining()==0,"Shared NPC stock did not reach zero");write("host-stage.txt","soldout");next(4);}
        if(stage==4&&read("peer-stage.txt").equals("check_authority")){
            check(menu().snapshot.getAsJsonArray("buyback").isEmpty(),"Peer's sale ledger leaked into host UI");
            server.submit(()->{var r=RpgServer.get(server);var p=server.getPlayerList().getPlayerByName(PEER);var owner=server.getPlayerList().getPlayer(ownerId);var c=r.character(p);var oc=r.character(owner);
                check(c.copper==94&&c.coin==7&&oc.copper==992&&oc.coin==98&&oc.shopBuyback.isEmpty(),"TCP wallets/owner isolation failed");var bag=r.bags.get(p);check(RpgBagStorage.itemAddresses().stream().map(bag::getItem).filter(s->s.is(Items.APPLE)).mapToInt(ItemStack::getCount).sum()==6,"Peer apples changed after rejected requests");
                var diamond=RpgBagStorage.itemAddresses().stream().map(bag::getItem).filter(s->s.is(Items.DIAMOND)).findFirst().orElseThrow();check(diamond.getCount()==2&&diamond.getTag().getString("owner").equals(p.getUUID().toString()),"TCP return/close lost exact NBT");
                check(c.shopBuyback.size()==1&&restoredItem(c.shopBuyback.get(0).item).getCount()==3,"TCP remaining sale record changed");
                var data=server.overworld().getDataStorage().computeIfAbsent(PlayerProgress::load,PlayerProgress::new,PlayerProgress.KEY);var restored=PlayerProgress.load(data.save(new CompoundTag()));check(restored.character(p.getUUID(),r.rules).copper==94&&restored.character(p.getUUID(),r.rules).shopBuyback.get(0).item.equals(c.shopBuyback.get(0).item)&&restored.character(ownerId,r.rules).shopBuyback.isEmpty(),"TCP character NBT roundtrip failed");
                check(RpgShopStock.load(r.shops.stock.save(new CompoundTag())).remaining(npcUuid+"/"+SHOP+"/apple",5)==0,"Shared stock NBT roundtrip failed");return null;
            }).get();
            server.submit(()->{var r=RpgServer.get(server);var p=server.getPlayerList().getPlayerByName(PEER);var bag=r.bags.get(p);bag.setItem(RpgBagStorage.address(0,50),new ItemStack(Items.EMERALD,6));
                var npc=EntityType.VILLAGER.create(p.serverLevel());npc.setPos(p.getX()+2,p.getY(),p.getZ());npc.setNoAi(true);npc.setNoGravity(true);npc.setPersistenceRequired();npc.setVillagerData(npc.getVillagerData().setProfession(net.minecraft.world.entity.npc.VillagerProfession.FARMER));npc.getOffers().clear();var token=new ItemStack(Items.DIAMOND);token.getOrCreateTag().putString("owner",p.getUUID().toString());var result=new ItemStack(RpgBagRegistry.SOFT_SILK_BAG.get());result.getOrCreateTag().putString("tcp_merchant",p.getUUID().toString());npc.getOffers().add(new net.minecraft.world.item.trading.MerchantOffer(new ItemStack(Items.EMERALD,2),token,result,4,1,0));p.serverLevel().addFreshEntity(npc);merchantNpcUuid=npc.getUUID();try{write("merchant-npc.txt",Integer.toString(npc.getId()));}catch(Exception ex){throw new IllegalStateException(ex);}RpgInventoryAccess.changed(p);return null;}).get();
            write("host-stage.txt","merchant_ready");next(5);
        }
        if(stage==5&&read("peer-stage.txt").equals("merchant_bought")){server.submit(()->{var p=server.getPlayerList().getPlayerByName(PEER);var r=RpgServer.get(server);var npc=(net.minecraft.world.entity.npc.Villager)p.serverLevel().getEntity(merchantNpcUuid);check(npc.getTradingPlayer()==p&&npc.getOffers().get(0).getUses()==2,"TCP native merchant owner/uses missing");check(r.character(p).copper==94&&r.character(p).coin==7,"Item-cost trade spent wallet");npc.getOffers().get(0).addToSpecialPriceDiff(1);return null;}).get();write("host-stage.txt","merchant_price_changed");next(6);}
        if(stage==6&&read("peer-stage.txt").equals("merchant_need_items")){server.submit(()->{var p=server.getPlayerList().getPlayerByName(PEER);var r=RpgServer.get(server);var bag=r.bags.get(p);var emerald=RpgBagStorage.itemAddresses().stream().map(bag::getItem).filter(s->s.is(Items.EMERALD)).findFirst().orElseThrow();check(emerald.getCount()==2,"Rejected merchant request changed payment");emerald.grow(4);int free=RpgBagStorage.itemAddresses().stream().filter(i->bag.enabled(i)&&bag.getItem(i).isEmpty()).findFirst().orElseThrow();var token=new ItemStack(Items.DIAMOND,2);token.getOrCreateTag().putString("owner",p.getUUID().toString());bag.setItem(free,token);RpgInventoryAccess.changed(p);return null;}).get();write("host-stage.txt","merchant_funded");next(7);}
        if(stage==7&&read("peer-stage.txt").equals("merchant_closed")){server.submit(()->{var p=server.getPlayerList().getPlayerByName(PEER);var r=RpgServer.get(server);var c=r.character(p);var oc=r.character(server.getPlayerList().getPlayer(ownerId));var npc=(net.minecraft.world.entity.npc.Villager)p.serverLevel().getEntity(merchantNpcUuid);var offer=new net.minecraft.world.item.trading.MerchantOffer(npc.getOffers().get(0).createTag());check(npc.getTradingPlayer()==null&&offer.getUses()==4&&offer.getMaxUses()==4&&offer.isOutOfStock(),"TCP native stock/close/NBT failed");var items=RpgBagStorage.itemAddresses().stream().map(r.bags.get(p)::getItem).filter(s->s.is(RpgBagRegistry.SOFT_SILK_BAG.get())).toList();check(items.stream().mapToInt(ItemStack::getCount).sum()==4&&items.stream().allMatch(s->s.getTag().getString("tcp_merchant").equals(p.getUUID().toString())),"TCP native output/cursor lost exact NBT");check(c.copper==94&&c.coin==7&&c.shopBuyback.size()==1&&restoredItem(c.shopBuyback.get(0).item).getCount()==3&&oc.copper==992&&oc.coin==98&&oc.shopBuyback.isEmpty(),"TCP merchant polluted wallets/private ledger");npc.discard();return null;}).get();write("host-stage.txt","verified");next(8);}
        if(stage==8&&read("peer-result.txt").startsWith("PASS")&&server.getPlayerList().getPlayerByName(PEER)==null){server.submit(()->{var npc=server.overworld().getEntity(npcUuid);if(npc!=null)npc.discard();return null;}).get();write("host-result.txt","PASS\nProtocol "+RpgNetwork.protocolVersion()+" two installed Forge processes and actual loopback TCP peer. Custom NPC shared stock5->2->0, exact two wallets, original step and message23, numeric selector/typed bounds; stale/soldout/limit/foreign/closed-menu rejection, sale/partial return/NBT/cursor/private-ledger/SavedData checks. Then actual untagged farmer opened original shop through standard menu packet: two required bag items, exact NBT batch2, changed quote and insufficient items rejected, current-price second batch2, native stock4->2->0/owner release/NBT/cursor, unrelated wallets and private ledgers unchanged. Disconnect verified. Authored test offers/backend adapter; controlled callbacks, physical input/remote internet/full original economy not claimed.\n");done=true;mc.stop();}
    }
    private static void peer()throws Exception{
        var mc=Minecraft.getInstance();
        if(!connecting){
            if(mc.getOverlay()!=null||!(mc.screen instanceof TitleScreen||mc.screen!=null&&mc.screen.getClass().getSimpleName().equals("AccessibilityOnboardingScreen"))||++wait<40||read("port.txt").isEmpty())return;
            if(destination==null){check(++statusAttempts<=3,"Actual Forge status query did not finish after3 attempts");statusStarted=wait;int port=Integer.parseInt(read("port.txt"));check(port>0&&port<65536,"Invalid loopback port");destination=new ServerData("商店本机验证","127.0.0.1:"+port,false);pinger=new net.minecraft.client.multiplayer.ServerStatusPinger();pinger.pingServer(destination,()->{});write("peer-stage.txt","querying_status");return;}
            pinger.tick();if(destination.ping<0){if(wait-statusStarted>=100){pinger.removeAll();destination=null;}return;}check(destination.forgeData!=null,"Status query did not identify Forge");write("status.txt","PASS actual loopback Forge status, ping="+destination.ping+", attempts="+statusAttempts);pinger.removeAll();connecting=true;ConnectScreen.startConnecting(mc.screen,mc,ServerAddress.parseString(destination.ip),destination,false);wait=0;return;
        }
        check(!(mc.screen instanceof net.minecraft.client.gui.screens.DisconnectedScreen),"Login disconnected before transaction; see failure screenshot");
        if(mc.player==null||!RpgClient.connected())return;check(mc.getSingleplayerServer()==null&&!mc.getConnection().getConnection().isMemoryConnection(),"Peer used memory connection");check(mc.getConnection().getConnection().getRemoteAddress() instanceof InetSocketAddress a&&a.getAddress().isLoopbackAddress(),"Peer left loopback");wait++;
        if(stage==0&&read("host-stage.txt").equals("ready")&&RpgClient.state.has("copper")&&RpgClient.state.has("coin")&&copper()==100&&coin()==10){check(mc.getResourcePackRepository().getSelectedIds().stream().noneMatch(s->s.startsWith("file/")),"Peer external pack selected");npcId=Integer.parseInt(read("npc.txt"));if(open())next(1);}
        if(stage==1&&wait==20){check(remaining()==5&&menu().snapshot.getAsJsonArray("goods").get(0).getAsJsonObject().get("buyStep").getAsInt()==3,"Shop fields did not cross actual TCP");check(screen().shopFilterOptions("LevelSelector").equals(List.of("100","200")),"Numeric metadata did not cross actual TCP");click(screen().shopFilterHit("LevelSelector",false),0);}
        if(stage==1&&wait==25)click(screen().shopFilterChoiceHit("100"),0);
        if(stage==1&&wait==35){check(screen().visibleGoodsIndices().equals(List.of(0)),"TCP numeric selector failed");click(screen().shopFilterHit("LevelSelector",true),0);}
        if(stage==1&&wait==45){screen().batchPurchase(0);quantity("9999");check(screen().purchaseInput().getValue().equals("3"),"TCP typed limit did not clamp");quantity("0");check(screen().purchaseInput().getValue().equals("1"),"TCP typed minimum did not clamp");}
        if(stage==1&&wait==50)click(screen().purchaseControlHit("Btn_MoreStep"),0);
        if(stage==1&&wait==55){check(screen().purchaseInput().getValue().equals("3"),"Native TCP quantity step failed");key(GLFW.GLFW_KEY_ENTER);}
        if(stage==1&&wait>65&&copper()==88&&coin()==7&&count(Items.APPLE)==6){check(remaining()==2,"Peer stock not acknowledged");write("peer-stage.txt","shared_stock");next(2);}
        if(stage==2&&read("host-stage.txt").equals("soldout")&&remaining()==0){intent(menu().containerId,1,RpgShopMenu.BUY,0,1);next(3);}
        if(stage==3&&wait==15){check(copper()==88&&coin()==7&&count(Items.APPLE)==6&&RpgClient.message.contains("已改变"),"Stale TCP trade was accepted");intent(menu().containerId,menu().snapshot.get("revision").getAsInt(),RpgShopMenu.BUY,0,1);}
        if(stage==3&&wait==30){check(copper()==88&&count(Items.APPLE)==6&&RpgClient.message.contains("库存"),"Sold-out TCP trade changed wallet/items");intent(menu().containerId,menu().snapshot.get("revision").getAsInt(),RpgShopMenu.BUY,1,4);}
        if(stage==3&&wait==45){check(copper()==88&&RpgClient.message.contains("上限"),"TCP batch limit ignored");intent(menu().containerId+1,menu().snapshot.get("revision").getAsInt(),RpgShopMenu.BUY,1,1);}
        if(stage==3&&wait==60){check(copper()==88&&count(Items.APPLE)==6,"Foreign menu altered TCP items/wallet");slot(RpgBagStorage.address(0,23),1);next(4);}
        if(stage==4&&wait==20){check(copper()==98&&count(Items.DIAMOND)==0&&menu().snapshot.getAsJsonArray("buyback").size()==1,"Actual TCP sale failed");control("CheckBox_BuyBack");}
        if(stage==4&&wait==30)screen().batchPurchase(0);
        if(stage==4&&wait==35){quantity("2");key(GLFW.GLFW_KEY_ENTER);}
        if(stage==4&&wait==55){check(copper()==94&&count(Items.DIAMOND)==2,"Actual TCP partial return failed");oldMenu=menu().containerId;int address=RpgBagStorage.itemAddresses().stream().filter(i->menu().slots.get(i).getItem().is(Items.DIAMOND)).findFirst().orElseThrow();slot(address,0);}
        if(stage==4&&wait==65){check(menu().getCarried().is(Items.DIAMOND)&&menu().getCarried().getCount()==2,"TCP cursor fixture failed");screen().onClose();}
        if(stage==4&&wait>=80&&mc.screen==null&&open())next(5);
        if(stage==5&&wait==20){check(menu().containerId!=oldMenu&&copper()==94&&count(Items.DIAMOND)==2&&menu().getCarried().isEmpty()&&menu().snapshot.getAsJsonArray("buyback").size()==1,"TCP close/reopen lost cursor or sale history");intent(oldMenu,1,RpgShopMenu.BUY,1,1);}
        if(stage==5&&wait==35){check(copper()==94&&count(Items.DIAMOND)==2,"Closed menu ID was accepted");Screenshot.grab(mc.gameDirectory,"jx3-shop-tcp-reopened.png",mc.getMainRenderTarget(),ignored->{});write("peer-stage.txt","check_authority");next(6);}
        if(stage==6&&read("host-stage.txt").equals("merchant_ready")){screen().onClose();npcId=Integer.parseInt(read("merchant-npc.txt"));next(7);}
        if(stage==7&&wait>=10&&mc.screen==null&&open())next(8);
        if(stage==8&&wait==20){check(menu().exchange()&&screen().merchantServicesHidden(),"TCP ordinary merchant opened old UI");check(restoredItem(menu().snapshot.getAsJsonArray("goods").get(0).getAsJsonObject().getAsJsonArray("costs").get(0).getAsJsonObject().get("item").getAsString()).getCount()==2,"TCP native quote missing");screen().batchPurchase(0);quantity("2");key(GLFW.GLFW_KEY_ENTER);}
        if(stage==8&&wait>40&&count(RpgBagRegistry.SOFT_SILK_BAG.get())==2){check(count(Items.EMERALD)==2&&count(Items.DIAMOND)==0&&remaining()==2&&copper()==94&&coin()==7,"TCP two-item merchant payment failed");merchantStaleRevision=menu().snapshot.get("revision").getAsInt();write("peer-stage.txt","merchant_bought");next(9);}
        if(stage==9&&read("host-stage.txt").equals("merchant_price_changed")){intent(menu().containerId,merchantStaleRevision,RpgShopMenu.BUY,0,1);next(10);}
        if(stage==10&&wait==20){check(count(RpgBagRegistry.SOFT_SILK_BAG.get())==2&&count(Items.EMERALD)==2&&RpgClient.message.contains("已改变"),"TCP changed merchant quote was accepted");intent(menu().containerId,menu().snapshot.get("revision").getAsInt(),RpgShopMenu.BUY,0,2);}
        if(stage==10&&wait==40){check(count(RpgBagRegistry.SOFT_SILK_BAG.get())==2&&count(Items.EMERALD)==2&&RpgClient.message.contains("物品不足"),"TCP insufficient merchant payment altered items");write("peer-stage.txt","merchant_need_items");next(11);}
        if(stage==11&&read("host-stage.txt").equals("merchant_funded")&&count(Items.EMERALD)==6&&count(Items.DIAMOND)==2){screen().batchPurchase(0);quantity("2");key(GLFW.GLFW_KEY_ENTER);next(12);}
        if(stage==12&&wait>20&&count(RpgBagRegistry.SOFT_SILK_BAG.get())==4){check(count(Items.EMERALD)==0&&count(Items.DIAMOND)==0&&remaining()==0&&copper()==94,"TCP current quote/native finite stock failed");Screenshot.grab(mc.gameDirectory,"jx3-merchant-tcp-soldout.png",mc.getMainRenderTarget(),ignored->{});int address=RpgBagStorage.itemAddresses().stream().filter(i->menu().slots.get(i).getItem().is(RpgBagRegistry.SOFT_SILK_BAG.get())).findFirst().orElseThrow();slot(address,0);next(13);}
        if(stage==13&&wait==10){check(menu().getCarried().is(RpgBagRegistry.SOFT_SILK_BAG.get()),"Native TCP merchant cursor missing");screen().onClose();next(14);}
        if(stage==14&&wait>=15){write("peer-stage.txt","merchant_closed");next(15);}
        if(stage==15&&read("host-stage.txt").equals("verified")){write("peer-result.txt","PASS\nProtocol "+RpgNetwork.protocolVersion()+" actual TCP custom NPC and untagged farmer: original NewShop, numeric filter/typed bounds/quantity step; two-wallet finite stock and exception rejection; sale5/partial return2/NBT/private record3/cursor reopen. Native merchant standard opening packet, two bag costs and output NBT, batch2 plus2, stale price/insufficient items rejected, stock4->2->0, cursor close and native owner release. No external pack. Controlled callbacks/authored offers/backend adapter; physical input/online authentication/full JX3 economy not claimed.\n");done=true;mc.getConnection().getConnection().disconnect(net.minecraft.network.chat.Component.literal("本机商店联机验证完成"));mc.stop();}
    }
}
