package com.ultimate_kevin.mirror_moon_engine.rpg.runtime;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import java.util.*;

/** Server-only transfers; rearrangement preserves hotbar, equipment, locks and carried stacks. */
public final class InventoryOrganizer {
    private InventoryOrganizer(){}
    public static void request(RpgServer runtime,ServerPlayer p,String action,int slot){
        var c=runtime.character(p);
        if(p.containerMenu!=p.inventoryMenu||!p.containerMenu.getCarried().isEmpty()||!p.isAlive())return;
        if(action.equals("use")){
            if(slot>=0&&slot<36&&InventoryConsumables.supported(p.getInventory().getItem(slot)))runtime.consumables.begin(p,slot);
            else equipFromBag(runtime,p,slot);
            return;
        }
        if(action.startsWith("split:")){
            if(slot<0||slot>=36||!action.matches("split:[1-9][0-9]{0,5}"))return;
            int amount=Integer.parseInt(action.substring(6));var stack=p.getInventory().getItem(slot);
            if(amount>=stack.getCount()){runtime.result(p,false,"物品数量已变化，请重新选择拆分数量");return;}
            p.inventoryMenu.setCarried(stack.split(amount));p.getInventory().setChanged();p.inventoryMenu.broadcastChanges();
            runtime.result(p,true,"已拆分 "+amount+" 件物品");return;
        }
        if(action.equals("lock")){if(slot>=0&&slot<36){if(!c.lockedInventory.remove(slot))c.lockedInventory.add(slot);}return;}
        if(!action.equals("sort")&&!action.equals("stack"))return;
        List<Integer> slots=new ArrayList<>();List<ItemStack> items=new ArrayList<>();
        for(int i=9;i<36;i++)if(!c.lockedInventory.contains(i)){slots.add(i);items.add(p.getInventory().getItem(i).copy());}
        var result=combine(items,action.equals("sort"));
        for(int i=0;i<slots.size();i++)p.getInventory().setItem(slots.get(i),result.get(i));
        p.getInventory().setChanged();p.inventoryMenu.broadcastChanges();
    }
    /** BigBagPanel.DoItemRButtonClick -> OnUseItem -> OnUseEquip, adapted to real MC equipment. */
    private static void equipFromBag(RpgServer runtime,ServerPlayer player,int index){
        if(index<0||index>=36)return;
        var source=player.getInventory().getItem(index);var item=source.getItem();
        boolean equipment=item instanceof net.minecraft.world.item.ArmorItem||item instanceof net.minecraft.world.item.ElytraItem
                ||item instanceof net.minecraft.world.item.ShieldItem||item instanceof net.minecraft.world.item.SwordItem
                ||item instanceof net.minecraft.world.item.DiggerItem||item instanceof net.minecraft.world.item.TridentItem
                ||item instanceof net.minecraft.world.item.BowItem||item instanceof net.minecraft.world.item.CrossbowItem;
        if(source.isEmpty()||!equipment){runtime.result(player,false,"该物品不能从背包直接使用");return;}
        if(source.getCount()!=1){runtime.result(player,false,"请先拆分成一件再装备");return;}
        var destination=net.minecraft.world.entity.Mob.getEquipmentSlotForItem(source);
        if(destination==net.minecraft.world.entity.EquipmentSlot.MAINHAND&&index==player.getInventory().selected){runtime.result(player,true,"已装备该物品");return;}
        var worn=player.getItemBySlot(destination);
        if(destination.getType()==net.minecraft.world.entity.EquipmentSlot.Type.ARMOR&&!player.isCreative()
                &&net.minecraft.world.item.enchantment.EnchantmentHelper.hasBindingCurse(worn)){
            runtime.result(player,false,"当前装备无法卸下");return;
        }
        // Move the two actual stack objects; no copy, shrink, discard, or client prediction.
        player.getInventory().setItem(index,worn);player.setItemSlot(destination,source);
        player.getInventory().setChanged();player.inventoryMenu.broadcastChanges();runtime.result(player,true,"已装备 "+source.getHoverName().getString());
    }
    public static List<ItemStack> combine(List<ItemStack> input,boolean sort){
        var output=new ArrayList<ItemStack>();
        for(var stack:input){if(stack.isEmpty())continue;var remaining=stack.copy();
            for(var existing:output){if(!ItemStack.isSameItemSameTags(existing,remaining))continue;int moved=Math.min(remaining.getCount(),Math.max(0,existing.getMaxStackSize()-existing.getCount()));existing.grow(moved);remaining.shrink(moved);if(remaining.isEmpty())break;}
            if(!remaining.isEmpty())output.add(remaining);
        }
        if(sort)output.sort(Comparator.comparing((ItemStack item)->net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(item.getItem()).toString()).thenComparing(item->item.hasTag()?item.getTag().toString():""));
        while(output.size()<input.size())output.add(ItemStack.EMPTY);return output;
    }
}
