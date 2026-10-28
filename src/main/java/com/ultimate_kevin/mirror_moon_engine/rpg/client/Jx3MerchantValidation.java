package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import com.ultimate_kevin.mirror_moon_engine.mixin.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.runtime.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.npc.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.effect.*;
import org.lwjgl.glfw.GLFW;
import java.nio.file.Files;
import java.util.UUID;
import java.util.function.Consumer;

/** Untagged actual villager/wandering interaction, normal opening packet and original item-cost UI. */
public final class Jx3MerchantValidation {
    private static volatile String failure="";
    private static volatile int npcId;
    private static volatile boolean ready,saved;
    private static UUID villagerId,traderId;
    private static int oldScale,staleRevision;
    private static double startX,startZ;
    private static float yaw;
    private static void check(boolean value,String message){if(!value)throw new IllegalStateException(message);}
    private static Jx3ShopScreen screen(){check(Minecraft.getInstance().screen instanceof Jx3ShopScreen,"Untagged merchant opened a vanilla screen");return (Jx3ShopScreen)Minecraft.getInstance().screen;}
    private static RpgShopMenu menu(){return screen().getMenu();}
    private static void server(Consumer<net.minecraft.server.level.ServerPlayer> task){var mc=Minecraft.getInstance();var id=mc.player.getUUID();mc.getSingleplayerServer().execute(()->{try{task.accept(mc.getSingleplayerServer().getPlayerList().getPlayer(id));}catch(Throwable ex){failure=ex.toString();}});}
    private static void pointer(double x,double y){var mc=Minecraft.getInstance();((MouseInputAccessor)mc.mouseHandler).mirrorMoon$onMove(mc.getWindow().getWindow(),x*mc.getWindow().getScreenWidth()/mc.getWindow().getGuiScaledWidth(),y*mc.getWindow().getScreenHeight()/mc.getWindow().getGuiScaledHeight());}
    private static void mouse(int button,int action){var mc=Minecraft.getInstance();((MouseInputAccessor)mc.mouseHandler).mirrorMoon$onPress(mc.getWindow().getWindow(),button,action,0);}
    private static void click(Jx3Layout.Rect r,int button){pointer(r.x()+r.width()/2d,r.y()+r.height()/2d);mouse(button,GLFW.GLFW_PRESS);mouse(button,GLFW.GLFW_RELEASE);}
    private static void key(int value,int action){var mc=Minecraft.getInstance();((KeyboardInputAccessor)mc.keyboardHandler).mirrorMoon$keyPress(mc.getWindow().getWindow(),value,0,action,0);}
    private static void press(int value){key(value,GLFW.GLFW_PRESS);key(value,GLFW.GLFW_RELEASE);}
    private static void quantity(String text){press(GLFW.GLFW_KEY_BACKSPACE);var mc=Minecraft.getInstance();text.codePoints().forEach(c->((KeyboardInputAccessor)mc.keyboardHandler).mirrorMoon$charTyped(mc.getWindow().getWindow(),c,0));}
    private static int count(Item item){return RpgBagStorage.itemAddresses().stream().map(i->menu().slots.get(i).getItem()).filter(s->s.is(item)).mapToInt(ItemStack::getCount).sum();}
    private static int cost(){var row=menu().snapshot.getAsJsonArray("goods").get(0).getAsJsonObject();try{return ItemStack.of(net.minecraft.nbt.TagParser.parseTag(row.getAsJsonArray("costs").get(0).getAsJsonObject().get("item").getAsString())).getCount();}catch(Exception ex){throw new IllegalStateException(ex);}}
    private static void open(){var mc=Minecraft.getInstance();var npc=mc.level.getEntity(npcId);check(npc!=null,"Native merchant entity not synchronized");mc.gameMode.interact(mc.player,npc,InteractionHand.MAIN_HAND);}
    private static void bagClick(int address){var s=screen();var slot=menu().slots.get(address);check(slot.x>-9000,"Native merchant bag cell hidden");click(new Jx3Layout.Rect((int)s.screenCoordinate(s.getGuiLeft()+slot.x),(int)s.screenCoordinate(s.getGuiTop()+slot.y),(int)s.screenCoordinate(16),(int)s.screenCoordinate(16)),0);}
    public static boolean tick(int tick,Consumer<String> shot)throws Exception{
        var mc=Minecraft.getInstance();
        if(tick==20){oldScale=mc.options.guiScale().get();mc.options.guiScale().set(2);mc.resizeDisplay();if(mc.screen!=null)mc.screen.onClose();Files.deleteIfExists(mc.gameDirectory.toPath().getParent().resolve("build/jx3-merchant-client-result.txt"));
            server(p->{var r=RpgServer.get(p.server);p.closeContainer();p.getInventory().clearContent();var bag=r.bags.initialize(p);bag.clearContent();bag.swapBag(1,new ItemStack(RpgBagRegistry.TRAVELLER_BAG.get()));var c=r.character(p);c.copper=777;c.coin=42;c.lockedInventory.clear();c.shopBuyback.clear();c.shopAutoRepair=false;c.shopAutoSell=false;
                bag.setItem(RpgBagStorage.address(0,50),new ItemStack(Items.EMERALD,10));bag.setItem(RpgBagStorage.address(1,31),new ItemStack(Items.EMERALD,7));var token=new ItemStack(Items.DIAMOND,5);token.getOrCreateTag().putString("kind","trade_token");bag.setItem(RpgBagStorage.address(1,0),token);var wrong=new ItemStack(Items.DIAMOND,3);wrong.getOrCreateTag().putString("kind","other");bag.setItem(RpgBagStorage.address(0,51),wrong);
                p.addEffect(new MobEffectInstance(MobEffects.HERO_OF_THE_VILLAGE,1000,0));var npc=EntityType.VILLAGER.create(p.serverLevel());npc.setPos(p.getX()+2,p.getY(),p.getZ());npc.setNoAi(true);npc.setNoGravity(true);npc.setPersistenceRequired();npc.setVillagerData(npc.getVillagerData().setProfession(VillagerProfession.FARMER));npc.getOffers().clear();var result=new ItemStack(RpgBagRegistry.SMALL_BAG.get());result.getOrCreateTag().putString("merchant",p.getUUID().toString());var required=token.copy();required.setCount(1);npc.getOffers().add(new MerchantOffer(new ItemStack(Items.EMERALD,4),required,result,5,1,0));p.serverLevel().addFreshEntity(npc);villagerId=npc.getUUID();npcId=npc.getId();r.syncProgress(p);ready=true;
            });}
        if(tick==55){check(ready&&failure.isEmpty(),"Merchant fixture failed: "+failure);open();}
        if(tick==80){check(menu().exchange()&&cost()==3&&screen().merchantServicesHidden(),"Original merchant UI/hero quote/service state failed");check(menu().capacities().equals(java.util.List.of(60,32,0,0,0,0)),"Merchant bypassed real original bag");shot.accept("jx3-merchant-original-costs-gui2.png");}
        if(tick==83){var hit=screen().merchantCostHit();pointer(hit.x()+hit.width()/2d,hit.y()+hit.height()/2d);}
        if(tick==86){check(Jx3Tooltip.lastFrame()!=null&&Jx3Tooltip.lastFrame().item(),"Required-item original tooltip missing");shot.accept("jx3-merchant-required-tooltip.png");}
        if(tick==90)screen().batchPurchase(0);
        if(tick==100){quantity("3");shot.accept("jx3-merchant-original-quantity.png");}
        if(tick==110)press(GLFW.GLFW_KEY_ENTER);
        if(tick==140){check(count(Items.EMERALD)==8&&count(Items.DIAMOND)==5&&count(RpgBagRegistry.SMALL_BAG.get())==3,"Merchant did not consume exact two costs from enabled bag groups");check(RpgClient.state.get("copper").getAsLong()==777&&RpgClient.state.get("coin").getAsLong()==42,"Merchant spent unrelated wallet currency");check(RpgBagStorage.itemAddresses().stream().map(i->menu().slots.get(i).getItem()).filter(s->s.is(RpgBagRegistry.SMALL_BAG.get())).allMatch(s->s.getTag().getString("merchant").equals(mc.player.getUUID().toString())),"Merchant output NBT changed");screen().batchPurchase(0);quantity("9999");check(screen().purchaseInput().getValue().equals("2"),"Merchant batch maximum ignored native remaining stock");}
        if(tick==150){press(GLFW.GLFW_KEY_ESCAPE);startX=mc.player.getX();startZ=mc.player.getZ();key(mc.options.keyUp.getKey().getValue(),GLFW.GLFW_PRESS);}
        if(tick==160){key(mc.options.keyUp.getKey().getValue(),GLFW.GLFW_RELEASE);check(Math.hypot(mc.player.getX()-startX,mc.player.getZ()-startZ)>.1,"Merchant blocked open-window movement");yaw=com.ultimate_kevin.mirror_moon_engine.mod.Mod.yaw;pointer(2,40);mouse(1,GLFW.GLFW_PRESS);pointer(28,29);}
        if(tick==170){check(Jx3ScreenCamera.dragging()&&Math.abs(com.ultimate_kevin.mirror_moon_engine.mod.Mod.yaw-yaw)>.1,"Merchant blocked background camera drag");mouse(1,GLFW.GLFW_RELEASE);mc.options.guiScale().set(4);mc.resizeDisplay();}
        if(tick==185){shot.accept("jx3-merchant-original-costs-gui4.png");bagClick(RpgBagStorage.address(0,50));}
        if(tick==195){check(menu().getCarried().is(Items.EMERALD),"Native merchant cursor pickup failed");screen().onClose();}
        if(tick==215)server(p->{var npc=(Villager)p.serverLevel().getEntity(villagerId);check(npc.getTradingPlayer()==null&&npc.getOffers().get(0).getSpecialPriceDiff()==0,"Native owner or hero discount leaked on close");npc.getOffers().get(0).resetUses();});
        if(tick==225){check(failure.isEmpty(),failure);open();}
        if(tick==240){check(menu().exchange()&&cost()==3&&count(Items.EMERALD)==8&&menu().getCarried().isEmpty(),"Merchant close/reopen lost cursor or native discount");staleRevision=menu().snapshot.get("revision").getAsInt();}
        if(tick==250)server(p->((Villager)p.serverLevel().getEntity(villagerId)).getOffers().get(0).addToSpecialPriceDiff(1));
        if(tick==255)RpgNetwork.CHANNEL.sendToServer(new RpgNetwork.ShopAction(menu().containerId,staleRevision,RpgShopMenu.BUY,0,1,0));
        if(tick==275){check(count(Items.EMERALD)==8&&count(RpgBagRegistry.SMALL_BAG.get())==3&&cost()==4&&RpgClient.message.contains("已改变"),"Stale merchant price was accepted");screen().batchPurchase(0);quantity("2");press(GLFW.GLFW_KEY_ENTER);}
        if(tick==305){check(count(Items.EMERALD)==0&&count(Items.DIAMOND)==3&&count(RpgBagRegistry.SMALL_BAG.get())==5,"Current merchant quote/NBT costs failed");shot.accept("jx3-merchant-after-price-change.png");}
        if(tick==320)screen().onClose();
        if(tick==340)server(p->{var npc=EntityType.WANDERING_TRADER.create(p.serverLevel());npc.setPos(p.getX()+2,p.getY(),p.getZ());npc.setNoAi(true);npc.setNoGravity(true);npc.setDespawnDelay(12000);npc.getOffers().clear();var result=new ItemStack(RpgBagRegistry.LANTERN_BAG.get());result.getOrCreateTag().putString("origin","wandering");npc.getOffers().add(new MerchantOffer(new ItemStack(Items.DIAMOND),result,2,1,0));p.serverLevel().addFreshEntity(npc);traderId=npc.getUUID();npcId=npc.getId();});
        if(tick==365)open();
        if(tick==390){check(menu().exchange()&&cost()==1&&screen().merchantServicesHidden(),"Wandering trader opened vanilla UI or incorrect required item");click(screen().goodsHit(0),1);}
        if(tick==415){check(count(RpgBagRegistry.LANTERN_BAG.get())==1&&count(Items.DIAMOND)==2,"Wandering trade did not accept extra NBT as native predicate allows");shot.accept("jx3-merchant-wandering-original.png");}
        if(tick==435){screen().onClose();server(p->{var r=RpgServer.get(p.server);var npc=(Villager)p.serverLevel().getEntity(villagerId);var trader=(WanderingTrader)p.serverLevel().getEntity(traderId);check(npc.getOffers().get(0).getUses()==2&&trader.getOffers().get(0).getUses()==1,"Real merchant offer uses changed");check(npc.getTradingPlayer()==null&&trader.getTradingPlayer()==null,"Native merchant owner leaked");var offer=new MerchantOffer(npc.getOffers().get(0).createTag());check(offer.getUses()==2&&offer.getResult().getTag().getString("merchant").equals(p.getUUID().toString()),"Native offer NBT roundtrip failed");var c=r.character(p);check(c.copper==777&&c.coin==42&&c.shopBuyback.isEmpty(),"Merchant polluted wallet or private custom sale ledger");p.removeEffect(MobEffects.HERO_OF_THE_VILLAGE);npc.discard();trader.discard();r.syncProgress(p);saved=true;});}
        if(tick==465){check(saved&&failure.isEmpty(),"Native merchant persistence failed: "+failure);mc.options.guiScale().set(oldScale);mc.resizeDisplay();Files.writeString(mc.gameDirectory.toPath().getParent().resolve("build/jx3-merchant-client-result.txt"),"PASS\nProtocol "+RpgNetwork.protocolVersion()+" actual untagged villager and wandering-trader interaction; standard server opening packets create original NewShop/real60+32 bag. Native hero discount4->3, two required items/NBT and batch3, source quantity limit2, wallet777/42 unchanged; movement/camera/GUI2/4; cursor close/reopen and native owner/discount release; stale quote rejected, current quote4 batch2; wandering unrestricted-tag cost and exact output; native offer stock/NBT and private sale ledger preserved. Existing Minecraft offers are a backend adapter, not imported JX3 economy. Controlled callbacks; physical input and TCP not claimed by this run.\n");return true;}
        return false;
    }
}
