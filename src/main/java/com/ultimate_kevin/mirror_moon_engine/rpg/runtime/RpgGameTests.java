package com.ultimate_kevin.mirror_moon_engine.rpg.runtime;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork;
import net.minecraft.gametest.framework.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.*;
import java.util.*;
import static com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillDefinition.*;

/** Real Forge server tests exercise packets' handlers, vanilla entities, events and world storage. */
@GameTestHolder("mirror_moon_engine")
@PrefixGameTestTemplate(false)
public final class RpgGameTests {
    private record MerchantFixture(ServerPlayer player,RpgServer runtime,RpgBagStorage bag,net.minecraft.world.entity.npc.AbstractVillager npc,RpgShopMenu menu,net.minecraft.world.item.trading.MerchantOffer offer) {}
    private static MerchantFixture merchantFixture(GameTestHelper h,boolean wandering,net.minecraft.world.item.ItemStack a,net.minecraft.world.item.ItemStack b,net.minecraft.world.item.ItemStack result,int stock){
        var p=player(h);var r=RpgServer.get(p.server);var bag=r.bags.initialize(p);bag.clearContent();
        net.minecraft.world.entity.npc.AbstractVillager npc=wandering?h.spawnWithNoFreeWill(EntityType.WANDERING_TRADER,new Vec3(3.5,1,3.5)):h.spawnWithNoFreeWill(EntityType.VILLAGER,new Vec3(3.5,1,3.5));npc.setNoGravity(true);
        // Vanilla ends trading for profession NONE even when goals/brain behaviors are disabled.
        if(npc instanceof net.minecraft.world.entity.npc.Villager villager)villager.setVillagerData(villager.getVillagerData().setProfession(net.minecraft.world.entity.npc.VillagerProfession.FARMER));npc.getOffers().clear();
        var offer=new net.minecraft.world.item.trading.MerchantOffer(a,b,result,stock,1,0);npc.getOffers().add(offer);npc.setTradingPlayer(p);
        var original=new net.minecraft.world.inventory.MerchantMenu(42,p.getInventory(),npc);var menu=new RpgShopMenu(42,p.getInventory(),bag,original,npc,r);p.containerMenu=menu;menu.sendSnapshot(p);
        return new MerchantFixture(p,r,bag,npc,menu,offer);
    }
    @GameTest(template="test_arena",timeoutTicks=40,batch="npc_shop")
    public static void ordinaryMerchantConsumesBothRealBagPricesAndPreservesResultNbt(GameTestHelper h){
        var result=new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.APPLE,2);result.getOrCreateTag().putString("origin","merchant");
        var f=merchantFixture(h,false,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.EMERALD,3),new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND),result,5);
        f.bag.swapBag(1,new net.minecraft.world.item.ItemStack(RpgBagRegistry.SMALL_BAG.get()));f.bag.setItem(RpgBagStorage.address(0,59),new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.EMERALD,2));f.bag.setItem(RpgBagStorage.address(1,11),new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.EMERALD,7));f.bag.setItem(RpgBagStorage.address(1,10),new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND,3));
        var c=f.runtime.character(f.player);c.copper=101;c.coin=12;f.runtime.shops.request(f.player,42,1,RpgShopMenu.BUY,0,3,0);
        var apples=RpgBagStorage.itemAddresses().stream().map(f.bag::getItem).filter(s->s.is(net.minecraft.world.item.Items.APPLE)).toList();h.assertTrue(apples.stream().mapToInt(net.minecraft.world.item.ItemStack::getCount).sum()==6&&apples.stream().allMatch(s->s.getTag().getString("origin").equals("merchant")),"Result quantity/NBT changed");
        h.assertTrue(f.offer.getUses()==3&&c.copper==101&&c.coin==12&&RpgBagStorage.itemAddresses().stream().map(f.bag::getItem).noneMatch(s->s.is(net.minecraft.world.item.Items.EMERALD)||s.is(net.minecraft.world.item.Items.DIAMOND)),"Shared offer uses or two bag costs/wallet changed");
        f.menu.removed(f.player);f.npc.discard();done(h,f.player);
    }
    @GameTest(template="test_arena",timeoutTicks=40,batch="npc_shop")
    public static void ordinaryMerchantPlansOverlappingNbtIngredientsWithoutDoubleSpending(GameTestHelper h){
        var a=new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND,2);a.getOrCreateTag().putInt("a",1);var b=new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND,2);b.getOrCreateTag().putInt("b",1);
        var f=merchantFixture(h,false,a,b,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.APPLE),2);var both=a.copy();both.getOrCreateTag().putInt("b",1);f.bag.setItem(RpgBagStorage.address(0,0),both);f.bag.setItem(RpgBagStorage.address(0,1),a.copy());
        var plan=RpgMerchantTrade.plan(f.bag,Set.of(),f.offer,1);h.assertTrue(plan.valid(),"Overlapping NBT ingredients consumed scarce shared cells too early");h.assertTrue(f.bag.getItem(0).getCount()==2&&f.offer.getUses()==0,"Preflight mutated real bag/stock");
        f.runtime.shops.request(f.player,42,1,RpgShopMenu.BUY,0,1,0);h.assertTrue(f.offer.getUses()==1&&RpgBagStorage.itemAddresses().stream().map(f.bag::getItem).noneMatch(s->s.is(net.minecraft.world.item.Items.DIAMOND)),"A shared stack paid two costs twice");
        f.menu.removed(f.player);f.npc.discard();done(h,f.player);
    }
    @GameTest(template="test_arena",timeoutTicks=40,batch="npc_shop")
    public static void ordinaryMerchantRejectsFullOutputAndCanReuseCellsEmptiedByPayment(GameTestHelper h){
        var f=merchantFixture(h,false,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.EMERALD,2),net.minecraft.world.item.ItemStack.EMPTY,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.APPLE),5);
        for(int i=0;i<60;i++)f.bag.setItem(RpgBagStorage.address(0,i),new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STONE,64));f.bag.setItem(0,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.EMERALD,4));
        var before=f.bag.save();f.runtime.shops.request(f.player,42,1,RpgShopMenu.BUY,0,1,0);h.assertTrue(f.bag.save().equals(before)&&f.offer.getUses()==0,"Full bag was charged or stock consumed");
        h.runAfterDelay(6,()->{f.runtime.shops.request(f.player,42,1,RpgShopMenu.BUY,0,2,0);h.assertTrue(f.bag.getItem(0).is(net.minecraft.world.item.Items.APPLE)&&f.bag.getItem(0).getCount()==2&&f.offer.getUses()==2,"Payment cell was not reused atomically: cell="+f.bag.getItem(0)+", uses="+f.offer.getUses()+", valid="+f.menu.stillValid(f.player));f.menu.removed(f.player);f.npc.discard();done(h,f.player);});
    }
    @GameTest(template="test_arena",timeoutTicks=40,batch="npc_shop")
    public static void ordinaryMerchantRejectsChangedQuoteBeforeConsumingBagItems(GameTestHelper h){
        var f=merchantFixture(h,false,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.EMERALD,2),net.minecraft.world.item.ItemStack.EMPTY,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.APPLE),5);f.bag.setItem(0,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.EMERALD,6));f.offer.addToSpecialPriceDiff(1);
        f.runtime.shops.request(f.player,42,1,RpgShopMenu.BUY,0,1,0);h.assertTrue(f.bag.getItem(0).getCount()==6&&f.offer.getUses()==0,"Stale price consumed items");
        h.runAfterDelay(6,()->{f.runtime.shops.request(f.player,42,2,RpgShopMenu.BUY,0,1,0);h.assertTrue(f.bag.getItem(0).getCount()==3&&f.offer.getUses()==1,"Accepted quote did not use current price: cost="+f.offer.getCostA()+", cell="+f.bag.getItem(0)+", uses="+f.offer.getUses()+", valid="+f.menu.stillValid(f.player));f.menu.removed(f.player);f.npc.discard();done(h,f.player);});
    }
    @GameTest(template="test_arena",timeoutTicks=40,batch="npc_shop")
    public static void ordinaryMerchantRejectsLockedPaymentForeignOwnerAndInvalidQuantity(GameTestHelper h){
        var f=merchantFixture(h,false,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.EMERALD,2),net.minecraft.world.item.ItemStack.EMPTY,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.APPLE),5);f.bag.setItem(0,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.EMERALD,8));f.runtime.character(f.player).lockedInventory.add(0);
        f.runtime.shops.request(f.player,42,1,RpgShopMenu.BUY,0,1,0);h.assertTrue(f.offer.getUses()==0&&f.bag.getItem(0).getCount()==8,"Locked payment consumed");
        h.assertTrue(!RpgMerchantTrade.plan(f.bag,Set.of(),f.offer,65).valid()&&!RpgMerchantTrade.plan(f.bag,Set.of(),f.offer,6).valid(),"Batch bound or finite stock bypassed");
        var other=player(h);f.menu.operate(other,1,RpgShopMenu.BUY,0,1,0);h.assertTrue(f.offer.getUses()==0,"Foreign owner traded");f.runtime.logout(other);other.discard();
        h.runAtTickTime(4,()->{f.runtime.character(f.player).lockedInventory.clear();f.menu.setCarried(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STONE));f.runtime.shops.request(f.player,42,1,RpgShopMenu.BUY,0,1,0);h.assertTrue(f.offer.getUses()==0&&f.bag.getItem(0).getCount()==8,"Carried item did not block trade");f.menu.removed(f.player);f.npc.discard();done(h,f.player);});
    }
    @GameTest(template="test_arena",timeoutTicks=40,batch="npc_shop")
    public static void ordinaryMerchantCloseReturnsCursorAndReleasesNativeDiscountOwner(GameTestHelper h){
        var f=merchantFixture(h,false,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.EMERALD,4),net.minecraft.world.item.ItemStack.EMPTY,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.APPLE),5);f.offer.setSpecialPriceDiff(-1);var cursor=new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND,3);cursor.getOrCreateTag().putString("cursor","kept");f.menu.setCarried(cursor);f.menu.removed(f.player);
        h.assertTrue(f.npc.getTradingPlayer()==null&&f.offer.getSpecialPriceDiff()==0&&f.menu.getCarried().isEmpty(),"Merchant owner/discount/cursor leaked on close");var found=RpgBagStorage.itemAddresses().stream().map(f.bag::getItem).filter(s->s.is(net.minecraft.world.item.Items.DIAMOND)).findFirst().orElseThrow();h.assertTrue(found.getCount()==3&&found.getTag().getString("cursor").equals("kept"),"Exact carried stack was lost");f.npc.discard();done(h,f.player);
    }
    @GameTest(template="test_arena",timeoutTicks=40,batch="npc_shop")
    public static void wanderingMerchantUsesTheSameOriginalBagTradeAndNativeOfferSave(GameTestHelper h){
        var f=merchantFixture(h,true,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.EMERALD,2),net.minecraft.world.item.ItemStack.EMPTY,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.APPLE),4);f.bag.setItem(0,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.EMERALD,4));f.runtime.shops.request(f.player,42,1,RpgShopMenu.BUY,0,2,0);
        var saved=new net.minecraft.world.item.trading.MerchantOffer(f.offer.createTag());h.assertTrue(saved.getUses()==2&&saved.getMaxUses()==4&&saved.getCostA().getCount()==2&&saved.getResult().is(net.minecraft.world.item.Items.APPLE),"Native wandering offer NBT changed");f.menu.removed(f.player);h.assertTrue(f.npc.getTradingPlayer()==null,"Wandering trader remained captured");f.npc.discard();done(h,f.player);
    }
    private record ShopFixture(ServerPlayer player,RpgServer runtime,RpgBagStorage bag,LivingEntity npc,RpgShopMenu menu,ShopDefinition definition) {}
    private static ShopFixture shopFixture(GameTestHelper h)throws Exception{
        return shopFixture(h,d->{});
    }
    private static ShopFixture shopFixture(GameTestHelper h,java.util.function.Consumer<ShopDefinition> customize)throws Exception{
        var p=player(h);var r=RpgServer.get(p.server);var d=new ShopDefinition();d.id="mirror_moon_engine:shop_test/"+p.getUUID();d.name="商店验收";
        var g=new ShopDefinition.Goods();g.key="apple";g.item="minecraft:apple";g.count=2;g.copper=4;g.coin=1;g.stock=10;d.goods.add(g);
        var diamond=new ShopDefinition.Value();diamond.item="minecraft:diamond";diamond.sellCopper=2;diamond.returnTicks=20;d.values.add(diamond);
        var sword=new ShopDefinition.Value();sword.item="minecraft:iron_sword";sword.sellCopper=1;sword.repairCopperPerDamage=2;d.values.add(sword);
        var chest=new ShopDefinition.Value();chest.item="minecraft:iron_chestplate";chest.repairCopperPerDamage=3;d.values.add(chest);
        customize.accept(d);
        java.nio.file.Files.createDirectories(r.shops.directory);java.nio.file.Files.writeString(r.shops.directory.resolve(p.getUUID()+".json"),SkillCodec.GSON.toJson(d));r.shops.reload();
        var npc=h.spawnWithNoFreeWill(EntityType.VILLAGER,new Vec3(3.5,1,3.5));npc.setNoGravity(true);npc.addTag(RpgShops.TAG_PREFIX+d.id);
        var bag=r.bags.initialize(p);var menu=new RpgShopMenu(42,p.getInventory(),bag,npc,r.shops.get(d.id),r);p.containerMenu=menu;
        return new ShopFixture(p,r,bag,npc,menu,d);
    }
    @GameTest(template="test_arena",timeoutTicks=80,batch="npc_shop")
    public static void npcShopPurchaseChecksWalletStockAndRealExtraBagSpaceBeforeCommitting(GameTestHelper h)throws Exception{
        var f=shopFixture(h);var p=f.player;var r=f.runtime;var c=r.character(p);c.copper=100;c.coin=20;
        f.bag.swapBag(1,new net.minecraft.world.item.ItemStack(RpgBagRegistry.SMALL_BAG.get()));
        for(int address:RpgBagStorage.itemAddresses())if(f.bag.enabled(address))f.bag.setItem(address,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STONE,64));
        int last=RpgBagStorage.address(1,11);f.bag.setItem(last,net.minecraft.world.item.ItemStack.EMPTY);
        r.shops.request(p,42,1,RpgShopMenu.BUY,0,3,0);
        h.assertTrue(c.copper==88&&c.coin==17&&f.bag.getItem(last).is(net.minecraft.world.item.Items.APPLE)&&f.bag.getItem(last).getCount()==6,"Purchase did not debit both wallets or use actual extra capacity");
        h.runAtTickTime(4,()->{r.shops.request(p,42,1,RpgShopMenu.BUY,0,3,0);h.assertTrue(c.copper==88&&f.bag.getItem(last).getCount()==6,"Replayed revision spent currency twice");});
        h.runAtTickTime(8,()->{r.shops.request(p,42,2,RpgShopMenu.BUY,0,8,0);h.assertTrue(c.copper==88&&c.coin==17,"Insufficient shared stock changed wallet");});
        h.runAtTickTime(12,()->{f.bag.setItem(last,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.APPLE,64));r.shops.request(p,42,2,RpgShopMenu.BUY,0,1,0);h.assertTrue(c.copper==88&&c.coin==17&&f.bag.getItem(last).getCount()==64,"Full bag was charged or items overwritten");});
        h.runAtTickTime(16,()->{r.shops.request(p,41,2,RpgShopMenu.BUY,0,1,0);h.assertTrue(c.copper==88,"Foreign menu accepted");var stock=RpgShopStock.load(r.shops.stock.save(new net.minecraft.nbt.CompoundTag()));h.assertTrue(stock.remaining(f.npc.getUUID()+"/"+f.definition.id+"/apple",10)==7,"Finite NPC stock did not survive NBT");done(h,p);});
    }
    @GameTest(template="test_arena",timeoutTicks=80,batch="npc_shop")
    public static void npcShopSaleAndPartialBuybackPreserveExactNbtAndExpireWithoutARefund(GameTestHelper h)throws Exception{
        var f=shopFixture(h);var p=f.player;var r=f.runtime;var c=r.character(p);c.copper=0;
        int address=RpgBagStorage.address(0,50);
        var stack=new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND,7);stack.getOrCreateTag().putString("owner",p.getUUID().toString());f.bag.setItem(address,stack);
        r.shops.request(p,42,1,RpgShopMenu.SELL,address,7,stack.save(new net.minecraft.nbt.CompoundTag()).hashCode());
        h.assertTrue(c.copper==14&&f.bag.getItem(address).isEmpty()&&c.shopBuyback.size()==1,"Sale failed to preserve return data or pay exact wallet value");
        h.runAtTickTime(4,()->{r.shops.request(p,42,2,RpgShopMenu.BUYBACK,0,3,0);h.assertTrue(c.copper==8&&RpgBagStorage.itemAddresses().stream().map(f.bag::getItem).filter(s->s.is(net.minecraft.world.item.Items.DIAMOND)).mapToInt(net.minecraft.world.item.ItemStack::getCount).sum()==3,"Partial buyback changed quantities or cost");
            var returned=RpgBagStorage.itemAddresses().stream().map(f.bag::getItem).filter(s->s.is(net.minecraft.world.item.Items.DIAMOND)).findFirst().orElseThrow();h.assertTrue(returned.getTag().getString("owner").equals(p.getUUID().toString()),"Buyback lost exact source NBT");
            var data=p.server.overworld().getDataStorage().computeIfAbsent(PlayerProgress::load,PlayerProgress::new,PlayerProgress.KEY);var saved=PlayerProgress.load(data.save(new net.minecraft.nbt.CompoundTag())).character(p.getUUID(),r.rules);h.assertTrue(saved.shopBuyback.get(0).item.equals(c.shopBuyback.get(0).item)&&saved.copper==8,"Sale ledger did not survive character NBT");});
        h.runAtTickTime(24,()->{r.shops.request(p,42,3,RpgShopMenu.BUYBACK,0,4,0);h.assertTrue(c.copper==8&&c.shopBuyback.isEmpty(),"Expired return record charged currency or returned an item");done(h,p);});
    }
    @GameTest(template="test_arena",timeoutTicks=80,batch="npc_shop")
    public static void npcShopRepairProtectsLockedItemsAndRejectsForeignPlayersAndOutOfRangeCalls(GameTestHelper h)throws Exception{
        var f=shopFixture(h);var p=f.player;var r=f.runtime;var c=r.character(p);c.copper=100;
        int address=RpgBagStorage.address(0,50);
        var sword=new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_SWORD);sword.setDamageValue(10);sword.getOrCreateTag().putString("owner",p.getUUID().toString());f.bag.setItem(address,sword);c.lockedInventory.add(address);
        var chest=new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_CHESTPLATE);chest.setDamageValue(5);p.setItemSlot(EquipmentSlot.CHEST,chest);
        r.shops.request(p,42,1,RpgShopMenu.REPAIR_ALL,0,0,0);
        h.assertTrue(c.copper==85&&p.getItemBySlot(EquipmentSlot.CHEST).getDamageValue()==0&&f.bag.getItem(address).getDamageValue()==10,"Repair-all charged incorrect price or modified a locked item");
        h.runAtTickTime(4,()->{c.lockedInventory.remove(address);r.shops.request(p,42,2,RpgShopMenu.REPAIR,address,0,sword.save(new net.minecraft.nbt.CompoundTag()).hashCode());h.assertTrue(c.copper==65&&f.bag.getItem(address).getDamageValue()==0&&f.bag.getItem(address).getTag().getString("owner").equals(p.getUUID().toString()),"Single repair lost NBT or charged wrong price");});
        h.runAtTickTime(8,()->{var other=player(h);other.containerMenu=f.menu;f.menu.operate(other,3,RpgShopMenu.BUY,0,1,0);h.assertTrue(c.copper==65,"Another UUID operated the owner's menu");r.logout(other);other.discard();f.menu.setCarried(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STONE));r.shops.request(p,42,3,RpgShopMenu.BUY,0,1,0);h.assertTrue(c.copper==65,"Carried cursor admitted a trade");f.menu.setCarried(net.minecraft.world.item.ItemStack.EMPTY);});
        h.runAtTickTime(12,()->{p.moveTo(p.getX()+30,p.getY(),p.getZ());r.shops.request(p,42,3,RpgShopMenu.BUY,0,1,0);h.assertTrue(c.copper==65,"Remote NPC request changed wallet");done(h,p);});
    }
    @GameTest(template="test_arena",timeoutTicks=40,batch="npc_shop")
    public static void npcShopRejectsUnaffordableAggregateRepairEvenWithOversizedDamageNbt(GameTestHelper h)throws Exception{
        var f=shopFixture(h,d->d.value("minecraft:iron_sword").repairCopperPerDamage=ShopMath.MAX_PRICE);var c=f.runtime.character(f.player);c.copper=1000;
        for(int cell=0;cell<5;cell++){var item=new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_SWORD);item.setDamageValue(Integer.MAX_VALUE);f.bag.setItem(RpgBagStorage.address(0,cell),item);}
        f.runtime.shops.request(f.player,42,1,RpgShopMenu.REPAIR_ALL,0,0,0);
        h.assertTrue(c.copper==1000,"Aggregate repair overflow changed wallet");
        for(int cell=0;cell<5;cell++)h.assertTrue(f.bag.getItem(RpgBagStorage.address(0,cell)).getDamageValue()==Integer.MAX_VALUE,"Rejected repair modified an item");
        done(h,f.player);
    }
    @GameTest(template="test_arena",timeoutTicks=40,batch="npc_shop")
    public static void npcShopEnforcesAuthoredBatchLimitBeforeStockItemsAndWalletChange(GameTestHelper h)throws Exception{
        var f=shopFixture(h,d->d.goods.get(0).buyLimit=2);var c=f.runtime.character(f.player);c.copper=100;c.coin=10;
        f.runtime.shops.request(f.player,42,1,RpgShopMenu.BUY,0,3,0);
        h.assertTrue(c.copper==100&&c.coin==10&&f.bag.isEmpty(),"Over-limit batch changed items or wallet");
        h.runAtTickTime(4,()->{f.runtime.shops.request(f.player,42,1,RpgShopMenu.BUY,0,2,0);h.assertTrue(c.copper==92&&c.coin==8&&f.bag.getItem(0).getCount()==4,"Valid batch after rejection lost stock or revision");done(h,f.player);});
    }
    @GameTest(template="test_arena",timeoutTicks=80)
    public static void personalBankMigratesOnceAndPreservesIdentityThroughSaveAndClone(GameTestHelper h) {
        var p=player(h);var other=player(h);var r=RpgServer.get(p.server);
        var named=new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND,13);named.getOrCreateTag().putString("owner",p.getUUID().toString());
        p.getEnderChestInventory().setItem(26,named);var bank=r.banks.initialize(p);
        h.assertTrue(p.getEnderChestInventory().isEmpty()&&net.minecraft.world.item.ItemStack.matches(bank.getItem(RpgBagStorage.address(0,26)),named),"Personal bank lost old ender item or left duplicate");
        h.assertTrue(r.banks.initialize(other).isEmpty(),"Another UUID can read the bank");
        p.getEnderChestInventory().setItem(0,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.EMERALD,7));
        h.assertTrue(r.banks.initialize(p)==bank&&bank.getItem(0).isEmpty(),"Repeated migration copied the legacy container twice");
        p.saveWithoutId(new net.minecraft.nbt.CompoundTag());r.banks.forget(p);var reloaded=r.banks.get(p);
        h.assertTrue(net.minecraft.world.item.ItemStack.matches(reloaded.getItem(RpgBagStorage.address(0,26)),named),"Actual player-save hook lost bank NBT");
        r.banks.forget(other);RpgBanks.clone(p,other);
        h.assertTrue(net.minecraft.world.item.ItemStack.matches(r.banks.get(other).getItem(RpgBagStorage.address(0,26)),named),"Player clone lost bank NBT");
        r.logout(other);other.discard();done(h,p);
    }
    @GameTest(template="test_arena",timeoutTicks=80)
    public static void personalBankPurchasesArePricedAtomicAndRejectStaleOrForeignClicks(GameTestHelper h) {
        var p=player(h);var other=player(h);var r=RpgServer.get(p.server);var c=r.character(p);c.copper=262000;
        var menu=new RpgBankMenu(42,p.getInventory(),r.bags.initialize(p),r.banks.initialize(p),null);p.containerMenu=menu;
        h.assertTrue(!menu.clickMenuButton(other,60)&&c.bankPackages==0&&c.copper==262000,"Foreign player purchased another bank");
        for(int index=0;index<5;index++) {
            long before=c.copper,price=com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3BankExpansion.nextPrice(index);
            h.assertTrue(menu.clickMenuButton(p,60+index)&&c.bankPackages==index+1&&c.copper==before-price,"Expansion price/count changed");
            h.assertTrue(!menu.clickMenuButton(p,60+index)&&c.copper==before-price,"Stale repeated click charged twice");
        }
        h.assertTrue(c.copper==0&&!menu.clickMenuButton(p,65),"Sixth package was purchasable");
        var restored=PlayerProgress.load(p.server.overworld().getDataStorage().computeIfAbsent(PlayerProgress::load,PlayerProgress::new,PlayerProgress.KEY).save(new net.minecraft.nbt.CompoundTag())).character(p.getUUID(),r.rules);
        h.assertTrue(restored.bankPackages==5&&restored.copper==0,"Purchase ownership and debit were not serialized together");
        c.bankPackages=0;c.copper=1999;h.assertTrue(!menu.clickMenuButton(p,60)&&c.bankPackages==0&&c.copper==1999,"Insufficient funds mutated ownership");
        p.containerMenu=p.inventoryMenu;r.logout(other);other.discard();done(h,p);
    }
    @GameTest(template="test_arena",timeoutTicks=80)
    public static void personalBankGatesPackagesAndProtectsNonemptyBagReplacements(GameTestHelper h) {
        var p=player(h);var r=RpgServer.get(p.server);var bank=r.banks.initialize(p);var bag=r.bags.initialize(p);
        var menu=new RpgBankMenu(42,p.getInventory(),bag,bank,null);p.containerMenu=menu;int equipment=RpgBankMenu.BANK+RpgBagStorage.BAG_SLOTS;
        var travel=new net.minecraft.world.item.ItemStack(RpgBagRegistry.TRAVELLER_BAG.get());menu.setCarried(travel);
        menu.clicked(equipment,0,net.minecraft.world.inventory.ClickType.PICKUP,p);
        h.assertTrue(bank.capacity(1)==0&&menu.getCarried()==travel,"Unpurchased bank slot accepted a bag");
        r.character(p).bankPackages=1;menu.clicked(equipment,0,net.minecraft.world.inventory.ClickType.PICKUP,p);
        h.assertTrue(bank.capacity(1)==32&&menu.getCarried().isEmpty(),"Purchased slot did not acquire actual bag capacity");
        bank.setItem(RpgBagStorage.address(1,31),new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND,9));
        menu.clicked(equipment,1,net.minecraft.world.inventory.ClickType.PICKUP,p);
        h.assertTrue(menu.getCarried().isEmpty()&&bank.capacity(1)==32,"Nonempty bank bag was removed");
        menu.setCarried(new net.minecraft.world.item.ItemStack(RpgBagRegistry.SMALL_BAG.get()));menu.clicked(equipment,0,net.minecraft.world.inventory.ClickType.PICKUP,p);
        h.assertTrue(bank.capacity(1)==32&&menu.getCarried().is(RpgBagRegistry.SMALL_BAG.get()),"Shrinking discarded out-of-range bank items");
        bank.setItem(RpgBagStorage.address(1,31),net.minecraft.world.item.ItemStack.EMPTY);menu.clicked(equipment,0,net.minecraft.world.inventory.ClickType.PICKUP,p);
        h.assertTrue(bank.capacity(1)==12&&menu.getCarried().is(RpgBagRegistry.TRAVELLER_BAG.get()),"Safe bank replacement failed");
        menu.removed(p);p.containerMenu=p.inventoryMenu;done(h,p);
    }
    @GameTest(template="test_arena",timeoutTicks=80)
    public static void personalBankSplitTransferAndCloseConserveTaggedItems(GameTestHelper h) {
        var p=player(h);var r=RpgServer.get(p.server);var bag=r.bags.initialize(p);var bank=r.banks.initialize(p);
        var menu=new RpgBankMenu(42,p.getInventory(),bag,bank,null);p.containerMenu=menu;
        var named=new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND,64);named.getOrCreateTag().putString("name","bank identity");
        int address=RpgBagStorage.address(0,59),source=RpgBankMenu.BANK+address;bank.setItem(address,named);int fingerprint=named.save(new net.minecraft.nbt.CompoundTag()).hashCode();
        h.assertTrue(!InventoryOrganizer.split(r,p,new RpgNetwork.InventorySplit(43,source,7,fingerprint)),"Wrong menu split bank source");
        h.assertTrue(!InventoryOrganizer.split(r,p,new RpgNetwork.InventorySplit(42,source,7,fingerprint+1)),"Changed bank source accepted split");
        h.assertTrue(InventoryOrganizer.split(r,p,new RpgNetwork.InventorySplit(42,source,7,fingerprint))&&menu.getCarried().getCount()==7&&bank.getItem(address).getCount()==57,"Bank split did not move exact amount");
        menu.clicked(0,0,net.minecraft.world.inventory.ClickType.PICKUP,p);menu.quickMoveStack(p,0);
        h.assertTrue(bank.getItem(address).getCount()==64&&bag.isEmpty(),"Deposit did not merge same NBT identity");
        menu.quickMoveStack(p,source);h.assertTrue(bank.isEmpty()&&bag.getItem(0).getCount()==64&&bag.getItem(0).getTag().getString("name").equals("bank identity"),"Withdrawal lost identity/count");
        menu.clicked(0,1,net.minecraft.world.inventory.ClickType.PICKUP,p);menu.removed(p);
        h.assertTrue(menu.getCarried().isEmpty()&&bag.getItem(0).getCount()==64,"Close lost bank cursor stack");
        p.containerMenu=p.inventoryMenu;done(h,p);
    }
    @GameTest(template="test_arena",timeoutTicks=80)
    public static void originalBookUsePreservesPermissionsAndExpandedBagCopies(GameTestHelper h) {
        var p=player(h);var runtime=RpgServer.get(p.server);var storage=runtime.bags.initialize(p);
        var book=new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.WRITTEN_BOOK,3);
        var tag=new net.minecraft.nbt.CompoundTag();var pages=new net.minecraft.nbt.ListTag();
        tag.putString("title","测试书籍");tag.putString("author","镜月");
        pages.add(net.minecraft.nbt.StringTag.valueOf("{\"text\":\"读者：\",\"extra\":[{\"selector\":\"@s\"}]}"));
        tag.put("pages",pages);book.setTag(tag);int address=RpgBagStorage.address(0,59);storage.setItem(address,book);
        p.containerMenu=new RpgBagMenu(42,p.getInventory(),storage);
        long copper=runtime.character(p).copper;InventoryOrganizer.request(runtime,p,"use",address);
        h.assertTrue(storage.getItem(address)==book&&book.getCount()==3&&book.getTag().getBoolean("resolved"),"Reading did not resolve the real source on the server or consumed its copies");
        // This player has no selector permission. Vanilla retains the authored
        // selector JSON as literal text; bag reading must preserve that behavior.
        h.assertTrue(!p.createCommandSourceStack().hasPermission(2),"Book fixture unexpectedly has selector permission");
        String text=net.minecraft.network.chat.Component.Serializer.fromJson(book.getTag().getList("pages",8).getString(0)).getString();
        h.assertTrue(text.contains("@s")&&!text.contains(p.getName().getString()),"Bag reading elevated the ordinary player's book selector permission");
        h.assertTrue(p.containerMenu.containerId==42&&p.containerMenu.getCarried().isEmpty()&&runtime.character(p).copper==copper,"Reading changed menu/cursor/currency");
        var saved=RpgBagStorage.load(storage.save());h.assertTrue(net.minecraft.world.item.ItemStack.matches(saved.getItem(address),book),"Resolved book was not persisted in its stable address");
        p.containerMenu=p.inventoryMenu;done(h,p);
    }
    @GameTest(template="test_arena",timeoutTicks=80)
    public static void originalBookUseRejectsCarriedForeignMenuAndSpectator(GameTestHelper h) {
        var p=player(h);var runtime=RpgServer.get(p.server);var storage=runtime.bags.initialize(p);
        var book=new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.WRITTEN_BOOK);
        var tag=new net.minecraft.nbt.CompoundTag();var pages=new net.minecraft.nbt.ListTag();
        tag.putString("title","未解析书籍");tag.putString("author","镜月");pages.add(net.minecraft.nbt.StringTag.valueOf("{\"selector\":\"@s\"}"));tag.put("pages",pages);book.setTag(tag);
        storage.setItem(0,book);var before=book.save(new net.minecraft.nbt.CompoundTag());var menu=new RpgBagMenu(42,p.getInventory(),storage);p.containerMenu=menu;
        menu.setCarried(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND,7));InventoryOrganizer.request(runtime,p,"use",0);
        h.assertTrue(book.save(new net.minecraft.nbt.CompoundTag()).equals(before)&&menu.getCarried().getCount()==7,"Carried item did not block reading");menu.setCarried(net.minecraft.world.item.ItemStack.EMPTY);
        p.containerMenu=net.minecraft.world.inventory.ChestMenu.threeRows(43,p.getInventory(),new net.minecraft.world.SimpleContainer(27));InventoryOrganizer.request(runtime,p,"use",0);
        h.assertTrue(book.save(new net.minecraft.nbt.CompoundTag()).equals(before),"Foreign menu allowed book use");
        p.containerMenu=menu;p.setGameMode(net.minecraft.world.level.GameType.SPECTATOR);InventoryOrganizer.request(runtime,p,"use",0);
        h.assertTrue(book.save(new net.minecraft.nbt.CompoundTag()).equals(before),"Spectator reading mutated server book");
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);InventoryOrganizer.request(runtime,p,"use",-1);InventoryOrganizer.request(runtime,p,"use",RpgBagStorage.TOTAL+1);
        h.assertTrue(book.save(new net.minecraft.nbt.CompoundTag()).equals(before),"Invalid book address changed source");
        p.containerMenu=p.inventoryMenu;done(h,p);
    }
    @GameTest(template="test_arena",timeoutTicks=80)
    public static void sixtyCellBasePreservesVersionOneBagsAndUnknownEntries(GameTestHelper h) {
        var root=new net.minecraft.nbt.CompoundTag();root.putInt("Version",1);root.putBoolean("Migrated",true);
        var items=new net.minecraft.nbt.ListTag();
        int[] addresses={23,24,1450,1468,1500};
        var stacks=List.of(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND,9),
                new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.APPLE,7),
                new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STONE,64),
                new net.minecraft.world.item.ItemStack(RpgBagRegistry.TRAVELLER_BAG.get()),
                new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.EMERALD,3));
        for(int i=0;i<addresses.length;i++){var item=stacks.get(i).save(new net.minecraft.nbt.CompoundTag());item.putInt("Slot",addresses[i]);items.add(item);}
        root.put("Items",items);var storage=RpgBagStorage.load(root);
        h.assertTrue(storage.capacity(0)==60&&storage.capacity(5)==32&&storage.migrated(),"Old bag did not upgrade to the original 60-cell base");
        for(int i=0;i<4;i++)h.assertTrue(net.minecraft.world.item.ItemStack.matches(storage.getItem(addresses[i]),stacks.get(i)),"Upgrade moved or changed an old address: "+addresses[i]);
        h.assertTrue(storage.getItem(1500).isEmpty(),"Unknown version-one address was reinterpreted as a new cell");
        int last=RpgBagStorage.address(0,59);storage.setItem(last,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND,17));
        var saved=storage.save();var restored=RpgBagStorage.load(saved);var unknown=saved.getList("PreservedItems",net.minecraft.nbt.Tag.TAG_COMPOUND);
        h.assertTrue(saved.getInt("Version")==2&&restored.getItem(last).getCount()==17&&restored.getItem(1500).isEmpty()
                &&unknown.size()==1&&unknown.getCompound(0).getInt("Slot")==1500,"Save lost expanded contents or the recoverable unknown entry");
        h.succeed();
    }
    @GameTest(template="test_arena",timeoutTicks=80)
    public static void expandedBaseDepositPickupSortAndSplitKeepEquipmentAddressesSeparate(GameTestHelper h) {
        var p=player(h);var r=RpgServer.get(p.server);var storage=r.bags.initialize(p);
        for(int cell=0;cell<60;cell++)storage.setItem(RpgBagStorage.address(0,cell),new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STONE,64));
        int expanded=RpgBagStorage.address(0,24),last=RpgBagStorage.address(0,59);
        storage.setItem(last,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND,63));
        var incoming=new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND,4);
        h.assertTrue(storage.insert(incoming)==1&&storage.getItem(last).getCount()==64&&incoming.getCount()==3,"Pickup ignored expanded base or used disabled extra capacity");
        var menu=new RpgBagMenu(42,p.getInventory(),storage);p.containerMenu=menu;
        storage.setItem(expanded,net.minecraft.world.item.ItemStack.EMPTY);menu.setCarried(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.APPLE,7));
        h.assertTrue(menu.clickMenuButton(p,20)&&storage.getItem(expanded).getCount()==7&&storage.getItem(24).isEmpty()&&menu.getCarried().isEmpty(),"Base-icon drop crossed the legacy address boundary into an unequipped bag");
        h.assertTrue(InventoryOrganizer.applyLocks(r,p,List.of(),List.of(last)),"Expanded cell could not be locked");
        InventoryOrganizer.request(r,p,"sort",-1);
        h.assertTrue(storage.getItem(last).getCount()==64&&storage.getItem(RpgBagStorage.BAG_SLOTS).isEmpty(),"Sort moved a locked expanded cell or filled equipment");
        var request=new RpgNetwork.InventorySplit(42,last,7,storage.getItem(last).save(new net.minecraft.nbt.CompoundTag()).hashCode());
        h.assertTrue(InventoryOrganizer.split(r,p,request)&&storage.getItem(last).getCount()==57&&menu.getCarried().getCount()==7,"Expanded split did not move the actual stack");
        menu.clicked(last,0,net.minecraft.world.inventory.ClickType.PICKUP,p);
        h.assertTrue(menu.getCarried().isEmpty()&&storage.getItem(last).getCount()==64,"Expanded split merge lost or duplicated items");
        var restored=RpgBagStorage.load(storage.save());h.assertTrue(restored.getItem(last).getCount()==64&&restored.getItem(RpgBagStorage.BAG_SLOTS).isEmpty(),"Reload changed expanded items or equipped bags");
        p.containerMenu=p.inventoryMenu;done(h,p);
    }
    @GameTest(template="test_arena",timeoutTicks=80)
    public static void splitDialogRejectsChangedStackOtherMenuInvalidAmountsAndEquipment(GameTestHelper h) {
        var p=player(h);var r=RpgServer.get(p.server);var storage=r.bags.initialize(p);var menu=new RpgBagMenu(42,p.getInventory(),storage);p.containerMenu=menu;
        int index=RpgBagStorage.address(0,59);storage.setItem(index,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND,31));
        int before=storage.getItem(index).save(new net.minecraft.nbt.CompoundTag()).hashCode();storage.getItem(index).getOrCreateTag().putString("identity","changed");
        h.assertTrue(!InventoryOrganizer.split(r,p,new RpgNetwork.InventorySplit(42,index,7,before)),"A stale quantity window split a replacement stack");
        int current=storage.getItem(index).save(new net.minecraft.nbt.CompoundTag()).hashCode();
        for(int amount:new int[]{-1,0,31,Integer.MAX_VALUE})h.assertTrue(!InventoryOrganizer.split(r,p,new RpgNetwork.InventorySplit(42,index,amount,current)),"Invalid split amount accepted");
        h.assertTrue(!InventoryOrganizer.split(r,p,new RpgNetwork.InventorySplit(43,index,7,current)),"A closed menu quantity window was accepted");
        h.assertTrue(!InventoryOrganizer.split(r,p,new RpgNetwork.InventorySplit(42,RpgBagStorage.BAG_SLOTS,7,current)),"Equipped bag accepted as a split source");
        menu.setCarried(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.APPLE));
        h.assertTrue(!InventoryOrganizer.split(r,p,new RpgNetwork.InventorySplit(42,index,7,current))&&storage.getItem(index).getCount()==31,"Split replaced the real cursor or changed the rejected source");
        menu.setCarried(net.minecraft.world.item.ItemStack.EMPTY);p.containerMenu=p.inventoryMenu;done(h,p);
    }
    @GameTest(template="test_arena",timeoutTicks=80)
    public static void originalBagLockDraftCommitsTogetherRejectsStaleAndSurvivesSave(GameTestHelper h) {
        var p=player(h);var r=RpgServer.get(p.server);var storage=r.bags.initialize(p);
        p.containerMenu=new RpgBagMenu(42,p.getInventory(),storage);
        h.assertTrue(InventoryOrganizer.applyLocks(r,p,List.of(),List.of(0,1,24,1450)),"Atomic multi-slot lock commit failed");
        h.assertTrue(r.character(p).lockedInventory.equals(Set.of(0,1,24,1450)),"Only part of the lock draft applied");
        h.assertTrue(!InventoryOrganizer.applyLocks(r,p,List.of(),List.of(2)),"Stale lock draft overwrote newer state");
        h.assertTrue(!InventoryOrganizer.applyLocks(r,p,List.of(0,1,24,1450),List.of(2,2)),"Duplicate lock addresses accepted");
        h.assertTrue(!InventoryOrganizer.applyLocks(r,p,List.of(0,1,24,1450),List.of(RpgBagStorage.BAG_SLOTS)),"Bag equipment address accepted as item lock");
        p.containerMenu.setCarried(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND,7));
        h.assertTrue(!InventoryOrganizer.applyLocks(r,p,List.of(0,1,24,1450),List.of()),"Carried-item lock commit accepted");
        var saved=new PlayerProgress();saved.character(p.getUUID(),r.rules).lockedInventory.addAll(r.character(p).lockedInventory);
        var restored=PlayerProgress.load(saved.save(new net.minecraft.nbt.CompoundTag()));
        h.assertTrue(restored.character(p.getUUID(),r.rules).lockedInventory.equals(Set.of(0,1,24,1450)),"Save lost original locked addresses");
        p.containerMenu.setCarried(net.minecraft.world.item.ItemStack.EMPTY);p.containerMenu=p.inventoryMenu;done(h,p);
    }
    @GameTest(template="test_arena",timeoutTicks=80)
    public static void originalBagDestroyToolChecksSourceFingerprintAndOnlyRemovesConfirmedStack(GameTestHelper h) {
        var p=player(h);var r=RpgServer.get(p.server);var storage=r.bags.initialize(p);
        storage.swapBag(1,new net.minecraft.world.item.ItemStack(RpgBagRegistry.TRAVELLER_BAG.get()));
        int index=RpgBagStorage.address(1,31);var item=new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND,17);
        item.getOrCreateTag().putString("source","原物品");storage.setItem(index,item);storage.setItem(0,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.APPLE,9));
        p.containerMenu=new RpgBagMenu(42,p.getInventory(),storage);String action="d"+item.save(new net.minecraft.nbt.CompoundTag()).hashCode();
        h.assertTrue(action.length()<=12,"Destroy intent exceeds existing packet bound");
        item.shrink(1);InventoryOrganizer.request(r,p,action,index);
        h.assertTrue(storage.getItem(index).getCount()==16,"Stale source confirmation destroyed changed stack");
        action="d"+item.save(new net.minecraft.nbt.CompoundTag()).hashCode();
        p.containerMenu.setCarried(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STONE,2));InventoryOrganizer.request(r,p,action,index);
        h.assertTrue(storage.getItem(index).getCount()==16,"Destroy tool accepted a carried stack");
        p.containerMenu.setCarried(net.minecraft.world.item.ItemStack.EMPTY);InventoryOrganizer.request(r,p,action,index);
        h.assertTrue(storage.getItem(index).isEmpty()&&storage.getItem(0).getCount()==9,"Destroy tool removed an unconfirmed stack");
        p.containerMenu=p.inventoryMenu;done(h,p);
    }
    @GameTest(template="test_arena",timeoutTicks=80)
    public static void originalBagIconDropStaysInChosenGroupAndRightClickEquipsRealBag(GameTestHelper h) {
        var p=player(h);var r=RpgServer.get(p.server);var storage=r.bags.initialize(p);
        storage.setItem(0,new net.minecraft.world.item.ItemStack(RpgBagRegistry.SILK_BAG.get()));
        var menu=new RpgBagMenu(42,p.getInventory(),storage);p.containerMenu=menu;
        InventoryOrganizer.request(r,p,"use",0);
        h.assertTrue(storage.capacity(1)==26&&storage.getItem(0).isEmpty(),"Original right-click bag use did not equip actual bag");
        menu.setCarried(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND,7));
        h.assertTrue(menu.clickMenuButton(p,21)&&storage.getItem(24).getCount()==7&&storage.getItem(0).isEmpty()&&menu.getCarried().isEmpty(),"Bag-icon deposit ignored chosen group");
        menu.setCarried(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.APPLE,2));
        h.assertTrue(!menu.clickMenuButton(p,22)&&menu.getCarried().getCount()==2,"Unequipped bag accepted a deposit");
        menu.removed(p);p.containerMenu=p.inventoryMenu;done(h,p);
    }
    @GameTest(template="test_arena",timeoutTicks=80)
    public static void storageSplitUsesExternalAddressAndPreservesStackIdentity(GameTestHelper h){
        var p=player(h);var r=RpgServer.get(p.server);var bag=r.bags.initialize(p);
        var hand=new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND_SWORD);hand.getOrCreateTag().putString("identity","worn");p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND,hand);
        var external=new net.minecraft.world.SimpleContainer(27);var item=new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND,31);item.getOrCreateTag().putString("identity","external source");external.setItem(0,item);
        var expected=item.copy();var original=net.minecraft.world.inventory.ChestMenu.threeRows(42,p.getInventory(),external);
        var menu=new RpgContainerMenu(42,p.getInventory(),original,external,bag);p.containerMenu=menu;
        int source=RpgContainerMenu.EXTERNAL,fingerprint=item.save(new net.minecraft.nbt.CompoundTag()).hashCode();
        for(int amount:new int[]{-1,0,31,Integer.MAX_VALUE})h.assertTrue(!InventoryOrganizer.split(r,p,new RpgNetwork.InventorySplit(42,source,amount,fingerprint)),"Invalid external split amount changed items");
        h.assertTrue(!InventoryOrganizer.split(r,p,new RpgNetwork.InventorySplit(43,source,7,fingerprint)),"Wrong menu accepted external source");
        h.assertTrue(!InventoryOrganizer.split(r,p,new RpgNetwork.InventorySplit(42,source+27,7,fingerprint)),"Inactive external slot accepted");
        h.assertTrue(!InventoryOrganizer.split(r,p,new RpgNetwork.InventorySplit(42,source,7,fingerprint+1)),"Changed external NBT accepted");
        menu.setCarried(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.APPLE));
        h.assertTrue(!InventoryOrganizer.split(r,p,new RpgNetwork.InventorySplit(42,source,7,fingerprint))&&external.getItem(0).getCount()==31,"External split replaced occupied cursor");menu.setCarried(net.minecraft.world.item.ItemStack.EMPTY);
        h.assertTrue(InventoryOrganizer.split(r,p,new RpgNetwork.InventorySplit(42,source,7,fingerprint))&&external.getItem(0).getCount()==24&&menu.getCarried().getCount()==7,"External split did not use exact amount/source");
        h.assertTrue(menu.getCarried().getTag().getString("identity").equals("external source")&&net.minecraft.world.item.ItemStack.matches(p.getMainHandItem(),hand),"External split lost NBT or aliased worn hand");
        menu.clicked(source,0,net.minecraft.world.inventory.ClickType.PICKUP,p);
        h.assertTrue(menu.getCarried().isEmpty()&&net.minecraft.world.item.ItemStack.matches(external.getItem(0),expected),"External merge did not restore original identity/count");
        menu.removed(p);p.containerMenu=p.inventoryMenu;done(h,p);
    }
    @GameTest(template="test_arena",timeoutTicks=80)
    public static void storageSplitHonorsNativePickupOwnerAndDistance(GameTestHelper h){
        var p=player(h);var other=player(h);var r=RpgServer.get(p.server);var bag=r.bags.initialize(p);
        var pos=h.absolutePos(new net.minecraft.core.BlockPos(2,1,3));h.getLevel().setBlock(pos,Blocks.CHEST.defaultBlockState(),3);
        var chest=(net.minecraft.world.level.block.entity.ChestBlockEntity)h.getLevel().getBlockEntity(pos);
        var item=new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND,31);chest.setItem(0,item);
        var original=chest.createMenu(42,p.getInventory(),p);var source=original.slots.get(0);
        original.slots.set(0,new net.minecraft.world.inventory.Slot(chest,0,0,0){@Override public boolean mayPickup(net.minecraft.world.entity.player.Player actor){return false;}});
        var menu=new RpgContainerMenu(42,p.getInventory(),original,chest,bag);p.containerMenu=menu;
        int index=RpgContainerMenu.EXTERNAL,fingerprint=item.save(new net.minecraft.nbt.CompoundTag()).hashCode();
        h.assertTrue(!InventoryOrganizer.split(r,p,new RpgNetwork.InventorySplit(42,index,7,fingerprint)),"Native pickup restriction bypassed");
        original.slots.set(0,source);
        h.assertTrue(!menu.split(other,index,7,fingerprint),"Foreign actor split another player's container");
        p.setPos(p.getX()+20,p.getY(),p.getZ());
        h.assertTrue(!InventoryOrganizer.split(r,p,new RpgNetwork.InventorySplit(42,index,7,fingerprint))&&chest.getItem(0).getCount()==31&&menu.getCarried().isEmpty(),"Remote split changed source/cursor");
        menu.removed(p);p.containerMenu=p.inventoryMenu;r.logout(other);other.discard();done(h,p);
    }
    @GameTest(template="test_arena",timeoutTicks=80)
    public static void storageTransfersUseRealBagCapacityAndPreserveRemainders(GameTestHelper h) {
        var p=player(h);var storage=RpgServer.get(p.server).bags.initialize(p);
        for(int i=0;i<RpgBagStorage.BASE;i++)storage.setItem(RpgBagStorage.address(0,i),new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STONE,64));
        storage.setItem(23,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND,63));
        var chest=new net.minecraft.world.SimpleContainer(27);chest.setItem(0,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND,4));
        var original=net.minecraft.world.inventory.ChestMenu.threeRows(42,p.getInventory(),chest);
        var menu=new RpgContainerMenu(42,p.getInventory(),original,chest,storage);p.containerMenu=menu;
        menu.quickMoveStack(p,RpgContainerMenu.EXTERNAL);
        h.assertTrue(storage.getItem(23).getCount()==64&&chest.getItem(0).getCount()==3,"Full bag transfer lost remainder or used hidden capacity");
        storage.swapBag(1,new net.minecraft.world.item.ItemStack(RpgBagRegistry.TRAVELLER_BAG.get()));
        menu.quickMoveStack(p,RpgContainerMenu.EXTERNAL);
        h.assertTrue(chest.getItem(0).isEmpty()&&storage.getItem(24).getCount()==3,"Withdrawal did not enter actual extra bag");
        menu.quickMoveStack(p,24);
        h.assertTrue(chest.getItem(0).getCount()==3&&storage.getItem(24).isEmpty(),"Deposit did not move actual extra-bag stack");
        h.assertTrue(p.getInventory().items.stream().allMatch(net.minecraft.world.item.ItemStack::isEmpty),"Storage transfer recreated hidden native bag");
        menu.removed(p);p.containerMenu=p.inventoryMenu;done(h,p);
    }
    @GameTest(template="test_arena",timeoutTicks=80)
    public static void storagePreservesNativeShulkerRulesAndRejectsForeignClicks(GameTestHelper h) {
        var p=player(h);var other=player(h);var storage=RpgServer.get(p.server).bags.initialize(p);
        storage.setItem(0,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.SHULKER_BOX));
        storage.setItem(1,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND,9));
        var external=new net.minecraft.world.SimpleContainer(27);
        var original=new net.minecraft.world.inventory.ShulkerBoxMenu(42,p.getInventory(),external);
        var menu=new RpgContainerMenu(42,p.getInventory(),original,external,storage);p.containerMenu=menu;
        h.assertTrue(menu.quickMoveStack(p,0).isEmpty()&&storage.getItem(0).is(net.minecraft.world.item.Items.SHULKER_BOX),"Nested shulker was accepted");
        menu.quickMoveStack(p,1);
        menu.clicked(RpgContainerMenu.EXTERNAL,0,net.minecraft.world.inventory.ClickType.PICKUP,other);
        menu.clicked(RpgContainerMenu.EXTERNAL+27,0,net.minecraft.world.inventory.ClickType.PICKUP,p);
        h.assertTrue(external.getItem(0).getCount()==9&&menu.getCarried().isEmpty(),"Foreign or inactive storage slot changed contents");
        menu.removed(p);p.containerMenu=p.inventoryMenu;RpgServer.get(p.server).logout(other);other.discard();done(h,p);
    }
    @GameTest(template="test_arena",timeoutTicks=80)
    public static void storageKeepsNativeChestOpenersDistanceAndCursorReturn(GameTestHelper h) {
        var p=player(h);var storage=RpgServer.get(p.server).bags.initialize(p);
        var pos=h.absolutePos(new net.minecraft.core.BlockPos(2,1,3));h.getLevel().setBlock(pos,Blocks.CHEST.defaultBlockState(),3);
        var chest=(net.minecraft.world.level.block.entity.ChestBlockEntity)h.getLevel().getBlockEntity(pos);
        var original=chest.createMenu(42,p.getInventory(),p);
        var menu=new RpgContainerMenu(42,p.getInventory(),original,chest,storage);p.containerMenu=menu;
        chest.recheckOpen();
        h.assertTrue(net.minecraft.world.level.block.entity.ChestBlockEntity.getOpenCount(h.getLevel(),pos)==1&&menu.stillValid(p),"Wrapped chest lost native opener or validity");
        menu.setCarried(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND,7));p.setPos(p.getX()+20,p.getY(),p.getZ());
        menu.broadcastChanges();chest.recheckOpen();
        h.assertTrue(menu.stillValid(p)&&!menu.storageOpen()&&menu.originalMenu()==null
                &&!menu.slots.get(RpgContainerMenu.EXTERNAL).isActive(),"Range expiry must close only storage access");
        h.assertTrue(menu.getCarried().getCount()==7&&net.minecraft.world.level.block.entity.ChestBlockEntity.getOpenCount(h.getLevel(),pos)==0,"Range expiry lost cursor or retained native opener");
        menu.removed(p);p.containerMenu=p.inventoryMenu;
        h.assertTrue(net.minecraft.world.level.block.entity.ChestBlockEntity.getOpenCount(h.getLevel(),pos)==0&&storage.getItem(0).getCount()==7&&menu.getCarried().isEmpty(),"Close lost cursor or failed native stopOpen");done(h,p);
    }
    @GameTest(template="test_arena",timeoutTicks=80)
    public static void storageSortConservesTaggedItemsAndRejectsCursorTransactions(GameTestHelper h) {
        var p=player(h);var storage=RpgServer.get(p.server).bags.initialize(p);var external=new net.minecraft.world.SimpleContainer(9);
        var tagged=new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND,3);tagged.getOrCreateTag().putString("original","bank");
        external.setItem(0,tagged);external.setItem(3,tagged.copy());external.setItem(5,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND,8));
        var original=new net.minecraft.world.inventory.DispenserMenu(42,p.getInventory(),external);
        var menu=new RpgContainerMenu(42,p.getInventory(),original,external,storage);p.containerMenu=menu;
        menu.setCarried(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.APPLE));
        h.assertTrue(!menu.clickMenuButton(p,100)&&external.getItem(3).getCount()==3,"Sort ignored cursor transaction");menu.setCarried(net.minecraft.world.item.ItemStack.EMPTY);
        h.assertTrue(menu.clickMenuButton(p,100),"Native storage sort rejected");int plain=0,named=0;
        for(int i=0;i<9;i++){var item=external.getItem(i);if(item.hasTag())named+=item.getCount();else plain+=item.getCount();}
        h.assertTrue(plain==8&&named==6,"Storage sort merged different NBT identities or lost count");
        menu.removed(p);p.containerMenu=p.inventoryMenu;done(h,p);
    }
    @GameTest(template="test_arena",timeoutTicks=80)
    public static void realBagsMigrateAllOldStacksAndKeepWornEquipment(GameTestHelper h) {
        var p=player(h);var storage=RpgServer.get(p.server).bags.get(p);
        for(int i=0;i<36;i++)p.getInventory().setItem(i,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STONE,i+1));
        var hand=p.getMainHandItem();var mapping=storage.migrate(p.getInventory(),new net.minecraft.world.item.ItemStack(RpgBagRegistry.SMALL_BAG.get()));
        int count=0;for(int i:RpgBagStorage.itemAddresses())count+=storage.getItem(i).getCount();
        h.assertTrue(count+p.getMainHandItem().getCount()==666&&p.getMainHandItem()==hand,"Migration changed item count or worn main-hand object");
        h.assertTrue(mapping.size()==35&&storage.capacity(0)==60&&storage.capacity(1)==0,"Migration did not use the full 60-cell original base bag");
        h.assertTrue(storage.migrate(p.getInventory(),net.minecraft.world.item.ItemStack.EMPTY).isEmpty(),"Migration repeated");
        h.assertTrue(p.getInventory().items.stream().filter(s->!s.isEmpty()).count()==1,"Hidden old inventory remained a second bag");done(h,p);
    }
    @GameTest(template="test_arena",timeoutTicks=80)
    public static void realBagsPickupUsesExtraCapacityAndKeepsTheUnacceptedRemainder(GameTestHelper h) {
        var p=player(h);var storage=RpgServer.get(p.server).bags.get(p);
        storage.migrate(p.getInventory(),net.minecraft.world.item.ItemStack.EMPTY);
        for(int i=0;i<RpgBagStorage.BASE;i++)storage.setItem(RpgBagStorage.address(0,i),new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STONE,64));
        h.assertTrue(storage.swapBag(1,new net.minecraft.world.item.ItemStack(RpgBagRegistry.TRAVELLER_BAG.get())),"Cannot equip real bag");
        for(int i=0;i<32;i++)storage.setItem(RpgBagStorage.address(1,i),new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND,i==31?63:64));
        var incoming=new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND,4);
        var drop=new net.minecraft.world.entity.item.ItemEntity(p.level(),p.getX(),p.getY(),p.getZ(),incoming);drop.setPickUpDelay(0);h.getLevel().addFreshEntity(drop);drop.playerTouch(p);
        h.assertTrue(storage.getItem(RpgBagStorage.address(1,31)).getCount()==64&&drop.getItem().getCount()==3&&!drop.isRemoved(),"Partial pickup duplicated, lost, or overfilled items");
        h.assertTrue(p.getInventory().items.stream().allMatch(net.minecraft.world.item.ItemStack::isEmpty),"Pickup used hidden native capacity");drop.discard();done(h,p);
    }
    @GameTest(template="test_arena",timeoutTicks=80)
    public static void realBagsRejectNonemptyRemovalUnsafeShrinkAndForeignClicks(GameTestHelper h) {
        var p=player(h);var other=player(h);var storage=RpgServer.get(p.server).bags.get(p);
        storage.migrate(p.getInventory(),net.minecraft.world.item.ItemStack.EMPTY);storage.swapBag(1,new net.minecraft.world.item.ItemStack(RpgBagRegistry.TRAVELLER_BAG.get()));
        storage.setItem(RpgBagStorage.address(1,31),new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND,2));
        var menu=new RpgBagMenu(42,p.getInventory(),storage);p.containerMenu=menu;
        menu.clicked(RpgBagStorage.BAG_SLOTS,0,net.minecraft.world.inventory.ClickType.PICKUP,p);
        h.assertTrue(menu.getCarried().isEmpty()&&storage.capacity(1)==32,"Nonempty bag removed");
        menu.setCarried(new net.minecraft.world.item.ItemStack(RpgBagRegistry.SMALL_BAG.get()));menu.clicked(RpgBagStorage.BAG_SLOTS,0,net.minecraft.world.inventory.ClickType.PICKUP,p);
        h.assertTrue(storage.capacity(1)==32&&menu.getCarried().is(RpgBagRegistry.SMALL_BAG.get()),"Unsafe shrink changed bags");
        menu.setCarried(net.minecraft.world.item.ItemStack.EMPTY);menu.clicked(RpgBagStorage.address(1,31),0,net.minecraft.world.inventory.ClickType.PICKUP,other);
        h.assertTrue(menu.getCarried().isEmpty()&&storage.getItem(RpgBagStorage.address(1,31)).getCount()==2,"Foreign click accessed owner storage");
        menu.clicked(RpgBagStorage.address(1,31),1,net.minecraft.world.inventory.ClickType.SWAP,p);
        h.assertTrue(storage.getItem(RpgBagStorage.address(1,31)).getCount()==2&&p.getInventory().getItem(1).isEmpty(),"Native hotbar swap moved item into hidden storage");
        p.containerMenu=p.inventoryMenu;done(h,p);done(h,other);
    }
    @GameTest(template="test_arena",timeoutTicks=80)
    public static void realBagsExtraSlotSplittingAndShortcutBindingConserveItems(GameTestHelper h) {
        var p=player(h);var r=RpgServer.get(p.server);var storage=r.bags.get(p);storage.migrate(p.getInventory(),net.minecraft.world.item.ItemStack.EMPTY);
        storage.swapBag(1,new net.minecraft.world.item.ItemStack(RpgBagRegistry.TRAVELLER_BAG.get()));int index=RpgBagStorage.address(1,31);
        storage.setItem(index,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND,64));
        var menu=new RpgBagMenu(42,p.getInventory(),storage);p.containerMenu=menu;
        InventoryOrganizer.request(r,p,"split:7",index);
        h.assertTrue(storage.getItem(index).getCount()==57&&menu.getCarried().getCount()==7,"Extra slot split failed");
        menu.clicked(index,0,net.minecraft.world.inventory.ClickType.PICKUP,p);
        h.assertTrue(storage.getItem(index).getCount()==64&&menu.getCarried().isEmpty(),"Extra slot merge lost items");
        InventoryOrganizer.request(r,p,"bind:0",index);
        h.assertTrue(r.character(p).itemShortcuts.get(0).matches(storage.getItem(index)),"Extra slot shortcut did not bind actual item identity");
        p.containerMenu=p.inventoryMenu;done(h,p);
    }
    @GameTest(template="test_arena",timeoutTicks=100)
    public static void realBagsExistingSkillShortcutConsumesTheActualExtraSlot(GameTestHelper h) {
        var p=player(h);var r=RpgServer.get(p.server);var storage=r.bags.get(p);storage.migrate(p.getInventory(),net.minecraft.world.item.ItemStack.EMPTY);
        storage.swapBag(1,new net.minecraft.world.item.ItemStack(RpgBagRegistry.TRAVELLER_BAG.get()));int index=RpgBagStorage.address(1,0);
        storage.setItem(index,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.APPLE,12));p.getFoodData().setFoodLevel(10);
        r.character(p).itemShortcuts.put(0,Jx3ItemShortcut.of(storage.getItem(index)));
        h.runAfterDelay(3,()->{r.cast(p,new RpgNetwork.Cast(0,-1,0,0,0));h.assertTrue(r.consumables.busy(p),"Existing skill shortcut did not start extra-bag item use");});
        h.runAfterDelay(40,()->{h.assertTrue(storage.getItem(index).getCount()==11&&!r.consumables.busy(p),"Actual extra-bag apple was not consumed exactly once");done(h,p);});
    }
    @GameTest(template="test_arena",timeoutTicks=80)
    public static void realBagsSaveLiveMutationsAndKeepIntegerAddresses(GameTestHelper h) {
        var p=player(h);var storage=RpgServer.get(p.server).bags.get(p);storage.migrate(p.getInventory(),net.minecraft.world.item.ItemStack.EMPTY);
        storage.swapBag(5,new net.minecraft.world.item.ItemStack(RpgBagRegistry.TRAVELLER_BAG.get()));int index=RpgBagStorage.address(5,31);
        storage.setItem(index,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND,9));storage.getItem(index).shrink(1);
        RpgServer.get(p.server).character(p).enabled=false;
        h.assertTrue(RpgServer.get(p.server).bags.active(p),"Disabling combat made an owned bag inaccessible");
        var saved=p.saveWithoutId(new net.minecraft.nbt.CompoundTag());
        var root=saved.getCompound("ForgeData").getCompound(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG).getCompound(RpgBags.KEY);
        var restored=RpgBagStorage.load(root);
        h.assertTrue(root.getInt("Version")==2&&restored.getItem(index).getCount()==8&&restored.capacity(5)==32,"Live item mutations or addresses above 255 were not saved in player NBT");done(h,p);
    }
    @net.minecraft.gametest.framework.GameTest(template="test_arena",timeoutTicks=100)
    public static void mapPingRejectsNonfiniteRemoteAndRepeatedRequests(GameTestHelper h){
        var p=player(h);var r=RpgServer.get(p.server);
        h.assertTrue(!r.mapPing(p,Double.NaN,p.getZ())&&!r.mapPing(p,p.getX(),Double.POSITIVE_INFINITY),"Nonfinite map coordinates accepted");
        h.assertTrue(!r.mapPing(p,p.getX()+1025,p.getZ())&&!r.mapPing(p,30000001,p.getZ()),"Remote or invalid world coordinates accepted");
        h.assertTrue(r.mapPing(p,p.getX()+5,p.getZ()),"Valid own-dimension point rejected");
        h.assertTrue(!r.mapPing(p,p.getX()+6,p.getZ()),"Repeated map point bypassed rate limiting");done(h,p);
    }
    private static ServerPlayer player(GameTestHelper h) {
        return player(h,false);
    }
    private static ServerPlayer player(GameTestHelper h,boolean admin) {
        return player(h,admin,"rpg-test");
    }
    private static ServerPlayer player(GameTestHelper h,boolean admin,String name) {
        // Vanilla's mock login lacks a Netty pipeline under Forge. A Forge FakePlayer avoids a fabricated login channel.
        var p=new net.minecraftforge.common.util.FakePlayer(h.getLevel(),new com.mojang.authlib.GameProfile(UUID.randomUUID(),name)) {
            @Override public boolean isInvulnerableTo(net.minecraft.world.damagesource.DamageSource source){return false;}
            @Override public boolean canHarmPlayer(net.minecraft.world.entity.player.Player other){return true;}
            @Override public boolean hasPermissions(int level){return admin;}
        };
        var pos=h.absoluteVec(new Vec3(2.5,1,2.5));h.getLevel().addNewPlayer(p);
        p.moveTo(pos.x,pos.y,pos.z,0,0);p.setNoGravity(true);p.setHealth(p.getMaxHealth());
        RpgServer.get(p.server).trainingReset(p);return p;
    }
    private static LivingEntity dummy(GameTestHelper h,double x,double z) {
        var target=h.spawnWithNoFreeWill(EntityType.COW,new Vec3(x,1,z));
        target.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);target.setHealth(100);target.setNoGravity(true);return target;
    }
    private static SkillDefinition skill(String id,EffectType type) {
        var s=new SkillDefinition();s.id="mirror_moon_engine:test_"+id;s.name="Server test";s.targetMode=TargetMode.ENEMY;s.range=16;s.cooldownTicks=40;s.gcdGroup=GcdGroup.NONE;s.requireFacing=false;
        s.effects.get(0).type=type;s.effects.get(0).amount=10;s.effects.get(0).coefficient=0;s.effects.get(0).canCrit=false;
        s.costs.clear();s.costs.put("mana",10.0);return s;
    }
    private static void equip(ServerPlayer p,SkillDefinition s) {
        var r=RpgServer.get(p.server);
        try{r.library.publish(s,r.library.revision(s.id));}catch(Exception ex){throw new RuntimeException(ex);}
        r.equip(p,new RpgNetwork.Equip(0,s.id));
    }
    private static void cast(ServerPlayer p,LivingEntity target){RpgServer.get(p.server).cast(p,new RpgNetwork.Cast(0,target==null?-1:target.getId(),0,0,0));}
    private static void done(GameTestHelper h,ServerPlayer p){RpgServer.get(p.server).logout(p);p.discard();h.succeed();}

    @GameTest(template="test_arena",timeoutTicks=50)
    public static void partyRosterKeepsDistantOfflineMembersAndRejectsOutsiders(GameTestHelper h) {
        String suffix=UUID.randomUUID().toString().substring(0,6);
        var viewer=player(h,false,"pv_"+suffix);var member=player(h,false,"pm_"+suffix);
        var outsider=player(h,false,"po_"+suffix);var r=RpgServer.get(viewer.server);
        var board=viewer.getScoreboard();var team=board.addPlayerTeam("party_"+suffix);
        board.addPlayerToTeam(viewer.getScoreboardName(),team);board.addPlayerToTeam(member.getScoreboardName(),team);
        board.addPlayerToTeam("offline_"+suffix,team);board.addPlayerToTeam(UUID.randomUUID().toString(),team);
        member.setPos(viewer.getX()+1000,viewer.getY(),viewer.getZ());member.setHealth(7);
        r.setRole(member,"实际职业","SHIELD");
        var snapshot=com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillCodec.GSON.toJsonTree(r.partySnapshot(viewer)).getAsJsonObject();
        var members=snapshot.getAsJsonArray("members");h.assertTrue(members.size()==3,"Roster lost distant/offline players or included a mob/outsider");
        var distant=members.asList().stream().map(com.google.gson.JsonElement::getAsJsonObject)
                .filter(v->v.get("uuid").getAsString().equals(member.getUUID().toString())).findFirst().orElseThrow();
        h.assertTrue(distant.get("online").getAsBoolean()&&distant.get("health").getAsFloat()==7,"Roster did not use real remote health");
        h.assertTrue(distant.get("role").getAsString().equals("实际职业")&&distant.get("roleIcon").getAsString().equals("SHIELD"),"Role metadata was fabricated");
        h.assertTrue(distant.get("distance").getAsDouble()>999&&distant.get("entity").getAsInt()==member.getId(),"Remote identity or distance was stale");
        h.assertTrue(members.asList().stream().map(com.google.gson.JsonElement::getAsJsonObject).anyMatch(v->!v.get("online").getAsBoolean()&&v.get("entity").getAsInt()==-1),"Offline member retained a selectable entity");
        board.removePlayerFromTeam(member.getScoreboardName(),team);
        var after=com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillCodec.GSON.toJsonTree(r.partySnapshot(viewer)).getAsJsonObject().getAsJsonArray("members");
        h.assertTrue(after.size()==2,"Leaving a team did not remove its roster entry");
        board.removePlayerTeam(team);r.logout(member);member.discard();r.logout(outsider);outsider.discard();done(h,viewer);
    }

    @GameTest(template="test_arena",timeoutTicks=50)
    public static void partyRosterNeverInventsASoloTeamAndReportsOtherDimensions(GameTestHelper h) {
        String suffix=UUID.randomUUID().toString().substring(0,6);var viewer=player(h,false,"pd_"+suffix);
        var r=RpgServer.get(viewer.server);
        var solo=com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillCodec.GSON.toJsonTree(r.partySnapshot(viewer)).getAsJsonObject();
        h.assertTrue(solo.getAsJsonArray("members").isEmpty(),"Solo player was given an invented party");
        var nether=viewer.server.getLevel(net.minecraft.world.level.Level.NETHER);
        var remote=new net.minecraftforge.common.util.FakePlayer(nether,new com.mojang.authlib.GameProfile(UUID.randomUUID(),"pn_"+suffix));
        nether.addNewPlayer(remote);remote.setNoGravity(true);remote.moveTo(0,128,0);r.trainingReset(remote);
        var board=viewer.getScoreboard();var team=board.addPlayerTeam("dim_"+suffix);
        board.addPlayerToTeam(viewer.getScoreboardName(),team);board.addPlayerToTeam(remote.getScoreboardName(),team);
        var members=com.ultimate_kevin.mirror_moon_engine.rpg.model.SkillCodec.GSON.toJsonTree(r.partySnapshot(viewer)).getAsJsonObject().getAsJsonArray("members");
        var entry=members.asList().stream().map(com.google.gson.JsonElement::getAsJsonObject).filter(v->v.get("uuid").getAsString().equals(remote.getUUID().toString())).findFirst().orElseThrow();
        h.assertTrue(entry.get("online").getAsBoolean()&&!entry.get("sameDimension").getAsBoolean()&&!entry.has("distance"),"Different dimension produced a false usable distance");
        h.assertTrue(entry.get("dimension").getAsString().equals("minecraft:the_nether"),"Remote dimension was incorrect");
        board.removePlayerTeam(team);r.logout(remote);remote.discard();done(h,viewer);
    }

    @GameTest(template="test_arena",timeoutTicks=50)
    public static void invalidIntentNeverSpends(GameTestHelper h) {
        var p=player(h);var target=dummy(h,10.5,2.5);var s=skill("rejected",EffectType.DAMAGE);s.range=3;equip(p,s);
        var r=RpgServer.get(p.server);double before=r.character(p).resources.get("mana");cast(p,target);
        h.assertTrue(target.getHealth()==100,"Out of range target took damage");
        h.assertTrue(r.character(p).resources.get("mana")==before,"Rejected cast spent resources");
        h.assertTrue(r.character(p).clock.recovery().isEmpty(),"Rejected cast spent a charge");done(h,p);
    }
    @GameTest(template="test_arena",timeoutTicks=50)
    public static void acceptedHitSpendsExactlyOnce(GameTestHelper h) {
        var p=player(h);var target=dummy(h,5.5,2.5);var bystander=dummy(h,6.5,2.5);equip(p,skill("hit",EffectType.DAMAGE));
        var r=RpgServer.get(p.server);cast(p,target);cast(p,target);
        h.assertTrue(target.getHealth()<100,"Accepted cast did not hurt the target");
        h.assertTrue(bystander.getHealth()==100,"Single-target cast hurt a bystander");
        h.assertTrue(r.character(p).resources.get("mana")==90,"Repeated request spent resources twice");
        h.assertTrue(r.character(p).clock.recovery().values().stream().mapToInt(List::size).sum()==1,"Charge not recorded once");done(h,p);
    }
    @GameTest(template="test_arena",timeoutTicks=50)
    public static void solidWallRejectsTarget(GameTestHelper h) {
        var p=player(h);var target=dummy(h,6.5,2.5);equip(p,skill("wall",EffectType.DAMAGE));
        for(int y=1;y<4;y++)h.setBlock(4,y,2,Blocks.STONE);
        cast(p,target);h.assertTrue(target.getHealth()==100,"Skill passed through a wall");h.assertTrue(RpgServer.get(p.server).character(p).resources.get("mana")==100,"Blocked skill spent resources");done(h,p);
    }
    @GameTest(template="test_arena",timeoutTicks=60)
    public static void movementInterruptsBeforeHit(GameTestHelper h) {
        var p=player(h);var target=dummy(h,5.5,2.5);var s=skill("moving",EffectType.DAMAGE);s.castMode=CastMode.CAST;s.castTicks=12;s.allowMovement=false;s.stationaryGraceTicks=0;equip(p,s);cast(p,target);
        p.setPos(p.getX()+1,p.getY(),p.getZ());
        h.runAfterDelay(16,()->{h.assertTrue(target.getHealth()==100,"Interrupted cast still hit");done(h,p);});
    }
    @GameTest(template="test_arena",timeoutTicks=60)
    public static void shieldAbsorbsVanillaDamage(GameTestHelper h) {
        var p=player(h);var target=dummy(h,5.5,2.5);var s=skill("shield",EffectType.SHIELD);s.targetMode=TargetMode.ALLY;s.effects.get(0).duration=100;s.effects.get(0).amount=8;equip(p,s);cast(p,target);
        float before=target.getHealth();target.hurt(target.damageSources().generic(),5);
        h.assertTrue(target.getHealth()==before,"Shield did not intercept vanilla LivingHurtEvent");
        target.invulnerableTime=0;target.hurt(target.damageSources().generic(),5);
        h.assertTrue(target.getHealth()==before-2,"Remaining shield amount was not consumed: "+target.getHealth());done(h,p);
    }
    @GameTest(template="test_arena",timeoutTicks=60)
    public static void dotIncludesFinalPulse(GameTestHelper h) {
        var p=player(h);var target=dummy(h,5.5,2.5);var s=skill("dot",EffectType.DOT);var fx=s.effects.get(0);fx.duration=8;fx.interval=4;fx.amount=5;fx.damageKind=DamageKind.SPELL;equip(p,s);cast(p,target);
        h.runAfterDelay(12,()->{h.assertTrue(Math.abs(target.getHealth()-90)<.01,"DOT should tick at 4 and 8, including expiry");done(h,p);});
    }
    @GameTest(template="test_arena",timeoutTicks=60)
    public static void controlImmunityPreventsKnockback(GameTestHelper h) {
        var p=player(h);var protectedTarget=dummy(h,5.5,2.5);var exposedTarget=dummy(h,5.5,5.5);
        var immunity=skill("immunity",EffectType.CONTROL_IMMUNITY);immunity.targetMode=TargetMode.ALLY;immunity.effects.get(0).duration=60;
        equip(p,immunity);cast(p,protectedTarget);
        h.runAfterDelay(3,()->{
            var push=skill("push_immune",EffectType.KNOCKBACK);push.effects.get(0).amount=2;equip(p,push);
            Vec3 before=protectedTarget.getDeltaMovement();cast(p,protectedTarget);
            h.assertTrue(protectedTarget.getDeltaMovement().distanceToSqr(before)<1e-8,"Immune target was knocked back");
        });
        h.runAfterDelay(6,()->{
            var push=skill("push_exposed",EffectType.KNOCKBACK);push.effects.get(0).amount=2;equip(p,push);cast(p,exposedTarget);
            h.assertTrue(exposedTarget.getDeltaMovement().horizontalDistanceSqr()>1,"Unprotected target was not knocked back");done(h,p);
        });
    }
    @GameTest(template="test_arena",timeoutTicks=60)
    public static void cancelledCastCannotFireLater(GameTestHelper h) {
        var p=player(h);var target=dummy(h,5.5,2.5);var s=skill("cancel",EffectType.DAMAGE);s.castMode=CastMode.CAST;s.castTicks=10;equip(p,s);cast(p,target);
        RpgServer.get(p.server).cancel(p,"test cancel");
        h.runAfterDelay(14,()->{h.assertTrue(target.getHealth()==100,"Cancelled cast fired");done(h,p);});
    }
    @GameTest(template="test_arena",timeoutTicks=50)
    public static void transitionClearsControlButKeepsCooldown(GameTestHelper h) {
        var p=player(h);var r=RpgServer.get(p.server);var s=skill("transition",EffectType.STUN);
        s.targetMode=TargetMode.SELF;s.effects.get(0).duration=100;equip(p,s);cast(p,null);
        h.assertTrue(r.blocksAttack(p),"Fixture did not apply control");
        r.transition(p);
        h.assertTrue(!r.blocksAttack(p),"Old control anchor survived world/entity transition");
        h.assertTrue(r.character(p).resources.get("mana")==90,"Transition refilled resources");
        var clock=new SkillClock();clock.restore(r.character(p).clock);
        h.assertTrue(clock.charges(s,r.now())==0,"Transition reset skill cooldown");done(h,p);
    }
    @GameTest(template="test_arena",timeoutTicks=50)
    public static void stalePublicationDoesNotOverwrite(GameTestHelper h) {
        var p=player(h);var r=RpgServer.get(p.server);var s=skill("revision",EffectType.HEAL);equip(p,s);int revision=r.library.revision(s.id);
        boolean rejected=false;s.name="Should not overwrite";
        try{r.library.publish(s,revision-1);}catch(IllegalArgumentException expected){rejected=true;}catch(Exception e){throw new RuntimeException(e);}
        h.assertTrue(rejected,"Stale revision was accepted");h.assertTrue(!r.library.get(s.id).name.equals(s.name),"Stale write mutated live library");
        try{r.library.load();}catch(Exception ex){throw new RuntimeException(ex);}
        h.assertTrue(r.library.get(s.id)!=null,"Published skill did not survive disk reload");done(h,p);
    }
    @GameTest(template="test_arena",timeoutTicks=50)
    public static void hostileClientCannotPublish(GameTestHelper h) {
        var p=player(h);var r=RpgServer.get(p.server);var s=skill("unauthorized",EffectType.DAMAGE);
        r.publish(p,new RpgNetwork.Publish(r.library.revision(s.id),SkillCodec.encode(s)));
        h.assertTrue(r.library.get(s.id)==null,"Non-operator published a skill");
        var ground=skill("ground",EffectType.DAMAGE);ground.targetMode=TargetMode.GROUND;equip(p,ground);
        r.cast(p,new RpgNetwork.Cast(0,-1,Double.NaN,0,0));h.assertTrue(r.character(p).resources.get("mana")==100,"NaN ground target spent mana");done(h,p);
    }
    @GameTest(template="test_arena",timeoutTicks=60)
    public static void deletionClearsBindingsAndStopsPendingDamage(GameTestHelper h) {
        var p=player(h,true);var other=player(h);var r=RpgServer.get(p.server);var s=skill("delete_pending",EffectType.DAMAGE);
        s.castMode=CastMode.CAST;s.castTicks=12;var target=dummy(h,5.5,2.5);equip(p,s);r.equip(other,new RpgNetwork.Equip(1,s.id));
        r.npcs.configure((net.minecraft.world.entity.Mob)target,List.of(s.id));cast(p,target);
        r.deleteSkill(p,new RpgNetwork.DeleteSkill(s.id,r.library.revision(s.id)));
        h.assertTrue(r.library.get(s.id)==null,"Operator deletion did not remove the skill");
        h.assertTrue(r.character(p).loadout.get(0).isEmpty()&&r.character(other).loadout.get(1).isEmpty(),"Deleted skill remained equipped");
        h.assertTrue(r.npcs.skills((net.minecraft.world.entity.Mob)target).isEmpty(),"NPC kept the deleted skill");
        try{var disk=new SkillLibrary(p.server.getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT).resolve("mirror_moon_engine/skills"));disk.load();h.assertTrue(disk.get(s.id)==null,"Fresh library resurrected the deleted skill");}catch(Exception ex){throw new RuntimeException(ex);}
        h.runAfterDelay(16,()->{h.assertTrue(target.getHealth()==100,"Deleted cast fired delayed damage");RpgServer.get(other.server).logout(other);other.discard();done(h,p);});
    }
    @GameTest(template="test_arena",timeoutTicks=50)
    public static void hostileClientCannotDelete(GameTestHelper h) {
        var p=player(h);var s=skill("delete_denied",EffectType.DAMAGE);equip(p,s);var r=RpgServer.get(p.server);
        r.deleteSkill(p,new RpgNetwork.DeleteSkill(s.id,r.library.revision(s.id)));
        h.assertTrue(r.library.get(s.id)!=null&&r.character(p).loadout.get(0).equals(s.id),"Non-operator deleted a skill");done(h,p);
    }
    @GameTest(template="test_arena",timeoutTicks=60)
    public static void chargeAndLoadoutSurviveCharacterSave(GameTestHelper h) {
        var p=player(h);var target=dummy(h,5.5,2.5);var s=skill("save",EffectType.DAMAGE);equip(p,s);cast(p,target);
        var r=RpgServer.get(p.server);var data=new PlayerProgress();var c=data.character(p.getUUID(),r.rules);var original=r.character(p);
        c.loadout=new ArrayList<>(original.loadout);c.resources=new LinkedHashMap<>(original.resources);c.clock=original.clock;c.stats=original.stats;
        var restored=PlayerProgress.load(data.save(new net.minecraft.nbt.CompoundTag())).character(p.getUUID(),r.rules);
        var clock=new SkillClock();clock.restore(restored.clock);
        h.assertTrue(restored.loadout.get(0).equals(s.id),"Loadout was not persisted");h.assertTrue(restored.resources.get("mana")==90,"Resources were not persisted");
        h.assertTrue(clock.charges(s,r.now())==0,"Cooldown reset on reload");done(h,p);
    }
    @GameTest(template="test_arena",timeoutTicks=80)
    public static void comboRequiresAndConsumesState(GameTestHelper h) {
        var p=player(h);var target=dummy(h,5.5,2.5);var r=RpgServer.get(p.server);
        var finish=skill("combo_finish",EffectType.DAMAGE);finish.requiresBuff="test_intent";finish.consumeRequiredBuff=true;equip(p,finish);cast(p,target);
        h.assertTrue(target.getHealth()==100,"Combo prerequisite was ignored");
        h.runAfterDelay(3,()->{
            var opener=skill("combo_open",EffectType.BUFF);opener.targetMode=TargetMode.SELF;opener.effects.get(0).key="test_intent";opener.effects.get(0).duration=100;equip(p,opener);cast(p,null);
        });
        h.runAfterDelay(6,()->{equip(p,finish);cast(p,target);h.assertTrue(target.getHealth()<100,"Combo failed with prerequisite");});
        h.runAfterDelay(9,()->{
            var next=skill("combo_again",EffectType.DAMAGE);next.requiresBuff="test_intent";equip(p,next);float before=target.getHealth();cast(p,target);
            h.assertTrue(target.getHealth()==before,"Consumed combo state could be reused");done(h,p);
        });
    }
    @GameTest(template="test_arena",timeoutTicks=80)
    public static void assignedNpcCastsAndRetainsLoadout(GameTestHelper h){
        var p=player(h);var victim=dummy(h,2.5,5.5);var mob=(Mob)dummy(h,5.5,2.5);var r=RpgServer.get(p.server);var s=skill("npc_cast",EffectType.DAMAGE);s.castMode=CastMode.CAST;s.castTicks=12;s.cooldownTicks=10000;
        equip(p,s);mob.setTarget(victim);r.npcs.configure(mob,List.of(s.id));
        h.assertTrue(r.npcs.skills(mob).equals(List.of(s.id)),"NPC loadout missing from persistent NBT");
        h.runAfterDelay(6,()->h.assertTrue(r.casting(mob),"NPC did not enter a server cast"));
        h.runAfterDelay(24,()->{h.assertTrue(victim.getHealth()<victim.getMaxHealth(),"NPC ability did not damage target");h.assertTrue(!r.castNpc(mob,s,victim),"NPC ignored spent charge");r.npcs.configure(mob,List.of());mob.discard();done(h,p);});
    }
    @GameTest(template="test_arena",timeoutTicks=60)
    public static void playerInterruptStopsNpcBeforeDamage(GameTestHelper h){
        var p=player(h);var mob=(Mob)dummy(h,5.5,2.5);var r=RpgServer.get(p.server);var s=skill("npc_interrupt",EffectType.DAMAGE);s.castMode=CastMode.CAST;s.castTicks=12;r.initializeNpc(mob);
        h.assertTrue(r.castNpc(mob,s,p),"NPC cast was rejected");h.assertTrue(r.casting(mob),"NPC cast not visible");
        var interrupt=skill("npc_counter",EffectType.INTERRUPT);equip(p,interrupt);cast(p,mob);h.assertTrue(!r.casting(mob),"Player interrupt left NPC cast active");
        h.runAfterDelay(18,()->{h.assertTrue(p.getHealth()==p.getMaxHealth(),"Interrupted NPC dealt delayed damage");mob.discard();done(h,p);});
    }
    @GameTest(template="test_arena",timeoutTicks=50)
    public static void npcAssignmentRequiresPermission(GameTestHelper h){
        var p=player(h);var mob=(Mob)dummy(h,5.5,2.5);var r=RpgServer.get(p.server);var s=skill("npc_permission",EffectType.DAMAGE);equip(p,s);
        r.npcs.request(p,mob.getId(),s.id,false);h.assertTrue(r.npcs.skills(mob).isEmpty(),"Non-operator assigned NPC abilities");mob.discard();done(h,p);
    }
    @GameTest(template="test_arena",timeoutTicks=50)
    public static void legacyCharacterExpandsWithoutLosingFirstBar(GameTestHelper h){
        var id=UUID.randomUUID();var c=new PlayerProgress.Character();c.initialized=true;c.resources.put("mana",42d);c.loadout=new ArrayList<>(List.of("custom:a","custom:b","","","","","",""));var tag=new net.minecraft.nbt.CompoundTag();tag.putString(id.toString(),SkillCodec.GSON.toJson(c));
        var restored=PlayerProgress.load(tag).character(id,new RpgRules());h.assertTrue(restored.loadout.size()==com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3ActionBarSlots.TOTAL,"Legacy slots not expanded");h.assertTrue(restored.loadout.get(0).equals("custom:a")&&restored.loadout.get(1).equals("custom:b"),"Legacy skills changed");h.assertTrue(restored.resources.get("mana")==42,"Legacy resources changed");
        h.assertTrue(restored.loadout.get(12).endsWith(":interrupt"),"Counter ability missing from new second bar");restored.loadout.set(12,"");var data=new PlayerProgress();var copy=data.character(id,new RpgRules());copy.loadout=restored.loadout;var second=PlayerProgress.load(data.save(new net.minecraft.nbt.CompoundTag())).character(id,new RpgRules());h.assertTrue(second.loadout.get(12).isEmpty(),"Intentionally cleared slot refilled on reload");h.succeed();
    }
    @GameTest(template="test_arena",timeoutTicks=50)
    public static void boneColliderHitsOnlyOverlappingEntity(GameTestHelper h){
        var p=player(h);var near=dummy(h,5.5,2.5);var outside=dummy(h,7.5,2.5);var r=RpgServer.get(p.server);var s=skill("bone",EffectType.DAMAGE);s.targetMode=TargetMode.SELF;s.shape=Shape.BONE;
        try{var model=com.ultimate_kevin.mirror_moon_engine.rpg.asset.AssetBundle.create("hit fixture","{\"minecraft:geometry\":[{\"description\":{\"texture_width\":4,\"texture_height\":4},\"bones\":[{\"name\":\"body\",\"pivot\":[0,0,0]}]}]}","{\"animations\":{\"pose\":{\"animation_length\":1}}}",fixturePng());model.save(p.server.getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT).resolve("mirror_moon_engine/assets"));s.motion.asset=model.id();s.motion.animation="pose";}catch(Exception ex){throw new RuntimeException(ex);}
        s.hitbox.bone="body";s.hitbox.x=3;s.hitbox.y=.5;s.hitbox.width=1.2;s.hitbox.height=2;s.hitbox.depth=1;equip(p,s);cast(p,null);
        h.assertTrue(near.getHealth()<100,"Bone collider did not hit overlap");h.assertTrue(outside.getHealth()==100,"Bone collider hit entity outside oriented volume");done(h,p);
    }

    @GameTest(template="test_arena",timeoutTicks=50)
    public static void skillBarSwapIsAtomicAndBoundsChecked(GameTestHelper h){
        var p=player(h);var r=RpgServer.get(p.server);var slots=r.character(p).loadout;slots.set(0,"custom:left");slots.set(15,"custom:right");r.swap(p,0,15);h.assertTrue(slots.get(0).equals("custom:right")&&slots.get(15).equals("custom:left"),"Swap lost one of the skills");r.swap(p,-1,0);r.swap(p,0,128);h.assertTrue(slots.get(0).equals("custom:right"),"Invalid swap changed equipped skill");r.swap(p,0,127);h.assertTrue(slots.get(127).equals("custom:right")&&slots.get(0).isEmpty(),"Cross-page swap lost the extended endpoint");done(h,p);
    }
    private static byte[] fixturePng()throws Exception{var out=new java.io.ByteArrayOutputStream();javax.imageio.ImageIO.write(new java.awt.image.BufferedImage(4,4,2),"png",out);return out.toByteArray();}

    @GameTest(template="test_arena",timeoutTicks=80)
    public static void projectileContactDrivesThunderHealingAndCommand(GameTestHelper h){
        var p=player(h);var target=dummy(h,2.5,8.5);p.setHealth(4);
        var s=skill("flight_chain",EffectType.PROJECTILE);s.targetMode=TargetMode.DIRECTION;s.durationTicks=8;s.visual.speed=10;s.visual.length=12;s.visual.width=.4;s.visual.lifeTicks=40;s.visual.trajectory=Trajectory.FORWARD;s.effects.get(0).amount=7;
        var thunder=new Effect();thunder.type=EffectType.DAMAGE;thunder.trigger=Trigger.ON_HIT;thunder.source=0;thunder.at=2;thunder.amount=5;thunder.coefficient=0;thunder.canCrit=false;thunder.visual=VisualShape.LIGHTNING;
        var heal=new Effect();heal.type=EffectType.HEAL;heal.trigger=Trigger.ON_HIT;heal.source=0;heal.recipient=Recipient.CASTER;heal.at=1;heal.amount=8;heal.coefficient=0;heal.canCrit=false;
        var command=new Effect();command.type=EffectType.COMMAND;command.trigger=Trigger.ON_HIT;command.source=0;command.command="tag {target} add form_hit_verified";
        s.effects.add(thunder);s.effects.add(heal);s.effects.add(command);equip(p,s);cast(p,null);
        h.runAfterDelay(3,()->h.assertTrue(target.getHealth()==100&&p.getHealth()==4,"Flight applied damage or healing before contact"));
        h.runAfterDelay(30,()->{h.assertTrue(Math.abs(target.getHealth()-88)<.1,"Contact should deal 7 followed by 5 thunder damage: "+target.getHealth());h.assertTrue(p.getHealth()==12,"Contact did not heal caster exactly once: "+p.getHealth());h.assertTrue(target.getTags().contains("form_hit_verified"),"Hit command did not target the contacted entity");done(h,p);});
    }
    @GameTest(template="test_arena",timeoutTicks=80)
    public static void missedProjectileDoesNotTriggerCasterHealing(GameTestHelper h){
        var p=player(h);p.setHealth(4);var target=dummy(h,8.5,2.5);var s=skill("flight_miss",EffectType.PROJECTILE);s.targetMode=TargetMode.DIRECTION;s.durationTicks=8;s.visual.width=.2;s.visual.speed=12;s.visual.length=10;s.visual.lifeTicks=25;s.visual.trajectory=Trajectory.FORWARD;
        var heal=new Effect();heal.type=EffectType.HEAL;heal.trigger=Trigger.ON_HIT;heal.source=0;heal.recipient=Recipient.CASTER;heal.amount=8;heal.coefficient=0;s.effects.add(heal);equip(p,s);cast(p,null);
        h.runAfterDelay(35,()->{h.assertTrue(target.getHealth()==100,"Off-path target was hit: "+target.getHealth()+" at "+target.position());h.assertTrue(p.getHealth()==4,"Missed flight incorrectly triggered healing: "+p.getHealth()+" at "+p.position()+" yaw="+p.getYRot());done(h,p);});
    }
    @GameTest(template="test_arena",timeoutTicks=80)
    public static void projectileStopsAtWallBeforeTarget(GameTestHelper h){
        var p=player(h);var target=dummy(h,2.5,8.5);for(int y=1;y<4;y++)h.setBlock(2,y,5,Blocks.STONE);
        var s=skill("flight_wall",EffectType.PROJECTILE);s.targetMode=TargetMode.DIRECTION;s.durationTicks=8;s.visual.width=.3;s.visual.speed=12;s.visual.length=12;s.visual.lifeTicks=30;s.visual.trajectory=Trajectory.FORWARD;equip(p,s);cast(p,null);
        h.runAfterDelay(35,()->{h.assertTrue(target.getHealth()==100,"Projectile passed through stone wall");done(h,p);});
    }
    @GameTest(template="test_arena",timeoutTicks=50)
    public static void endTriggerSurvivesTimelineAndAppliesOnce(GameTestHelper h){
        var p=player(h);var s=skill("end_event",EffectType.RESOURCE);s.targetMode=TargetMode.SELF;s.durationTicks=8;s.effects.get(0).trigger=Trigger.ON_END;s.effects.get(0).at=3;s.effects.get(0).recipient=Recipient.CASTER;s.effects.get(0).key="energy";s.effects.get(0).amount=3;
        equip(p,s);var r=RpgServer.get(p.server);r.character(p).resources.put("energy",0.0);cast(p,null);
        h.runAfterDelay(5,()->h.assertTrue(r.character(p).resources.get("energy")==0,"End effect fired during timeline"));
        h.runAfterDelay(16,()->{h.assertTrue(r.character(p).resources.get("energy")==3,"End event was lost or repeated");done(h,p);});
    }
    @GameTest(template="test_arena",timeoutTicks=80,batch="projectile_growth")
    public static void growingProjectileChangesItsSweptCollision(GameTestHelper h){
        var p=player(h);var target=dummy(h,4.5,8.5);var s=skill("growing_flight",EffectType.PROJECTILE);s.targetMode=TargetMode.DIRECTION;s.durationTicks=8;
        s.visual.trajectory=Trajectory.FORWARD;s.visual.width=1;s.visual.scale=.2;s.visual.endScale=8;s.visual.speed=10;s.visual.length=12;s.visual.lifeTicks=40;equip(p,s);cast(p,null);
        h.runAfterDelay(3,()->h.assertTrue(target.getHealth()==100,"Small initial collider hit an off-path target"));
        h.runAfterDelay(30,()->{h.assertTrue(target.getHealth()<100,"Growing collider did not reach the off-path target");done(h,p);});
    }
    @GameTest(template="test_arena",timeoutTicks=50)
    public static void explicitEventAreaSelectsAroundTheLockedTarget(GameTestHelper h){
        var p=player(h);var target=dummy(h,6.5,2.5);var near=dummy(h,6.5,4.5);var far=dummy(h,6.5,6.5);var s=skill("event_area",EffectType.DAMAGE);s.shape=Shape.SINGLE;s.effects.get(0).area=2.5;
        // This checks the event's radius; concurrent arena entities must not consume its target cap.
        s.maxTargets=32;equip(p,s);cast(p,target);
        h.assertTrue(target.getHealth()<100&&near.getHealth()<100,"Event area failed to include nearby recipients");h.assertTrue(far.getHealth()==100,"Event area exceeded its configured radius");done(h,p);
    }
    @GameTest(template="test_arena",timeoutTicks=50)
    public static void healthBranchesRemainMutuallyExclusiveAfterHealing(GameTestHelper h){
        var p=player(h);p.setHealth(4);var s=skill("health_branch",EffectType.HEAL);s.targetMode=TargetMode.SELF;var low=s.effects.get(0);low.recipient=Recipient.CASTER;low.amount=12;low.condition.subject=ConditionSubject.CASTER;low.condition.healthMax=.3;low.condition.branch="health";
        var high=SkillCodec.GSON.fromJson(SkillCodec.GSON.toJson(low),Effect.class);high.amount=3;high.condition.healthMin=.3;high.condition.healthMax=1;s.effects.add(high);equip(p,s);cast(p,null);
        h.assertTrue(p.getHealth()==16,"Healing switched into the opposite branch during the same cast");done(h,p);
    }
    @GameTest(template="test_arena",timeoutTicks=50)
    public static void repeatedHitEventsRetainTheirRelativeDelays(GameTestHelper h){
        var p=player(h);var target=dummy(h,5.5,2.5);var s=skill("hit_repeat",EffectType.DAMAGE);var pulse=new Effect();pulse.type=EffectType.DAMAGE;pulse.amount=2;pulse.coefficient=0;pulse.canCrit=false;pulse.trigger=Trigger.ON_HIT;pulse.source=0;pulse.at=1;pulse.interval=2;pulse.repeatFor=6;s.effects.add(pulse);equip(p,s);cast(p,target);
        h.runAfterDelay(10,()->{h.assertTrue(target.getHealth()==84,"Hit event did not apply three delayed pulses: "+target.getHealth());done(h,p);});
    }
    @GameTest(template="test_arena",timeoutTicks=50)
    public static void criticalHitCanDriveAnIndependentReaction(GameTestHelper h){
        var p=player(h);p.setHealth(4);var target=dummy(h,5.5,2.5);var s=skill("critical_reaction",EffectType.DAMAGE);s.effects.get(0).canCrit=true;var heal=new Effect();heal.type=EffectType.HEAL;heal.amount=2;heal.coefficient=0;heal.canCrit=false;heal.trigger=Trigger.ON_CRIT;heal.source=0;heal.recipient=Recipient.CASTER;s.effects.add(heal);
        var r=RpgServer.get(p.server);var stats=new CombatStats();stats.critChance=1;r.setStats(p,stats);equip(p,s);cast(p,target);
        h.runAfterDelay(3,()->{h.assertTrue(p.getHealth()==6,"Guaranteed critical hit did not trigger healing");done(h,p);});
    }
    @GameTest(template="test_arena",timeoutTicks=50)
    public static void nearestEnemyQueryCanRunWithoutALockedTarget(GameTestHelper h){
        var p=player(h);var near=dummy(h,3.5,2.5);var far=dummy(h,6.5,2.5);var s=skill("nearest_query",EffectType.DAMAGE);s.targetMode=TargetMode.SELF;s.effects.get(0).selection.policy=TargetPolicy.NEAREST_ENEMY;s.effects.get(0).selection.radius=8;equip(p,s);
        h.runAfterDelay(2,()->{cast(p,null);h.assertTrue(near.getHealth()==90&&far.getHealth()==100,"Nearest enemy query selected the wrong recipient: "+near.getHealth()+" / "+far.getHealth());done(h,p);});
    }
    @GameTest(template="test_arena",timeoutTicks=50)
    public static void lowestHealthAllyQueryUsesHealthRatio(GameTestHelper h){
        var p=player(h);var near=player(h);var weak=player(h);near.setPos(p.getX()+2,p.getY(),p.getZ());weak.setPos(p.getX(),p.getY(),p.getZ()+3);near.setHealth(16);weak.setHealth(4);
        var s=skill("triage_query",EffectType.HEAL);s.targetMode=TargetMode.SELF;s.effects.get(0).amount=5;s.effects.get(0).selection.policy=TargetPolicy.LOWEST_HEALTH_ALLY;s.effects.get(0).selection.radius=8;equip(p,s);
        h.runAfterDelay(2,()->{cast(p,null);h.assertTrue(weak.getHealth()==9&&near.getHealth()==16&&p.getHealth()==20,"Triage selected the caster or the nearest ally: "+weak.getHealth()+" / "+near.getHealth());RpgServer.get(p.server).logout(near);near.discard();RpgServer.get(p.server).logout(weak);weak.discard();done(h,p);});
    }
    @GameTest(template="test_arena",timeoutTicks=50)
    public static void nestedModuleListenersDoNotReactToTheParentHit(GameTestHelper h){
        var p=player(h);p.setHealth(4);var target=dummy(h,5.5,2.5);var s=skill("nested_scope",EffectType.DAMAGE);var module=skill("nested_child",EffectType.DAMAGE);module.effects.get(0).amount=5;
        var heal=new Effect();heal.type=EffectType.HEAL;heal.recipient=Recipient.CASTER;heal.amount=1;heal.coefficient=0;heal.canCrit=false;heal.trigger=Trigger.ON_HIT;module.effects.add(heal);SkillComposer.append(s,module,Trigger.ON_HIT,0);equip(p,s);h.runAfterDelay(2,()->cast(p,target));
        h.runAfterDelay(7,()->{h.assertTrue(p.getHealth()==5,"Nested listener reacted to both parent and module hits: "+p.getHealth());done(h,p);});
    }
    @GameTest(template="test_arena",timeoutTicks=50)
    public static void hitCommandsCanFeedLaterTagConditions(GameTestHelper h){
        var p=player(h);var target=dummy(h,5.5,2.5);var s=skill("tag_gate",EffectType.DAMAGE);var mark=new Effect();mark.type=EffectType.COMMAND;mark.command="tag {target} add marked";mark.trigger=Trigger.ON_HIT;mark.source=0;
        var extra=new Effect();extra.type=EffectType.DAMAGE;extra.amount=3;extra.coefficient=0;extra.canCrit=false;extra.trigger=Trigger.ON_HIT;extra.source=0;extra.at=1;extra.condition.entityTag="marked";s.effects.add(mark);s.effects.add(extra);equip(p,s);cast(p,target);
        h.runAfterDelay(5,()->{h.assertTrue(target.getTags().contains("marked")&&target.getHealth()==87,"Tag command and condition could not compose");done(h,p);});
    }
    @GameTest(template="test_arena",timeoutTicks=50)
    public static void impossibleConditionsSkipEffectsAndReactions(GameTestHelper h){
        var p=player(h);var target=dummy(h,5.5,2.5);var s=skill("no_chance",EffectType.DAMAGE);s.effects.get(0).condition.chance=0;var heal=new Effect();heal.type=EffectType.HEAL;heal.recipient=Recipient.CASTER;heal.trigger=Trigger.ON_HIT;heal.source=0;s.effects.add(heal);p.setHealth(4);equip(p,s);cast(p,target);
        h.runAfterDelay(3,()->{h.assertTrue(target.getHealth()==100&&p.getHealth()==4,"Failed condition still applied an effect or reaction");done(h,p);});
    }

    @GameTest(template="test_arena",timeoutTicks=80)
    public static void projectileCasterConditionsAreSampledOnceAtLaunch(GameTestHelper h){
        var p=player(h);p.setHealth(4);var target=dummy(h,2.5,8.5);var s=skill("launch_condition",EffectType.PROJECTILE);s.targetMode=TargetMode.DIRECTION;s.durationTicks=8;s.visual.width=.3;s.visual.length=12;s.visual.speed=8;s.visual.lifeTicks=40;s.visual.trajectory=Trajectory.FORWARD;s.effects.get(0).condition.subject=ConditionSubject.CASTER;s.effects.get(0).condition.healthMax=.3;
        equip(p,s);cast(p,null);h.runAfterDelay(2,()->p.setHealth(18));
        h.runAfterDelay(30,()->{h.assertTrue(target.getHealth()==90,"Caster condition was evaluated again at contact");done(h,p);});
    }


    private static SkillRequirements stacks(String key,int count,boolean consume){var r=new SkillRequirements();var g=new SkillRequirements.Group();var predicate=new SkillRequirements.Predicate();predicate.key=key;predicate.minimum=count;predicate.maximum=32;predicate.consume=consume;g.predicates.add(predicate);r.groups.add(g);return r;}
    @GameTest(template="test_arena",timeoutTicks=70)
    public static void stackedCastRequirementsConsumeExactlyRequestedLayers(GameTestHelper h){
        var p=player(h);var target=dummy(h,5.5,2.5);var r=RpgServer.get(p.server);var finish=skill("stacked_finish",EffectType.DAMAGE);finish.castRequirements=stacks("power",3,true);equip(p,finish);cast(p,target);
        h.assertTrue(target.getHealth()==100&&r.character(p).resources.get("mana")==100,"Failed requirement committed the cast");
        h.runAfterDelay(3,()->{var opener=skill("stacked_open",EffectType.BUFF);opener.costs.clear();opener.targetMode=TargetMode.SELF;var fx=opener.effects.get(0);fx.key="power";fx.maxStacks=5;fx.duration=100;fx.interval=2;fx.repeatFor=8;equip(p,opener);cast(p,null);});
        h.runAfterDelay(13,()->{h.assertTrue(r.requirementContext(p,0).buffStacks("power")==4,"Buff did not accumulate four layers");equip(p,finish);cast(p,target);h.assertTrue(target.getHealth()<100,"Stacked gate rejected the valid cast");h.assertTrue(r.requirementContext(p,0).buffStacks("power")==1,"Gate consumed the wrong number of layers");done(h,p);});
    }
    @GameTest(template="test_arena",timeoutTicks=50)
    public static void expiredStateCannotAuthorizeCasting(GameTestHelper h){var p=player(h);var target=dummy(h,5.5,2.5);var r=RpgServer.get(p.server);var opener=skill("expiry_open",EffectType.BUFF);opener.costs.clear();opener.targetMode=TargetMode.SELF;opener.effects.get(0).key="short";opener.effects.get(0).duration=2;equip(p,opener);cast(p,null);
        h.runAfterDelay(5,()->{var finish=skill("expiry_finish",EffectType.DAMAGE);finish.castRequirements=stacks("short",1,false);equip(p,finish);cast(p,target);h.assertTrue(target.getHealth()==100,"Expired state authorized damage");h.assertTrue(r.character(p).resources.get("mana")==100,"Rejected expired gate spent resources");done(h,p);});}
    @GameTest(template="test_arena",timeoutTicks=70)
    public static void learningRankCostsMasteryAndDamageAreAuthoritative(GameTestHelper h){var p=player(h);var target=dummy(h,5.5,2.5);var r=RpgServer.get(p.server);var s=skill("ranked",EffectType.DAMAGE);s.cooldownTicks=0;s.growth.initiallyLearned=false;s.growth.minimumLevel=5;s.growth.maxRank=3;s.growth.learnCost=4;s.growth.rankCost=7;s.growth.masteryPerRank=1;s.growth.damagePerRank=.5;equip(p,s);r.character(p).loadout.set(0,s.id);cast(p,target);h.assertTrue(target.getHealth()==100,"Unlearned equipped ID cast successfully");h.assertTrue(!r.learn(p,s.id,false),"Level gate ignored");
        h.runAfterDelay(6,()->{r.character(p).stats.level=5;r.grantProgress(p,0,20);h.assertTrue(r.learn(p,s.id,false),"Valid learning failed");h.assertTrue(r.character(p).cultivation==16,"Learning cost incorrect");equip(p,s);cast(p,target);h.assertTrue(r.character(p).mastery.get(s.id)==1,"Accepted cast did not grant mastery");});
        h.runAfterDelay(12,()->{h.assertTrue(r.learn(p,s.id,false),"Rank increase failed after mastery");h.assertTrue(r.skillRank(p,s.id)==2&&r.character(p).cultivation==9,"Rank cost or level wrong");float before=target.getHealth();target.invulnerableTime=0;cast(p,target);h.assertTrue(before-target.getHealth()>10,"Rank increase did not affect real damage");done(h,p);});}
    @GameTest(template="test_arena",timeoutTicks=70)
    public static void talentChoiceDisablesOtherKnownAlternatives(GameTestHelper h){var p=player(h);var target=dummy(h,5.5,2.5);var r=RpgServer.get(p.server);var a=skill("talent_a",EffectType.DAMAGE);var b=skill("talent_b",EffectType.DAMAGE);a.growth.initiallyLearned=b.growth.initiallyLearned=false;a.growth.talentGroup=b.growth.talentGroup="choice";equip(p,a);equip(p,b);h.assertTrue(r.learn(p,a.id,false),"First talent learning failed");
        h.runAfterDelay(6,()->{h.assertTrue(r.learn(p,b.id,false),"Second talent learning failed");r.character(p).loadout.set(0,a.id);cast(p,target);h.assertTrue(target.getHealth()==100,"Inactive talent was cast");h.assertTrue(r.character(p).resources.get("mana")==100,"Inactive talent spent resources");});
        h.runAfterDelay(12,()->{h.assertTrue(r.learn(p,a.id,true),"Known talent switch failed");cast(p,target);h.assertTrue(target.getHealth()<100,"Selected talent did not cast");done(h,p);});}
    @GameTest(template="test_arena",timeoutTicks=80)
    public static void talentPlansRestoreAtomicallyAndRejectStaleChoices(GameTestHelper h){var p=player(h);var r=RpgServer.get(p.server);r.character(p).stats.level=130;var a=skill("plan_a",EffectType.DAMAGE);var b=skill("plan_b",EffectType.DAMAGE);a.growth.talentGroup=b.growth.talentGroup="choice";equip(p,a);equip(p,b);h.assertTrue(r.learn(p,a.id,true),"Talent selection failed");
        h.runAfterDelay(6,()->h.assertTrue(r.talentPlan(p,1,true),"Plan save failed"));h.runAfterDelay(12,()->h.assertTrue(r.talentPlan(p,2,false),"Empty second plan could not be enabled"));
        h.runAfterDelay(18,()->h.assertTrue(r.learn(p,b.id,true),"Second plan talent failed"));h.runAfterDelay(24,()->h.assertTrue(r.talentPlan(p,2,true),"Second plan save failed"));
        h.runAfterDelay(30,()->{h.assertTrue(r.talentPlan(p,1,false),"Plan restoration failed");h.assertTrue(r.character(p).talents.get("choice").equals(a.id),"Wrong alternative restored");});
        h.runAfterDelay(36,()->{r.character(p).talentPlans.put(3,Map.of("choice",b.id,"missing","test:missing"));h.assertTrue(!r.talentPlan(p,3,false),"Stale plan accepted");h.assertTrue(r.character(p).talents.get("choice").equals(a.id),"Rejected plan partially changed the loadout");done(h,p);});}
    @GameTest(template="test_arena",timeoutTicks=50)
    public static void inventoryOrganizationConservesNbtAndLockedSlots(GameTestHelper h){var p=player(h);var r=RpgServer.get(p.server);var inv=p.getInventory();inv.clearContent();inv.setItem(0,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.TORCH,3));inv.setItem(9,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND,10));inv.setItem(10,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND,20));inv.setItem(12,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND,10));var named=new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND,7);named.setHoverName(net.minecraft.network.chat.Component.literal("Keep NBT"));inv.setItem(16,named);r.character(p).lockedInventory.add(9);r.inventory(p,"sort",-1);
        int diamonds=0,namedCount=0;for(int i=9;i<36;i++){var item=inv.getItem(i);if(item.is(net.minecraft.world.item.Items.DIAMOND)){diamonds+=item.getCount();if(item.hasCustomHoverName())namedCount+=item.getCount();}}
        h.assertTrue(diamonds==47&&namedCount==7,"Sorting lost items or merged different NBT");h.assertTrue(inv.getItem(9).getCount()==10,"Sorting moved a locked slot");h.assertTrue(inv.getItem(0).getCount()==3,"Sorting changed hotbar items");done(h,p);}
    @GameTest(template="test_arena",timeoutTicks=50)
    public static void inventoryOrganizationRejectsCarriedStackAndInvalidLocks(GameTestHelper h){var p=player(h);var r=RpgServer.get(p.server);p.getInventory().setItem(11,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND,10));p.inventoryMenu.setCarried(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.APPLE,4));InventoryOrganizer.request(r,p,"sort",-1);h.assertTrue(p.getInventory().getItem(11).getCount()==10&&p.inventoryMenu.getCarried().getCount()==4,"Sorting with carried items mutated inventory");p.inventoryMenu.setCarried(net.minecraft.world.item.ItemStack.EMPTY);InventoryOrganizer.request(r,p,"lock",-1);InventoryOrganizer.request(r,p,"lock",36);h.assertTrue(r.character(p).lockedInventory.isEmpty(),"Out-of-range lock accepted");done(h,p);}
    @GameTest(template="test_arena",timeoutTicks=50)
    public static void originalDestroyRequiresTheConfirmedCarriedStackAndPreservesOtherInventory(GameTestHelper h){
        var p=player(h);var r=RpgServer.get(p.server);p.getInventory().clearContent();
        p.getInventory().setItem(9,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND,7));
        var carried=new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STONE,3);carried.setHoverName(net.minecraft.network.chat.Component.literal("待确认"));p.inventoryMenu.setCarried(carried);
        int confirmed=carried.save(new net.minecraft.nbt.CompoundTag()).hashCode();carried.setCount(4);
        InventoryOrganizer.request(r,p,"destroy",confirmed);h.assertTrue(p.inventoryMenu.getCarried()==carried&&carried.getCount()==4,"A stale quantity confirmation destroyed a changed stack");
        int changed=carried.save(new net.minecraft.nbt.CompoundTag()).hashCode();carried.setHoverName(net.minecraft.network.chat.Component.literal("已变化"));
        InventoryOrganizer.request(r,p,"destroy",changed);h.assertTrue(p.inventoryMenu.getCarried()==carried,"A stale NBT confirmation destroyed a changed stack");
        InventoryOrganizer.request(r,p,"destroy",carried.copy().save(new net.minecraft.nbt.CompoundTag()).hashCode());
        h.assertTrue(p.inventoryMenu.getCarried().isEmpty()&&p.getInventory().getItem(9).getCount()==7,"Confirmed destroy affected another inventory slot");
        done(h,p);
    }
    @GameTest(template="test_arena",timeoutTicks=50)
    public static void originalItemShortcutsConserveCarriedStacksAndSurviveSortingAndSave(GameTestHelper h){
        var p=player(h);var r=RpgServer.get(p.server);var inv=p.getInventory();inv.clearContent();
        var apples=new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.APPLE,12);apples.setHoverName(net.minecraft.network.chat.Component.literal("原物品"));
        p.inventoryMenu.setCarried(apples);InventoryOrganizer.request(r,p,"bind:127",11);
        var reference=r.character(p).itemShortcuts.get(127);
        h.assertTrue(reference!=null&&inv.getItem(11)==apples&&p.inventoryMenu.getCarried().isEmpty(),"Binding lost/copied the actual carried stack");
        h.assertTrue(r.character(p).loadout.get(127).isEmpty(),"Item and skill occupied the same shortcut");
        inv.setItem(9,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND,7));InventoryOrganizer.request(r,p,"sort",-1);
        int amount=0;for(int j=0;j<36;j++)if(reference.matches(inv.getItem(j)))amount+=inv.getItem(j).getCount();
        h.assertTrue(amount==12,"Sorting broke the item reference or lost items");
        var saved=new PlayerProgress();var c=saved.character(p.getUUID(),r.rules);c.itemShortcuts.put(127,reference);
        var loaded=PlayerProgress.load(saved.save(new net.minecraft.nbt.CompoundTag()));
        h.assertTrue(loaded.character(p.getUUID(),r.rules).loadout.size()==128&&loaded.character(p.getUUID(),r.rules).itemShortcuts.get(127).equals(reference),"Restart lost the shortcut or extended storage");
        InventoryOrganizer.request(r,p,"bind:128",9);h.assertTrue(!r.character(p).itemShortcuts.containsKey(128),"Out-of-range shortcut accepted");done(h,p);
    }
    @GameTest(template="test_arena",timeoutTicks=50)
    public static void originalItemShortcutUsesRealEquipmentAndSwapKeepsBindingType(GameTestHelper h){
        var p=player(h);var r=RpgServer.get(p.server);p.getInventory().clearContent();
        var armor=new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_CHESTPLATE);armor.getOrCreateTag().putInt("source",42);
        p.getInventory().setItem(9,armor);InventoryOrganizer.request(r,p,"bind:16",9);
        var reference=r.character(p).itemShortcuts.get(16);r.swap(p,16,31);
        h.assertTrue(!r.character(p).itemShortcuts.containsKey(16)&&r.character(p).itemShortcuts.get(31).equals(reference),"Swap lost an item shortcut");
        r.cast(p,new RpgNetwork.Cast(31,-1,p.getX(),p.getY(),p.getZ()));
        h.assertTrue(p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST)==armor&&p.getInventory().getItem(9).isEmpty(),"Shortcut did not equip the actual item");
        armor.setDamageValue(7);h.assertTrue(reference.matches(armor),"Durability change broke the original item reference");
        h.assertTrue(armor.getTag().getInt("source")==42,"Shortcut changed item NBT");done(h,p);
    }
    @GameTest(template="test_arena",timeoutTicks=50)
    public static void originalQuantitySplitConservesCountAndNbt(GameTestHelper h){
        var p=player(h);var r=RpgServer.get(p.server);var original=new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND,36);
        original.setHoverName(net.minecraft.network.chat.Component.literal("保留物品说明"));original.getOrCreateTag().putInt("original_data",42);
        p.getInventory().setItem(11,original);InventoryOrganizer.request(r,p,"split:7",11);
        h.assertTrue(original.getCount()==29&&p.inventoryMenu.getCarried().getCount()==7,"Requested quantity was not conserved");
        h.assertTrue(net.minecraft.world.item.ItemStack.isSameItemSameTags(original,p.inventoryMenu.getCarried()),"Split changed item NBT/name");
        p.inventoryMenu.getCarried().getOrCreateTag().putInt("original_data",99);
        h.assertTrue(original.getTag().getInt("original_data")==42,"Split shared mutable NBT between the stacks");
        p.inventoryMenu.setCarried(net.minecraft.world.item.ItemStack.EMPTY);done(h,p);
    }
    @GameTest(template="test_arena",timeoutTicks=50)
    public static void originalBagRightClickSwapsActualEquipmentAndPreservesNbt(GameTestHelper h){
        var p=player(h);var r=RpgServer.get(p.server);p.getInventory().clearContent();
        var armor=new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_CHESTPLATE);armor.getOrCreateTag().putInt("source",7);
        var worn=new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND_CHESTPLATE);worn.getOrCreateTag().putInt("worn",8);
        p.getInventory().setItem(9,armor);p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST,worn);InventoryOrganizer.request(r,p,"use",9);
        h.assertTrue(p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST)==armor&&p.getInventory().getItem(9)==worn,"Right click copied/lost equipment or swapped wrong destination");
        h.assertTrue(armor.getTag().getInt("source")==7&&worn.getTag().getInt("worn")==8,"Right click changed equipment NBT");
        var sword=new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_SWORD);var sticks=new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STICK,3);
        p.getInventory().setItem(10,sword);p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND,sticks);InventoryOrganizer.request(r,p,"use",10);
        h.assertTrue(p.getMainHandItem()==sword&&p.getInventory().getItem(10)==sticks&&sticks.getCount()==3,"Weapon equip lost original held stack");
        var shield=new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.SHIELD);p.getInventory().setItem(11,shield);InventoryOrganizer.request(r,p,"use",11);
        h.assertTrue(p.getOffhandItem()==shield&&p.getInventory().getItem(11).isEmpty(),"Shield was not equipped in actual offhand");done(h,p);
    }
    @GameTest(template="test_arena",timeoutTicks=50)
    public static void originalBagRightClickRejectsBindingCarriedAndInvalidRequests(GameTestHelper h){
        var p=player(h);p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);var r=RpgServer.get(p.server);p.getInventory().clearContent();
        var source=new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_LEGGINGS);var worn=new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND_LEGGINGS);
        worn.enchant(net.minecraft.world.item.enchantment.Enchantments.BINDING_CURSE,1);p.getInventory().setItem(9,source);p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.LEGS,worn);
        InventoryOrganizer.request(r,p,"use",9);h.assertTrue(p.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.LEGS)==worn&&p.getInventory().getItem(9)==source,"Right click bypassed binding curse");
        p.inventoryMenu.setCarried(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.APPLE,4));InventoryOrganizer.request(r,p,"use",9);
        h.assertTrue(p.inventoryMenu.getCarried().getCount()==4&&p.getInventory().getItem(9)==source,"Right click replaced carried/source items");p.inventoryMenu.setCarried(net.minecraft.world.item.ItemStack.EMPTY);
        var malformed=new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_SWORD,2);p.getInventory().setItem(10,malformed);
        InventoryOrganizer.request(r,p,"use",10);InventoryOrganizer.request(r,p,"use",-1);InventoryOrganizer.request(r,p,"use",36);
        h.assertTrue(p.getMainHandItem().isEmpty()&&p.getInventory().getItem(10)==malformed&&malformed.getCount()==2,"Invalid use discarded or duplicated a malformed stack");done(h,p);
    }
    @GameTest(template="test_arena",timeoutTicks=50)
    public static void originalQuantitySplitRejectsStaleInvalidAndCarriedRequests(GameTestHelper h){
        var p=player(h);var r=RpgServer.get(p.server);p.getInventory().setItem(11,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND,10));
        for(String action:java.util.List.of("split:0","split:-1","split:10","split:999999","split:1234567","split:bad"))InventoryOrganizer.request(r,p,action,11);
        InventoryOrganizer.request(r,p,"split:3",-1);InventoryOrganizer.request(r,p,"split:3",36);
        h.assertTrue(p.getInventory().getItem(11).getCount()==10&&p.inventoryMenu.getCarried().isEmpty(),"Rejected quantity altered real inventory");
        p.inventoryMenu.setCarried(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.APPLE,4));InventoryOrganizer.request(r,p,"split:3",11);
        h.assertTrue(p.getInventory().getItem(11).getCount()==10&&p.inventoryMenu.getCarried().getCount()==4,"Split replaced a carried item");
        p.inventoryMenu.setCarried(net.minecraft.world.item.ItemStack.EMPTY);done(h,p);
    }
    @GameTest(template="test_arena",timeoutTicks=50)
    public static void eventConditionsConsumeStateAndSkipLaterUnqualifiedEvents(GameTestHelper h){var p=player(h);var target=dummy(h,5.5,2.5);var r=RpgServer.get(p.server);var s=skill("event_payment",EffectType.BUFF);s.effects.get(0).recipient=Recipient.CASTER;s.effects.get(0).key="payment";s.effects.get(0).duration=100;
        for(int i=0;i<2;i++){var fx=new Effect();fx.type=EffectType.DAMAGE;fx.amount=10;fx.coefficient=0;fx.canCrit=false;fx.condition.subject=ConditionSubject.CASTER;fx.condition.requirements=stacks("payment",1,true);s.effects.add(fx);}equip(p,s);cast(p,target);h.assertTrue(target.getHealth()==90,"Conditional event ran more than once");h.assertTrue(r.requirementContext(p,0).buffStacks("payment")==0,"Event cost not consumed");done(h,p);}
    @GameTest(template="test_arena",timeoutTicks=30)
    public static void talentTiersRemainIndependentAndCurrencyIsBounded(GameTestHelper h){var p=player(h);var r=RpgServer.get(p.server);var a=skill("tier_one",EffectType.DAMAGE);var b=skill("tier_two",EffectType.DAMAGE);a.growth.talentGroup=b.growth.talentGroup="routine";b.growth.talentTier=2;equip(p,a);equip(p,b);h.assertTrue(r.learn(p,a.id,true),"Tier one selection failed");r.grantCurrency(p,Long.MAX_VALUE);h.assertTrue(r.character(p).copper==1000000000000L,"Currency upper bound ignored");r.grantCurrency(p,Long.MIN_VALUE);h.assertTrue(r.character(p).copper==0,"Negative balance allowed");
        h.runAfterDelay(6,()->{h.assertTrue(r.learn(p,b.id,true),"Tier two selection failed");h.assertTrue(SkillLearning.active(r.character(p),a)&&SkillLearning.active(r.character(p),b),"One tier disabled a different tier");done(h,p);});}

    @GameTest(template="test_arena",timeoutTicks=40)
    public static void changedTalentTierCanBeReselectedAndMissingChoicesArePreservedUntilResolved(GameTestHelper h){var p=player(h);var r=RpgServer.get(p.server);r.character(p).stats.level=130;var s=skill("changed_tier",EffectType.DAMAGE);s.growth.talentGroup="routine";equip(p,s);h.assertTrue(r.learn(p,s.id,true),"Initial selection failed");
        h.runAfterDelay(6,()->{s.growth.talentTier=2;equip(p,s);h.assertTrue(r.learn(p,s.id,true),"Reselection after republish failed");h.assertTrue(!r.character(p).talents.containsKey("routine"),"Old tier selection remained");});
        h.runAfterDelay(12,()->{r.character(p).talents.put("removed","test:removed");h.assertTrue(!r.talentPlan(p,2,true),"Unresolved choice was silently dropped");h.assertTrue(r.character(p).talents.get("removed").equals("test:removed"),"Unknown original reference was lost");});
        h.runAfterDelay(18,()->{r.character(p).talents.remove("removed");h.assertTrue(r.talentPlan(p,2,true),"Resolved preset save failed");h.assertTrue(r.character(p).talentPlans.get(2).equals(Map.of("routine:2",s.id)),"Saved preset contained wrong choices");});
        h.runAfterDelay(24,()->{h.assertTrue(r.talentPlan(p,2,false),"Revised preset could not load");done(h,p);});}

}
