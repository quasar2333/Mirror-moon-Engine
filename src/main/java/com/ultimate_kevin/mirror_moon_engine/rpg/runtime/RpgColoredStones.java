package com.ultimate_kevin.mirror_moon_engine.rpg.runtime;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import java.io.IOException;

/** Minecraft server implementation of OnMountEquipBoxColorDiamond / OnSetColorDiamondBind. */
public final class RpgColoredStones {
    private RpgColoredStones() {}
    public record Result(boolean accepted,String message) {}
    private static String guard(RpgServer runtime,ServerPlayer player,int menu,long revision) {
        return guard(runtime,player,menu,revision,false);
    }
    private static String guard(RpgServer runtime,ServerPlayer player,int menu,long revision,boolean held) {
        if(!player.isAlive()||player.isSpectator()||!(player.containerMenu instanceof RpgCharacterMenu current)
                ||!current.refiningOpen()||current.containerId!=menu||!current.stillValid(player)||!held&&!current.getCarried().isEmpty()
                ||!player.inventoryMenu.getCarried().isEmpty())return "强化界面或物品来源已变化";
        var character=runtime.character(player);
        if(character.combatUntil>runtime.now())return "战斗中不能熔嵌或绑定五彩石";
        if(revision<0||character.coloredStones.revision!=revision||revision==Long.MAX_VALUE)return "五彩石方案已变化，请重新确认";
        return "";
    }
    public static Result mount(RpgServer runtime,ServerPlayer player,RpgNetwork.ColoredMount request) {
        String failure=guard(runtime,player,request.menu(),request.revision());if(!failure.isEmpty())return new Result(false,failure);
        var bags=runtime.bags.get(player);
        if(!bags.enabled(request.address()))return new Result(false,"五彩石来源不可用");
        var stack=bags.getItem(request.address());var material=RpgNativeStone.materialDefinition(stack);
        if(material==null||material.genre()!=11||stack.getCount()>stack.getMaxStackSize()
                ||stack.save(new CompoundTag()).hashCode()!=request.fingerprint())return new Result(false,"五彩石来源已变化，请重新选择");
        try{
            var next=Jx3ColoredStoneRules.prepare(material.id());
            if(!runtime.character(player).coloredStones.mount(request.plan(),request.revision(),next))return new Result(false,"五彩石方案已变化，请重新确认");
        }catch(IOException|IllegalArgumentException invalid){return new Result(false,"五彩石或方案孔位无效，未消耗物品");}
        stack.shrink(1);bags.setChanged();runtime.bags.persist(player);player.containerMenu.broadcastChanges();runtime.syncProgress(player);
        return new Result(true,"熔嵌成功");
    }
    public static Result bind(RpgServer runtime,ServerPlayer player,RpgNetwork.ColoredBind request) {
        String failure=guard(runtime,player,request.menu(),request.revision());if(!failure.isEmpty())return new Result(false,failure);
        var state=runtime.character(player).coloredStones;var old=state.binding(request.binding());
        Jx3ColoredStoneState.Binding next=null;
        if(request.table()!=0||request.item()!=0||request.plan()!=0){
            next=new Jx3ColoredStoneState.Binding(request.table(),request.item(),request.plan());
            if(!next.valid())return new Result(false,"武器绑定信息无效");
            // Existing source-definition bindings can be edited after the physical weapon leaves the bag.
            if(old==null||old.table()!=request.table()||old.item()!=request.item()){
                net.minecraft.world.item.ItemStack stack;
                if(request.address()>=0){var bags=runtime.bags.get(player);if(!bags.enabled(request.address()))return new Result(false,"武器来源不可用");stack=bags.getItem(request.address());}
                else if(request.address()==-1&&(request.position()==Jx3EquipmentSlot.MELEE_WEAPON||request.position()==Jx3EquipmentSlot.BIG_SWORD))stack=RpgEquipmentSets.get(player,request.position());
                else return new Result(false,"请放入正确的武器");
                var weapon=RpgNativeEquipment.definition(stack);
                if(stack.getCount()!=1||weapon==null||weapon.table()!=6||weapon.integer("SubType")!=0||!next.matches(weapon)
                        ||stack.save(new CompoundTag()).hashCode()!=request.fingerprint())return new Result(false,"武器来源已变化，请重新选择");
            }
        }
        try{if(!state.bind(request.binding(),request.revision(),next))return new Result(false,"武器绑定信息已变化");}
        catch(IllegalArgumentException invalid){return new Result(false,"请先熔嵌五彩石，且每件武器只能绑定一个方案");}
        runtime.syncProgress(player);return new Result(true,next==null?"方案删除成功":"更改绑定信息成功");
    }
    /** AppendWeapon registers a held real weapon; returning it and binding must be one transaction. */
    public static Result bindHeld(RpgServer runtime,ServerPlayer player,RpgNetwork.ColoredBindHeld request) {
        String failure=guard(runtime,player,request.menu(),request.revision(),true);if(!failure.isEmpty())return new Result(false,failure);
        var bags=runtime.bags.get(player);var menu=player.containerMenu;var held=menu.getCarried();
        if(!RpgBagStorage.itemAddresses().contains(request.address())||!bags.enabled(request.address())
                ||!bags.getItem(request.address()).isEmpty())return new Result(false,"原背包格已变化，请重新放入武器");
        var source=menu.slots.get(request.address());var weapon=RpgNativeEquipment.definition(held);
        if(!source.isActive()||!source.mayPlace(held)||held.getCount()!=1||weapon==null||weapon.table()!=6
                ||weapon.integer("SubType")!=0||held.save(new CompoundTag()).hashCode()!=request.fingerprint())return new Result(false,"请放入正确的武器");
        var state=runtime.character(player).coloredStones;
        try{if(!state.bind(request.binding(),request.revision(),new Jx3ColoredStoneState.Binding(weapon.table(),weapon.id(),0)))return new Result(false,"武器绑定信息已变化");}
        catch(IllegalArgumentException invalid){return new Result(false,"每件武器只能绑定一个方案");}
        // All checks precede either mutation; the item is returned exactly once, never consumed or copied.
        bags.setItem(request.address(),held);menu.setCarried(net.minecraft.world.item.ItemStack.EMPTY);
        bags.setChanged();runtime.bags.persist(player);menu.broadcastChanges();runtime.syncProgress(player);
        return new Result(true,"更改绑定信息成功");
    }
}
