package com.ultimate_kevin.mirror_moon_engine.rpg.runtime;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import java.io.IOException;
import java.util.*;
import java.util.function.IntSupplier;

/** Server-owned original slot refinement. Requests carry sources, never costs, chance, level or results. */
public final class RpgRefining {
    public record Result(boolean accepted,boolean success,String message,Jx3RefiningMath.Quote quote) {}
    public record ExtractionResult(boolean accepted,String message,Jx3ExtractionMath.Quote quote) {}
    private static Result reject(String message){return new Result(false,false,message,null);}
    private RpgRefining() {}
    public static ExtractionResult extract(RpgServer runtime,ServerPlayer player,RpgNetwork.RefineExtract request){
        if(!player.isAlive()||player.isSpectator()||!(player.containerMenu instanceof RpgCharacterMenu menu)
                ||!menu.refiningOpen()||menu.containerId!=request.menu()||!menu.stillValid(player)||!menu.getCarried().isEmpty()
                ||!player.inventoryMenu.getCarried().isEmpty())return new ExtractionResult(false,"剥离界面或物品来源已变化",null);
        var character=runtime.character(player);var saved=character.refining;
        if(character.combatUntil>runtime.now())return new ExtractionResult(false,"战斗中无法剥离",null);
        if(request.position()==null||request.position()==Jx3EquipmentSlot.ARROW||request.revision()<0
                ||request.revision()!=saved.revision||saved.revision==Long.MAX_VALUE)
            return new ExtractionResult(false,"栏位进度已变化，请重新确认",null);
        Jx3RefiningRules rules;Jx3ExtractionMath.Quote quote;RpgBagStorage storage,planned;
        try{
            rules=Jx3RefiningRules.bundled();
            quote=new Jx3ExtractionMath(rules).quote(request.position(),saved.progress(request.position()),false);
            if(character.copper<quote.copper())return new ExtractionResult(false,"金钱不足",null);
            storage=runtime.bags.get(player);planned=RpgBagStorage.load(storage.save());
            for(var material:quote.materials()){
                var item=Jx3StoneCatalog.bundled().find(material.id());
                if(item==null||material.table()!=5)throw new IllegalArgumentException("Missing original extraction material");
                int remaining=material.count();
                while(remaining>0){
                    int amount=Math.min(remaining,item.maximumStack());var stack=RpgNativeStone.create(material.id(),amount);
                    planned.insert(stack);
                    if(!stack.isEmpty())return new ExtractionResult(false,"背包空间不足",null);
                    remaining-=amount;
                }
            }
        }catch(IOException|IllegalArgumentException|ArithmeticException invalid){return new ExtractionResult(false,"剥离资料无效，未消耗金钱或进度",null);}
        // The original client exposes the quote and preview; this server adapter owns the atomic reset and delivery.
        if(!saved.replace(rules,request.position(),request.revision(),new Jx3RefiningRules.Progress(0,0)))
            return new ExtractionResult(false,"栏位进度已变化，请重新确认",null);
        for(int address:RpgBagStorage.itemAddresses())if(!net.minecraft.world.item.ItemStack.matches(storage.getItem(address),planned.getItem(address)))
            storage.setItem(address,planned.getItem(address).copy());
        character.copper-=quote.copper();storage.setChanged();runtime.bags.persist(player);menu.broadcastChanges();runtime.syncProgress(player);
        return new ExtractionResult(true,"精炼剥离成功",quote);
    }
    public static boolean open(RpgServer runtime,ServerPlayer player,Jx3EquipmentSlot position){
        if(position==null||position==Jx3EquipmentSlot.ARROW||!player.isAlive()||player.isSpectator()
                ||runtime.character(player).combatUntil>runtime.now()||!RpgInventoryAccess.menuAllowed(player)
                ||!player.containerMenu.getCarried().isEmpty()||!player.inventoryMenu.getCarried().isEmpty())return false;
        try{
            if(player.containerMenu instanceof RpgCharacterMenu menu&&(menu instanceof RpgDesktopMenu||menu instanceof RpgBankMenu||menu instanceof RpgShopMenu||menu instanceof RpgRefiningMenu||menu instanceof RpgContainerMenu||menu instanceof RpgCraftingMenu)){menu.openRefining(position);menu.broadcastChanges();runtime.syncProgress(player);return true;}
            var storage=runtime.bags.initialize(player);
            net.minecraftforge.network.NetworkHooks.openScreen(player,new net.minecraft.world.SimpleMenuProvider(
                    (id,inventory,ignored)->new RpgRefiningMenu(id,inventory,storage,position),net.minecraft.network.chat.Component.literal("强化")),buffer->buffer.writeEnum(position));
            runtime.syncProgress(player);return true;
        }catch(IllegalArgumentException invalid){return false;}
    }
    public static Result attempt(RpgServer runtime,ServerPlayer player,RpgNetwork.RefineAttempt request){
        return attempt(runtime,player,request,()->player.getRandom().nextInt(Jx3RefiningRules.PROBABILITY_SCALE));
    }
    static Result attempt(RpgServer runtime,ServerPlayer player,RpgNetwork.RefineAttempt request,IntSupplier random){
        if(!player.isAlive()||player.isSpectator()||!(player.containerMenu instanceof RpgCharacterMenu menu)
                ||!menu.refiningOpen()||menu.containerId!=request.menu()||!menu.stillValid(player)||!menu.getCarried().isEmpty()
                ||!player.inventoryMenu.getCarried().isEmpty())return reject("精炼界面或物品来源已变化");
        var character=runtime.character(player);var saved=character.refining;
        if(character.combatUntil>runtime.now())return reject("战斗中无法精炼");
        if(request.position()==null||request.position()==Jx3EquipmentSlot.ARROW||request.revision()<0
                ||request.revision()!=saved.revision||saved.revision==Long.MAX_VALUE)return reject("栏位进度已变化，请重新确认");
        Jx3RefiningRules rules;Jx3RefiningMath.Quote quote;RpgBagStorage storage;
        Jx3RefiningRules.Progress next;boolean success;
        try{
            rules=Jx3RefiningRules.bundled();var progress=saved.progress(request.position());
            if(rules.atMaximum(request.position(),progress))return reject("此装备栏已精炼至当前上限");
            if(request.materials().isEmpty()||request.materials().size()>128)return reject("请选择五行石材料");
            storage=runtime.bags.get(player);var addresses=new HashSet<Integer>();var materials=new ArrayList<Jx3RefiningMath.Stone>();int total=0;
            for(var source:request.materials()){
                if(source==null||!addresses.add(source.address())||!storage.enabled(source.address())||source.count()<1)return reject("材料位置或数量无效");
                var stack=storage.getItem(source.address());var definition=RpgNativeStone.definition(stack);
                if(definition==null||stack.getCount()>stack.getMaxStackSize()||source.count()>stack.getCount()
                        ||stack.save(new CompoundTag()).hashCode()!=source.fingerprint())return reject("五行石来源已变化，请重新选择");
                total=Math.addExact(total,source.count());
                if(total>rules.maximumMaterialCount(request.position(),progress))return reject("材料数量已达上限");
                materials.add(new Jx3RefiningMath.Stone(definition.level(),source.count()));
            }
            // Native new-player discounts require source date/buff/slot flags; not granted from a client checkbox.
            quote=new Jx3RefiningMath(rules).quote(request.position(),progress,materials,false);
            if(quote.chance()<=0)return reject("所选材料无法提高精炼成功率");
            if(character.copper<quote.copper())return reject("金钱不足");
            if(!saved.vigorInitialized||saved.vigor<quote.vigor())return reject("精力不足");
            if(character.cultivation<quote.training())return reject("修为不足");
            int roll=random.getAsInt();if(roll<0||roll>=Jx3RefiningRules.PROBABILITY_SCALE)return reject("精炼结果无效");
            success=roll<quote.chance();
            next=success?new Jx3RefiningRules.Progress(rules.effectiveLevel(request.position(),progress)+1,rules.box(request.position()).maximumQuality()):progress;
        }catch(IOException|IllegalArgumentException|ArithmeticException invalid){return reject("精炼资料或材料无效，未消耗物品");}
        // All validation and source I/O finish before committing this server-thread transaction.
        if(!saved.replace(rules,request.position(),request.revision(),next))return reject("栏位进度已变化，请重新确认");
        for(var source:request.materials())storage.getItem(source.address()).shrink(source.count());
        // The client quotes a processing fee for the attempt; original server-only failure fee timing remains unverified.
        character.copper-=quote.copper();
        // Original SURE_STRING2 explicitly charges vigor/training only when refinement succeeds.
        if(success){saved.vigor-=quote.vigor();character.cultivation-=quote.training();}
        storage.setChanged();runtime.bags.persist(player);menu.broadcastChanges();runtime.syncProgress(player);
        return new Result(true,success,success?"精炼成功":"精炼失败",quote);
    }
}
