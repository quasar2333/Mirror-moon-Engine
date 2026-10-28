package com.ultimate_kevin.mirror_moon_engine.rpg.runtime;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork;
import com.google.gson.JsonObject;
import net.minecraft.nbt.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import java.util.*;

/** One menu keeps original bag addresses and a checked NPC catalog/transaction revision. */
public final class RpgShopMenu extends RpgCharacterMenu {
    public static final int BUY=0,SELL=1,BUYBACK=2,REPAIR=3,REPAIR_ALL=4,SELL_JUNK=5,AUTO_REPAIR=6,AUTO_SELL=7;
    private final LivingEntity npc;
    private final RpgShops.Catalog catalog;
    private final RpgServer runtime;
    private final UUID owner;
    private final net.minecraft.world.inventory.MerchantMenu merchantMenu;
    private final net.minecraft.world.item.trading.Merchant merchant;
    private String merchantQuote="";
    private int revision=1,shopOpen=1;
    public boolean shopOpen(){return shopOpen!=0;}
    private void addAccessState(){addDataSlot(new net.minecraft.world.inventory.DataSlot(){public int get(){return shopOpen;}public void set(int value){shopOpen=value;}});}
    private void closeShop(Player player){shopOpen=0;if(merchantMenu!=null&&merchant.getTradingPlayer()==player)merchantMenu.removed(player);}
    private long lastRequest=-100,lastSnapshot=-100;
    public JsonObject snapshot=new JsonObject();
    public RpgShopMenu(int id,Inventory inventory,int npcId){
        super(RpgBagRegistry.SHOP.get(),id,inventory,RpgNativeStackCount.container(RpgBagStorage.TOTAL),clientCapacities());
        npc=null;catalog=null;runtime=null;owner=inventory.player.getUUID();merchantMenu=null;merchant=null;addAccessState();
    }
    protected static SimpleContainerData clientCapacities(){var data=new SimpleContainerData(6);data.set(0,RpgBagStorage.BASE);return data;}
    public RpgShopMenu(int id,Inventory inventory,RpgBagStorage bag,LivingEntity npc,RpgShops.Catalog catalog,RpgServer runtime){
        super(RpgBagRegistry.SHOP.get(),id,inventory,bag,capacityData(bag));this.npc=npc;this.catalog=catalog;this.runtime=runtime;owner=inventory.player.getUUID();merchantMenu=null;merchant=null;addAccessState();
    }
    public RpgShopMenu(int id,Inventory inventory,RpgBagStorage bag,net.minecraft.world.inventory.MerchantMenu original,LivingEntity npc,RpgServer runtime){
        super(RpgBagRegistry.SHOP.get(),id,inventory,bag,capacityData(bag));this.npc=npc;catalog=null;this.runtime=runtime;owner=inventory.player.getUUID();merchantMenu=original;
        merchant=((com.ultimate_kevin.mirror_moon_engine.mixin.MerchantMenuAccessor)original).mirrorMoon$trader();addAccessState();
    }
    private boolean accessible(Player player){
        return super.stillValid(player)&&shopOpen()&&(runtime==null||npc.isAlive()&&!npc.isRemoved()&&npc.level()==player.level()&&player.distanceToSqr(npc)<=64
                &&(merchant!=null?merchantMenu.stillValid(player):runtime.shops.get(catalog.definition().id)==catalog&&runtime.shops.binding(npc).equals(catalog.definition().id)));
    }
    @Override public void removed(Player player){super.removed(player);closeShop(player);}
    @Override public boolean clickMenuButton(Player player,int button){
        if(button!=com.ultimate_kevin.mirror_moon_engine.rpg.model.Jx3MenuButtons.SHOP_CLOSE)return super.clickMenuButton(player,button);
        if(!stillValid(player))return false;closeShop(player);broadcastChanges();return true;
    }
    public boolean exchange(){return snapshot.has("exchange")&&snapshot.get("exchange").getAsBoolean();}
    private String merchantQuote(){return merchant.getOffers().createTag().toString();}
    private void merchantSnapshot(ServerPlayer player){
        String quote=merchantQuote();if(!merchantQuote.isEmpty()&&!merchantQuote.equals(quote))revision++;merchantQuote=quote;
        var goods=new ArrayList<Map<String,Object>>();var bag=(RpgBagStorage)storage();var locked=runtime.character(player).lockedInventory;
        var offers=merchant.getOffers();
        if(offers.size()<=128&&quote.length()<=96*1024)for(var offer:offers){
            var costs=new ArrayList<Map<String,Object>>();
            for(boolean first:new boolean[]{true,false}){var item=first?offer.getCostA():offer.getCostB();if(!item.isEmpty())costs.add(Map.of("item",item.save(new CompoundTag()).toString(),"available",RpgMerchantTrade.available(bag,locked,offer,first)));}
            goods.add(Map.ofEntries(Map.entry("item",offer.getResult().save(new CompoundTag()).toString()),Map.entry("copper",0),Map.entry("coin",0),Map.entry("level",1),Map.entry("remaining",Math.max(0,offer.getMaxUses()-offer.getUses())),Map.entry("category",""),Map.entry("buyStep",10),Map.entry("buyLimit",RpgMerchantTrade.MAX_BATCH),Map.entry("costs",costs),Map.entry("affordable",RpgMerchantTrade.plan(bag,locked,offer,1).valid())));
        }
        RpgNetwork.send(player,"shop",Map.of("menu",containerId,"revision",revision,"name",npc.getDisplayName().getString(),"goods",goods,"buyback",List.of(),"values",List.of(),"tick",runtime.now(),"exchange",true));lastSnapshot=runtime.now();
    }
    private String stockKey(int index){return npc.getUUID()+"/"+catalog.definition().id+"/"+catalog.definition().goods.get(index).key;}
    private int remaining(int index){return runtime.shops.stock.remaining(stockKey(index),catalog.definition().goods.get(index).stock);}
    private ShopDefinition.Value value(ItemStack item){return catalog.definition().value(net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(item.getItem()).toString());}
    private boolean purge(ServerPlayer player){
        boolean changed=runtime.character(player).shopBuyback.removeIf(s->s.expires>0&&s.expires<=runtime.now());
        if(changed){revision++;runtime.syncProgress(player);}return changed;
    }
    public void sendSnapshot(ServerPlayer player){
        if(!accessible(player))return;
        if(merchant!=null){merchantSnapshot(player);return;}
        var c=runtime.character(player);var goods=new ArrayList<Map<String,Object>>();
        for(int i=0;i<catalog.items().size();i++){
            var g=catalog.definition().goods.get(i);goods.add(Map.ofEntries(Map.entry("item",catalog.items().get(i).save(new CompoundTag()).toString()),Map.entry("copper",g.copper),Map.entry("coin",g.coin),Map.entry("level",g.minimumLevel),Map.entry("remaining",remaining(i)),Map.entry("category",g.category),Map.entry("buyStep",g.buyStep),Map.entry("buyLimit",g.buyLimit),Map.entry("selectors",g.selectors),Map.entry("numericSelectors",g.numericSelectors)));
        }
        var history=new ArrayList<Map<String,Object>>();
        for(int i=0;i<c.shopBuyback.size();i++){var s=c.shopBuyback.get(i);if(s.shop.equals(catalog.definition().id))history.add(Map.of("index",i,"item",s.item,"copper",s.unitCopper,"expires",s.expires));}
        RpgNetwork.send(player,"shop",Map.of("menu",containerId,"revision",revision,"name",catalog.definition().name,"goods",goods,"buyback",history,"values",catalog.definition().values,"tick",runtime.now(),"autoRepair",c.shopAutoRepair,"autoSell",c.shopAutoSell));
        lastSnapshot=runtime.now();
    }
    @Override public void broadcastChanges(){
        var player=runtime==null?null:runtime.server.getPlayerList().getPlayer(owner);
        if(player!=null&&shopOpen()&&!accessible(player))closeShop(player);
        super.broadcastChanges();
        if(player!=null&&player.containerMenu==this&&shopOpen()&&runtime.now()-lastSnapshot>=20){if(merchant==null)purge(player);sendSnapshot(player);}
    }
    private record Placement(int address,ItemStack stack) {}
    private List<Placement> insertion(ItemStack item,int count){
        var storage=(RpgBagStorage)storage();var result=new LinkedHashMap<Integer,ItemStack>();int remaining=count;
        for(int pass=0;pass<2&&remaining>0;pass++)for(int address:RpgBagStorage.itemAddresses()){
            if(!storage.enabled(address))continue;var old=result.getOrDefault(address,storage.getItem(address));
            if(pass==0&&(old.isEmpty()||!ItemStack.isSameItemSameTags(old,item))||pass==1&&!old.isEmpty())continue;
            int limit=Math.min(item.getMaxStackSize(),slots.get(address).getMaxStackSize(item));int moved=Math.min(remaining,Math.max(0,limit-old.getCount()));
            if(moved==0)continue;var next=item.copy();next.setCount(old.getCount()+moved);result.put(address,next);remaining-=moved;if(remaining==0)break;
        }
        if(remaining>0)return null;return result.entrySet().stream().map(e->new Placement(e.getKey(),e.getValue())).toList();
    }
    private void place(List<Placement> plan){for(var p:plan)storage().setItem(p.address,p.stack);}
    private String buy(ServerPlayer player,int index,int amount){
        if(merchant!=null)return exchange(player,index,amount);
        if(index<0||index>=catalog.items().size())return "商品已改变";
        var c=runtime.character(player);var g=catalog.definition().goods.get(index);
        if(amount>g.buyLimit)return "超过此商品单次购买上限";
        if(c.stats.level<g.minimumLevel)return "尚未达到购买等级";
        var quote=ShopMath.buy(c.copper,c.coin,g.copper,g.coin,g.count,amount,remaining(index));if(!quote.valid())return quote.failure();
        var plan=insertion(catalog.items().get(index),quote.items());if(plan==null)return "背包空间不足";
        place(plan);c.copper-=quote.copper();c.coin-=quote.coin();runtime.shops.stock.take(stockKey(index),g.stock,amount);return "";
    }
    private String exchange(ServerPlayer player,int index,int amount){
        if(index<0||index>=merchant.getOffers().size()||index>=128)return "商品已改变";
        var offer=merchant.getOffers().get(index);var plan=RpgMerchantTrade.plan((RpgBagStorage)storage(),runtime.character(player).lockedInventory,offer,amount);if(!plan.valid())return plan.failure();
        plan.cells().forEach(storage()::setItem);
        int committedUses=offer.getUses()+amount;
        try{for(int i=0;i<amount;i++){
            // The same callbacks/order as MerchantResultSlot.onTake, with real bag costs already planned.
            var result=offer.getResult().copy();result.onCraftedBy(player.level(),player,result.getCount());merchant.notifyTrade(offer);
            player.awardStat(net.minecraft.stats.Stats.TRADED_WITH_VILLAGER);merchant.overrideXp(merchant.getVillagerXp()+offer.getXp());
        }}catch(Exception ex){com.mojang.logging.LogUtils.getLogger().error("Merchant post-trade notification failed; paid items and reserved stock stay committed",ex);}
        finally{while(offer.getUses()<committedUses)offer.increaseUses();merchantQuote=merchantQuote();}
        return "";
    }
    private String sell(ServerPlayer player,int index,int amount,int fingerprint){
        var ref=RpgInventoryAccess.ref(player,index);if(ref==null||index==RpgInventoryAccess.HAND)return "请选择背包物品";
        var item=ref.get();var c=runtime.character(player);var v=value(item);
        if(item.isEmpty()||amount!=item.getCount()||item.save(new CompoundTag()).hashCode()!=fingerprint)return "物品已改变，请重新确认";
        if(c.lockedInventory.contains(index))return "此格物品已锁定";
        if(v==null)return "商人不收购此物品";
        var quote=ShopMath.sell(c.copper,v.sellCopper,amount);if(!quote.valid())return quote.failure();
        String saved=item.save(new CompoundTag()).toString();if(saved.length()>4096)return "物品资料过长，无法完整保存回购记录";
        if(catalog.definition().buybackLimit>0){var sold=new PlayerProgress.SoldItem();sold.shop=catalog.definition().id;sold.item=saved;sold.unitCopper=v.sellCopper;sold.expires=v.returnTicks>0?runtime.now()+v.returnTicks:0;c.shopBuyback.add(sold);
            while(c.shopBuyback.stream().filter(s->s.shop.equals(catalog.definition().id)).count()>catalog.definition().buybackLimit)
                c.shopBuyback.remove(c.shopBuyback.stream().filter(s->s.shop.equals(catalog.definition().id)).findFirst().orElseThrow());
            while(c.shopBuyback.size()>128)c.shopBuyback.remove(0);}
        ref.set(ItemStack.EMPTY);c.copper+=quote.copper();return "";
    }
    private String buyback(ServerPlayer player,int index,int amount)throws Exception{
        var c=runtime.character(player);if(index<0||index>=c.shopBuyback.size())return "回购物品已改变";
        var sold=c.shopBuyback.get(index);if(!sold.shop.equals(catalog.definition().id)||sold.expires>0&&sold.expires<=runtime.now())return "回购物品已过期";
        var item=ItemStack.of(TagParser.parseTag(sold.item));if(item.isEmpty()||amount<1||amount>item.getCount())return "回购数量无效";
        var quote=ShopMath.buy(c.copper,c.coin,sold.unitCopper,0,1,amount,item.getCount());if(!quote.valid())return quote.failure();
        var plan=insertion(item,amount);if(plan==null)return "背包空间不足";
        place(plan);c.copper-=quote.copper();item.shrink(amount);if(item.isEmpty())c.shopBuyback.remove(index);else sold.item=item.save(new CompoundTag()).toString();return "";
    }
    private String sellJunk(ServerPlayer player){
        var c=runtime.character(player);var sources=new ArrayList<Integer>();long earned=0;
        for(int address:RpgBagStorage.itemAddresses()){
            var ref=RpgInventoryAccess.ref(player,address);if(ref==null||c.lockedInventory.contains(address))continue;
            var item=ref.get();var v=value(item);if(item.isEmpty()||v==null||!v.junk||v.sellCopper==0||item.isEnchanted()||item.getRarity()!=net.minecraft.world.item.Rarity.COMMON)continue;
            var quote=ShopMath.sell(0,v.sellCopper,item.getCount());if(!quote.valid()||item.save(new CompoundTag()).toString().length()>4096)return "物品无法完整出售";
            earned+=quote.copper();sources.add(address);
        }
        if(sources.isEmpty())return "没有可出售的杂物";if(earned>ShopMath.MAX_BALANCE-c.copper)return "货币已达上限";
        for(int address:sources){var item=RpgInventoryAccess.get(player,address);String failure=sell(player,address,item.getCount(),item.save(new CompoundTag()).hashCode());if(!failure.isEmpty())throw new IllegalStateException(failure);}
        return "";
    }
    private record Repair(Runnable commit,long cost) {}
    public void automatic(ServerPlayer player){
        if(!accessible(player)||merchant!=null)return;
        var c=runtime.character(player);boolean changed=false;
        if(c.shopAutoRepair&&catalog.definition().values.stream().anyMatch(v->v.repairCopperPerDamage>0)){
            String failure=repair(player,0,0,true);if(failure.isEmpty())changed=true;else if(!failure.equals("没有可修理的物品"))runtime.result(player,false,failure);
        }
        if(c.shopAutoSell){String failure=sellJunk(player);if(failure.isEmpty())changed=true;else if(!failure.equals("没有可出售的杂物"))runtime.result(player,false,failure);}
        if(changed){revision++;RpgInventoryAccess.changed(player);runtime.syncProgress(player);}
    }
    private String automaticSetting(ServerPlayer player,int action,int amount){
        if(amount!=0&&amount!=1)return "设置无效";var c=runtime.character(player);
        if(action==AUTO_REPAIR)c.shopAutoRepair=amount==1;
        else{if(amount==1){String failure=sellJunk(player);if(!failure.isEmpty()&&!failure.equals("没有可出售的杂物"))return failure;}c.shopAutoSell=amount==1;}
        return "";
    }
    private String repair(ServerPlayer player,int index,int fingerprint,boolean all){
        var c=runtime.character(player);var changes=new ArrayList<Repair>();
        for(int address:RpgBagStorage.itemAddresses()){
            if(!all&&address!=index)continue;var ref=RpgInventoryAccess.ref(player,address);if(ref==null||c.lockedInventory.contains(address))continue;
            var item=ref.get();if(!all&&item.save(new CompoundTag()).hashCode()!=fingerprint)return "物品已改变，请重新确认";
            var v=value(item);if(item.isEmpty()||!item.isDamaged()||v==null||v.repairCopperPerDamage==0)continue;
            var fixed=item.copy();fixed.setDamageValue(0);changes.add(new Repair(()->ref.set(fixed),v.repairCopperPerDamage*item.getDamageValue()));
        }
        if(all)for(var slot:EquipmentSlot.values()){
            var item=player.getItemBySlot(slot);var v=value(item);if(item.isEmpty()||!item.isDamaged()||v==null||v.repairCopperPerDamage==0)continue;
            var fixed=item.copy();fixed.setDamageValue(0);changes.add(new Repair(()->player.setItemSlot(slot,fixed),v.repairCopperPerDamage*item.getDamageValue()));
        }
        if(changes.isEmpty())return "没有可修理的物品";long cost=0;
        for(var change:changes){if(change.cost>c.copper-cost)return "修理费用不足";cost+=change.cost;}
        changes.forEach(r->r.commit.run());c.copper-=cost;return "";
    }
    public void operate(ServerPlayer player,int expectedRevision,int action,int index,int amount,int fingerprint){
        if(!accessible(player)||!getCarried().isEmpty()||runtime.now()-lastRequest<3)return;lastRequest=runtime.now();if(merchant==null)purge(player);
        if(merchant!=null&&!merchantQuote.equals(merchantQuote())){runtime.result(player,false,"商店资料已改变，请重新选择");sendSnapshot(player);return;}
        if(expectedRevision!=revision){runtime.result(player,false,"商店资料已改变，请重新选择");sendSnapshot(player);return;}
        if(merchant!=null&&action!=BUY){runtime.result(player,false,"此商人不提供该服务");sendSnapshot(player);return;}
        String failure;
        try{failure=switch(action){case BUY->buy(player,index,amount);case SELL->sell(player,index,amount,fingerprint);case BUYBACK->buyback(player,index,amount);case REPAIR->repair(player,index,fingerprint,false);case REPAIR_ALL->repair(player,index,fingerprint,true);case SELL_JUNK->sellJunk(player);case AUTO_REPAIR,AUTO_SELL->automaticSetting(player,action,amount);default->"未知商店操作";};}
        catch(Exception ex){com.mojang.logging.LogUtils.getLogger().error("Shop operation failed before completion",ex);failure="商店资料无法读取";}
        if(failure.isEmpty()){revision++;RpgInventoryAccess.changed(player);runtime.syncProgress(player);runtime.result(player,true,action>=AUTO_REPAIR?"设置已保存":"交易完成");}
        else runtime.result(player,false,failure);sendSnapshot(player);
    }
}
