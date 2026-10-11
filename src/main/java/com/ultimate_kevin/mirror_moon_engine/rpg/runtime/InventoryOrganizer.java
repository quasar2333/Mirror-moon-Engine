package com.ultimate_kevin.mirror_moon_engine.rpg.runtime;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import java.util.*;

/** Server-only rearrangement; hotbar, equipment, locked slots and carried stacks are preserved. */
public final class InventoryOrganizer {
    private InventoryOrganizer(){}
    public static void request(RpgServer runtime,ServerPlayer p,String action,int slot){
        var c=runtime.character(p);
        if(p.containerMenu!=p.inventoryMenu||!p.containerMenu.getCarried().isEmpty()||!p.isAlive())return;
        if(action.equals("lock")){if(slot>=0&&slot<36){if(!c.lockedInventory.remove(slot))c.lockedInventory.add(slot);}return;}
        if(!action.equals("sort")&&!action.equals("stack"))return;
        List<Integer> slots=new ArrayList<>();List<ItemStack> items=new ArrayList<>();
        for(int i=9;i<36;i++)if(!c.lockedInventory.contains(i)){slots.add(i);items.add(p.getInventory().getItem(i).copy());}
        var result=combine(items,action.equals("sort"));
        for(int i=0;i<slots.size();i++)p.getInventory().setItem(slots.get(i),result.get(i));
        p.getInventory().setChanged();p.inventoryMenu.broadcastChanges();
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
