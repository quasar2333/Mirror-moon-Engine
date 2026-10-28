package com.ultimate_kevin.mirror_moon_engine.rpg.runtime;

import com.ultimate_kevin.mirror_moon_engine.rpg.model.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import java.io.IOException;
import java.util.*;

/** Cached actual stacks plus base stats. No derived value is ever written to PlayerProgress. */
final class RpgEquipmentStats {
    final ServerPlayer owner;
    final String base;
    final String role;
    final String refining;
    final int mount;
    final boolean extraUnavailable;
    final List<ItemStack> worn;
    final Jx3EquipmentBonuses.Result bonuses;
    final List<Integer> missing;
    final boolean sourceUnavailable;
    final Jx3EquipmentScore.Result score;
    final Jx3ColoredStoneRules.Activation colored;
    private RpgEquipmentStats(ServerPlayer owner,String base,String role,String refining,int mount,boolean extraUnavailable,List<ItemStack> worn,
            Jx3EquipmentBonuses.Result bonuses,List<Integer> missing,boolean sourceUnavailable,Jx3EquipmentScore.Result score,Jx3ColoredStoneRules.Activation colored){
        this.owner=owner;this.base=base;this.role=role;this.refining=refining;this.mount=mount;this.extraUnavailable=extraUnavailable;this.worn=worn;this.bonuses=bonuses;this.missing=missing;this.sourceUnavailable=sourceUnavailable;this.score=score;this.colored=colored;
    }
    static RpgEquipmentStats refresh(RpgServer runtime,ServerPlayer player,CombatStats base,int mount,RpgEquipmentStats previous){
        var actual=new ArrayList<ItemStack>();boolean extraUnavailable=false;
        net.minecraft.world.SimpleContainer extras=null;
        try{extras=runtime.equipmentExtras.get(player);}catch(IllegalArgumentException invalid){extraUnavailable=true;}
        for(var position:RpgEquipmentSets.positions()){
            var nativeSlot=RpgEquipmentSets.minecraftSlot(position);
            actual.add(nativeSlot!=null?player.getItemBySlot(nativeSlot):extras==null?ItemStack.EMPTY:extras.getItem(actual.size()-6));
        }
        var progress=runtime.character(player).refining;
        var sockets=runtime.character(player).sockets;
        var coloredState=runtime.character(player).coloredStones;
        String key=SkillCodec.GSON.toJson(base),role=runtime.character(player).role,refining=SkillCodec.GSON.toJson(progress)+"|"+SkillCodec.GSON.toJson(sockets)+"|"+SkillCodec.GSON.toJson(coloredState);
        if(previous!=null&&previous.owner==player&&previous.base.equals(key)&&previous.role.equals(role)&&previous.refining.equals(refining)&&previous.mount==mount&&previous.extraUnavailable==extraUnavailable){
            boolean same=true;for(int i=0;i<actual.size();i++)if(!ItemStack.matches(actual.get(i),previous.worn.get(i))){same=false;break;}
            if(same)return previous;
        }
        var attributes=new ArrayList<Jx3EquipmentAttributes.Attribute>();var missing=new ArrayList<Integer>();boolean sourceUnavailable=false,ratingsVerified=false,scoreAvailable=!extraUnavailable;
        var scoreItems=new EnumMap<Jx3EquipmentSlot,Jx3EquipmentCatalog.Entry>(Jx3EquipmentSlot.class);
        var scoreLevels=new EnumMap<Jx3EquipmentSlot,Integer>(Jx3EquipmentSlot.class);
        boolean doubleWeapon=mount==10144||mount==10145||mount==0&&role.equals("藏剑");
        try{ratingsVerified=Jx3EquipmentAssets.installed().ratingsVerified();}catch(IOException invalid){sourceUnavailable=true;}
        for(int i=0;i<actual.size();i++){
            var position=RpgEquipmentSets.positions().get(i);
            var stack=actual.get(i);if(stack.isEmpty())continue;
            boolean scoreSlot=position!=Jx3EquipmentSlot.ARROW&&(position!=Jx3EquipmentSlot.BIG_SWORD||doubleWeapon);
            var item=RpgNativeEquipment.definition(stack);
            if(item==null){if(stack.getItem() instanceof RpgNativeEquipmentItem)sourceUnavailable=true;if(scoreSlot)scoreAvailable=false;continue;}
            try{
                if(stack.getCount()!=1||!item.positions().contains(position)||!RpgNativeEquipment.qualification(runtime,player,item).isEmpty()){if(scoreSlot)scoreAvailable=false;continue;}
                int strength=position==Jx3EquipmentSlot.ARROW?0:Jx3RefiningAttributes.effectiveLevel(item,progress.progress(position),0);
                if(scoreSlot){scoreItems.put(position,item);scoreLevels.put(position,strength);}
                // Socket score is a separate native formula; do not present the base/strength subtotal as a complete total.
                if(scoreSlot)for(var socket:Jx3RefiningRules.bundled().box(position).gems())
                    if(sockets.progress(position,socket.position()).enchant()>0)scoreAvailable=false;
                // Score retains both swords. Only the explicit gameplay heart chooses attack attributes.
                if(position==Jx3EquipmentSlot.MELEE_WEAPON&&mount==10145||position==Jx3EquipmentSlot.BIG_SWORD&&mount!=10145)continue;
                var assets=Jx3EquipmentAssets.installed();
                var values=assets.attributes().resolve(item);attributes.addAll(Jx3RefiningAttributes.apply(Jx3RefiningRules.bundled(),values.attributes(),strength));missing.addAll(values.missingMagicIds());
                if(position!=Jx3EquipmentSlot.ARROW)for(var socket:Jx3RefiningRules.bundled().box(position).gems()){
                    int level=Jx3SocketRules.bundled().effectiveLevel(item,socket.position(),sockets.progress(position,socket.position()));
                    if(level>0){var value=assets.attributes().socketBase(item,socket.position());if(value!=null)attributes.add(Jx3SocketAttributes.apply(Jx3RefiningRules.bundled(),value,level));}
                }
            }catch(IOException|IllegalArgumentException invalid){sourceUnavailable=true;scoreAvailable=false;}
        }
        Jx3ColoredStoneRules.Activation colored=new Jx3ColoredStoneRules.Activation(0,0,List.of(),List.of(),Set.of());
        try{
            var total=Jx3SocketSummary.calculate(Jx3SocketRules.bundled(),scoreItems,sockets,mount==10145);
            colored=Jx3ColoredStoneRules.activation(coloredState,scoreItems.get(mount==10145?Jx3EquipmentSlot.BIG_SWORD:Jx3EquipmentSlot.MELEE_WEAPON),total);
            attributes.addAll(colored.attributes());if(colored.plan()>0)scoreAvailable=false;if(!colored.pendingDiamondTypes().isEmpty())sourceUnavailable=true;
        }catch(IOException|IllegalArgumentException invalid){sourceUnavailable=true;scoreAvailable=false;}
        var bonuses=Jx3EquipmentBonuses.derive(base,attributes,ratingsVerified);
        Jx3EquipmentScore.Result score;
        try{score=Jx3EquipmentScore.calculate(scoreItems,scoreLevels,doubleWeapon,scoreAvailable&&ratingsVerified);}catch(IllegalArgumentException invalid){score=new Jx3EquipmentScore.Result(false,0);sourceUnavailable=true;}
        return new RpgEquipmentStats(player,key,role,refining,mount,extraUnavailable,actual.stream().map(ItemStack::copy).toList(),bonuses,List.copyOf(missing),sourceUnavailable,score,colored);
    }
    Map<String,Object> snapshot(){return Map.of("applied",bonuses.applied(),"pendingTypes",bonuses.pending(),"missingModifierIds",missing,
            "sourceUnavailable",sourceUnavailable,"extraUnavailable",extraUnavailable,"activeMelee",mount==10145?"BIG_SWORD":"MELEE_WEAPON","score",score.snapshot(),"coloredStone",colored.snapshot());}
}
