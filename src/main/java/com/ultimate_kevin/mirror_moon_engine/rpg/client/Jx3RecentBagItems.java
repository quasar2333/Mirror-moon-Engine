package com.ultimate_kevin.mirror_moon_engine.rpg.client;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Session-local acquisition filter, equivalent to BagBase's New predicate.
 * Count the carried stack and worn bags so moving or splitting an item does not
 * falsely identify it as newly acquired. Original art and item state stay intact.
 */
final class Jx3RecentBagItems {
    private static UUID owner;
    private static Map<String,Integer> previous;
    private static final Set<String> acquired=new HashSet<>();
    private Jx3RecentBagItems() {}
    private static String key(ItemStack item){var copy=item.copy();copy.setCount(1);return copy.save(new net.minecraft.nbt.CompoundTag()).toString();}
    private static void add(Map<String,Integer> counts,ItemStack item){if(!item.isEmpty())counts.merge(key(item),item.getCount(),Integer::sum);}
    static void observe(Player player,List<ItemStack> items,ItemStack carried,List<ItemStack> bags) {
        if(!player.getUUID().equals(owner)){owner=player.getUUID();previous=null;acquired.clear();}
        var counts=new HashMap<String,Integer>();for(var item:items)add(counts,item);add(counts,carried);for(var bag:bags)add(counts,bag);
        for(var item:player.getInventory().armor)add(counts,item);
        for(var item:player.getInventory().offhand)add(counts,item);
        add(counts,player.getMainHandItem());
        if(previous!=null)for(var entry:counts.entrySet())if(entry.getValue()>previous.getOrDefault(entry.getKey(),0))acquired.add(entry.getKey());
        acquired.retainAll(counts.keySet());previous=counts;
    }
    static boolean contains(ItemStack item){return !item.isEmpty()&&acquired.contains(key(item));}
}
