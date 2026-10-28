package com.ultimate_kevin.mirror_moon_engine.rpg.runtime;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import com.ultimate_kevin.mirror_moon_engine.rpg.network.RpgNetwork;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import java.io.IOException;
import java.util.LinkedHashMap;

/** Server-owned ordinary diamond mounting; source items stay in their bag cells until confirmation. */
public final class RpgSocketing {
    public record Result(boolean accepted,String message) {}
    private RpgSocketing() {}
    public static Result attempt(RpgServer runtime,ServerPlayer player,RpgNetwork.SocketAttempt request){
        if(!player.isAlive()||player.isSpectator()||!(player.containerMenu instanceof RpgCharacterMenu menu)
                ||!menu.refiningOpen()||menu.containerId!=request.menu()||!menu.stillValid(player)||!menu.getCarried().isEmpty()
                ||!player.inventoryMenu.getCarried().isEmpty())return new Result(false,"熔嵌界面或物品来源已变化");
        var character=runtime.character(player);var saved=character.sockets;
        if(character.combatUntil>runtime.now())return new Result(false,"战斗中不能熔嵌五行石");
        if(request.position()==null||request.position()==Jx3EquipmentSlot.ARROW||request.revision()<0
                ||request.revision()!=saved.revision||saved.revision==Long.MAX_VALUE)
            return new Result(false,"熔嵌进度已变化，请重新确认");
        var consumed=new LinkedHashMap<Integer,Integer>();var replacements=new LinkedHashMap<Integer,Jx3SocketState.Progress>();
        var storage=runtime.bags.get(player);Jx3RefiningRules refining;
        try{
            refining=Jx3RefiningRules.bundled();var rules=Jx3SocketRules.bundled();
            if(request.materials().isEmpty()||request.materials().size()>3)return new Result(false,"请选择熔嵌材料");
            for(var source:request.materials()){
                if(source==null||replacements.containsKey(source.socket())||!storage.enabled(source.address()))
                    return new Result(false,"熔嵌孔位或材料地址无效");
                var stack=storage.getItem(source.address());var stone=RpgNativeStone.definition(stack);
                if(stone==null||stack.getCount()>stack.getMaxStackSize()||stack.save(new CompoundTag()).hashCode()!=source.fingerprint())
                    return new Result(false,"五行石来源已变化，请重新选择");
                int used=consumed.merge(source.address(),1,Integer::sum);
                if(used>stack.getCount())return new Result(false,"五行石数量不足");
                replacements.put(source.socket(),rules.prepare(request.position(),source.socket(),saved.progress(request.position(),source.socket()),stone.id()));
            }
        }catch(IOException|IllegalArgumentException invalid){return new Result(false,"孔位或熔嵌材料无效，未消耗物品");}
        // The native UI sends one OnMountDiamondBox per prepared hole. Commit this confirmation as one server batch.
        if(!saved.replaceAll(refining,request.position(),request.revision(),replacements))return new Result(false,"熔嵌进度已变化，请重新确认");
        consumed.forEach((address,count)->storage.getItem(address).shrink(count));
        storage.setChanged();runtime.bags.persist(player);menu.broadcastChanges();runtime.syncProgress(player);
        return new Result(true,"熔嵌成功");
    }
}
