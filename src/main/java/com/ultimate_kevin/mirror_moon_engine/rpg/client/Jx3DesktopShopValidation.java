package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.ClientInit;
import com.ultimate_kevin.mirror_moon_engine.mixin.MouseInputAccessor;
import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.*;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.item.*;
import net.minecraft.world.item.trading.MerchantOffer;
import org.lwjgl.glfw.GLFW;
import java.nio.file.Files;
import java.util.UUID;
import java.util.function.Consumer;
import static com.ultimate_kevin.mirror_moon_engine.rpg.runtime.RpgDesktopMenu.*;

/** Real tagged-NPC and vanilla-merchant transactions through the independent shop window. */
public final class Jx3DesktopShopValidation {
    private static final String ID="mirror_moon_engine:desktop_shop_validation";
    private static int phase,entered,captured=-1,npcId,merchantId,menuId,quote;
    private static UUID npcUuid,merchantUuid;
    private static double savedX,savedY;
    private static void check(boolean value,String message){if(!value)throw new IllegalStateException(message);}
    private static void server(Consumer<ServerPlayer> work)throws Exception{
        var mc=Minecraft.getInstance();mc.getSingleplayerServer().submit(()->{work.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID()));return null;}).get();
    }
    private static Jx3DesktopScreen<?> desktop(){return (Jx3DesktopScreen<?>)Minecraft.getInstance().screen;}
    private static RpgShopMenu menu(){return (RpgShopMenu)desktop().getMenu();}
    private static Jx3ShopScreen shop(){return (Jx3ShopScreen)desktop().window(SHOP);}
    private static void next(int tick){phase++;entered=tick;}
    private static boolean shot(int tick,Consumer<String> shot,String name){if(captured==phase)return true;captured=phase;entered=tick;shot.accept(name);return false;}
    private static void point(double x,double y){var mc=Minecraft.getInstance();var w=mc.getWindow();((MouseInputAccessor)mc.mouseHandler).mirrorMoon$onMove(w.getWindow(),x*w.getScreenWidth()/w.getGuiScaledWidth(),y*w.getScreenHeight()/w.getGuiScaledHeight());}
    private static void click(Jx3Layout.Rect r,int button){double x=r.x()+r.width()/2d,y=r.y()+r.height()/2d;point(x,y);desktop().mouseClicked(x,y,button);desktop().mouseReleased(x,y,button);}
    private static void slot(int window,int index,int button){desktop().show(window);click(desktop().slotHit(window,index),button);}
    private static void control(String id){desktop().show(SHOP);click(shop().shopControlHit(id),0);}
    private static void key(net.minecraft.client.KeyMapping key){desktop().keyPressed(key.getKey().getValue(),0,0);}
    private static void open(int id){var mc=Minecraft.getInstance();var npc=mc.level.getEntity(id);check(npc!=null,"NPC not synchronized");mc.gameMode.interact(mc.player,npc,net.minecraft.world.InteractionHand.MAIN_HAND);}
    private static int count(RpgBagStorage bag,Item item){return RpgBagStorage.itemAddresses().stream().map(bag::getItem).filter(s->s.is(item)).mapToInt(ItemStack::getCount).sum();}
    private static int address(Item item){return RpgBagStorage.itemAddresses().stream().filter(i->menu().slots.get(i).getItem().is(item)).findFirst().orElseThrow();}
    private static void wallet(ServerPlayer p,long expected){check(RpgServer.get(p.server).character(p).copper==expected,"Wallet expected "+expected+" got "+RpgServer.get(p.server).character(p).copper);}
    private static void prepare(ServerPlayer p){
        check(p.server.getWorldData().getLevelName().equals("MirrorMoon-JX3-Backpack-Validation"),"Disposable world required");p.closeContainer();p.removeAllEffects();
        p.setItemSlot(EquipmentSlot.HEAD,ItemStack.EMPTY);var r=RpgServer.get(p.server);r.trainingReset(p);var c=r.character(p);c.enabled=true;c.stats.level=130;c.copper=1000;c.coin=50;c.lockedInventory.clear();c.shopAutoRepair=false;c.shopAutoSell=false;c.shopBuyback.clear();
        var bag=r.bags.initialize(p);bag.clearContent();var diamond=new ItemStack(Items.DIAMOND,7);diamond.getOrCreateTag().putString("origin","desktop-shop");bag.setItem(0,diamond);
        var sword=new ItemStack(Items.IRON_SWORD);sword.setDamageValue(5);bag.setItem(1,sword);bag.setItem(2,new ItemStack(Items.EMERALD,10));
        var d=new ShopDefinition();d.id=ID;d.name="商店";
        var g=new ShopDefinition.Goods();g.key="bag";g.item="mirror_moon_engine:small_bag";g.copper=3;g.stock=5;d.goods.add(g);
        var helm=new ShopDefinition.Goods();helm.key="helm";helm.item="minecraft:diamond_helmet";helm.copper=8;d.goods.add(helm);
        var value=new ShopDefinition.Value();value.item="minecraft:diamond";value.sellCopper=2;d.values.add(value);
        var repair=new ShopDefinition.Value();repair.item="minecraft:iron_sword";repair.repairCopperPerDamage=2;d.values.add(repair);
        try{Files.createDirectories(r.shops.directory);Files.writeString(r.shops.directory.resolve("desktop_shop_validation.json"),SkillCodec.GSON.toJson(d));r.shops.reload();}catch(Exception e){throw new IllegalStateException(e);}
        var npc=EntityType.VILLAGER.create(p.serverLevel());npc.setPos(p.getX()+2.5,p.getY(),p.getZ());npc.setNoAi(true);npc.setNoGravity(true);npc.setPersistenceRequired();npc.setCustomName(Component.literal("商店"));npc.addTag(RpgShops.TAG_PREFIX+ID);p.serverLevel().addFreshEntity(npc);npcId=npc.getId();npcUuid=npc.getUUID();r.syncProgress(p);r.openDesktop(p,BAG|SKILLS);
    }
    private static void rejectClosed(ServerPlayer p){
        var r=RpgServer.get(p.server);var menu=(RpgShopMenu)p.containerMenu;check(!menu.shopOpen()&&menu.stillValid(p)&&menu.getCarried().isEmpty(),"Closed-shop assertion has wrong preconditions");
        var before=r.bags.get(p).save().toString();var character=SkillCodec.GSON.toJson(r.character(p));
        for(int action=0;action<=7;action++)menu.operate(p,quote,action,0,1,0);
        check(before.equals(r.bags.get(p).save().toString())&&character.equals(SkillCodec.GSON.toJson(r.character(p))),"Closed shop accepted an economic action");
    }
    public static boolean tick(int tick,Consumer<String> screenshot)throws Exception{
        check(tick<1500,"Shop desktop timed out at phase "+phase);var mc=Minecraft.getInstance();if(phase>0&&tick-entered<14)return false;
        switch(phase){
            case 0->{if(tick<10)return false;server(Jx3DesktopShopValidation::prepare);mc.options.guiScale().set(2);HudSettings.get().uiScale=.9;HudSettings.get().backpackX=1;HudSettings.get().backpackY=.15;HudSettings.get().shopPositioned=false;HudSettings.get().characterX=.5;mc.resizeDisplay();next(tick);}
            case 1->{open(npcId);next(tick);}
            case 2->{if(!(mc.screen instanceof Jx3DesktopScreen<?>)||shop()==null||!menu().snapshot.has("goods"))return false;check(desktop().window(SKILLS)!=null,"Opening shop discarded martial window");key(ClientInit.skillBook);menuId=menu().containerId;control("Edit_Search");desktop().charTyped('行',0);desktop().charTyped('囊',0);check(shop().shopSearchInput().getValue().equals("行囊")&&Jx3ScreenMovement.typing(desktop()),"Shop search focus lost");shop().shopSearchInput().setValue("");desktop().keyPressed(GLFW.GLFW_KEY_ENTER,0,0);next(tick);}
            case 3->{if(!shot(tick,screenshot,"jx3-shop-desktop-open.png"))return false;click(shop().goodsHit(0),1);next(tick);}
            case 4->{server(p->{wallet(p,997);check(count(RpgServer.get(p.server).bags.get(p),RpgBagRegistry.SMALL_BAG.get())==1,"Actual purchase missing");});slot(BAG,0,1);next(tick);}
            case 5->{server(p->{wallet(p,1011);check(RpgServer.get(p.server).bags.get(p).getItem(0).isEmpty(),"Backpack right-click sale failed");});control("CheckBox_BuyBack");next(tick);}
            case 6->{click(shop().goodsHit(0),1);next(tick);}
            case 7->{server(p->{wallet(p,1009);var item=RpgServer.get(p.server).bags.get(p).getItem(0);check(item.is(Items.DIAMOND)&&item.getCount()==1&&item.getTag().getString("origin").equals("desktop-shop"),"Partial buyback lost item identity");});control("Btn_Repair");slot(BAG,1,0);next(tick);}
            case 8->{server(p->{wallet(p,999);check(RpgServer.get(p.server).bags.get(p).getItem(1).getDamageValue()==0,"Repair tool did not reach independent bag");});control("CheckBox_Shop");next(tick);}
            case 9->{click(shop().goodsHit(1),1);next(tick);}
            case 10->{server(p->wallet(p,991));slot(BAG,address(Items.DIAMOND_HELMET),0);key(ClientInit.character);next(tick);}
            case 11->{slot(CHARACTER,menu().equipmentStart()+Jx3EquipmentSlot.HELM.ordinal(),0);next(tick);}
            case 12->{server(p->check(p.getItemBySlot(EquipmentSlot.HEAD).is(Items.DIAMOND_HELMET),"Bought helmet did not equip through shared transaction"));key(ClientInit.skillBook);key(ClientInit.map);check(menu().containerId==menuId&&desktop().openWindows().size()==5,"Shop replaced shared desktop");next(tick);}
            case 13->{if(!shot(tick,screenshot,"jx3-shop-desktop-five-windows.png"))return false;key(ClientInit.map);key(ClientInit.skillBook);key(ClientInit.character);key(ClientInit.backpack);check(desktop().window(BAG)==null&&shop()!=null,"Backpack close also closed shop");var r=desktop().windowBounds(SHOP);double x=r.x()+r.width()*.5,y=r.y()+6;point(x,y);desktop().mouseClicked(x,y,0);desktop().mouseDragged(x+40,y+20,0,40,20);desktop().mouseReleased(x+40,y+20,0);check(desktop().windowBounds(SHOP).x()!=r.x(),"Shop original title did not drag");savedX=HudSettings.get().shopX;savedY=HudSettings.get().shopY;next(tick);}
            case 14->{if(!shot(tick,screenshot,"jx3-shop-desktop-bag-closed.png"))return false;key(ClientInit.backpack);mc.options.guiScale().set(4);HudSettings.get().uiScale=1.25;mc.resizeDisplay();next(tick);}
            case 15->{if(!shot(tick,screenshot,"jx3-shop-desktop-gui4.png"))return false;slot(BAG,2,0);quote=menu().snapshot.get("revision").getAsInt();control("Btn_Close");next(tick);}
            case 16->{check(shop()==null&&desktop().window(BAG)!=null&&menu().getCarried().getCount()==10,"Shop close discarded backpack/cursor");if(!shot(tick,screenshot,"jx3-shop-desktop-closed.png"))return false;slot(BAG,2,0);next(tick);}
            case 17->{server(Jx3DesktopShopValidation::rejectClosed);open(npcId);next(tick);}
            case 18->{check(shop()!=null&&menu().shopOpen(),"NPC reopen did not create active session");check(HudSettings.get().shopX==savedX&&HudSettings.get().shopY==savedY,"Reopen changed saved shop position");shop().batchPurchase(0);shop().purchaseInput().setValue("2");quote=menu().snapshot.get("revision").getAsInt();next(tick);}
            case 19->{if(!shot(tick,screenshot,"jx3-shop-desktop-quantity.png"))return false;server(p->{var npc=p.serverLevel().getEntity(npcUuid);p.teleportTo(npc.getX()+20,p.getY(),npc.getZ());});next(tick);}
            case 20->{check(shop()==null&&desktop().window(BAG)!=null,"Distance expiry did not close only shop and its dialog");server(p->{rejectClosed(p);wallet(p,991);var npc=EntityType.VILLAGER.create(p.serverLevel());npc.setPos(p.getX()+2,p.getY(),p.getZ());npc.setNoAi(true);npc.setNoGravity(true);npc.setPersistenceRequired();npc.setVillagerData(npc.getVillagerData().setProfession(VillagerProfession.FARMER));npc.getOffers().clear();npc.getOffers().add(new MerchantOffer(new ItemStack(Items.EMERALD,2),new ItemStack(RpgBagRegistry.LANTERN_BAG.get()),5,1,0));p.serverLevel().addFreshEntity(npc);merchantId=npc.getId();merchantUuid=npc.getUUID();});key(ClientInit.skillBook);next(tick);}
            case 21->{open(merchantId);next(tick);}
            case 22->{check(shop()!=null&&menu().exchange()&&shop().merchantServicesHidden()&&desktop().window(SKILLS)!=null,"Native merchant did not join desktop with original exchange UI");key(ClientInit.skillBook);click(shop().goodsHit(0),1);next(tick);}
            case 23->{server(p->{var r=RpgServer.get(p.server);wallet(p,991);check(count(r.bags.get(p),Items.EMERALD)==8&&count(r.bags.get(p),RpgBagRegistry.LANTERN_BAG.get())==1,"Merchant cost/result mismatch");check(((Villager)p.serverLevel().getEntity(merchantUuid)).getTradingPlayer()==p,"Merchant did not retain active ownership");});if(!shot(tick,screenshot,"jx3-shop-desktop-merchant.png"))return false;quote=menu().snapshot.get("revision").getAsInt();control("Btn_Close");next(tick);}
            case 24->{check(shop()==null&&desktop().window(BAG)!=null,"Merchant close also closed bag");server(p->{rejectClosed(p);var npc=(Villager)p.serverLevel().getEntity(merchantUuid);check(npc.getTradingPlayer()==null&&npc.getOffers().get(0).getUses()==1,"Merchant close leaked ownership or altered uses");});desktop().onClose();next(tick);}
            case 25->{check(mc.screen==null,"Final close left screen");server(p->{var r=RpgServer.get(p.server);wallet(p,991);var bag=r.bags.get(p);check(count(bag,Items.DIAMOND)==1&&count(bag,Items.EMERALD)==8&&count(bag,RpgBagRegistry.SMALL_BAG.get())==1&&count(bag,RpgBagRegistry.LANTERN_BAG.get())==1,"Final item conservation failed");check(p.getItemBySlot(EquipmentSlot.HEAD).is(Items.DIAMOND_HELMET),"Equipment lost on final close");});Files.writeString(mc.gameDirectory.toPath().getParent().resolve("build/jx3-desktop-shop-client-result.txt"),"PASS\nOriginal independent shop/backpack, real buy/sell/tagged partial buyback/repair, equipment/five windows, title drag and GUI2/4, retained cursor, closed and out-of-range transaction rejection, quantity cancellation, native villager exchange/stock/ownership release.\n");return true;}
        }
        return false;
    }
}
